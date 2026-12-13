package org.vaachak.reader.core.data.repository

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.readium.r2.shared.publication.Link
import org.readium.r2.shared.publication.Metadata
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.Try
import org.readium.r2.shared.util.resource.Resource

class PublicationLanguageTest {

    private val hindiChapter = """
        <html><head><title>Front</title><style>p { color: red; }</style></head>
        <body><script>var english = "ignore this script text entirely please";</script>
        <p>प्रेमचंद हिन्दी और उर्दू के महानतम भारतीय लेखकों में से एक हैं।</p>
        <p>उन्होंने कई कहानियाँ और उपन्यास लिखे।</p></body></html>
    """.trimIndent()

    private fun resource(text: String): Resource = mockk(relaxed = true) {
        coEvery { read(any()) } returns Try.success(text.toByteArray())
    }

    private fun publication(languages: List<String>, chapters: List<Resource?>): Publication {
        val links = chapters.map { mockk<Link>() }
        val metadata = mockk<Metadata> { every { this@mockk.languages } returns languages }
        return mockk(relaxed = true) {
            every { readingOrder } returns links
            every { this@mockk.metadata } returns metadata
            links.zip(chapters).forEach { (link, chapter) -> every { get(link) } returns chapter }
        }
    }

    @Test
    fun sampleTextDropsMarkupScriptsAndStyles() = runBlocking {
        val text = publication(emptyList(), listOf(resource(hindiChapter))).sampleText()
        assertTrue(text.contains("प्रेमचंद"))
        assertFalse(text.contains("<p>"))
        assertFalse(text.contains("ignore this script"))
        assertFalse(text.contains("color: red"))
    }

    @Test
    fun sampleTextSkipsMissingChaptersAndClosesResources() = runBlocking {
        val chapter = resource(hindiChapter)
        val text = publication(emptyList(), listOf(null, chapter)).sampleText()
        assertTrue(text.contains("उपन्यास"))
        verify { chapter.close() }
    }

    @Test
    fun sampleTextStopsAtTheCharacterLimit() = runBlocking {
        val long = "क".repeat(500)
        val text = publication(emptyList(), listOf(resource(long), resource(long))).sampleText(maxChars = 100)
        assertEquals(100, text.trimEnd().length)
    }

    @Test
    fun detectLanguageCorrectsEnglishMetadataOnHindiText() = runBlocking {
        val pub = publication(listOf("en"), listOf(resource(hindiChapter)))
        assertEquals("hi", pub.detectLanguage())
    }

    @Test
    fun detectLanguageFallsBackToMetadataWhenChaptersCannotBeRead() = runBlocking {
        val broken = mockk<Resource>(relaxed = true) {
            coEvery { read(any()) } throws IllegalStateException("damaged chapter")
        }
        val pub = publication(listOf("mr-IN"), listOf(broken))
        assertEquals("mr", pub.detectLanguage())
    }
}
