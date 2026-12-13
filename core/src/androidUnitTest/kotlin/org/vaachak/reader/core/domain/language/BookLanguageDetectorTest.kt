package org.vaachak.reader.core.domain.language

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookLanguageDetectorTest {

    private val hindi = "प्रेमचंद हिन्दी और उर्दू के महानतम भारतीय लेखकों में से एक हैं। उन्होंने कई कहानियाँ लिखीं।"
    private val marathi = "पु. ल. देशपांडे हे मराठीतील एक लोकप्रिय लेखक होते. त्यांनी अनेक पुस्तके लिहिली."
    private val gujarati = "ગુજરાતી ભાષા ભારતના ગુજરાત રાજ્યની મુખ્ય ભાષા છે. તેની લિપિ દેવનાગરીથી ઉતરી આવી છે."
    private val bengali = "রবীন্দ্রনাথ ঠাকুর বাংলা সাহিত্যের একজন মহান কবি ও লেখক। তিনি নোবেল পুরস্কার পেয়েছিলেন।"
    private val tamil = "தமிழ் உலகின் மிகப் பழமையான மொழிகளில் ஒன்றாகும். திருக்குறள் ஒரு சிறந்த நூல் ஆகும்."
    private val telugu = "తెలుగు భారతదేశంలో ఎక్కువగా మాట్లాడే భాషలలో ఒకటి. ఇది ఆంధ్రప్రదేశ్ రాష్ట్ర భాష."
    private val english = "It was the best of times, it was the worst of times, it was the age of wisdom."

    @Test
    fun `detects each supported script`() {
        assertEquals(TextScript.DEVANAGARI, BookLanguageDetector.dominantScript(hindi))
        assertEquals(TextScript.GUJARATI, BookLanguageDetector.dominantScript(gujarati))
        assertEquals(TextScript.BENGALI, BookLanguageDetector.dominantScript(bengali))
        assertEquals(TextScript.TAMIL, BookLanguageDetector.dominantScript(tamil))
        assertEquals(TextScript.TELUGU, BookLanguageDetector.dominantScript(telugu))
        assertEquals(TextScript.LATIN, BookLanguageDetector.dominantScript(english))
    }

    @Test
    fun `too little text gives no script`() {
        assertNull(BookLanguageDetector.dominantScript("नमस्ते"))
        assertNull(BookLanguageDetector.dominantScript(""))
    }

    @Test
    fun `Indian text wins over English front matter`() {
        val sample = "Copyright 2024 Example Press. All rights reserved. ISBN 978. $hindi $hindi"
        assertEquals(TextScript.DEVANAGARI, BookLanguageDetector.dominantScript(sample))
    }

    @Test
    fun `missing or English metadata is corrected from the script`() {
        assertEquals("hi", BookLanguageDetector.resolve(emptyList(), hindi))
        assertEquals("hi", BookLanguageDetector.resolve(listOf("en"), hindi))
        assertEquals("gu", BookLanguageDetector.resolve(listOf("en-US"), gujarati))
        assertEquals("bn", BookLanguageDetector.resolve(listOf("und"), bengali))
        assertEquals("ta", BookLanguageDetector.resolve(emptyList(), tamil))
        assertEquals("te", BookLanguageDetector.resolve(listOf("hi"), telugu))
    }

    @Test
    fun `declared Devanagari language is kept`() {
        assertEquals("mr", BookLanguageDetector.resolve(listOf("mr-IN"), marathi))
        assertEquals("sa", BookLanguageDetector.resolve(listOf("san"), hindi))
        assertEquals("mr", BookLanguageDetector.resolve(listOf("en", "mr"), marathi))
    }

    @Test
    fun `unlisted declared language is trusted`() {
        assertEquals("ne", BookLanguageDetector.resolve(listOf("ne"), hindi))
    }

    @Test
    fun `Latin text keeps the declared language`() {
        assertEquals("en", BookLanguageDetector.resolve(listOf("en"), english))
        assertEquals("sa", BookLanguageDetector.resolve(listOf("sa"), english))
        assertNull(BookLanguageDetector.resolve(emptyList(), english))
    }

    @Test
    fun `only missing or legacy English languages are redetected`() {
        assertTrue(BookLanguageDetector.canRedetect(null))
        assertTrue(BookLanguageDetector.canRedetect("en"))
        assertTrue(BookLanguageDetector.canRedetect("und"))
        assertFalse(BookLanguageDetector.canRedetect("hi"))
        assertFalse(BookLanguageDetector.canRedetect("mr"))
        assertFalse(BookLanguageDetector.canRedetect("en", setByUser = true))
        assertFalse(BookLanguageDetector.canRedetect(null, setByUser = true))
    }

    @Test
    fun `language tags are normalised`() {
        assertEquals("hi", ReadingLanguages.normalize("hi-IN"))
        assertEquals("mr", ReadingLanguages.normalize("MR_in"))
        assertEquals("ta", ReadingLanguages.normalize("tam"))
        assertNull(ReadingLanguages.normalize(" "))
        assertNull(ReadingLanguages.normalize("mul"))
    }

    @Test
    fun `Sanskrit is spoken with a Hindi voice`() {
        assertEquals("hi", ReadingLanguages.speechLanguageFor("sa"))
        assertEquals("mr", ReadingLanguages.speechLanguageFor("mr-IN"))
        assertNull(ReadingLanguages.speechLanguageFor(null))
    }

    @Test
    fun `display names show English and native names`() {
        assertEquals("Hindi · हिन्दी", ReadingLanguages.displayName("hi"))
        assertEquals("English", ReadingLanguages.displayName("en"))
        assertEquals("NE", ReadingLanguages.displayName("ne"))
    }

    @Test
    fun `picked read-aloud language always wins`() {
        assertEquals("ta", ReadingLanguages.speechOverride("ta", "hi", "hi"))
        assertEquals("hi", ReadingLanguages.speechOverride("sa", "en", "en"))
    }

    @Test
    fun `book language is forced only when metadata disagrees or has no voice`() {
        assertNull(ReadingLanguages.speechOverride("default", "hi", "hi-IN"))
        assertEquals("hi", ReadingLanguages.speechOverride("default", "hi", "en"))
        assertEquals("hi", ReadingLanguages.speechOverride(null, "sa", "sa"))
        assertEquals("mr", ReadingLanguages.speechOverride("", "mr", null))
        assertNull(ReadingLanguages.speechOverride("default", null, "en"))
    }

    @Test
    fun `voice list follows the picker, then the book, then the device`() {
        assertEquals("ta", ReadingLanguages.voiceLanguage("ta", "hi", "en"))
        assertEquals("hi", ReadingLanguages.voiceLanguage("default", "sa", "en"))
        assertEquals("bn", ReadingLanguages.voiceLanguage("default", "bn", "en"))
        assertEquals("en", ReadingLanguages.voiceLanguage("default", null, "en"))
    }

    @Test
    fun `book default picker values`() {
        assertTrue(ReadingLanguages.isBookDefault(null))
        assertTrue(ReadingLanguages.isBookDefault(""))
        assertTrue(ReadingLanguages.isBookDefault("default"))
        assertFalse(ReadingLanguages.isBookDefault("hi"))
    }

    @Test
    fun `unknown or empty tags have fallback names`() {
        assertEquals("Unknown", ReadingLanguages.displayName(null))
        assertNull(ReadingLanguages.find("und"))
        assertEquals(ReadingLanguages.TELUGU, ReadingLanguages.defaultFor(TextScript.TELUGU))
        assertEquals(ReadingLanguages.ENGLISH, ReadingLanguages.defaultFor(TextScript.LATIN))
    }

    @Test
    fun `settings language is used only for books of unknown language`() {
        assertEquals("ta", ReadingLanguages.speechOverride("default", null, null, "ta-IN"))
        assertEquals("hi", ReadingLanguages.speechOverride("default", "hi", "en", "ta"))
        assertNull(ReadingLanguages.speechOverride("default", null, null, "default"))
        assertNull(ReadingLanguages.speechOverride("default", null, "gu", "gu-IN"))
    }

    @Test
    fun `Sanskrit lists Hindi and Marathi voices`() {
        assertEquals(setOf("hi", "mr"), ReadingLanguages.voiceLanguages("default", "sa", "en"))
        assertEquals(setOf("hi", "mr"), ReadingLanguages.voiceLanguages("sa", "en", "en"))
        assertEquals(setOf("gu"), ReadingLanguages.voiceLanguages("default", "gu", "en"))
        assertEquals(setOf("en"), ReadingLanguages.voiceLanguages(null, null, "en"))
    }

    @Test
    fun `picked voice replaces the saved one for its language only`() {
        val saved = mapOf("hi" to "hi-in-x-hia-local", "ta" to "ta-in-x-tag-local")
        assertEquals(saved, ReadingLanguages.preferredVoices(saved, null, "x"))
        assertEquals(saved, ReadingLanguages.preferredVoices(saved, "hi", null))
        assertEquals(
            mapOf("hi" to "hi-in-x-hid-local", "ta" to "ta-in-x-tag-local"),
            ReadingLanguages.preferredVoices(saved, "hi-IN", "hi-in-x-hid-local")
        )
    }
}
