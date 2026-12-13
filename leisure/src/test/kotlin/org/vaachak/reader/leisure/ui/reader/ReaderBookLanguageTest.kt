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
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Metadata
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.publication.services.PositionsService
import org.readium.r2.shared.util.Language
import org.readium.r2.shared.util.Try
import org.readium.r2.shared.util.resource.Resource
import org.robolectric.RobolectricTestRunner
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
@OptIn(ExperimentalCoroutinesApi::class)
class ReaderBookLanguageTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val profile = "profile-fixture"
    private val readium = mockk<ReadiumManager>(relaxed = true)
    private val books = mockk<BookDao>(relaxed = true)
    private val settings = mockk<SettingsRepository>(relaxed = true)
    private val sync = mockk<SyncRepository>(relaxed = true)
    private val vault = mockk<VaultRepository>(relaxed = true)
    private lateinit var vm: ReaderViewModel

    private val hindiText = "<p>प्रेमचंद हिन्दी और उर्दू के महानतम भारतीय लेखकों में से एक हैं। उन्होंने कई कहानियाँ लिखीं।</p>"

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
        coEvery { sync.sync() } returns Result.success(Unit)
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

    private fun book(language: String?, setByUser: Boolean = false) = BookEntity(
        bookHash = "hash-fixture", profileId = profile, title = "Fixture", author = "Author",
        localUri = "content://fixture/book.epub", language = language, languageSetByUser = setByUser
    )

    private fun publication(declared: List<String>, text: String): Publication {
        val link = mockk<Link>()
        val chapter = mockk<Resource>(relaxed = true) {
            coEvery { read(any()) } returns Try.success(text.toByteArray())
        }
        val metadata = mockk<Metadata>(relaxed = true) { every { languages } returns declared }
        return mockk(relaxed = true) {
            every { readingOrder } returns listOf(link)
            every { this@mockk.metadata } returns metadata
            every { get(link) } returns chapter
            every { findService(PositionsService::class) } returns null
        }
    }

    private fun open(book: BookEntity, pub: Publication?) {
        coEvery { books.getBookByUri(any(), any()) } returns book
        coEvery { readium.openEpubFromUri(any()) } returns pub
        vm.onFileSelected(Uri.parse("content://fixture/book.epub"))
    }

    @Test
    fun legacyEnglishBookWithHindiTextIsCorrectedAndStored() = runTest(main.dispatcher) {
        open(book("en"), publication(listOf("en"), hindiText))
        advanceUntilIdle()

        assertEquals("hi", vm.bookLanguage.value)
        assertEquals(Language("hi"), vm.epubPreferences.value.language)
        coVerify { books.updateLanguage("hash-fixture", profile, "hi", false) }
    }

    @Test
    fun languageChosenByReaderIsNeverRedetected() = runTest(main.dispatcher) {
        open(book("en", setByUser = true), publication(listOf("en"), hindiText))
        advanceUntilIdle()

        assertEquals("en", vm.bookLanguage.value)
        coVerify(exactly = 0) { books.updateLanguage(any(), any(), any(), any()) }
    }

    @Test
    fun storedIndianLanguageIsKeptWithoutReadingChapters() = runTest(main.dispatcher) {
        open(book("mr"), publication(listOf("hi"), hindiText))
        advanceUntilIdle()

        assertEquals("mr", vm.bookLanguage.value)
        coVerify(exactly = 0) { books.updateLanguage(any(), any(), any(), any()) }
    }

    @Test
    fun unreadableBookKeepsItsStoredLanguage() = runTest(main.dispatcher) {
        open(book(null), null)
        advanceUntilIdle()

        assertNull(vm.bookLanguage.value)
        assertNull(vm.epubPreferences.value.language)
    }

    @Test
    fun readerChoiceIsStoredAsSetByUser() = runTest(main.dispatcher) {
        open(book("hi"), publication(listOf("hi"), hindiText))
        advanceUntilIdle()

        vm.setBookLanguage("mr-IN")
        advanceUntilIdle()

        assertEquals("mr", vm.bookLanguage.value)
        coVerify { books.updateLanguage("hash-fixture", profile, "mr", true) }
    }

    @Test
    fun blankChoiceIsIgnored() = runTest(main.dispatcher) {
        open(book("hi"), publication(listOf("hi"), hindiText))
        advanceUntilIdle()

        vm.setBookLanguage(" ")
        advanceUntilIdle()

        assertEquals("hi", vm.bookLanguage.value)
        coVerify(exactly = 0) { books.updateLanguage(any(), any(), any(), true) }
    }

    @Test
    fun voicesAreEmptyBeforeSpeechStarts() {
        assertTrue(vm.getVoicesForLanguage("default").isEmpty())
    }
}
