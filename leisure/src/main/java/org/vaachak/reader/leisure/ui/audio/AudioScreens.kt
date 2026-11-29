package org.vaachak.reader.leisure.ui.audio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import org.vaachak.reader.core.common.AppCoroutineConfig
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class LibraryUi(val library: AudioLibrary? = null, val failed: Boolean = false, val covers: Map<String, File> = emptyMap())
@Composable
private fun audioLibrary(store: AudioStore, vault: String): LibraryUi {
    val revision by store.revision.collectAsState()
    var data by remember(vault) { mutableStateOf(LibraryUi()) }
    LaunchedEffect(vault, revision) {
        data = try { withContext(AppCoroutineConfig.io) {
            val library = store.load(vault)
            LibraryUi(library, covers = library.books.mapNotNull { book -> store.coverFile(vault, book.id)?.let { book.id to it } }.toMap())
        } }
        catch (cancel: CancellationException) { throw cancel }
        catch (_: Exception) { LibraryUi(failed = true) }
    }
    return data
}
internal fun importError(error: Exception): String = when (error) {
    is SecurityException -> "Access to the selected file or folder was denied. Select it again."
    is IllegalArgumentException -> "Select supported, readable audio files within the import limits."
    else -> if (error.message == "This audiobook is already in your library") "This audiobook is already in your library."
        else "Import failed. Check the file format and available storage."
}

/** UI-owned operation: cancellation is never reported as a user-visible failure. */
internal fun <T> launchAudioOperation(scope: CoroutineScope, operation: suspend () -> T,
    onSuccess: (T) -> Unit, onError: (Exception) -> Unit, onFinish: () -> Unit = {}) = scope.launch {
    try { onSuccess(operation()) }
    catch (cancel: CancellationException) { throw cancel }
    catch (error: Exception) { onError(error) }
    finally { onFinish() }
}

@Composable
internal fun AudioShelfScreen(vaultId: String, onOpenAudio: (String) -> Unit) = key(vaultId) {
    val context = LocalContext.current
    val store = remember { AudioStore.get(context) }
    val importer = remember { AudioImporter(context.applicationContext, store) }
    val scope = rememberCoroutineScope()
    val data = audioLibrary(store, vaultId)
    val playback by AudioPlayback.state.collectAsState()
    val playbackError by AudioPlayback.error.collectAsState()
    val now = playback?.takeIf { it.vault == vaultId }
    var query by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf("Recent") }
    var recentOnly by rememberSaveable { mutableStateOf(false) }
    var searching by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = searching) { searching = false; query = "" }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var remove by remember { mutableStateOf<AudioBook?>(null) }
    fun runImport(action: suspend () -> AudioBook) {
        if (busy) return
        busy = true; message = null
        launchAudioOperation(scope, action, onSuccess = { message = "Audiobook imported." },
            onError = { message = importError(it) }, onFinish = { busy = false })
    }
    var restoring by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var restoreChoice by remember { mutableStateOf<AudioBook?>(null) }
    fun runRestore(id: String, action: suspend () -> AudioBook) {
        if (busy || now?.id == id) return
        busy = true; message = null
        launchAudioOperation(scope, action, onSuccess = { message = "Audiobook restored. Listening position retained." },
            onError = { message = "Restore failed. Select the original tracks in their original order and close playback." },
            onFinish = { busy = false })
    }

    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val target = restoring
        restoring = null
        if (uris.isNotEmpty()) {
            if (target == null) runImport { importer.documents(vaultId, uris) }
            else runRestore(target) { importer.restoreDocuments(vaultId, target, uris) }
        }
    }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val target = restoring
        restoring = null
        if (uri != null) {
            if (target == null) runImport { importer.folder(vaultId, uri) }
            else runRestore(target) { importer.restoreFolder(vaultId, target, uri) }
        }
    }
    val library = data.library
    val visible = library?.let {
        audioShelfSelection(it, query, if (recentOnly) "Continue" else "All", order)
    }.orEmpty()
    Column(Modifier.fillMaxSize()) {
        AudioShelfToolbar(recentOnly, searching, query, order, busy, library != null,
            onRecent = { recentOnly = it; query = ""; searching = false },
            onSearch = { searching = it; if (!it) query = "" }, onQuery = { query = it },
            onSort = { order = it }, onStorage = {
                launchAudioOperation(scope, { withContext(AppCoroutineConfig.io) { store.recoverySummary(vaultId) } },
                    onSuccess = { message = it }, onError = { message = "Storage check unavailable. No files deleted." })
            })
        HorizontalDivider()
        AudioShelfStatus(busy, library != null, data.failed, message, playbackError?.takeIf { it.vault == vaultId })
        now?.let { active -> library?.find(active.id)?.let { book ->
            AudioShelfNowPlaying(book, active, onOpen = { if (!busy) onOpenAudio(book.id) },
                onToggle = { AudioPlayback.send(context, vaultId, "toggle", book.id) })
        } }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (library != null) {
                LazyVerticalGrid(columns = GridCells.Adaptive(105.dp),
                    modifier = Modifier.fillMaxSize().testTag("audio_shelf"),
                    contentPadding = PaddingValues(start = 12.dp, top = 10.dp, end = 12.dp, bottom = 136.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (visible.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(if (library.books.isEmpty()) "No audiobooks yet." else "No matching audiobooks.",
                            modifier = Modifier.padding(16.dp))
                    }
                    items(visible, key = { it.id }) { book ->
                        AudioShelfCard(book, data.covers[book.id], recentOnly,
                            onOpen = { if (!busy) onOpenAudio(book.id) },
                            onRemove = if (busy || now?.id == book.id) null else ({ remove = book }),
                            onRestore = if (busy || now?.id == book.id) null else ({ restoreChoice = book }))
                    }
                }
            }
            if (!recentOnly) Box(Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
                AudioShelfActions(busy, library != null,
                    onFiles = { restoring = null; files.launch(arrayOf("audio/*", "application/octet-stream", "video/mp4")) },
                    onFolder = { restoring = null; folder.launch(null) })
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (recentOnly) "Continue listening" else "Total Audiobooks: ${library?.books?.size ?: 0}",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.testTag(if (recentOnly) "audio_continue_heading" else "audio_total_heading"))
            Text("${visible.size}/${library?.books?.size ?: 0}", style = MaterialTheme.typography.labelSmall)
        }
    }
    restoreChoice?.let { book ->
        AlertDialog(onDismissRequest = { restoreChoice = null }, title = { Text("Restore original audio") },
            text = { Text("Choose the same original tracks or folder. Listening position and title preferences are kept. Playback must be closed.") },
            confirmButton = { TextButton(onClick = {
                restoreChoice = null; restoring = book.id
                files.launch(arrayOf("audio/*", "application/octet-stream", "video/mp4"))
            }) { Text("Select files") } },
            dismissButton = { Column {
                TextButton(onClick = { restoreChoice = null; restoring = book.id; folder.launch(null) }) { Text("Select folder") }
                TextButton(onClick = { restoreChoice = null }) { Text("Cancel") }
            } })
    }

    remove?.let { book ->
        AudioRemoveDialog(onDismiss = { remove = null }, onRemove = {
            remove = null
            launchAudioOperation(scope, { withContext(AppCoroutineConfig.io) { store.remove(vaultId, book.id) } },
                onSuccess = { message = "Audiobook removed." },
                onError = { message = "Could not remove audiobook." })
        })
    }
}

/** Books/Comics shelf vocabulary: recent, all, search, sort and a secondary menu. */
@Composable
private fun AudioShelfToolbar(recent: Boolean, searching: Boolean, query: String, order: String,
    busy: Boolean, loaded: Boolean, onRecent: (Boolean) -> Unit, onSearch: (Boolean) -> Unit,
    onQuery: (String) -> Unit, onSort: (String) -> Unit, onStorage: () -> Unit) {
    var sorting by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onRecent(true) }, modifier = Modifier.testTag("audio_recent")) {
                Icon(if (recent) Icons.Filled.Schedule else Icons.Outlined.Schedule, "Continue listening")
            }
            IconButton(onClick = { onRecent(false) }, modifier = Modifier.testTag("audio_all")) {
                Icon(if (recent) Icons.Outlined.Folder else Icons.Filled.Folder, "All audiobooks")
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onSearch(!searching) }, modifier = Modifier.testTag("audio_search_toggle")) {
                Icon(if (searching) Icons.Default.Close else Icons.Default.Search, if (searching) "Close search" else "Search audiobooks")
            }
            Box {
                IconButton(onClick = { sorting = true }, modifier = Modifier.testTag("audio_sort")) {
                    Icon(Icons.AutoMirrored.Filled.Sort, "Sort audiobooks: $order")
                }
                DropdownMenu(expanded = sorting, onDismissRequest = { sorting = false }) {
                    listOf("Recent", "Title", "Progress").forEach { value ->
                        DropdownMenuItem(text = { Text(value) }, onClick = { sorting = false; onSort(value) })
                    }
                }
            }
            Box {
                IconButton(onClick = { more = true }, modifier = Modifier.testTag("audio_shelf_more")) {
                    Icon(Icons.Default.MoreVert, "Audiobook library options")
                }
                DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                    DropdownMenuItem(text = { Text("Check local storage") }, enabled = loaded && !busy,
                        onClick = { more = false; onStorage() })
                }
            }
        }
        if (searching) OutlinedTextField(query, onQuery, Modifier.fillMaxWidth().padding(horizontal = 12.dp).testTag("audio_search"),
            label = { Text("Search title or author") }, singleLine = true)
    }
}

@Composable
internal fun AudioShelfStatus(busy: Boolean, loaded: Boolean, failed: Boolean, message: String?, playbackError: AudioPlaybackError?) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        if (busy) Text("Importing audio. Keep this screen open until finished.")
        message?.let { Text(it, modifier = Modifier.testTag("audio_message"), style = MaterialTheme.typography.bodySmall) }
        playbackError?.let { Text(it.message, color = MaterialTheme.colorScheme.error) }
        if (failed) Text("Audiobook index unavailable. Existing files have not been cleared.", color = MaterialTheme.colorScheme.error)
        else if (!loaded) Text("Loading audiobooks…")
    }
}

/** Import buttons follow the existing Books/Comics floating-action convention. */
@Composable
internal fun AudioShelfActions(busy: Boolean, loaded: Boolean, onFiles: () -> Unit, onFolder: () -> Unit) {
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // FABs lack an enabled parameter; use ordinary icon buttons for disabled states instead.
        if (busy || !loaded) {
            IconButton(onClick = {}, enabled = false, modifier = Modifier.testTag("audio_import_folder")) {
                Icon(Icons.Default.Folder, "Add audiobook folder")
            }
            IconButton(onClick = {}, enabled = false, modifier = Modifier.testTag("audio_import_files")) {
                Icon(Icons.Default.Add, "Add audiobook files")
            }
        } else {
            SmallFloatingActionButton(onClick = onFolder, modifier = Modifier.testTag("audio_import_folder")) {
                Icon(Icons.Default.Folder, "Add audiobook folder")
            }
            FloatingActionButton(onClick = onFiles, modifier = Modifier.testTag("audio_import_files")) {
                Icon(Icons.Default.Add, "Add audiobook files")
            }
        }
    }
}

@Composable
private fun AudioShelfNowPlaying(book: AudioBook, now: AudioNowPlaying, onOpen: () -> Unit, onToggle: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clickable(onClick = onOpen).padding(vertical = 8.dp)) {
                Text(book.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                Text("${audioClock(now.position)} / ${audioClock(now.duration)}", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onToggle) {
                Icon(if (now.playing) Icons.Default.Pause else Icons.Default.PlayArrow, if (now.playing) "Pause audiobook" else "Resume audiobook")
            }
        }
    }
}

@Composable
internal fun AudioRemoveDialog(onDismiss: () -> Unit, onRemove: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Remove audiobook?") },
        text = { Text("Remove this profile's imported copy and its listening progress? Original source files are not changed.") },
        confirmButton = { TextButton(onClick = onRemove, modifier = Modifier.testTag("audio_confirm_remove")) { Text("Remove") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

/** Cover-based grid, consistent with Comics. No shelf mutation on opening a cover. */
@Composable
private fun AudioShelfCard(book: AudioBook, cover: File?, recent: Boolean, onOpen: () -> Unit,
    onRemove: (() -> Unit)?, onRestore: (() -> Unit)?) {
    var menu by remember { mutableStateOf(false) }
    val action = when {
        book.continueListening -> "continue"
        book.finished -> "replay"
        else -> "play"
    }
    val section = if (recent) "continue" else "all"
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.69f).clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onOpen).testTag("audio_${section}_${action}_${book.id}")) {
            AudioArtwork(cover, Modifier.fillMaxSize())
            Surface(Modifier.align(Alignment.TopStart).padding(4.dp), shape = MaterialTheme.shapes.extraSmall) {
                Text("${if (book.finished) 100 else (book.fraction * 100).toInt()}%", Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall)
            }
            Surface(Modifier.align(Alignment.BottomCenter).padding(4.dp), shape = MaterialTheme.shapes.extraSmall) {
                Text("Audiobook", Modifier.padding(horizontal = 5.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(book.title, modifier = Modifier.weight(1f).clickable(onClick = onOpen),
                maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            if (onRemove != null || onRestore != null) Box {
                IconButton(onClick = { menu = true }, modifier = Modifier.size(40.dp).testTag("audio_menu_${book.id}")) {
                    Icon(Icons.Default.MoreVert, "Options for ${book.title}")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (onRestore != null) DropdownMenuItem(text = { Text("Restore original files") },
                        modifier = Modifier.testTag("audio_restore_${book.id}"), onClick = { menu = false; onRestore() })
                    if (onRemove != null) DropdownMenuItem(text = { Text("Remove") },
                        modifier = Modifier.testTag("audio_remove_${book.id}"), onClick = { menu = false; onRemove() })
                }
            }
        }
        if (book.author.isNotBlank()) Text(book.author, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall)
        Text(audioClock(book.duration), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun AudioArtwork(cover: File?, modifier: Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.Audiotrack, contentDescription = null, modifier = Modifier.size(36.dp))
        if (cover != null) AsyncImage(model = cover, contentDescription = null,
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}

/** Navigation destination like ComicReaderScreen. Back returns to the shelf; audio may continue. */
@Composable
internal fun AudioReaderScreen(vaultId: String, bookId: String, onBack: () -> Unit) = key(vaultId, bookId) {
    val context = LocalContext.current
    val store = remember { AudioStore.get(context) }
    val scope = rememberCoroutineScope()
    val data = audioLibrary(store, vaultId)
    val library = data.library
    val book = library?.find(bookId)
    val playback by AudioPlayback.state.collectAsState()
    val error by AudioPlayback.error.collectAsState()
    val now = playback?.takeIf { it.vault == vaultId && it.id == bookId }
    var settingsError by remember { mutableStateOf(false) }
    BackHandler(onBack = onBack)
    LaunchedEffect(book?.id) {
        if (book != null && now == null) AudioPlayback.send(context, vaultId, "open", bookId)
    }
    if (library == null || book == null) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (data.failed) "Audiobook library unavailable." else if (library == null) "Loading audiobook…" else "Audiobook not found in this profile.")
            TextButton(onClick = onBack) { Text("Back to Audio") }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            error?.takeIf { it.vault == vaultId }?.let { Text(it.message, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.error) }
            if (settingsError) Text("Playback settings could not be saved.", Modifier.padding(12.dp))
            Box(Modifier.weight(1f)) {
                AudioPlayerPanel(book, library.defaults, now, onClose = onBack,
                    onCommand = { action, value -> AudioPlayback.send(context, vaultId, action, bookId, value) },
                    onSettings = { prefs -> launchAudioOperation(scope,
                        { withContext(AppCoroutineConfig.io) { store.setTitlePreferences(vaultId, bookId, prefs) } },
                        onSuccess = { settingsError = false; if (AudioPlayback.state.value?.let { it.vault == vaultId && it.id == bookId } == true)
                            AudioPlayback.send(context, vaultId, "settings", bookId) },
                        onError = { settingsError = true }) }, cover = data.covers[bookId])
            }
        }
    }
}

private enum class AudioOverlay { CHAPTERS, SETTINGS, INFO }

/** Sable-style dedicated player; existing Vaachak transport commands remain authoritative. */
@Composable
internal fun AudioPlayerPanel(book: AudioBook, defaults: AudioPreferences, now: AudioNowPlaying?,
    onClose: () -> Unit, onCommand: (String, Long) -> Unit, onSettings: (AudioPreferences?) -> Unit, cover: File? = null) {
    val timeline = remember(book.tracks) { AudioTimeline(book.tracks) }
    val pos = now?.position ?: book.position
    val prefs = book.titlePreferences ?: defaults
    var dragging by remember(book.id) { mutableStateOf<Float?>(null) }
    var overlay by remember(book.id) { mutableStateOf<AudioOverlay?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().testTag("audio_player")) {
        val short = maxHeight < 440.dp
        val height = maxHeight
        val artworkSize = minOf(220.dp, maxWidth * 0.6f)
        Column(Modifier.fillMaxWidth().heightIn(min = height).verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
            AudioPlayerTopBar(book.title, onClose, onOverlay = { overlay = it })
            if (short) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AudioArtwork(cover, Modifier.size(100.dp).clip(MaterialTheme.shapes.small))
                Column(Modifier.weight(1f)) { AudioPlayerTitle(book, timeline.chapter(pos).title) }
            } else {
                AudioArtwork(cover, Modifier.size(artworkSize).clip(MaterialTheme.shapes.small))
                AudioPlayerTitle(book, timeline.chapter(pos).title)
            }
            Column(Modifier.fillMaxWidth()) {
                Slider(value = dragging ?: pos.toFloat(), onValueChange = { dragging = it },
                    valueRange = 0f..timeline.duration.toFloat(), enabled = now != null,
                    onValueChangeFinished = { dragging?.let { onCommand("seek", it.toLong()) }; dragging = null },
                    modifier = Modifier.testTag("audio_seek"))
                val displayed = dragging?.toLong() ?: pos
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(audioClock(displayed)); Text("-${audioClock(timeline.duration - displayed)}")
                }
            }
            AudioPlayerTransport(now, prefs, onCommand)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${prefs.speed}×", style = MaterialTheme.typography.labelMedium)
                Text(if (now?.sleep == null || now.sleep == "Off") "Sleep timer off" else now.sleep, style = MaterialTheme.typography.labelMedium)
                Text("Chapter ${timeline.chapters.indexOf(timeline.chapter(pos)) + 1} of ${timeline.chapters.size}", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
    AudioPlayerOverlay(overlay, book, timeline, now, prefs, onSettings,
        onDismiss = { overlay = null }, onCommand = onCommand,
        onStop = { overlay = null; onCommand("stop", 0L); onClose() })
}

@Composable
private fun AudioPlayerTitle(book: AudioBook, chapter: String) {
    Text(book.title, style = MaterialTheme.typography.titleLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
    if (book.author.isNotBlank()) Text(book.author, style = MaterialTheme.typography.bodyMedium)
    if (chapter != book.title) Text(chapter, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun AudioPlayerTopBar(title: String, onClose: () -> Unit, onOverlay: (AudioOverlay) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to library") }
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        IconButton(onClick = { onOverlay(AudioOverlay.CHAPTERS) }, modifier = Modifier.testTag("audio_chapters")) {
            Icon(Icons.Default.Menu, "Chapters")
        }
        IconButton(onClick = { onOverlay(AudioOverlay.SETTINGS) }, modifier = Modifier.testTag("audio_title_settings")) {
            Icon(Icons.Default.Settings, "Playback settings")
        }
        IconButton(onClick = { onOverlay(AudioOverlay.INFO) }, modifier = Modifier.testTag("audio_info")) {
            Icon(Icons.Default.Info, "Audiobook information")
        }
    }
}

@Composable
private fun AudioPlayerTransport(now: AudioNowPlaying?, prefs: AudioPreferences, onCommand: (String, Long) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        AudioTransportButton(Icons.Default.SkipPrevious, "Previous chapter", now != null) { onCommand("previous", 0L) }
        AudioTransportButton(Icons.Default.FastRewind, "−${prefs.back}s", now != null) { onCommand("back", 0L) }
        IconButton(onClick = { onCommand(if (now == null) "open" else "toggle", 0L) }, modifier = Modifier.testTag("audio_play_pause")) {
            Icon(if (now?.playing == true) Icons.Default.Pause else Icons.Default.PlayArrow,
                if (now?.playing == true) "Pause" else "Play", modifier = Modifier.size(36.dp))
        }
        AudioTransportButton(Icons.Default.FastForward, "+${prefs.forward}s", now != null) { onCommand("forward", 0L) }
        AudioTransportButton(Icons.Default.SkipNext, "Next chapter", now != null) { onCommand("next", 0L) }
    }
}

@Composable
private fun AudioTransportButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) { Icon(icon, label) }
}

@Composable
private fun AudioPlayerOverlay(overlay: AudioOverlay?, book: AudioBook, timeline: AudioTimeline, now: AudioNowPlaying?,
    prefs: AudioPreferences, onSettings: (AudioPreferences?) -> Unit, onDismiss: () -> Unit,
    onCommand: (String, Long) -> Unit, onStop: () -> Unit) {
    when (overlay) {
        AudioOverlay.CHAPTERS -> AlertDialog(onDismissRequest = onDismiss, title = { Text("Chapters") },
            text = { LazyColumn(Modifier.heightIn(max = 320.dp)) {
                itemsIndexed(timeline.chapters) { index, chapter ->
                    TextButton(enabled = now != null, onClick = { onCommand("seek", chapter.start); onDismiss() }) {
                        Text("${index + 1}. ${chapter.title} · ${audioClock(chapter.start)}")
                    }
                }
            } }, confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } })
        AudioOverlay.SETTINGS -> AudioPlaybackSettingsDialog(book, now, prefs, onSettings, onCommand, onStop, onDismiss)
        AudioOverlay.INFO -> AlertDialog(onDismissRequest = onDismiss, title = { Text(book.title) },
            text = { Column { Text(book.author); Text("Duration: ${audioClock(book.duration)}"); Text("Tracks: ${book.tracks.size}") } },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } })
        null -> Unit
    }
}

@Composable
private fun AudioPlaybackSettingsDialog(book: AudioBook, now: AudioNowPlaying?, prefs: AudioPreferences,
    onSettings: (AudioPreferences?) -> Unit, onCommand: (String, Long) -> Unit, onStop: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Playback settings") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AudioChoice("Sleep timer", now?.sleep ?: "Off", listOf("Off", "15 min", "30 min", "60 min", "End of chapter"), { it }, "audio_sleep", now != null) {
                if (it == "End of chapter") onCommand("sleepChapter", 0L) else onCommand("sleep", it.substringBefore(' ').toLongOrNull() ?: 0L)
            }
            AudioPreferenceFields(prefs, onSettings = { onSettings(it) }, prefix = "audio_title")
            TextButton(onClick = { onSettings(null) }, modifier = Modifier.testTag("audio_reset_title")) { Text("Reset to default") }
            Text(if (book.titlePreferences == null) "Using global defaults" else "This title has its own settings")
            if (now != null) TextButton(onClick = onStop) { Text("Stop playback") }
        }
    }, confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } })
}

@Composable
internal fun AudioDefaultsPanel(vaultId: String) = key(vaultId) {
    val context = LocalContext.current
    val store = remember { AudioStore.get(context) }
    val scope = rememberCoroutineScope()
    val data = audioLibrary(store, vaultId)
    var error by remember { mutableStateOf(false) }
    val now by AudioPlayback.state.collectAsState()
    Text("Audiobook defaults are independent of text-to-speech. Title overrides are kept until reset.")
    if (data.failed) Text("Audiobook settings unavailable.", color = MaterialTheme.colorScheme.error)
    data.library?.let { library ->
        AudioPreferenceFields(library.defaults, prefix = "audio_default", onSettings = { prefs ->
            scope.launch {
                try {
                    withContext(AppCoroutineConfig.io) { store.setDefaults(vaultId, prefs) }; error = false
                    now?.takeIf { it.vault == vaultId }?.let { AudioPlayback.send(context, vaultId, "settings", it.id) }
                } catch (cancel: CancellationException) { throw cancel }
                catch (_: Exception) { error = true }
            }
        })
    }
    if (error) Text("Settings could not be saved.", color = MaterialTheme.colorScheme.error)
}
@Composable
private fun AudioPreferenceFields(prefs: AudioPreferences, prefix: String, onSettings: (AudioPreferences) -> Unit) {
    AudioChoice("Speed", prefs.speed, AUDIO_SPEEDS, { "${it}×" }, "${prefix}_speed") { onSettings(prefs.copy(speed = it)) }
    AudioChoice("Skip back", prefs.back, AUDIO_BACK, { "${it}s" }, "${prefix}_back") { onSettings(prefs.copy(back = it)) }
    AudioChoice("Skip forward", prefs.forward, AUDIO_FORWARD, { "${it}s" }, "${prefix}_forward") { onSettings(prefs.copy(forward = it)) }
}
@Composable
private fun <T> AudioChoice(label: String, value: T, options: List<T>, format: (T) -> String, tag: String,
    enabled: Boolean = true, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.testTag(tag)) { Text("$label: ${format(value)}") }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option -> DropdownMenuItem(text = { Text(format(option)) }, onClick = { expanded = false; onSelect(option) }) }
        }
    }
}
