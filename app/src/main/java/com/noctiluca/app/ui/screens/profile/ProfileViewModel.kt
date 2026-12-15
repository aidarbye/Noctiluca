package com.noctiluca.app.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noctiluca.app.data.local.preferences.AppSettings
import com.noctiluca.app.data.local.preferences.UserPreferencesStore
import com.noctiluca.app.data.repository.AuthRepository
import com.noctiluca.app.data.repository.ExpeditionRepository
import com.noctiluca.app.domain.model.AppResult
import com.noctiluca.app.domain.model.AuthSession
import com.noctiluca.app.domain.model.UserRole
import com.noctiluca.app.worker.WorkScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val session: AuthSession = AuthSession(UserRole.GUEST, null, null),
    val settings: AppSettings = AppSettings(4.0, false, "site-assy-turgen", 0L, ""),
    val pendingSyncCount: Int = 0,
    val isRefreshing: Boolean = false,
    val isUpdatingProfile: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null
)

private data class ProfileTransient(
    val isRefreshing: Boolean = false,
    val isUpdatingProfile: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val expeditionRepository: ExpeditionRepository,
    private val preferencesStore: UserPreferencesStore,
    private val workScheduler: WorkScheduler
) : ViewModel() {

    private val transientState = MutableStateFlow(ProfileTransient())

    val uiState: StateFlow<ProfileUiState> = combine(
        authRepository.sessionFlow,
        preferencesStore.settingsFlow,
        expeditionRepository.observePendingSyncCount(),
        transientState
    ) { session, settings, pendingCount, transient ->
        ProfileUiState(
            session = session,
            settings = settings,
            pendingSyncCount = pendingCount,
            isRefreshing = transient.isRefreshing,
            isUpdatingProfile = transient.isUpdatingProfile,
            errorMessage = transient.errorMessage,
            feedbackMessage = transient.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    private var lastProfileRefreshAt: Long = 0L

    fun refreshProfile(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastProfileRefreshAt < 60_000L && lastProfileRefreshAt > 0L) {
            return
        }
        viewModelScope.launch {
            if (!uiState.value.session.isAuthenticated) return@launch
            transientState.update { it.copy(isRefreshing = true, errorMessage = null) }
            when (val result = authRepository.refreshProfile()) {
                is AppResult.Success -> {
                    lastProfileRefreshAt = System.currentTimeMillis()
                    transientState.update { it.copy(isRefreshing = false) }
                }
                is AppResult.Error -> transientState.update {
                    it.copy(isRefreshing = false, errorMessage = result.message)
                }
            }
        }
    }

    fun updateProfile(
        displayName: String,
        handle: String,
        homeBortle: Int,
        primaryOptics: String,
        bio: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            transientState.update { it.copy(isUpdatingProfile = true, errorMessage = null) }
            when (
                val result = authRepository.updateProfile(
                    displayName = displayName,
                    observatoryHandle = handle,
                    homeBortle = homeBortle,
                    primaryOptics = primaryOptics,
                    bio = bio
                )
            ) {
                is AppResult.Success -> {
                    transientState.update {
                        it.copy(
                            isUpdatingProfile = false,
                            feedbackMessage = "Observatory profile updated on server."
                        )
                    }
                    onSuccess()
                }
                is AppResult.Error -> {
                    transientState.update {
                        it.copy(
                            isUpdatingProfile = false,
                            feedbackMessage = result.message
                        )
                    }
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            transientState.update {
                it.copy(
                    errorMessage = null,
                    feedbackMessage = "Signed out. Offline field logs remain stored on this device."
                )
            }
        }
    }

    fun setKpThreshold(value: Double) {
        viewModelScope.launch {
            preferencesStore.setKpAlertThreshold(value)
        }
    }

    fun setNightVision(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setNightVisionEnabled(enabled)
        }
    }

    fun runSpaceWeatherCheckNow() {
        workScheduler.triggerImmediateSpaceWeatherCheck()
        transientState.update {
            it.copy(feedbackMessage = "WorkManager space-weather check triggered.")
        }
    }

    fun triggerExpeditionSync() {
        if (!uiState.value.session.isAuthenticated) {
            transientState.update {
                it.copy(feedbackMessage = "Sign in to sync expeditions.")
            }
            return
        }
        workScheduler.scheduleExpeditionSync()
        transientState.update {
            it.copy(feedbackMessage = "Background expedition sync scheduled.")
        }
    }

    fun clearFeedback() {
        transientState.update { it.copy(feedbackMessage = null) }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val expeditionRepository: ExpeditionRepository,
        private val preferencesStore: UserPreferencesStore,
        private val workScheduler: WorkScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileViewModel(
                authRepository = authRepository,
                expeditionRepository = expeditionRepository,
                preferencesStore = preferencesStore,
                workScheduler = workScheduler
            ) as T
        }
    }
}
