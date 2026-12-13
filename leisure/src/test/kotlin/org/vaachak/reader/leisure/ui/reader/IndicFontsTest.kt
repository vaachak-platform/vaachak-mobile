package org.vaachak.reader.leisure.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.robolectric.RobolectricTestRunner
import org.vaachak.reader.core.domain.language.TextScript
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
class IndicFontsTest {

    // Unit tests run from the module directory.
    private val assets = File("src/main/assets")

    @Test
    fun everyDeclaredFaceIsBundled() {
        IndicFonts.scriptFonts.forEach { font ->
            assertTrue(font.regularPath, File(assets, font.regularPath).isFile)
            assertTrue(font.boldPath, File(assets, font.boldPath).isFile)
        }
        assertTrue(File(assets, "${IndicFonts.ASSET_DIR}/OFL.txt").isFile)
    }

    @Test
    fun regularFacesMatchTheFilesVaachakOsPins() {
        // Same SHA-256 sums as scripts/build_website.sh in vaachak-os.
        val pinned = mapOf(
            "NotoSansDevanagari" to "4e3c66638958c3e2ab5d37f47a8deb89fffeb7be9985c665a519bbc7ba762313",
            "NotoSansGujarati" to "9b5a7aaeeb649a2e75a49d8b006a1f87db1b61c0df3b001609f4e0725d88dbf6",
            "NotoSansBengali" to "b55c62ee531e3214da6c0701daecea89a52ba42db7d8206b92e6b51f397a3193",
            "NotoSansTamil" to "3c0a186feb3c63c7f6d63e1511dcdc144e745ae09b98e217c83f3e317974f6f9",
            "NotoSansTelugu" to "b274780b69d1d23fe84b55e809a152cb2ac5306d33864b1f87622f6971871aae"
        )
        IndicFonts.scriptFonts.forEach { font ->
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(File(assets, font.regularPath).readBytes())
                .joinToString("") { "%02x".format(it) }
            assertEquals(font.fileStem, pinned[font.fileStem], digest)
        }
    }

    @Test
    fun bookScriptComesFirstInTheFallbackOrder() {
        val tamil = IndicFonts.fallbackOrder(TextScript.TAMIL)
        assertEquals(TextScript.TAMIL, tamil.first().script)
        assertEquals(IndicFonts.scriptFonts.size, tamil.size)
        assertEquals(IndicFonts.scriptFonts.toSet(), tamil.toSet())

        assertEquals(TextScript.DEVANAGARI, IndicFonts.fallbackOrder(null).first().script)
        assertEquals(TextScript.DEVANAGARI, IndicFonts.fallbackOrder(TextScript.LATIN).first().script)
    }

    @Test
    fun configureServesTheFontFolder() {
        val configuration = EpubNavigatorFragment.Configuration()
        IndicFonts.configure(configuration, TextScript.GUJARATI)
        assertTrue(configuration.servedAssets.contains("fonts/noto/.*"))
    }
}
