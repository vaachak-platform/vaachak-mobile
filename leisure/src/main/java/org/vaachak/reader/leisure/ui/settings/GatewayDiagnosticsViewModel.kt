package org.vaachak.reader.leisure.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import org.vaachak.reader.core.data.repository.AiRepository
import org.vaachak.reader.core.data.repository.AiVaultScope
import javax.inject.Inject

/** Lazy operations are cancelled by awaitAiOperation when their screen leaves. */
@HiltViewModel
class GatewayDiagnosticsViewModel @Inject constructor(private val repository: AiRepository) : ViewModel() {
    fun models(vaultId: String) = viewModelScope.async(AiVaultScope(vaultId), start = CoroutineStart.LAZY) {
        repository.discoverSavedGatewayModels()
    }

    fun response(vaultId: String) = viewModelScope.async(AiVaultScope(vaultId), start = CoroutineStart.LAZY) {
        repository.testSavedGatewayResponse()
    }

    fun check(vaultId: String) = viewModelScope.async(AiVaultScope(vaultId), start = CoroutineStart.LAZY) {
        repository.testSavedGateway()
    }
}
