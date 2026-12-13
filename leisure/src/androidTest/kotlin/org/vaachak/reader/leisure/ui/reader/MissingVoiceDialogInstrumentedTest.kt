package org.vaachak.reader.leisure.ui.reader

import androidx.compose.material3.MaterialTheme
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
class MissingVoiceDialogInstrumentedTest {
    @get:Rule val compose = createAndroidComposeRule<ComposeTestHostActivity>()

    @Test fun offersToInstallOrDismiss() {
        var installs = 0
        var dismissals = 0
        compose.setContent {
            MaterialTheme {
                MissingVoiceDialog(
                    languageName = "Tamil · தமிழ்",
                    onInstall = { installs++ },
                    onDismiss = { dismissals++ }
                )
            }
        }
        compose.onNodeWithText("Tamil · தமிழ் voice not installed").assertExists()
        compose.onNodeWithText("Install voice").performClick()
        compose.onNodeWithText("Not now").performClick()
        compose.runOnIdle {
            assertEquals(1, installs)
            assertEquals(1, dismissals)
        }
    }
}
