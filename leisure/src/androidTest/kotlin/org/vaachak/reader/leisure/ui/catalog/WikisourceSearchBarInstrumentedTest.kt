package org.vaachak.reader.leisure.ui.catalog

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vaachak.reader.leisure.testing.ComposeTestHostActivity

@RunWith(AndroidJUnit4::class)
class WikisourceSearchBarInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<ComposeTestHostActivity>()

    @Test fun searchesFromTheKeyboardAndTheIcon() {
        val searches = mutableListOf<String>()
        compose.setContent {
            MaterialTheme { WikisourceSearchBar("Tamil · தமிழ்") { searches += it } }
        }
        compose.onNodeWithText("Search Tamil · தமிழ் Wikisource").performTextInput("கம்பர்")
        compose.onNodeWithText("கம்பர்").performImeAction()
        compose.onNodeWithContentDescription("Search").performClick()
        compose.runOnIdle { assertEquals(listOf("கம்பர்", "கம்பர்"), searches) }
    }

    @Test fun hintExplainsWhereBooksComeFrom() {
        compose.setContent { MaterialTheme { WikisourceSearchHint("Bengali · বাংলা", Color.Black) } }
        compose.onNodeWithText(
            "Search Bengali · বাংলা Wikisource by title. Books download as EPUB from WS-Export."
        ).assertExists()
    }
}
