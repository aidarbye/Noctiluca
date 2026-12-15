package com.noctiluca.app.domain.model

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(
        val message: String,
        val statusCode: Int? = null,
        val isAuthError: Boolean = false,
        val isNetworkError: Boolean = false
    ) : AppResult<Nothing>
}
