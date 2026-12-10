package org.vaachak.reader.core.domain.language

/**
 * Works out a book's language from its declared metadata and a sample of its text.
 *
 * Many Indian-language EPUBs declare no language or declare English because of the tool
 * that made them. The script of the text is reliable, but Hindi, Marathi and Sanskrit
 * share Devanagari, so the declared language wins whenever it matches the script.
 */
object BookLanguageDetector {

    /** Fewer letters than this are not enough to judge the script. */
    const val MIN_LETTERS = 40

    /** Share of letters an Indian script needs to count as the book's script. */
    private const val INDIC_SHARE = 0.3

    fun dominantScript(text: CharSequence): TextScript? {
        val counts = IntArray(TextScript.entries.size)
        var total = 0
        for (char in text) {
            val script = TextScript.of(char.code) ?: continue
            counts[script.ordinal]++
            total++
        }
        if (total < MIN_LETTERS) return null

        val topIndic = TextScript.entries
            .filter { it.isIndic }
            .maxByOrNull { counts[it.ordinal] }
        if (topIndic != null && counts[topIndic.ordinal] >= total * INDIC_SHARE) return topIndic

        return if (counts[TextScript.LATIN.ordinal] >= MIN_LETTERS) TextScript.LATIN else null
    }

    /**
     * Returns the book's language as a BCP 47 primary subtag, or null when neither the
     * metadata nor the text says.
     */
    fun resolve(declaredLanguages: List<String>, sampleText: CharSequence): String? {
        val declared = declaredLanguages.mapNotNull { ReadingLanguages.normalize(it) }.distinct()
        val first = declared.firstOrNull()
        val script = dominantScript(sampleText)
        if (script == null || script == TextScript.LATIN) return first

        // A declared language written in the detected script, such as "mr" for Devanagari text.
        declared.firstOrNull { ReadingLanguages.find(it)?.script == script }?.let { return it }

        return when {
            first == null -> ReadingLanguages.defaultFor(script).code
            // A language we know, in another script: usually an "en" left by the EPUB tool.
            ReadingLanguages.find(first) != null -> ReadingLanguages.defaultFor(script).code
            // A language we do not list, such as Nepali or Konkani: trust the publisher.
            else -> first
        }
    }

    /**
     * Whether a stored language may be replaced by detection. Books imported before
     * detection existed were all stored as "en". A language the reader chose is never replaced.
     */
    fun canRedetect(storedLanguage: String?, setByUser: Boolean = false): Boolean {
        if (setByUser) return false
        val code = ReadingLanguages.normalize(storedLanguage)
        return code == null || code == ReadingLanguages.ENGLISH.code
    }
}
