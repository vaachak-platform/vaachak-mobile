package org.vaachak.reader.leisure.ui.settings

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.vaachak.reader.core.data.repository.AiRepository
import org.vaachak.reader.core.data.repository.AiVaultScope
import org.vaachak.reader.core.data.repository.GatewayCatalogReport
import org.vaachak.reader.core.data.repository.GatewayDiagnostic
import org.vaachak.reader.core.data.repository.GatewayDiagnosticReport
import org.vaachak.reader.leisure.testutil.MainDispatcherRule

class GatewayDiagnosticsViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test fun allOperationsAreLazyAndUseExactVault() = runTest {
        val repo = mockk<AiRepository>()
        val vm = GatewayDiagnosticsViewModel(repo)
        coEvery { repo.discoverSavedGatewayModels() } coAnswers {
            assertEquals("vault-a", currentCoroutineContext()[AiVaultScope]?.vaultId)
            GatewayCatalogReport(listOf("local-chat"), "fixture")
        }
        coEvery { repo.testSavedGatewayResponse() } coAnswers {
            assertEquals("vault-b", currentCoroutineContext()[AiVaultScope]?.vaultId)
            "fixture response"
        }
        coEvery { repo.testSavedGateway() } coAnswers {
            assertEquals("vault-c", currentCoroutineContext()[AiVaultScope]?.vaultId)
            GatewayDiagnosticReport(GatewayDiagnostic.UNSUPPORTED)
        }
        val models = vm.models("vault-a")
        val response = vm.response("vault-b")
        val check = vm.check("vault-c")
        assertFalse(models.isActive)
        assertFalse(response.isActive)
        assertFalse(check.isActive)
        coVerify(exactly = 0) { repo.discoverSavedGatewayModels() }
        coVerify(exactly = 0) { repo.testSavedGatewayResponse() }
        coVerify(exactly = 0) { repo.testSavedGateway() }
        assertEquals(listOf("local-chat"), models.awaitAiOperation().models)
        assertEquals("fixture response", response.awaitAiOperation())
        assertEquals(GatewayDiagnostic.UNSUPPORTED, check.awaitAiOperation().status)
        coVerify(exactly = 1) { repo.discoverSavedGatewayModels() }
        coVerify(exactly = 1) { repo.testSavedGatewayResponse() }
        coVerify(exactly = 1) { repo.testSavedGateway() }
    }

    @Test fun screenCancellationReachesEveryOperationWithoutRetry() = runTest {
        val repo = mockk<AiRepository>()
        val vm = GatewayDiagnosticsViewModel(repo)
        for (kind in 0..2) {
            val started = CompletableDeferred<Unit>()
            val stopped = CompletableDeferred<Unit>()
            suspend fun pending(): Nothing {
                assertEquals("vault-b", currentCoroutineContext()[AiVaultScope]?.vaultId)
                started.complete(Unit)
                try { awaitCancellation() } finally { stopped.complete(Unit) }
            }
            coEvery { repo.discoverSavedGatewayModels() } coAnswers { pending() }
            coEvery { repo.testSavedGatewayResponse() } coAnswers { pending() }
            coEvery { repo.testSavedGateway() } coAnswers { pending() }
            val operation = when (kind) {
                0 -> vm.models("vault-b")
                1 -> vm.response("vault-b")
                else -> vm.check("vault-b")
            }
            val screen = launch { operation.awaitAiOperation() }
            started.await()
            screen.cancelAndJoin()
            stopped.await()
            assertTrue(operation.isCancelled)
        }
        coVerify(exactly = 1) { repo.discoverSavedGatewayModels() }
        coVerify(exactly = 1) { repo.testSavedGatewayResponse() }
        coVerify(exactly = 1) { repo.testSavedGateway() }
    }
}
