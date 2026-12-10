package org.vaachak.reader.leisure.ui.reader.components

import org.junit.Assert.assertEquals
import org.junit.Test
import org.vaachak.reader.leisure.ui.bookshelf.languageFilterLabel

class TtsLanguageOptionsTest {

    @Test
    fun bookLanguageComesFirstThenEverySupportedLanguage() {
        val options = ttsLanguageOptions("sa")
        assertEquals("default" to "Book (Sanskrit · संस्कृतम्)", options.first())
        assertEquals(
            listOf("en", "hi", "mr", "sa", "gu", "bn", "ta", "te"),
            options.drop(1).map { it.first }
        )
    }

    @Test
    fun unknownBookLanguageHasAGenericLabel() {
        assertEquals("Book language", ttsLanguageOptions(null).first().second)
    }

    @Test
    fun labelFollowsThePickerAndFallsBackToTheBook() {
        val options = ttsLanguageOptions("hi")
        assertEquals("Tamil", ttsLanguageLabel(options, "ta"))
        assertEquals("Book (Hindi · हिन्दी)", ttsLanguageLabel(options, "default"))
        assertEquals("Book (Hindi · हिन्दी)", ttsLanguageLabel(options, "gu-IN-kutchi"))
    }

    @Test
    fun libraryFiltersShowLanguageNames() {
        assertEquals("All", languageFilterLabel("All"))
        assertEquals("Gujarati · ગુજરાતી", languageFilterLabel("gu"))
        assertEquals("English", languageFilterLabel("en"))
    }
}
