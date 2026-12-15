package com.noctiluca.app.ui.screens.fieldlog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noctiluca.app.data.repository.AuthRepository
import com.noctiluca.app.data.repository.DarkSkySiteRepository
import com.noctiluca.app.data.repository.ExpeditionRepository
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

data class ExpeditionDetailUiState(
    val expedition: Expedition? = null,
    val availableSites: List<DarkSkySite> = emptyList(),
    val isAuthenticated: Boolean = false,
    val feedbackMessage: String? = null
)

class ExpeditionDetailViewModel(
    private val expeditionId: String,
    private val expeditionRepository: ExpeditionRepository,
    private val siteRepository: DarkSkySiteRepository,
    private val authRepository: AuthRepository,
    private val workScheduler: WorkScheduler
) : ViewModel() {

    private val feedbackState = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ExpeditionDetailUiState> = combine(
        expeditionRepository.observeExpedition(expeditionId),
        siteRepository.observeSites(),
        authRepository.sessionFlow,
        feedbackState
    ) { expedition, sites, session, feedback ->
        ExpeditionDetailUiState(
            expedition = expedition,
            availableSites = sites,
            isAuthenticated = session.isAuthenticated,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpeditionDetailUiState()
    )

    fun updateExpedition(
        title: String,
        siteId: String?,
        plannedDate: String,
        gearSummary: String,
        notes: String,
        bortleEstimate: Int
    ) {
        viewModelScope.launch {
            expeditionRepository.updateExpedition(
                expeditionId = expeditionId,
                title = title,
                siteId = siteId,
                plannedDate = plannedDate,
                gearSummary = gearSummary,
                notes = notes,
                bortleEstimate = bortleEstimate
            )
            if (uiState.value.isAuthenticated) {
                workScheduler.scheduleExpeditionSync()
            }
            feedbackState.update { "Expedition updated." }
        }
    }

    fun saveObservation(
        observationId: String?,
        objectName: String,
        catalogCode: String,
        focalLengthMm: Int,
        iso: Int,
        shutterSeconds: Double,
        frameCount: Int,
        captured: Boolean,
        fieldNotes: String
    ) {
        viewModelScope.launch {
            expeditionRepository.upsertObservation(
                expeditionId = expeditionId,
                observationId = observationId,
                objectName = objectName,
                catalogCode = catalogCode,
                focalLengthMm = focalLengthMm,
                iso = iso,
                shutterSeconds = shutterSeconds,
                frameCount = frameCount,
                captured = captured,
                fieldNotes = fieldNotes
            )
            if (uiState.value.isAuthenticated) {
                workScheduler.scheduleExpeditionSync()
            }
            feedbackState.update {
                if (observationId == null) "Target observation logged." else "Target observation updated."
            }
        }
    }

    fun toggleCaptured(observationId: String, captured: Boolean) {
        viewModelScope.launch {
            expeditionRepository.toggleObservationCaptured(expeditionId, observationId, captured)
            if (uiState.value.isAuthenticated) {
                workScheduler.scheduleExpeditionSync()
            }
        }
    }

    fun deleteObservation(observationId: String) {
        viewModelScope.launch {
            expeditionRepository.deleteObservation(expeditionId, observationId)
            if (uiState.value.isAuthenticated) {
                workScheduler.scheduleExpeditionSync()
            }
            feedbackState.update { "Observation removed." }
        }
    }

    fun clearFeedback() {
        feedbackState.update { null }
    }

    class Factory(
        private val expeditionId: String,
        private val expeditionRepository: ExpeditionRepository,
        private val siteRepository: DarkSkySiteRepository,
        private val authRepository: AuthRepository,
        private val workScheduler: WorkScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExpeditionDetailViewModel(
                expeditionId = expeditionId,
                expeditionRepository = expeditionRepository,
                siteRepository = siteRepository,
                authRepository = authRepository,
                workScheduler = workScheduler
            ) as T
        }
    }
}
