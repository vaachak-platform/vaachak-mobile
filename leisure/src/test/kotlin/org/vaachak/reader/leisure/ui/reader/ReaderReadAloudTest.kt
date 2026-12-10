package org.vaachak.reader.leisure.ui.reader

import android.app.Application
import android.net.Uri
import androidx.lifecycle.viewModelScope
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.navigator.media.tts.TtsNavigator
import org.readium.navigator.media.tts.android.AndroidTtsEngine
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.util.Language
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.vaachak.reader.leisure.ui.reader.components.parseLocalVoice
import org.vaachak.reader.core.common.AppCoroutineConfig
import org.vaachak.reader.core.data.local.BookDao
import org.vaachak.reader.core.data.repository.ReadiumManager
import org.vaachak.reader.core.data.repository.SettingsRepository
import org.vaachak.reader.core.data.repository.SyncRepository
import org.vaachak.reader.core.data.repository.VaultRepository
import org.vaachak.reader.core.domain.model.BookEntity
import org.vaachak.reader.core.domain.model.ReaderPreferences
import org.vaachak.reader.core.domain.model.TtsSettings
import org.vaachak.reader.leisure.testutil.MainDispatcherRule

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalReadiumApi::class)
class ReaderReadAloudTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val profile = "profile-fixture"
    private val books = mockk<BookDao>(relaxed = true)
    private val settings = mockk<SettingsRepository>(relaxed = true)
    private val sync = mockk<SyncRepository>(relaxed = true)
    private val vault = mockk<VaultRepository>(relaxed = true)
    private val readium = mockk<ReadiumManager>(relaxed = true)
    private val savedVoices = MutableStateFlow(mapOf("hi" to "hi-in-x-hia-local"))
    private lateinit var vm: ReaderViewModel

    private val book = BookEntity(
        bookHash = "hash-fixture", profileId = profile, title = "Fixture", author = "Author",
        localUri = "content://fixture/book.epub", language = "hi"
    )

    @Before
    fun setup() {
        AppCoroutineConfig.mainOverride = main.dispatcher
        AppCoroutineConfig.ioOverride = main.dispatcher
        AppCoroutineConfig.defaultOverride = main.dispatcher
        AppCoroutineConfig.sharingStartedOverride = kotlinx.coroutines.flow.SharingStarted.Eagerly
        every { vault.activeVaultId } returns MutableStateFlow(profile)
        every { settings.isOfflineModeEnabled } returns flowOf(false)
        every { settings.isEinkEnabled } returns flowOf(false)
        every { settings.readerPreferences } returns flowOf(ReaderPreferences())
        every { settings.ttsSettings } returns flowOf(TtsSettings(1f, true, "underline", "default", false, 0, 0.5f, "default"))
        every { settings.ttsVoicesByLanguage } returns savedVoices
        every { settings.ttsLanguageForBook("hash-fixture") } returns flowOf("sa")
        coEvery { sync.sync() } returns Result.success(Unit)
        coEvery { books.getBookByUri(any(), any()) } returns book
        coEvery { readium.openEpubFromUri(any()) } returns null
        vm = ReaderViewModel(
            mockk<Application>(relaxed = true), mockk(relaxed = true), readium, mockk(relaxed = true),
            settings, mockk(relaxed = true), sync, books, vault
        )
    }

    @After
    fun cleanup() {
        vm.viewModelScope.cancel()
        AppCoroutineConfig.reset()
    }

    private fun open() = vm.onFileSelected(Uri.parse("content://fixture/book.epub"))

    @Test
    fun openingABookRestoresItsReadAloudLanguage() = runTest(main.dispatcher) {
        open()
        advanceUntilIdle()
        assertEquals("sa", vm.currentTtsLanguage.value)
    }

    @Test
    fun pickedLanguageIsRememberedForTheBook() = runTest(main.dispatcher) {
        open()
        advanceUntilIdle()
        vm.setTtsLanguage("ta")
        advanceUntilIdle()
        assertEquals("ta", vm.currentTtsLanguage.value)
        coVerify { settings.setTtsLanguageForBook("hash-fixture", "ta") }
    }

    @Test
    fun pickedVoiceIsRememberedForItsLanguage() = runTest(main.dispatcher) {
        val voice = AndroidTtsEngine.Voice(
            id = AndroidTtsEngine.Voice.Id("mr-in-x-mra-local"),
            language = Language("mr-IN"),
            quality = AndroidTtsEngine.Voice.Quality.Normal,
            requiresNetwork = false
        )
        vm.setBookSpecificVoice(voice)
        advanceUntilIdle()
        coVerify { settings.setTtsVoiceForLanguage("mr", "mr-in-x-mra-local") }
    }

    @Test
    fun savedVoiceForTheSpeechLanguageIsShown() = runTest(main.dispatcher) {
        backgroundScope.launch { vm.currentTtsVoiceId.collect {} }
        open()
        advanceUntilIdle()
        // Sanskrit is spoken with Hindi, so the saved Hindi voice is the one in use.
        assertEquals("hi-in-x-hia-local", vm.currentTtsVoiceId.value)
        vm.setTtsLanguage("ta")
        advanceUntilIdle()
        assertNull(vm.currentTtsVoiceId.value)
    }

    @Test
    fun missingVoiceDataIsReportedByLanguage() {
        val missing = TtsNavigator.State.Failure(
            TtsNavigator.Error.EngineError(AndroidTtsEngine.Error.LanguageMissingData(Language("ta-IN")))
        )
        assertEquals("ta", missingVoiceLanguage(missing))
        assertNull(missingVoiceLanguage(TtsNavigator.State.Ready))
        assertNull(
            missingVoiceLanguage(TtsNavigator.State.Failure(TtsNavigator.Error.EngineError(AndroidTtsEngine.Error.Network)))
        )
    }

    @Test
    fun missingVoicePromptCanBeDismissed() {
        vm.dismissMissingVoice()
        assertNull(vm.ttsMissingVoiceLanguage.value)
    }

    private fun voice(id: String, language: String) = AndroidTtsEngine.Voice(
        id = AndroidTtsEngine.Voice.Id(id),
        language = Language(language),
        quality = AndroidTtsEngine.Voice.Quality.Normal,
        requiresNetwork = false
    )

    private val ttsPrefs = TtsSettings(1.5f, true, "underline", "default", false, 0, 0.75f, "default")

    @Test
    fun readAloudSpeaksSanskritWithItsSavedHindiVoice() {
        val prefs = readAloudPreferences(
            TtsInputs(ttsPrefs, null, "default", "sa", mapOf("hi" to "hi-in-x-hia-local")),
            declaredLanguage = "sa"
        )
        assertEquals("hi", prefs.language?.code)
        assertEquals(1.5, prefs.speed)
        assertEquals(0.75, prefs.pitch)
        assertEquals(AndroidTtsEngine.Voice.Id("hi-in-x-hia-local"), prefs.voices?.get(Language("hi")))
    }

    @Test
    fun aVoicePickedForTheBookLeadsItsLanguage() {
        val picked = voice("ta-in-x-tag-local", "ta-IN")
        val prefs = readAloudPreferences(
            TtsInputs(ttsPrefs, picked, "default", "ta", mapOf("ta" to "ta-in-x-old-local")),
            declaredLanguage = null
        )
        assertEquals(Language("ta-IN"), prefs.language)
        assertEquals(AndroidTtsEngine.Voice.Id("ta-in-x-tag-local"), prefs.voices?.get(Language("ta")))
    }

    @Test
    fun anUntaggedBookUsesTheChosenFallbackLanguage() {
        val prefs = readAloudPreferences(
            TtsInputs(ttsPrefs.copy(language = "bn"), null, "default", null, emptyMap()),
            declaredLanguage = null
        )
        assertEquals("bn", prefs.language?.code)
        assertTrue(prefs.voices.orEmpty().isEmpty())
    }

    @Test
    fun voiceListMatchesEveryLanguageThatCanSpeakTheBook() {
        val voices = listOf(
            voice("hi-in-x-hia-local", "hi-IN"),
            voice("mr-in-x-mrb-local", "mr-IN"),
            voice("en-us-x-sfg-local", "en-US")
        )
        assertEquals(
            listOf("hi-in-x-hia-local", "mr-in-x-mrb-local"),
            voicesFor(voices, setOf("hi", "mr")).map { it.id.value }
        )
        assertTrue(vm.getVoicesForLanguage("ta").isEmpty())
    }

    @Test
    fun installingAVoiceClosesThePrompt() {
        vm.requestVoiceInstall(RuntimeEnvironment.getApplication())
        assertNull(vm.ttsMissingVoiceLanguage.value)
    }

    @Test
    fun voicesAreGroupedByLanguageAndCountry() {
        val parsed = parseLocalVoice(voice("gu-in-x-guf-local", "gu-IN"), 2)
        assertEquals("Gujarati (India)", parsed?.countryName)
        assertEquals("Voice 2", parsed?.label)
        assertNull(parseLocalVoice(voice("gu-in-x-guf-network", "gu-IN"), 3))
    }
}
