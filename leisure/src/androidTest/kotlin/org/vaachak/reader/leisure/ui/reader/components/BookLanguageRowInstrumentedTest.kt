package org.vaachak.reader.leisure.ui.reader.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vaachak.reader.leisure.testing.ComposeTestHostActivity

@RunWith(AndroidJUnit4::class)
class BookLanguageRowInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<ComposeTestHostActivity>()

    @Test fun pickingALanguageReportsItsCodeAndUpdatesTheLabel() {
        var language by mutableStateOf<String?>("hi")
        compose.setContent {
            MaterialTheme {
                BookLanguageRow(
                    languageCode = language,
                    contentColor = Color.Black,
                    containerColor = Color.White,
                    onLanguageSelected = { language = it },
                    modifier = Modifier
                )
            }
        }
        compose.onNodeWithText("Book language").assertExists()
        compose.onNodeWithContentDescription("Book language: Hindi · हिन्दी").performClick()
        compose.onNodeWithText("Marathi · मराठी").performClick()
        compose.runOnIdle { assertEquals("mr", language) }
        compose.onNodeWithContentDescription("Book language: Marathi · मराठी").assertExists()
    }

    @Test fun unknownLanguageShowsNotSet() {
        compose.setContent {
            MaterialTheme {
                BookLanguageRow(
                    languageCode = null,
                    contentColor = Color.Black,
                    containerColor = Color.White,
                    onLanguageSelected = {}
                )
            }
        }
        compose.onNodeWithContentDescription("Book language: Not set").assertExists()
    }
}
