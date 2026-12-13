package org.vaachak.reader.core.domain.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WikisourceCatalogTest {

    @Test
    fun listsTheSevenIndianLanguages() {
        assertEquals(listOf("hi", "mr", "sa", "gu", "bn", "ta", "te"), WikisourceCatalog.languages.map { it.code })
        assertTrue(WikisourceCatalog.isSupported("ta"))
        assertFalse(WikisourceCatalog.isSupported("en"))
        assertFalse(WikisourceCatalog.isSupported(null))
    }

    @Test
    fun searchUrlEncodesTheQueryAndRoundTrips() {
        val url = WikisourceCatalog.searchUrl("hi", " गोदान प्रेमचंद ", offset = 40)
        assertTrue(url.startsWith("https://hi.wikisource.org/w/api.php?action=query&format=json&formatversion=2"))
        assertTrue(url.contains("&srlimit=20&sroffset=40&"))
        assertFalse(url.contains(" "))
        assertEquals("hi" to "गोदान प्रेमचंद", WikisourceCatalog.searchOf(url))
        assertEquals(40, WikisourceCatalog.offsetOf(url))
        assertEquals(0, WikisourceCatalog.offsetOf(WikisourceCatalog.searchUrl("hi", "x", offset = -5)))
    }

    @Test
    fun searchOfRejectsUrlsTheCatalogDidNotBuild() {
        assertNull(WikisourceCatalog.searchOf("https://en.wikisource.org/w/api.php?srsearch=x"))
        assertNull(WikisourceCatalog.searchOf("http://hi.wikisource.org/w/api.php?srsearch=x"))
        assertNull(WikisourceCatalog.searchOf("https://user@hi.wikisource.org/w/api.php?srsearch=x"))
        assertNull(WikisourceCatalog.searchOf("https://hi.wikisource.org/wiki/Main?srsearch=x"))
        assertNull(WikisourceCatalog.searchOf("https://hi.wikisource.org/w/api.php?action=query"))
    }

    @Test
    fun exportUrlPointsAtWsExport() {
        val url = WikisourceCatalog.exportUrl("bn", "গীতাঞ্জলি রবীন্দ্রনাথ")
        assertTrue(url.startsWith("https://ws-export.wmcloud.org/?format=epub-3&lang=bn&page="))
        assertTrue(WikisourceCatalog.isExportUrl(url))
        assertEquals("গীতাঞ্জলি_রবীন্দ্রনাথ", WikisourceCatalog.decode(url.substringAfter("page=")))
        assertFalse(WikisourceCatalog.isExportUrl("https://example.org/?page=x"))
        assertEquals(url, WikisourceWork("গীতাঞ্জলি রবীন্দ্রনাথ", "bn").epubUrl)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unsupportedLanguagesAreRefused() {
        WikisourceCatalog.exportUrl("fr", "Candide")
    }

    @Test
    fun chaptersFoldIntoTheirBook() {
        val works = WikisourceCatalog.works("ta", listOf("திருக்குறள்/அறம்", "திருக்குறள்", "சிலப்பதிகாரம்", "/", " "))
        assertEquals(listOf("திருக்குறள்", "சிலப்பதிகாரம்"), works.map { it.title })
        assertTrue(works.all { it.language == "ta" })
    }

    @Test
    fun resultsKnowThePagesAroundThem() {
        val first = WikisourceCatalog.results("te", listOf("a"), offset = 0, continueOffset = 20)
        assertEquals(20, first.nextOffset)
        assertNull(first.previousOffset)
        val last = WikisourceCatalog.results("te", listOf("b"), offset = 30, continueOffset = null)
        assertNull(last.nextOffset)
        assertEquals(10, last.previousOffset)
        assertNull(WikisourceCatalog.results("te", emptyList(), offset = 20, continueOffset = 20).nextOffset)
    }

    @Test
    fun decodeHandlesPlusAndBrokenEscapes() {
        assertEquals("a b", WikisourceCatalog.decode("a+b"))
        assertEquals("100%", WikisourceCatalog.decode("100%"))
        assertEquals("%zz", WikisourceCatalog.decode("%zz"))
        assertEquals("a-b_c.d~e", WikisourceCatalog.encode("a-b_c.d~e"))
    }
}
