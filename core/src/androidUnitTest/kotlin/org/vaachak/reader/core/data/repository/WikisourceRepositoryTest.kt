package org.vaachak.reader.core.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.vaachak.reader.core.domain.catalog.WikisourceCatalog
import java.io.IOException

class WikisourceRepositoryTest {
    @get:Rule val folder = TemporaryFolder()

    private val requests = mutableListOf<Request>()

    private fun repository(code: Int, body: ByteArray): WikisourceRepository {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            requests += chain.request()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(code).message("fixture").body(body.toResponseBody()).build()
        }.build()
        return WikisourceRepository(client, Dispatchers.IO)
    }

    private val searchJson = """
        {"batchcomplete":true,"continue":{"sroffset":20,"continue":"-||"},
         "query":{"searchinfo":{"totalhits":57},"search":[
           {"ns":0,"title":"गोदान/१"},{"ns":0,"title":"गोदान"},{"ns":0,"title":"निर्मला"}]}}
    """.trimIndent()

    @Test fun searchReadsWorksAndTheNextPage() = runTest {
        val url = WikisourceCatalog.searchUrl("hi", "प्रेमचंद")
        val page = repository(200, searchJson.toByteArray()).search(url).getOrThrow()
        assertEquals(listOf("गोदान", "निर्मला"), page.works.map { it.title })
        assertEquals(20, page.nextOffset)
        assertNull(page.previousOffset)
        val sent = requests.single()
        assertEquals(WikisourceRepository.USER_AGENT, sent.header("User-Agent"))
        assertNull(sent.header("Cookie"))
        assertNull(sent.header("Authorization"))
    }

    @Test fun searchFailuresAreReportedPlainly() = runTest {
        val url = WikisourceCatalog.searchUrl("ta", "கம்பர்")
        for (fixture in listOf(
            repository(503, "down".toByteArray()),
            repository(200, "{".toByteArray()),
            repository(200, """{"error":{"code":"badquery"}}""".toByteArray())
        )) {
            val error = fixture.search(url).exceptionOrNull()
            assertEquals("Wikisource unavailable", error?.message)
        }
        val empty = repository(200, """{"batchcomplete":true}""".toByteArray()).search(url).getOrThrow()
        assertTrue(empty.works.isEmpty())
    }

    @Test fun onlyCatalogUrlsAreFetched() = runTest {
        val fixture = repository(200, searchJson.toByteArray())
        assertTrue(fixture.search("https://example.org/w/api.php?srsearch=x").isFailure)
        assertFalse(fixture.downloadBook("https://example.org/book.epub", folder.newFile("x.epub")))
        assertTrue(requests.isEmpty())
    }

    @Test fun downloadKeepsOnlyARealEpub() = runTest {
        val url = WikisourceCatalog.exportUrl("gu", "સરસ્વતીચંદ્ર")
        val target = folder.root.resolve("book.epub")
        assertTrue(repository(200, byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), 3, 4, 5)).downloadBook(url, target))
        assertEquals(5L, target.length())

        val failed = folder.root.resolve("failed.epub")
        assertFalse(repository(200, "<html>Export failed</html>".toByteArray()).downloadBook(url, failed))
        assertFalse(repository(500, "PK\u0003\u0004x".toByteArray()).downloadBook(url, failed))
        assertFalse(failed.exists())
        assertTrue(folder.root.listFiles().orEmpty().none { it.name.endsWith(".part") })
    }

    @Test fun networkErrorsFailQuietlyAndCancellationPropagates() = runTest {
        val broken = WikisourceRepository(OkHttpClient.Builder().addInterceptor { throw IOException("private") }.build(), Dispatchers.IO)
        assertEquals("Wikisource unavailable", broken.search(WikisourceCatalog.searchUrl("te", "x")).exceptionOrNull()?.message)
        assertFalse(broken.downloadBook(WikisourceCatalog.exportUrl("te", "x"), folder.root.resolve("t.epub")))
        val cancelled = WikisourceRepository(
            OkHttpClient.Builder().addInterceptor { throw CancellationException("fixture") }.build(), Dispatchers.IO
        )
        assertTrue(runCatching { cancelled.search(WikisourceCatalog.searchUrl("te", "x")) }.exceptionOrNull() is CancellationException)
    }
}
