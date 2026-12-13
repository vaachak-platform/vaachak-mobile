package org.vaachak.reader.core.domain.language

/**
 * Writing systems that Leisure Vaachak recognises in book text.
 *
 * Ranges are Unicode blocks. The Devanagari dandas (U+0964, U+0965) are shared by
 * several Indian scripts, so they are not counted for any script.
 */
enum class TextScript(private val ranges: List<IntRange>) {
    LATIN(listOf(0x0041..0x005A, 0x0061..0x007A, 0x00C0..0x024F)),
    DEVANAGARI(listOf(0x0900..0x0963, 0x0966..0x097F, 0xA8E0..0xA8FF, 0x1CD0..0x1CFF)),
    BENGALI(listOf(0x0980..0x09FF)),
    GUJARATI(listOf(0x0A80..0x0AFF)),
    TAMIL(listOf(0x0B80..0x0BFF)),
    TELUGU(listOf(0x0C00..0x0C7F));

    fun contains(codePoint: Int): Boolean = ranges.any { codePoint in it }

    val isIndic: Boolean get() = this != LATIN

    companion object {
        fun of(codePoint: Int): TextScript? = entries.firstOrNull { it.contains(codePoint) }
    }
}

/** A book language that the reader supports, keyed by its BCP 47 primary language subtag. */
data class ReadingLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val script: TextScript
) {
    /** Label for pickers and library filters, such as "Hindi · हिन्दी". */
    val label: String
        get() = if (englishName == nativeName) englishName else "$englishName · $nativeName"
}

object ReadingLanguages {
    val ENGLISH = ReadingLanguage("en", "English", "English", TextScript.LATIN)
    val HINDI = ReadingLanguage("hi", "Hindi", "हिन्दी", TextScript.DEVANAGARI)
    val MARATHI = ReadingLanguage("mr", "Marathi", "मराठी", TextScript.DEVANAGARI)
    val SANSKRIT = ReadingLanguage("sa", "Sanskrit", "संस्कृतम्", TextScript.DEVANAGARI)
    val GUJARATI = ReadingLanguage("gu", "Gujarati", "ગુજરાતી", TextScript.GUJARATI)
    val BENGALI = ReadingLanguage("bn", "Bengali", "বাংলা", TextScript.BENGALI)
    val TAMIL = ReadingLanguage("ta", "Tamil", "தமிழ்", TextScript.TAMIL)
    val TELUGU = ReadingLanguage("te", "Telugu", "తెలుగు", TextScript.TELUGU)

    /** Languages offered in pickers, in display order. */
    val supported: List<ReadingLanguage> =
        listOf(ENGLISH, HINDI, MARATHI, SANSKRIT, GUJARATI, BENGALI, TAMIL, TELUGU)

    private val byCode = supported.associateBy { it.code }

    // ISO 639-2 codes that some EPUB tools write instead of BCP 47 two-letter codes.
    private val threeLetterCodes = mapOf(
        "eng" to "en",
        "hin" to "hi",
        "mar" to "mr",
        "san" to "sa",
        "guj" to "gu",
        "ben" to "bn",
        "tam" to "ta",
        "tel" to "te"
    )

    private val undeterminedCodes = setOf("und", "mul", "zxx", "mis")

    /**
     * Reduces a language tag such as "hi-IN", "HIN" or "mr_IN" to its primary subtag.
     * Returns null for blank or undetermined tags.
     */
    fun normalize(tag: String?): String? {
        val primary = tag?.trim()
            ?.substringBefore('-')
            ?.substringBefore('_')
            ?.lowercase()
            ?.takeIf { it.isNotEmpty() }
            ?: return null
        if (primary in undeterminedCodes) return null
        return threeLetterCodes[primary] ?: primary
    }

    fun find(tag: String?): ReadingLanguage? = normalize(tag)?.let { byCode[it] }

    /** The language assumed for text in [script] when the book does not say which one it is. */
    fun defaultFor(script: TextScript): ReadingLanguage = when (script) {
        TextScript.LATIN -> ENGLISH
        TextScript.DEVANAGARI -> HINDI
        TextScript.BENGALI -> BENGALI
        TextScript.GUJARATI -> GUJARATI
        TextScript.TAMIL -> TAMIL
        TextScript.TELUGU -> TELUGU
    }

    /** Label for a stored language code, falling back to the code itself for languages not listed. */
    fun displayName(tag: String?): String =
        find(tag)?.label ?: normalize(tag)?.uppercase() ?: "Unknown"

    /**
     * The language to ask a text-to-speech engine for. Android engines have no Sanskrit voice
     * and fall back to the device language, so Sanskrit is read with a Hindi voice.
     */
    fun speechLanguageFor(tag: String?): String? {
        val code = normalize(tag) ?: return null
        return if (code == SANSKRIT.code) HINDI.code else code
    }

    /** The read-aloud picker value that means "follow the book's language". */
    const val BOOK_DEFAULT = "default"

    fun isBookDefault(pickerCode: String?): Boolean =
        pickerCode.isNullOrBlank() || pickerCode == BOOK_DEFAULT

    /**
     * The language to force on the speech engine, or null to let it follow the book's own
     * metadata and per-element language tags. A language picked for read-aloud always wins.
     * Otherwise the book's language is forced only when the metadata disagrees with it, or
     * when it has no voice (Sanskrit), so mixed-language books keep their own tags.
     */
    fun speechOverride(
        pickerCode: String?,
        bookLanguage: String?,
        declaredLanguage: String?,
        fallbackLanguage: String? = null
    ): String? {
        if (!isBookDefault(pickerCode)) return speechLanguageFor(pickerCode)
        // The Settings language applies only to books whose language is not known.
        val language = bookLanguage ?: fallbackLanguage?.takeUnless { isBookDefault(it) }
        val speech = speechLanguageFor(language) ?: return null
        return speech.takeIf { it != normalize(declaredLanguage) }
    }

    /** The language whose voices the read-aloud voice picker lists. */
    fun voiceLanguage(pickerCode: String?, bookLanguage: String?, deviceLanguage: String): String {
        val chosen = if (isBookDefault(pickerCode)) bookLanguage else pickerCode
        return speechLanguageFor(chosen) ?: deviceLanguage
    }

    /**
     * Every language whose voices suit the picked or book language. Sanskrit can be read with
     * a Hindi or a Marathi voice; other languages use their own voices.
     */
    fun voiceLanguages(pickerCode: String?, bookLanguage: String?, deviceLanguage: String): Set<String> {
        val chosen = normalize(if (isBookDefault(pickerCode)) bookLanguage else pickerCode)
        return if (chosen == SANSKRIT.code) {
            setOf(HINDI.code, MARATHI.code)
        } else {
            setOf(voiceLanguage(pickerCode, bookLanguage, deviceLanguage))
        }
    }

    /**
     * Voices to prefer, by speech language: those saved for each language, with the voice
     * picked now taking the [activeLanguage]'s place.
     */
    fun preferredVoices(saved: Map<String, String>, activeLanguage: String?, pickedVoice: String?): Map<String, String> {
        val active = normalize(activeLanguage)
        if (active == null || pickedVoice == null) return saved
        return saved + (active to pickedVoice)
    }
}
