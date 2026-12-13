package org.vaachak.reader.core.data.repository

import kotlinx.coroutines.CancellationException
import org.readium.r2.shared.publication.Publication
import org.vaachak.reader.core.domain.language.BookLanguageDetector

private val markupBlocks = Regex("(?is)<(script|style|head)\\b.*?</\\1>")
private val tags = Regex("<[^>]+>")

/**
 * Plain text from the first chapters of [this] publication, enough to judge its script.
 * Markup, scripts and styles are removed; entities are left, as they are rare in Indian text.
 */
suspend fun Publication.sampleText(maxChars: Int = 12_000, maxResources: Int = 8): String {
    val sample = StringBuilder()
    for (link in readingOrder.take(maxResources)) {
        if (sample.length >= maxChars) break
        val resource = get(link) ?: continue
        val bytes = try {
            resource.read().getOrNull()
        } finally {
            resource.close()
        } ?: continue
        val text = bytes.toString(Charsets.UTF_8)
            .replace(markupBlocks, " ")
            .replace(tags, " ")
        sample.append(text, 0, minOf(text.length, maxChars - sample.length)).append(' ')
    }
    return sample.toString()
}

/**
 * The book's language from its metadata and text; see [BookLanguageDetector.resolve].
 * Never throws except for cancellation, so a damaged chapter cannot block an import.
 */
suspend fun Publication.detectLanguage(): String? {
    val sample = try {
        sampleText()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ""
    }
    return BookLanguageDetector.resolve(metadata.languages, sample)
}
