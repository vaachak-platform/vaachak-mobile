package org.vaachak.reader.leisure.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.vaachak.reader.core.data.repository.AiCredentialStatus
import org.vaachak.reader.core.data.repository.AiManagedSlot
import org.vaachak.reader.core.data.repository.GatewayCatalogReport
import org.vaachak.reader.core.domain.model.AiConfig
import org.vaachak.reader.core.domain.model.AiTextProvider
import org.vaachak.reader.leisure.testing.ComposeTestHostActivity

@RunWith(AndroidJUnit4::class)
class R641GatewayFormTest {
    @get:Rule val compose = createAndroidComposeRule<ComposeTestHostActivity>()

    @Test fun explicitProviderChoiceUsesPinnedVaultAndDisplaysActiveModel() {
        val provider = mutableStateOf(AiTextProvider.GEMINI)
        var selectedVault = ""
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    IntelligenceSettingsTab(SettingsUiState(aiConfig = AiConfig(textProvider = provider.value,
                        gatewayModel = "local-chat")), rememberNavController(), "gemini-fixture", "fixture-vault", { vault, choice ->
                        selectedVault = vault
                        provider.value = choice
                    })
                }
            }
        }
        compose.onNodeWithText("Active model: gemini-fixture").assertExists()
        compose.onNodeWithTag("ai_provider_private_gateway").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText("Active model: local-chat").assertExists()
        compose.runOnIdle { assertEquals("fixture-vault", selectedVault) }
    }

    @Test fun discoverAndTestWithoutTypingAndInvalidateEditedEndpoint() {
        var discoveries = 0
        var responses = 0
        var saved: AiConfigSaveRequest? = null
        val marker = "R6 VAACHAK OK - synthetic transport response; no model was invoked."
        val config = AiConfig(textProvider = AiTextProvider.PRIVATE_GATEWAY,
            gatewayUrl = "https://fixture.tailnet.ts.net:8443/v1", gatewayModel = "local-chat")
        compose.setContent {
            MaterialTheme {
                AiConfigForm(SettingsUiState(aiConfig = config), onBack = {},
                    statuses = AiManagedSlot.entries.associateWith { AiCredentialStatus.SAVED },
                    onManage = { _, _, _ -> }, onSave = { saved = it },
                    onDiscoverGateway = { discoveries++; GatewayCatalogReport(listOf("local-chat", "other"), "Fixture catalog") },
                    onTestResponse = { responses++; marker })
            }
        }
        compose.onNodeWithTag("r641_discover_models").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithTag("r641_model_selector").performScrollTo().performClick()
        compose.onNodeWithTag("r641_model_option_local-chat").performClick()
        compose.onNodeWithTag("r641_test_response").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText(marker).assertExists()
        compose.onNodeWithTag("ai_config_gateway_url").performScrollTo().performTextReplacement("https://other.tailnet.ts.net:8443/v1")
        compose.onNodeWithTag("r641_test_response").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText(marker).assertDoesNotExist()
        compose.onNodeWithTag("ai_config_save").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(1, discoveries)
            assertEquals(1, responses)
            assertEquals("local-chat", saved?.gateway?.model)
            assertFalse(saved?.activateProvider ?: true)
        }
    }

    @Test fun discoveryAndResponseErrorsRecoverWithoutActivatingProvider() {
        var attempts = 0
        var responses = 0
        val config = AiConfig(textProvider = AiTextProvider.PRIVATE_GATEWAY,
            gatewayUrl = "https://fixture.tailnet.ts.net:8443/v1", gatewayModel = "local-chat")
        compose.setContent {
            MaterialTheme {
                AiConfigForm(SettingsUiState(aiConfig = config), onBack = {},
                    statuses = AiManagedSlot.entries.associateWith { AiCredentialStatus.SAVED },
                    onManage = { _, _, _ -> }, onSave = {},
                    onDiscoverGateway = {
                        attempts++
                        if (attempts == 1) error("synthetic failure")
                        GatewayCatalogReport(emptyList(), "No models available")
                    }, onTestResponse = { responses++; error("synthetic failure") })
            }
        }
        compose.onNodeWithTag("r641_discover_models").performScrollTo().performClick()
        compose.onNodeWithText("Model discovery failed.").assertExists()
        compose.onNodeWithTag("r641_discover_models").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText("No models available").assertExists()
        compose.onNodeWithTag("r641_model_selector").assertDoesNotExist()
        compose.onNodeWithTag("r641_test_response").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText("AI response test failed.").assertExists()
        compose.onNodeWithTag("r641_test_response").assertIsEnabled()
        compose.runOnIdle { assertEquals(2, attempts); assertEquals(1, responses) }
    }

    @Test fun providerChoiceLoadingBlankModelAndFailedSwitchRemainExplicit() {
        val ready = mutableStateOf(false)
        var calls = 0
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    IntelligenceSettingsTab(SettingsUiState(aiConfig = AiConfig(textProvider = AiTextProvider.GEMINI)),
                        rememberNavController(), "", "fixture-vault", { vault, _ ->
                            assertEquals("fixture-vault", vault)
                            calls++
                            error("synthetic failure")
                        }, ready.value)
                }
            }
        }
        compose.onNodeWithText("Loading active model…").assertExists()
        compose.onNodeWithTag("ai_provider_private_gateway").performScrollTo().assertIsNotEnabled()
        compose.runOnIdle { ready.value = true }
        compose.onNodeWithText("Active model: Not configured").assertExists()
        compose.onNodeWithTag("ai_provider_private_gateway").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText("Could not switch text provider.").assertExists()
        compose.onNodeWithTag("ai_provider_private_gateway").assertIsEnabled()
        compose.runOnIdle { assertEquals(1, calls) }
    }
}
