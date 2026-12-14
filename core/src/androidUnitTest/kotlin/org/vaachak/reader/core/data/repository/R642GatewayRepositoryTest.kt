package org.vaachak.reader.core.data.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.vaachak.reader.core.data.remote.CloudflareAiApi
import org.vaachak.reader.core.data.remote.GatewayHttpException
import org.vaachak.reader.core.data.remote.GatewayProbeResult
import org.vaachak.reader.core.data.remote.GeminiRestClient
import org.vaachak.reader.core.data.remote.PrivateGatewayClient
import org.vaachak.reader.core.domain.model.AiTextProvider

@RunWith(RobolectricTestRunner::class)
class R642GatewayRepositoryTest {
    private val settings = mockk<SettingsRepository>()
    private val gateway = mockk<PrivateGatewayClient>()
    private val gemini = mockk<GeminiRestClient>()
    private val cloudflare = mockk<CloudflareAiApi>()
    private val repo = AiRepository(settings, cloudflare, gateway, gemini)
    private val url = "https://fixture.tailnet.ts.net:8443/v1"
    private val model = "local-chat"
    private val token = "synthetic-key"
    private val marker = "R6 VAACHAK OK - synthetic transport response; no model was invoked."
    private val prompt = "Provide a simple, 2-sentence explanation for: Plants use sunlight, water and carbon dioxide to make sugars. Explain this idea."

    private fun configure(provider: AiTextProvider = AiTextProvider.PRIVATE_GATEWAY) {
        coEvery { settings.loadAiRequest(AiRequestKind.TEXT, any()) } returns
            AiRequestConfig(provider, url, model, token, MutableStateFlow(false))
    }

    @Test fun discoveryAndSyntheticResponseUseOnlySavedGatewayAndVault() = runBlocking {
        configure()
        coEvery { gateway.listModels(url, token) } returns listOf(model, "other")
        coEvery { gateway.chat(url, model, token, prompt) } returns marker
        withContext(AiVaultScope("fixture-vault")) {
            val report = repo.discoverSavedGatewayModels()
            assertEquals(listOf(model, "other"), report.models)
            assertEquals("2 models available. Choose and save an alias.", report.message)
            assertEquals(marker, repo.testSavedGatewayResponse())
            coEvery { gateway.chat(url, model, token, prompt) } returns "untrusted provider text"
            assertEquals("Text response received (not the synthetic pilot marker).", repo.testSavedGatewayResponse())
        }
        coVerify(exactly = 3) { settings.loadAiRequest(AiRequestKind.TEXT, "fixture-vault") }
        coVerify(exactly = 1) { gateway.listModels(url, token) }
        coVerify(exactly = 2) { gateway.chat(url, model, token, prompt) }
        coVerify(exactly = 0) { gemini.generate(any(), any(), any()) }
        coVerify(exactly = 0) { cloudflare.generateImage(any(), any(), any()) }
    }

    @Test fun wrongProviderOfflineAndUnavailableCredentialNeverContactGateway() = runBlocking {
        configure(AiTextProvider.GEMINI)
        assertTrue(repo.discoverSavedGatewayModels().models.isEmpty())
        assertEquals("Select Homelab AI Gateway first.", repo.testSavedGatewayResponse())
        assertEquals(GatewayDiagnostic.NOT_SELECTED, repo.testSavedGateway().status)
        coEvery { settings.loadAiRequest(any(), any()) } throws AiOfflineException()
        assertTrue(repo.discoverSavedGatewayModels().message.contains("Offline Mode"))
        assertTrue(repo.testSavedGatewayResponse().contains("Offline Mode"))
        assertEquals(GatewayDiagnostic.OFFLINE, repo.testSavedGateway().status)
        coEvery { settings.loadAiRequest(any(), any()) } throws GatewayCredentialUnavailableException("private detail")
        assertTrue(repo.discoverSavedGatewayModels().models.isEmpty())
        assertFalse(repo.testSavedGatewayResponse().contains("private detail"))
        coVerify(exactly = 0) { gateway.listModels(any(), any()) }
        coVerify(exactly = 0) { gateway.chat(any(), any(), any(), any()) }
        coVerify(exactly = 0) { gateway.probe(any(), any(), any()) }
    }

    @Test fun compatibilityMappingAndFailuresStayNarrow() = runBlocking {
        configure()
        val expected = mapOf(
            GatewayProbeResult.MODEL_LISTED to GatewayDiagnostic.MODEL_LISTED,
            GatewayProbeResult.MODEL_NOT_LISTED to GatewayDiagnostic.MODEL_NOT_LISTED,
            GatewayProbeResult.CATALOG_UNSUPPORTED to GatewayDiagnostic.UNSUPPORTED,
            GatewayProbeResult.CATALOG_UNRECOGNIZED to GatewayDiagnostic.UNRECOGNIZED
        )
        for ((probe, diagnostic) in expected) {
            coEvery { gateway.probe(url, model, token) } returns probe
            assertEquals(diagnostic, repo.testSavedGateway().status)
        }
        coEvery { gateway.listModels(url, token) } throws GatewayHttpException(401)
        coEvery { gateway.chat(url, model, token, prompt) } throws IllegalStateException("private detail")
        coEvery { gateway.probe(url, model, token) } throws GatewayHttpException(403)
        val catalog = repo.discoverSavedGatewayModels()
        assertTrue(catalog.models.isEmpty())
        assertTrue(catalog.message.contains("401"))
        assertFalse(repo.testSavedGatewayResponse().contains("private detail"))
        assertEquals(GatewayDiagnostic.FAILED, repo.testSavedGateway().status)
        coVerify(exactly = 0) { gemini.generate(any(), any(), any()) }
    }

    @Test fun cancellationIsNotConvertedIntoDiagnosticFailure() = runBlocking {
        configure()
        coEvery { gateway.listModels(url, token) } throws CancellationException("fixture")
        coEvery { gateway.chat(url, model, token, prompt) } throws CancellationException("fixture")
        coEvery { gateway.probe(url, model, token) } throws CancellationException("fixture")
        val operations: List<suspend () -> Unit> = listOf(
            { repo.discoverSavedGatewayModels(); Unit },
            { repo.testSavedGatewayResponse(); Unit },
            { repo.testSavedGateway(); Unit }
        )
        for (operation in operations) {
            try { operation(); fail("Expected cancellation") }
            catch (expected: CancellationException) { assertEquals("fixture", expected.message) }
        }
    }
}
