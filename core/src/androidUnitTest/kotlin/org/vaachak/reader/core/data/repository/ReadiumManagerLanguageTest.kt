package org.vaachak.reader.core.data.repository

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.file.Files
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Opens a real, minimal EPUB through Readium, as an OPDS download would. */
@RunWith(AndroidJUnit4::class)
class ReadiumManagerLanguageTest {

    private val manager = ReadiumManager(ApplicationProvider.getApplicationContext())

    private fun epub(directory: File, declaredLanguage: String, body: String, author: String? = null): File {
        val file = File(directory, "fixture.epub")
        ZipOutputStream(file.outputStream()).use { zip ->
            val mimetype = "application/epub+zip".toByteArray()
            zip.putNextEntry(ZipEntry("mimetype").apply {
                method = ZipEntry.STORED
                size = mimetype.size.toLong()
                crc = CRC32().apply { update(mimetype) }.value
            })
            zip.write(mimetype)
            zip.closeEntry()
            fun add(name: String, text: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray())
                zip.closeEntry()
            }
            add(
                "META-INF/container.xml",
                """<?xml version="1.0"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles>
                </container>""".trimIndent()
            )
            add(
                "OEBPS/content.opf",
                """<?xml version="1.0" encoding="UTF-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="id">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:identifier id="id">urn:uuid:fixture</dc:identifier>
                    <dc:title>Fixture</dc:title>
                    <dc:language>$declaredLanguage</dc:language>
                    ${author?.let { "<dc:creator>$it</dc:creator>" } ?: ""}
                  </metadata>
                  <manifest><item id="c1" href="c1.xhtml" media-type="application/xhtml+xml"/></manifest>
                  <spine><itemref idref="c1"/></spine>
                </package>""".trimIndent()
            )
            add(
                "OEBPS/c1.xhtml",
                """<?xml version="1.0" encoding="UTF-8"?>
                <html xmlns="http://www.w3.org/1999/xhtml"><head><title>c1</title></head>
                <body><p>$body</p></body></html>""".trimIndent()
            )
        }
        return file
    }

    private fun withDirectory(block: suspend (File) -> Unit) = runBlocking {
        val directory = Files.createTempDirectory("readium-language-").toFile()
        try { block(directory) } finally { directory.deleteRecursively() }
    }

    @Test
    fun detectsGujaratiTextInABookTaggedEnglish() = withDirectory { directory ->
        val text = "ગુજરાતી ભાષા ભારતના ગુજરાત રાજ્યની મુખ્ય ભાષા છે. તેની લિપિ દેવનાગરીથી ઉતરી આવી છે."
        assertEquals("gu", manager.detectLanguage(epub(directory, "en", text)))
    }

    @Test
    fun keepsTheDeclaredLanguageForEnglishText() = withDirectory { directory ->
        val text = "It was the best of times, it was the worst of times, it was the age of wisdom."
        assertEquals("en", manager.detectLanguage(epub(directory, "en-GB", text)))
    }

    @Test
    fun unreadableFileGivesNoLanguage() = withDirectory { directory ->
        val notAnEpub = File(directory, "broken.epub").apply { writeText("not a zip") }
        assertNull(manager.detectLanguage(notAnEpub))
    }

    @Test
    fun readsTheAuthorAnEpubNames() = withDirectory { directory ->
        val book = epub(directory, "hi", "गोदान प्रेमचंद का उपन्यास है।", author = "प्रेमचंद")
        assertEquals("प्रेमचंद", manager.readAuthor(book))
    }

    @Test
    fun noAuthorWhenTheEpubNamesNoneOrCannotBeRead() = withDirectory { directory ->
        assertNull(manager.readAuthor(epub(directory, "hi", "पाठ")))
        val notAnEpub = File(directory, "broken.epub").apply { writeText("not a zip") }
        assertNull(manager.readAuthor(notAnEpub))
    }
}
