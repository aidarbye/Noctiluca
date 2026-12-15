package com.noctiluca.app.ui.screens.sites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noctiluca.app.data.repository.AuthRepository
import com.noctiluca.app.data.repository.DarkSkySiteRepository
import com.noctiluca.app.domain.model.AppResult
import com.noctiluca.app.domain.model.DarkSkySite
import com.noctiluca.app.domain.model.HourlySkySlot
import com.noctiluca.app.domain.model.SkyReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SiteDetailUiState(
    val site: DarkSkySite? = null,
    val hourlySlots: List<HourlySkySlot> = emptyList(),
    val reports: List<SkyReport> = emptyList(),
    val isAuthenticated: Boolean = false,
    val isRefreshing: Boolean = false,
    val isSubmittingReport: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null
)

private data class SiteDetailTransient(
    val isRefreshing: Boolean = false,
    val isSubmittingReport: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null
)

class SiteDetailViewModel(
    private val siteId: String,
    private val siteRepository: DarkSkySiteRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val transientState = MutableStateFlow(SiteDetailTransient())

    val uiState: StateFlow<SiteDetailUiState> = combine(
        siteRepository.observeSite(siteId),
        siteRepository.observeHourlyForecast(siteId),
        siteRepository.observeReports(siteId),
        authRepository.sessionFlow,
        transientState
    ) { site, hourly, reports, session, transient ->
        SiteDetailUiState(
            site = site,
            hourlySlots = hourly,
            reports = reports,
            isAuthenticated = session.isAuthenticated,
            isRefreshing = transient.isRefreshing,
            isSubmittingReport = transient.isSubmittingReport,
            errorMessage = transient.errorMessage,
            feedbackMessage = transient.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SiteDetailUiState(isRefreshing = true)
    )

    init {
        refresh(force = false)
    }

    fun refresh(force: Boolean) {
        viewModelScope.launch {
            transientState.update { it.copy(isRefreshing = true, errorMessage = null) }
            val forecastResult = siteRepository.refreshSiteForecast(siteId, force = force)
            val reportsResult = siteRepository.refreshSiteReports(siteId)
            val error = when {
                forecastResult is AppResult.Error -> forecastResult.message
                reportsResult is AppResult.Error -> reportsResult.message
                else -> null
            }
            transientState.update { it.copy(isRefreshing = false, errorMessage = error) }
        }
    }

    fun toggleFavorite() {
        val current = uiState.value.site ?: return
        viewModelScope.launch {
            siteRepository.toggleFavorite(current.id, current.isFavorite)
        }
    }

    fun submitReport(
        observedBortle: Int,
        transparency: Int,
        seeing: Int,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            transientState.update { it.copy(isSubmittingReport = true) }
            when (
                val result = siteRepository.submitReport(
                    siteId = siteId,
                    observedBortle = observedBortle,
                    transparencyRating = transparency,
                    seeingRating = seeing,
                    notes = notes
                )
            ) {
                is AppResult.Success -> {
                    transientState.update {
                        it.copy(
                            isSubmittingReport = false,
                            feedbackMessage = "Sky condition report published."
                        )
                    }
                    onSuccess()
                }
                is AppResult.Error -> {
                    transientState.update {
                        it.copy(
                            isSubmittingReport = false,
                            feedbackMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun clearFeedback() {
        transientState.update { it.copy(feedbackMessage = null) }
    }

    class Factory(
        private val siteId: String,
        private val siteRepository: DarkSkySiteRepository,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SiteDetailViewModel(siteId, siteRepository, authRepository) as T
        }
    }
}
