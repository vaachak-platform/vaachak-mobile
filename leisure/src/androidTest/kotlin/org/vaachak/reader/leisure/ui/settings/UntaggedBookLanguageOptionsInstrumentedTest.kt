package org.vaachak.reader.leisure.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vaachak.reader.leisure.testing.ComposeTestHostActivity

@RunWith(AndroidJUnit4::class)
class UntaggedBookLanguageOptionsInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<ComposeTestHostActivity>()

    @Test fun offersTheDeviceAndEverySupportedLanguage() {
        val picked = mutableListOf<String>()
        compose.setContent {
            MaterialTheme { UntaggedBookLanguageOptions("hi-IN") { picked += it } }
        }
        compose.onNodeWithText("Hindi").assertIsSelected()
        compose.onNodeWithText("Device").assertIsNotSelected()
        compose.onNodeWithText("Telugu").performClick()
        compose.onNodeWithText("Device").performClick()
        compose.runOnIdle { assertEquals(listOf("te", "default"), picked) }
    }
}
