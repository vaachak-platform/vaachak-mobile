package org.vaachak.reader.core.data.repository

import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.CookieJar
import okhttp3.OkHttpClient
import okhttp3.Request
import org.vaachak.reader.core.domain.catalog.WikisourceCatalog
import org.vaachak.reader.core.domain.catalog.WikisourceResults
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Searches the Indian-language Wikisources and downloads their works as EPUB from WS-Export.
 * Only URLs that [WikisourceCatalog] builds are fetched, anonymously, without cookies.
 */
@Singleton
class WikisourceRepository internal constructor(
    private val client: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher
) {
    @Inject constructor(@CatalogIoDispatcher ioDispatcher: CoroutineDispatcher) : this(publicClient(), ioDispatcher)

    internal companion object {
        /** Wikimedia asks API clients to name themselves; this names the app, not the reader. */
        const val USER_AGENT = "VaachakLeisure (https://github.com/vaachak-platform/vaachak-mobile)"
        private const val UNAVAILABLE = "Wikisource unavailable"

        fun publicClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            // WS-Export builds each EPUB on request, which can take a while for long works.
            .readTimeout(120, TimeUnit.SECONDS)
            .followSslRedirects(false)
            .cookieJar(CookieJar.NO_COOKIES)
            .build()
    }

    /** Runs a search URL that [WikisourceCatalog.searchUrl] built. */
    suspend fun search(url: String): Result<WikisourceResults> = withContext(ioDispatcher) {
        try {
            val (language, _) = WikisourceCatalog.searchOf(url) ?: error("Invalid Wikisource search")
            val body = client.newCall(request(url)).execute().use { response ->
                if (!response.isSuccessful) return@withContext Result.failure(Exception(UNAVAILABLE))
                response.body?.string().orEmpty()
            }
            Result.success(parseSearch(language, body, WikisourceCatalog.offsetOf(url)))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.failure(Exception(UNAVAILABLE))
        }
    }

    /** Saves the EPUB at a WS-Export URL to [destination]; false, and nothing kept, on any failure. */
    suspend fun downloadBook(url: String, destination: File): Boolean = withContext(ioDispatcher) {
        if (!WikisourceCatalog.isExportUrl(url)) return@withContext false
        val partial = File(destination.parentFile, destination.name + ".part")
        try {
            client.newCall(request(url)).execute().use { response ->
                val body = response.body
                if (!response.isSuccessful || body == null) return@withContext false
                body.byteStream().use { input -> partial.outputStream().use { input.copyTo(it) } }
            }
            // An EPUB is a zip; WS-Export reports a failed export as an HTML page.
            if (!isZip(partial) || !partial.renameTo(destination)) return@withContext false
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        } finally {
            if (partial.exists() && !partial.delete()) partial.deleteOnExit()
        }
    }

    private fun request(url: String) = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()

    private fun isZip(file: File): Boolean = file.length() > 4 && file.inputStream().use { input ->
        val head = ByteArray(2)
        input.read(head) == 2 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()
    }
}

/** Reads a MediaWiki `list=search` response (formatversion 2). */
internal fun parseSearch(language: String, json: String, offset: Int): WikisourceResults {
    val root = JsonParser.parseString(json).asJsonObject
    check(!root.has("error")) { "Search failed" }
    val hits = root.getAsJsonObject("query")?.getAsJsonArray("search")
        ?.mapNotNull { hit -> hit.asJsonObject.get("title")?.asString }
        .orEmpty()
    val continueOffset = root.getAsJsonObject("continue")?.get("sroffset")?.asInt
    return WikisourceCatalog.results(language, hits, offset, continueOffset)
}
