package org.vaachak.reader.leisure.ui.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vaachak.reader.leisure.testing.ComposeTestHostActivity
import org.vaachak.reader.leisure.ui.reader.components.NoOfflineVoiceItem

@RunWith(AndroidJUnit4::class)
class MissingVoicePromptInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<ComposeTestHostActivity>()

    @Test fun promptAppearsOnlyWhileAVoiceIsMissing() {
        val missing = MutableStateFlow<String?>(null)
        var installs = 0
        compose.setContent {
            MaterialTheme {
                MissingVoicePrompt(
                    language = missing,
                    onInstall = { context -> assertNotNull(context); installs++; missing.value = null },
                    onDismiss = { missing.value = null }
                )
            }
        }
        compose.onNodeWithText("Not now").assertDoesNotExist()

        missing.value = "bn"
        compose.onNodeWithText("Bengali · বাংলা voice not installed").assertExists()
        compose.onNodeWithText("Install voice").performClick()
        compose.onNodeWithText("Install voice").assertDoesNotExist()

        missing.value = "te"
        compose.onNodeWithText("Not now").performClick()
        compose.onNodeWithText("Not now").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, installs) }
    }

    @Test fun emptyVoiceMenuOffersToInstallVoices() {
        var closed = 0
        var installs = 0
        compose.setContent {
            MaterialTheme {
                Column { NoOfflineVoiceItem(Color.Black, { closed++ }, { installs++ }) }
            }
        }
        compose.onNodeWithText("No offline voice. Install voices…").performClick()
        compose.runOnIdle {
            assertEquals(1, closed)
            assertEquals(1, installs)
        }
    }
}
