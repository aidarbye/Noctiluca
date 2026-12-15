package com.noctiluca.app.ui.screens.sky

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noctiluca.app.data.local.preferences.AppSettings
import com.noctiluca.app.data.local.preferences.UserPreferencesStore
import com.noctiluca.app.data.repository.DarkSkySiteRepository
import com.noctiluca.app.data.repository.SpaceWeatherRepository
import com.noctiluca.app.domain.model.AppResult
import com.noctiluca.app.domain.model.DarkSkySite
import com.noctiluca.app.domain.model.KpReading
import com.noctiluca.app.domain.model.SpaceAlert
import com.noctiluca.app.worker.WorkScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SkyUiState(
    val kpReadings: List<KpReading> = emptyList(),
    val alerts: List<SpaceAlert> = emptyList(),
    val featuredSite: DarkSkySite? = null,
    val settings: AppSettings = AppSettings(4.0, false, "site-assy-turgen", 0L, ""),
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null
) {
    val latestKp: KpReading?
        get() = kpReadings.lastOrNull()

    val peak24hKp: Double
        get() = kpReadings.takeLast(8).maxOfOrNull { it.kpValue } ?: 0.0

    val lastUpdatedAt: Long
        get() = latestKp?.fetchedAt ?: 0L
}

private data class SkyTransientState(
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null
)

class SkyViewModel(
    private val spaceWeatherRepository: SpaceWeatherRepository,
    private val darkSkySiteRepository: DarkSkySiteRepository,
    private val preferencesStore: UserPreferencesStore,
    private val workScheduler: WorkScheduler
) : ViewModel() {

    private val transientState = MutableStateFlow(SkyTransientState())

    val uiState: StateFlow<SkyUiState> = combine(
        spaceWeatherRepository.observeKpReadings(),
        spaceWeatherRepository.observeSpaceAlerts(),
        darkSkySiteRepository.observeSites(),
        preferencesStore.settingsFlow,
        transientState
    ) { readings, alerts, sites, settings, transient ->
        val featured = sites.firstOrNull { it.id == settings.selectedSiteId }
            ?: sites.firstOrNull { it.isFavorite }
            ?: sites.firstOrNull()
        SkyUiState(
            kpReadings = readings,
            alerts = alerts,
            featuredSite = featured,
            settings = settings,
            isRefreshing = transient.isRefreshing,
            errorMessage = transient.errorMessage,
            feedbackMessage = transient.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SkyUiState(isRefreshing = true)
    )

    init {
        refreshAll(force = false)
    }

    fun refreshAll(force: Boolean) {
        if (transientState.value.isRefreshing && !force) return
        viewModelScope.launch {
            transientState.update { it.copy(isRefreshing = true, errorMessage = null) }
            val weatherResult = spaceWeatherRepository.refreshSpaceWeather(force = force)
            val sitesResult = darkSkySiteRepository.refreshSites(force = force)
            val selectedId = uiState.value.featuredSite?.id
                ?: uiState.value.settings.selectedSiteId
            darkSkySiteRepository.refreshSiteForecast(selectedId, force = force)

            val errorText = when {
                weatherResult is AppResult.Error -> weatherResult.message
                sitesResult is AppResult.Error && uiState.value.featuredSite == null -> sitesResult.message
                else -> null
            }
            transientState.update {
                it.copy(
                    isRefreshing = false,
                    errorMessage = errorText
                )
            }
        }
    }

    fun triggerBackgroundSpaceCheck() {
        workScheduler.triggerImmediateSpaceWeatherCheck()
        transientState.update {
            it.copy(feedbackMessage = "Background space-weather monitor queued via WorkManager.")
        }
    }

    fun toggleNightVision() {
        viewModelScope.launch {
            val current = uiState.value.settings.nightVisionEnabled
            preferencesStore.setNightVisionEnabled(!current)
        }
    }

    fun clearFeedback() {
        transientState.update { it.copy(feedbackMessage = null) }
    }

    class Factory(
        private val spaceWeatherRepository: SpaceWeatherRepository,
        private val darkSkySiteRepository: DarkSkySiteRepository,
        private val preferencesStore: UserPreferencesStore,
        private val workScheduler: WorkScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SkyViewModel(
                spaceWeatherRepository = spaceWeatherRepository,
                darkSkySiteRepository = darkSkySiteRepository,
                preferencesStore = preferencesStore,
                workScheduler = workScheduler
            ) as T
        }
    }
}
