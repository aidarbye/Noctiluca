package com.noctiluca.app.domain.model

enum class UserRole {
    GUEST,
    AUTHENTICATED
}

data class UserProfile(
    val id: String,
    val email: String,
    val displayName: String,
    val observatoryHandle: String,
    val homeBortle: Int,
    val primaryOptics: String,
    val bio: String,
    val joinedAt: String,
    val expeditionCount: Int,
    val observationCount: Int,
    val contributedSitesCount: Int,
    val reportsCount: Int
)

data class AuthSession(
    val role: UserRole,
    val token: String?,
    val profile: UserProfile?
) {
    val isAuthenticated: Boolean
        get() = role == UserRole.AUTHENTICATED && !token.isNullOrBlank()
}
