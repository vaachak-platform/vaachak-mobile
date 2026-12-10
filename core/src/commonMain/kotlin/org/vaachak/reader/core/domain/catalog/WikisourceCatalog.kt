package org.vaachak.reader.core.domain.catalog

import org.vaachak.reader.core.domain.language.ReadingLanguage
import org.vaachak.reader.core.domain.language.ReadingLanguages

/** A work on one language's Wikisource. */
data class WikisourceWork(val title: String, val language: String) {
    /** The EPUB that WS-Export builds for this work. */
    val epubUrl: String get() = WikisourceCatalog.exportUrl(language, title)
}

/** One page of search results, with the offsets of the pages around it. */
data class WikisourceResults(
    val works: List<WikisourceWork>,
    val nextOffset: Int?,
    val previousOffset: Int?
)

/**
 * Wikisource for the Indian languages Leisure reads: search URLs for each language's
 * MediaWiki API, and EPUB downloads from WS-Export. Everything here is anonymous and public.
 */
object WikisourceCatalog {
    /** The address the built-in catalog entry carries. Nothing is fetched from it. */
    const val CATALOG_URL = "https://wikisource.org"
    const val TITLE = "Wikisource · Indian languages"
    const val EXPORT_HOST = "ws-export.wmcloud.org"
    const val PAGE_SIZE = 20

    /** Languages with a Wikisource of their own, in the order the catalog lists them. */
    val languages: List<ReadingLanguage> = ReadingLanguages.supported.filter { it.script.isIndic }

    fun isSupported(language: String?): Boolean = languages.any { it.code == language }

    fun apiHost(language: String): String = "$language.wikisource.org"

    /** Full-text search of the main namespace, [PAGE_SIZE] results from [offset]. */
    fun searchUrl(language: String, query: String, offset: Int = 0): String {
        require(isSupported(language)) { "Unsupported Wikisource language" }
        return "https://${apiHost(language)}/w/api.php?action=query&format=json&formatversion=2" +
            "&list=search&srnamespace=0&srprop=&srlimit=$PAGE_SIZE&sroffset=${offset.coerceAtLeast(0)}" +
            "&srsearch=${encode(query.trim())}"
    }

    /** WS-Export's EPUB 3 for the work [title] on [language] Wikisource. */
    fun exportUrl(language: String, title: String): String {
        require(isSupported(language)) { "Unsupported Wikisource language" }
        return "https://$EXPORT_HOST/?format=epub-3&lang=$language&page=${encode(title.replace(' ', '_'))}"
    }

    /** The language and query of a search URL this catalog built, or null for any other URL. */
    fun searchOf(url: String): Pair<String, String>? {
        val host = url.removePrefix("https://").substringBefore('/')
        val language = languages.firstOrNull { apiHost(it.code) == host }?.code ?: return null
        if (!url.startsWith("https://$host/w/api.php?")) return null
        val query = parameter(url, "srsearch") ?: return null
        return language to query
    }

    /** The result offset of a search URL this catalog built. */
    fun offsetOf(url: String): Int = parameter(url, "sroffset")?.toIntOrNull()?.coerceAtLeast(0) ?: 0

    /** True for a download URL this catalog built. */
    fun isExportUrl(url: String): Boolean = url.startsWith("https://$EXPORT_HOST/?")

    /** The work a page belongs to: chapters are subpages, so "Book/Chapter 2" is "Book". */
    fun workTitle(pageTitle: String): String = pageTitle.substringBefore('/').trim()

    /** Search hits as works: chapters fold into their book, each book once, in hit order. */
    fun works(language: String, pageTitles: List<String>): List<WikisourceWork> = pageTitles
        .map(::workTitle)
        .filter { it.isNotEmpty() }
        .distinct()
        .map { WikisourceWork(it, language) }

    /** The page of works a search at [offset] returned, given the API's continue offset. */
    fun results(language: String, pageTitles: List<String>, offset: Int, continueOffset: Int?): WikisourceResults =
        WikisourceResults(
            works = works(language, pageTitles),
            nextOffset = continueOffset?.takeIf { it > offset },
            previousOffset = if (offset > 0) (offset - PAGE_SIZE).coerceAtLeast(0) else null
        )

    private fun parameter(url: String, name: String): String? = url.substringAfter('?', "")
        .split('&')
        .firstOrNull { it.substringBefore('=') == name }
        ?.substringAfter('=', "")
        ?.let(::decode)

    private const val UNRESERVED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"
    private const val HEX = "0123456789ABCDEF"

    /** Percent-encodes [value] as UTF-8 for a query string. */
    fun encode(value: String): String = buildString {
        for (byte in value.encodeToByteArray()) {
            val b = byte.toInt() and 0xFF
            val c = b.toChar()
            if (b < 0x80 && c in UNRESERVED) {
                append(c)
            } else {
                append('%').append(HEX[b shr 4]).append(HEX[b and 0x0F])
            }
        }
    }

    /** Reverses [encode]; a '+' also reads as a space. */
    fun decode(value: String): String {
        val bytes = ArrayList<Byte>(value.length)
        var i = 0
        while (i < value.length) {
            val c = value[i]
            when {
                c == '%' && i + 2 < value.length -> {
                    val hex = value.substring(i + 1, i + 3).toIntOrNull(16)
                    if (hex == null) {
                        bytes += c.code.toByte()
                        i++
                    } else {
                        bytes += hex.toByte()
                        i += 3
                    }
                }
                c == '+' -> { bytes += ' '.code.toByte(); i++ }
                else -> { c.toString().encodeToByteArray().forEach { bytes += it }; i++ }
            }
        }
        return bytes.toByteArray().decodeToString()
    }
}
