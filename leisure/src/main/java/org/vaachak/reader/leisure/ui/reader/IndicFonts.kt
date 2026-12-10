package org.vaachak.reader.leisure.ui.reader

import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.preferences.FontFamily
import org.readium.r2.navigator.epub.css.FontWeight
import org.readium.r2.shared.ExperimentalReadiumApi
import org.vaachak.reader.core.domain.language.TextScript

/**
 * Noto fonts bundled for Indian scripts, the same faces vaachak-os uses on the X4.
 *
 * Android usually has system fonts for these scripts, but e-ink and older OEM builds may not,
 * and their Devanagari fonts may lack Vedic marks or a bold weight. Declaring the bundled
 * faces makes rendering the same on every device.
 */
object IndicFonts {

    const val ASSET_DIR = "fonts/noto"

    /** One Noto family per supported Indian script, with the file name stem of its faces. */
    data class ScriptFont(val script: TextScript, val family: FontFamily, val fileStem: String) {
        val regularPath: String get() = "$ASSET_DIR/$fileStem-Regular.ttf"
        val boldPath: String get() = "$ASSET_DIR/$fileStem-Bold.ttf"
    }

    val scriptFonts: List<ScriptFont> = listOf(
        ScriptFont(TextScript.DEVANAGARI, FontFamily("Noto Sans Devanagari"), "NotoSansDevanagari"),
        ScriptFont(TextScript.GUJARATI, FontFamily("Noto Sans Gujarati"), "NotoSansGujarati"),
        ScriptFont(TextScript.BENGALI, FontFamily("Noto Sans Bengali"), "NotoSansBengali"),
        ScriptFont(TextScript.TAMIL, FontFamily("Noto Sans Tamil"), "NotoSansTamil"),
        ScriptFont(TextScript.TELUGU, FontFamily("Noto Sans Telugu"), "NotoSansTelugu")
    )

    /**
     * The reader font choice for Indian-language books. Its faces are those of the open book's
     * script, and the other scripts follow as fallbacks, so mixed-script pages stay in Noto.
     */
    val NOTO_INDIC = FontFamily("Noto Sans Indic")

    /** Readium's own OpenDyslexic face, re-declared so Indian text falls back to Noto. */
    private const val OPEN_DYSLEXIC_PATH = "readium/fonts/OpenDyslexic-Regular.otf"

    /** The script fonts in fallback order: the book's script first, then the rest as listed. */
    fun fallbackOrder(bookScript: TextScript?): List<ScriptFont> {
        val primary = scriptFonts.firstOrNull { it.script == bookScript } ?: scriptFonts.first()
        return listOf(primary) + scriptFonts.filter { it != primary }
    }

    /** Adds the bundled fonts to a navigator configuration for a book in [bookScript]. */
    @OptIn(ExperimentalReadiumApi::class)
    fun configure(configuration: EpubNavigatorFragment.Configuration, bookScript: TextScript?) {
        configuration.servedAssets += "$ASSET_DIR/.*"
        val ordered = fallbackOrder(bookScript)

        // Declared before Readium's own OpenDyslexic declaration, so this one is used.
        configuration.addFontFamilyDeclaration(
            FontFamily.OPEN_DYSLEXIC,
            alternates = ordered.map { it.family }
        ) {
            addFontFace { addSource(OPEN_DYSLEXIC_PATH) }
        }

        val primary = ordered.first()
        configuration.addFontFamilyDeclaration(
            NOTO_INDIC,
            alternates = ordered.drop(1).map { it.family }
        ) {
            addFontFace {
                addSource(primary.regularPath)
                setFontWeight(FontWeight.NORMAL)
            }
            addFontFace {
                addSource(primary.boldPath)
                setFontWeight(FontWeight.BOLD)
            }
        }

        scriptFonts.forEach { font ->
            configuration.addFontFamilyDeclaration(font.family) {
                addFontFace {
                    addSource(font.regularPath)
                    setFontWeight(FontWeight.NORMAL)
                }
                addFontFace {
                    addSource(font.boldPath)
                    setFontWeight(FontWeight.BOLD)
                }
            }
        }
    }
}
