package com.noctiluca.app.data.repository

import com.noctiluca.app.data.local.preferences.UserPreferencesStore
import com.noctiluca.app.data.mapper.toDomain
import com.noctiluca.app.data.remote.NetworkErrorMapper
import com.noctiluca.app.data.remote.TokenProvider
import com.noctiluca.app.data.remote.api.NoctilucaBackendApi
import com.noctiluca.app.data.remote.dto.LoginRequestDto
import com.noctiluca.app.data.remote.dto.RegisterRequestDto
import com.noctiluca.app.data.remote.dto.UpdateProfileRequestDto
import com.noctiluca.app.domain.model.AppResult
import com.noctiluca.app.domain.model.AuthSession
import com.noctiluca.app.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach
import java.util.concurrent.atomic.AtomicBoolean

class AuthRepository(
    private val backendApi: NoctilucaBackendApi,
    private val preferencesStore: UserPreferencesStore,
    private val tokenProvider: TokenProvider
) {
    private val startupSynced = AtomicBoolean(false)

    val sessionFlow: Flow<AuthSession> = preferencesStore.sessionFlow.onEach { session ->
        tokenProvider.setToken(session.token)
    }

    suspend fun initializeSession(): AuthSession {
        val session = preferencesStore.getSessionSnapshot()
        tokenProvider.setToken(session.token)
        return session
    }

    suspend fun ensureSessionRestoredOnce() {
        val session = initializeSession()
        if (session.isAuthenticated && startupSynced.compareAndSet(false, true)) {
            refreshProfile()
        }
    }

    suspend fun register(
        email: String,
        password: String,
        displayName: String,
        observatoryHandle: String,
        homeBortle: Int,
        primaryOptics: String
    ): AppResult<UserProfile> {
        return try {
            val response = backendApi.register(
                RegisterRequestDto(
                    email = email.trim(),
                    password = password,
                    displayName = displayName.trim(),
                    observatoryHandle = observatoryHandle.trim().removePrefix("@"),
                    homeBortle = homeBortle,
                    primaryOptics = primaryOptics.trim()
                )
            )
            val profile = response.user.toDomain()
            tokenProvider.setToken(response.token)
            preferencesStore.saveSession(response.token, profile)
            AppResult.Success(profile)
        } catch (t: Throwable) {
            NetworkErrorMapper.toError(t)
        }
    }

    suspend fun login(email: String, password: String): AppResult<UserProfile> {
        return try {
            val response = backendApi.login(
                LoginRequestDto(
                    email = email.trim(),
                    password = password
                )
            )
            val profile = response.user.toDomain()
            tokenProvider.setToken(response.token)
            preferencesStore.saveSession(response.token, profile)
            AppResult.Success(profile)
        } catch (t: Throwable) {
            NetworkErrorMapper.toError(t)
        }
    }

    suspend fun logout(): AppResult<Unit> {
        runCatching { backendApi.logout() }
        tokenProvider.setToken(null)
        preferencesStore.clearSession()
        return AppResult.Success(Unit)
    }

    suspend fun refreshProfile(): AppResult<UserProfile> {
        val current = preferencesStore.getSessionSnapshot()
        if (!current.isAuthenticated) {
            return AppResult.Error(
                message = "Sign in to view your observatory profile.",
                statusCode = 401,
                isAuthError = true
            )
        }
        tokenProvider.setToken(current.token)
        return try {
            val remote = backendApi.getCurrentUser().toDomain()
            preferencesStore.updateProfile(remote)
            AppResult.Success(remote)
        } catch (t: Throwable) {
            val error = NetworkErrorMapper.toError(t)
            if (error.statusCode == 401) {
                tokenProvider.setToken(null)
                preferencesStore.clearSession()
            }
            error
        }
    }

    suspend fun updateProfile(
        displayName: String,
        observatoryHandle: String,
        homeBortle: Int,
        primaryOptics: String,
        bio: String
    ): AppResult<UserProfile> {
        return try {
            val updated = backendApi.updateProfile(
                UpdateProfileRequestDto(
                    displayName = displayName.trim(),
                    observatoryHandle = observatoryHandle.trim().removePrefix("@"),
                    homeBortle = homeBortle,
                    primaryOptics = primaryOptics.trim(),
                    bio = bio.trim()
                )
            ).toDomain()
            preferencesStore.updateProfile(updated)
            AppResult.Success(updated)
        } catch (t: Throwable) {
            val error = NetworkErrorMapper.toError(t)
            if (error.statusCode == 401) {
                tokenProvider.setToken(null)
                preferencesStore.clearSession()
            }
            error
        }
    }
}
