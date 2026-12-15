package com.noctiluca.app.ui.screens.sites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noctiluca.app.data.local.preferences.UserPreferencesStore
import com.noctiluca.app.data.repository.AuthRepository
import com.noctiluca.app.data.repository.DarkSkySiteRepository
import com.noctiluca.app.domain.model.AppResult
import com.noctiluca.app.domain.model.DarkSkySite
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SiteFilter(val label: String) {
    ALL("All"),
    DARKEST("Bortle 1–2"),
    RURAL("Bortle 3–4"),
    FAVORITES("Favorites")
}

data class SitesUiState(
    val sites: List<DarkSkySite> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: SiteFilter = SiteFilter.ALL,
    val isAuthenticated: Boolean = false,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null
) {
    val filteredSites: List<DarkSkySite>
        get() = sites.filter { site ->
            val matchesQuery = searchQuery.isBlank() ||
                site.name.contains(searchQuery, ignoreCase = true) ||
                site.region.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (activeFilter) {
                SiteFilter.ALL -> true
                SiteFilter.DARKEST -> site.bortleClass <= 2
                SiteFilter.RURAL -> site.bortleClass in 3..4
                SiteFilter.FAVORITES -> site.isFavorite
            }
            matchesQuery && matchesFilter
        }
}

private data class SitesTransient(
    val searchQuery: String = "",
    val activeFilter: SiteFilter = SiteFilter.ALL,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null
)

class SitesViewModel(
    private val siteRepository: DarkSkySiteRepository,
    private val authRepository: AuthRepository,
    private val preferencesStore: UserPreferencesStore
) : ViewModel() {

    private val transientState = MutableStateFlow(SitesTransient())

    val uiState: StateFlow<SitesUiState> = combine(
        siteRepository.observeSites(),
        authRepository.sessionFlow,
        transientState
    ) { sites, session, transient ->
        SitesUiState(
            sites = sites,
            searchQuery = transient.searchQuery,
            activeFilter = transient.activeFilter,
            isAuthenticated = session.isAuthenticated,
            isLoading = transient.isLoading,
            isSubmitting = transient.isSubmitting,
            errorMessage = transient.errorMessage,
            feedbackMessage = transient.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SitesUiState(isLoading = true)
    )

    init {
        refreshSites(force = false)
    }

    fun refreshSites(force: Boolean) {
        viewModelScope.launch {
            transientState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = siteRepository.refreshSites(force = force)) {
                is AppResult.Success -> transientState.update { it.copy(isLoading = false) }
                is AppResult.Error -> transientState.update {
                    it.copy(isLoading = false, errorMessage = result.message)
                }
            }
        }
    }

    fun updateSearch(query: String) {
        transientState.update { it.copy(searchQuery = query) }
    }

    fun selectFilter(filter: SiteFilter) {
        transientState.update { it.copy(activeFilter = filter) }
    }

    fun toggleFavorite(site: DarkSkySite) {
        viewModelScope.launch {
            siteRepository.toggleFavorite(site.id, site.isFavorite)
            if (!site.isFavorite) {
                preferencesStore.setSelectedSiteId(site.id)
            }
        }
    }

    fun setAsDashboardSite(siteId: String) {
        viewModelScope.launch {
            preferencesStore.setSelectedSiteId(siteId)
            siteRepository.refreshSiteForecast(siteId, force = false)
            transientState.update { it.copy(feedbackMessage = "Pinned to Sky dashboard.") }
        }
    }

    fun createSite(
        name: String,
        region: String,
        latitude: Double,
        longitude: Double,
        bortleClass: Int,
        elevationMeters: Int,
        description: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            transientState.update { it.copy(isSubmitting = true, errorMessage = null) }
            when (
                val result = siteRepository.createSite(
                    name = name,
                    region = region,
                    latitude = latitude,
                    longitude = longitude,
                    bortleClass = bortleClass,
                    elevationMeters = elevationMeters,
                    description = description
                )
            ) {
                is AppResult.Success -> {
                    transientState.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = "Published ${result.data.name} to community dark-sky sites."
                        )
                    }
                    onSuccess()
                }
                is AppResult.Error -> {
                    transientState.update {
                        it.copy(
                            isSubmitting = false,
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
        private val siteRepository: DarkSkySiteRepository,
        private val authRepository: AuthRepository,
        private val preferencesStore: UserPreferencesStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SitesViewModel(siteRepository, authRepository, preferencesStore) as T
        }
    }
}
