package com.noctiluca.app.ui.screens.fieldlog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noctiluca.app.data.repository.AuthRepository
import com.noctiluca.app.data.repository.DarkSkySiteRepository
import com.noctiluca.app.data.repository.ExpeditionRepository
import com.noctiluca.app.domain.model.AppResult
import com.noctiluca.app.domain.model.DarkSkySite
import com.noctiluca.app.domain.model.Expedition
import com.noctiluca.app.worker.WorkScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FieldLogUiState(
    val expeditions: List<Expedition> = emptyList(),
    val availableSites: List<DarkSkySite> = emptyList(),
    val pendingSyncCount: Int = 0,
    val isAuthenticated: Boolean = false,
    val isSyncing: Boolean = false,
    val feedbackMessage: String? = null
) {
    val totalTargets: Int
        get() = expeditions.sumOf { it.observations.size }

    val capturedTargets: Int
        get() = expeditions.sumOf { it.capturedCount }
}

private data class FieldLogTransient(
    val isSyncing: Boolean = false,
    val feedbackMessage: String? = null
)

class FieldLogViewModel(
    private val expeditionRepository: ExpeditionRepository,
    private val siteRepository: DarkSkySiteRepository,
    private val authRepository: AuthRepository,
    private val workScheduler: WorkScheduler
) : ViewModel() {

    private val transientState = MutableStateFlow(FieldLogTransient())

    val uiState: StateFlow<FieldLogUiState> = combine(
        expeditionRepository.observeExpeditions(),
        siteRepository.observeSites(),
        expeditionRepository.observePendingSyncCount(),
        authRepository.sessionFlow,
        transientState
    ) { expeditions, sites, pendingCount, session, transient ->
        FieldLogUiState(
            expeditions = expeditions,
            availableSites = sites,
            pendingSyncCount = pendingCount,
            isAuthenticated = session.isAuthenticated,
            isSyncing = transient.isSyncing,
            feedbackMessage = transient.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FieldLogUiState()
    )

    fun createExpedition(
        title: String,
        siteId: String?,
        plannedDate: String,
        gearSummary: String,
        notes: String,
        bortleEstimate: Int,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val id = expeditionRepository.createExpedition(
                title = title,
                siteId = siteId,
                plannedDate = plannedDate,
                gearSummary = gearSummary,
                notes = notes,
                bortleEstimate = bortleEstimate
            )
            if (uiState.value.isAuthenticated) {
                workScheduler.scheduleExpeditionSync()
                transientState.update {
                    it.copy(feedbackMessage = "Expedition saved offline and queued for cloud sync.")
                }
            } else {
                transientState.update {
                    it.copy(feedbackMessage = "Expedition saved locally to offline Room database.")
                }
            }
            onCreated(id)
        }
    }

    fun deleteExpedition(expeditionId: String) {
        viewModelScope.launch {
            expeditionRepository.deleteExpedition(expeditionId)
            if (uiState.value.isAuthenticated) {
                workScheduler.scheduleExpeditionSync()
            }
            transientState.update { it.copy(feedbackMessage = "Expedition removed.") }
        }
    }

    fun syncNow() {
        if (!uiState.value.isAuthenticated) {
            transientState.update {
                it.copy(feedbackMessage = "Sign in to sync your offline expeditions to the cloud.")
            }
            return
        }
        viewModelScope.launch {
            transientState.update { it.copy(isSyncing = true) }
            when (val result = expeditionRepository.syncWithCloud()) {
                is AppResult.Success -> {
                    val s = result.data
                    val msg = if (s.totalChanges > 0) {
                        "Synced: ${s.uploadedCount} uploaded, ${s.pulledCount} pulled, ${s.deletedCount} deleted."
                    } else {
                        "All expeditions are already up to date."
                    }
                    transientState.update { it.copy(isSyncing = false, feedbackMessage = msg) }
                }
                is AppResult.Error -> {
                    transientState.update {
                        it.copy(isSyncing = false, feedbackMessage = result.message)
                    }
                }
            }
        }
    }

    fun clearFeedback() {
        transientState.update { it.copy(feedbackMessage = null) }
    }

    class Factory(
        private val expeditionRepository: ExpeditionRepository,
        private val siteRepository: DarkSkySiteRepository,
        private val authRepository: AuthRepository,
        private val workScheduler: WorkScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FieldLogViewModel(
                expeditionRepository = expeditionRepository,
                siteRepository = siteRepository,
                authRepository = authRepository,
                workScheduler = workScheduler
            ) as T
        }
    }
}
