package org.vaachak.reader.leisure.ui.catalog

import android.app.Application
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.vaachak.reader.core.data.repository.GutendexRepository
import org.vaachak.reader.core.data.repository.LibraryRepository
import org.vaachak.reader.core.data.repository.OpdsRepository
import org.vaachak.reader.core.data.repository.SettingsRepository
import org.vaachak.reader.core.data.repository.WikisourceRepository
import org.vaachak.reader.core.domain.catalog.WikisourceCatalog
import org.vaachak.reader.core.domain.catalog.WikisourceResults
import org.vaachak.reader.core.domain.catalog.WikisourceWork
import org.vaachak.reader.core.domain.model.OpdsEntity
import org.vaachak.reader.leisure.testutil.MainDispatcherRule
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE, application = Application::class)
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogViewModelWikisourceTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    @get:Rule val temporaryFolder = TemporaryFolder()

    private val stored = OpdsEntity(id = 1, title = "Stored", url = "https://catalog.example/opds")
    private val repository = mockk<OpdsRepository>(relaxed = true)
    private val wikisource = mockk<WikisourceRepository>()
    private val settings = mockk<SettingsRepository>()
    private val library = mockk<LibraryRepository>()

    private val firstPage = WikisourceCatalog.searchUrl("hi", "प्रेमचंद")
    private val secondPage = WikisourceCatalog.searchUrl("hi", "प्रेमचंद", offset = 20)

    private fun viewModel(): CatalogViewModel {
        every { repository.catalogs } returns flowOf(listOf(stored))
        every { repository.allFeeds } returns flowOf(listOf(stored))
        every { settings.isEinkEnabled } returns flowOf(false)
        every { settings.isOfflineModeEnabled } returns flowOf(false)
        coEvery { library.getLocalBookMap() } returns mapOf("निर्मला" to "content://library/nirmala")
        coEvery { library.isBookDuplicate(any()) } returns false
        coEvery { library.addDownloadedBook(any(), any(), any(), any()) } returns Result.success("fixture-uri")
        coEvery { wikisource.search(firstPage) } returns Result.success(
            WikisourceResults(listOf(WikisourceWork("गोदान", "hi"), WikisourceWork("निर्मला", "hi")), 20, null)
        )
        coEvery { wikisource.search(secondPage) } returns Result.success(
            WikisourceResults(listOf(WikisourceWork("गबन", "hi")), null, 0)
        )
        val application = mockk<Application>()
        every { application.filesDir } returns temporaryFolder.root
        return CatalogViewModel(repository, mockk<GutendexRepository>(relaxed = true), settings, library, application, wikisource)
    }

    private fun CatalogViewModel.wikisourceServer() =
        feedItems.value.filterIsInstance<CatalogItem.Server>().single { it.url == WikisourceCatalog.CATALOG_URL }

    private fun CatalogViewModel.openHindi() {
        handleItemClick(wikisourceServer())
        handleItemClick(feedItems.value.filterIsInstance<CatalogItem.Folder>().first { it.url == "wikisource:hi" })
    }

    @Test fun catalogListEndsWithWikisourceAndOpensOnSevenLanguages() = runTest(mainDispatcherRule.dispatcher.scheduler) {
        val model = viewModel()
        advanceUntilIdle()
        check(model.feedItems.value.last() == model.wikisourceServer())
        model.handleItemClick(model.wikisourceServer())
        advanceUntilIdle()
        val folders = model.feedItems.value.filterIsInstance<CatalogItem.Folder>()
        check(folders.map { it.title }.first() == "Hindi · हिन्दी")
        check(folders.size == 7)
        check(model.wikisourceLanguage.value == null)
        check(model.breadcrumbs.value.single().second == "Languages")
        coVerify(exactly = 0) { repository.parseFeed(any(), any()) }
    }

    @Test fun languagePageSearchesAndPages() = runTest(mainDispatcherRule.dispatcher.scheduler) {
        val model = viewModel()
        advanceUntilIdle()
        model.openHindi()
        advanceUntilIdle()
        check(model.wikisourceLanguage.value == "hi")
        check(model.feedItems.value.isEmpty())
        model.searchWikisource("   ")
        advanceUntilIdle()
        coVerify(exactly = 0) { wikisource.search(any()) }

        model.searchWikisource("प्रेमचंद")
        advanceUntilIdle()
        val books = model.feedItems.value.filterIsInstance<CatalogItem.Book>()
        check(books.map { it.title } == listOf("गोदान", "निर्मला"))
        check(books.first().author == "Hindi Wikisource")
        check(books.first().existingBookUri == null && books.last().existingBookUri == "content://library/nirmala")
        check(books.first().publication.links.single().href.toString() == WikisourceCatalog.exportUrl("hi", "गोदान"))
        val pagination = model.feedItems.value.filterIsInstance<CatalogItem.Pagination>().single()
        check(pagination.nextUrl == secondPage && pagination.prevUrl == null)
        check(model.breadcrumbs.value.last().first == firstPage)

        model.handlePaginationClick(secondPage)
        advanceUntilIdle()
        check(model.feedItems.value.filterIsInstance<CatalogItem.Book>().single().title == "गबन")
        check(model.breadcrumbs.value.size == 2)

        check(model.goBack())
        advanceUntilIdle()
        check(model.feedItems.value.filterIsInstance<CatalogItem.Folder>().size == 7)
        check(model.wikisourceLanguage.value == null)
        check(model.goBack())
        advanceUntilIdle()
        check(model.feedItems.value.any { it is CatalogItem.Server })
    }

    @Test fun breadcrumbReturnsToLanguagesAndReloadsSearch() = runTest(mainDispatcherRule.dispatcher.scheduler) {
        val model = viewModel()
        advanceUntilIdle()
        model.openHindi()
        model.searchWikisource("प्रेमचंद")
        advanceUntilIdle()
        model.onBreadcrumbClick(1)
        advanceUntilIdle()
        coVerify(exactly = 2) { wikisource.search(firstPage) }
        model.onBreadcrumbClick(0)
        advanceUntilIdle()
        check(model.feedItems.value.filterIsInstance<CatalogItem.Folder>().size == 7)
    }

    @Test fun downloadUsesWsExportWithoutCoverOrOpdsSession() = runTest(mainDispatcherRule.dispatcher.scheduler) {
        coEvery { wikisource.downloadBook(any(), any()) } coAnswers { secondArg<File>().writeText("PK"); true }
        val model = viewModel()
        val events = mutableListOf<CatalogUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiEvent.collect { events.add(it) } }
        advanceUntilIdle()
        model.openHindi()
        model.searchWikisource("प्रेमचंद")
        advanceUntilIdle()
        model.handleItemClick(model.feedItems.value.filterIsInstance<CatalogItem.Book>().first())
        advanceUntilIdle()
        coVerify(exactly = 1) { wikisource.downloadBook(WikisourceCatalog.exportUrl("hi", "गोदान"), any()) }
        coVerify(exactly = 1) { library.addDownloadedBook(any(), "गोदान", "Unknown", null) }
        coVerify(exactly = 0) { repository.downloadPublication(any(), any(), any(), any()) }
        coVerify(exactly = 2) { wikisource.search(firstPage) }
        check(events.any { it is CatalogUiEvent.ShowSnackbar && it.message == "Downloaded 'गोदान'" })

        // A book already in the library opens instead of downloading again.
        val owned = model.feedItems.value.filterIsInstance<CatalogItem.Book>().last()
        model.handleItemClick(owned)
        advanceUntilIdle()
        check(events.any { it == CatalogUiEvent.NavigateToReader("content://library/nirmala") })
    }

    @Test fun failedSearchKeepsThePageAndSaysSo() = runTest(mainDispatcherRule.dispatcher.scheduler) {
        val model = viewModel()
        coEvery { wikisource.search(any()) } returns Result.failure(Exception("Wikisource unavailable"))
        val events = mutableListOf<CatalogUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.uiEvent.collect { events.add(it) } }
        advanceUntilIdle()
        model.openHindi()
        model.searchWikisource("x")
        advanceUntilIdle()
        check(events.any { it is CatalogUiEvent.ShowSnackbar && it.message == "Failed to load: Wikisource unavailable" })
        check(model.wikisourceLanguage.value == "hi" && !model.isLoading.value)
    }

    @Test fun onlyTheBuiltInEntryIsWikisource() {
        check(isWikisourceEntry(WIKISOURCE_ENTRY))
        check(!isWikisourceEntry(WIKISOURCE_ENTRY.copy()))
        check(!isWikisourceEntry(OpdsEntity(title = "x", url = WikisourceCatalog.CATALOG_URL)))
    }
}
