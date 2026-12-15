package com.noctiluca.app.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noctiluca.app.data.repository.AuthRepository
import com.noctiluca.app.data.repository.ExpeditionRepository
import com.noctiluca.app.domain.model.AppResult
import com.noctiluca.app.worker.WorkScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    SIGN_UP
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val email: String = "",
    val password: String = "",
    val displayName: String = "",
    val observatoryHandle: String = "",
    val homeBortle: Int = 4,
    val primaryOptics: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val displayNameError: String? = null,
    val handleError: String? = null,
    val serverError: String? = null,
    val isLoading: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val expeditionRepository: ExpeditionRepository,
    private val workScheduler: WorkScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val handleRegex = Regex("^[A-Za-z0-9_.-]{3,24}$")

    fun setMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                serverError = null,
                emailError = null,
                passwordError = null,
                displayNameError = null,
                handleError = null
            )
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, serverError = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, serverError = null) }
    }

    fun onDisplayNameChange(value: String) {
        _uiState.update { it.copy(displayName = value, displayNameError = null, serverError = null) }
    }

    fun onHandleChange(value: String) {
        _uiState.update { it.copy(observatoryHandle = value, handleError = null, serverError = null) }
    }

    fun onHomeBortleChange(value: Int) {
        _uiState.update { it.copy(homeBortle = value.coerceIn(1, 9)) }
    }

    fun onPrimaryOpticsChange(value: String) {
        _uiState.update { it.copy(primaryOptics = value) }
    }

    fun submit(onAuthenticated: () -> Unit) {
        val current = _uiState.value
        val emailErr = if (!emailRegex.matches(current.email.trim())) {
            "Enter a valid email address"
        } else {
            null
        }
        val passwordErr = if (current.password.length < 6) {
            "Password must be at least 6 characters"
        } else {
            null
        }
        val nameErr = if (current.mode == AuthMode.SIGN_UP && current.displayName.trim().length < 2) {
            "Display name must be at least 2 characters"
        } else {
            null
        }
        val cleanHandle = current.observatoryHandle.trim().removePrefix("@")
        val handleErr = if (current.mode == AuthMode.SIGN_UP && !handleRegex.matches(cleanHandle)) {
            "Handle must be 3–24 letters, digits, _, . or -"
        } else {
            null
        }

        if (emailErr != null || passwordErr != null || nameErr != null || handleErr != null) {
            _uiState.update {
                it.copy(
                    emailError = emailErr,
                    passwordError = passwordErr,
                    displayNameError = nameErr,
                    handleError = handleErr
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, serverError = null) }
            val result = if (current.mode == AuthMode.SIGN_IN) {
                authRepository.login(current.email, current.password)
            } else {
                authRepository.register(
                    email = current.email,
                    password = current.password,
                    displayName = current.displayName,
                    observatoryHandle = cleanHandle,
                    homeBortle = current.homeBortle,
                    primaryOptics = current.primaryOptics
                )
            }
            when (result) {
                is AppResult.Success -> {
                    runCatching { expeditionRepository.syncWithCloud() }
                    workScheduler.scheduleExpeditionSync()
                    _uiState.update { it.copy(isLoading = false) }
                    onAuthenticated()
                }
                is AppResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, serverError = result.message)
                    }
                }
            }
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val expeditionRepository: ExpeditionRepository,
        private val workScheduler: WorkScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository, expeditionRepository, workScheduler) as T
        }
    }
}
