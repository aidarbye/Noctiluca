package com.noctiluca.app.data.remote

import com.noctiluca.app.data.remote.dto.ApiErrorDto
import com.noctiluca.app.domain.model.AppResult
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

object NetworkErrorMapper {
    private val json = Json { ignoreUnknownKeys = true }

    fun toError(throwable: Throwable): AppResult.Error {
        return when (throwable) {
            is HttpException -> {
                val code = throwable.code()
                val rawBody = runCatching { throwable.response()?.errorBody()?.string() }.getOrNull()
                val parsedMessage = rawBody?.let { body ->
                    runCatching { json.decodeFromString<ApiErrorDto>(body).error }.getOrNull()
                }
                val message = parsedMessage ?: when (code) {
                    400 -> "Invalid request data"
                    401 -> "Authentication required or session expired"
                    403 -> "You do not have permission for this action"
                    404 -> "Requested resource was not found"
                    409 -> "This record already exists"
                    in 500..599 -> "Server is temporarily unavailable ($code)"
                    else -> "Request failed with HTTP $code"
                }
                AppResult.Error(
                    message = message,
                    statusCode = code,
                    isAuthError = code == 401 || code == 403,
                    isNetworkError = false
                )
            }
            is SocketTimeoutException -> AppResult.Error(
                message = "Connection timed out. Showing cached data if available.",
                isNetworkError = true
            )
            is IOException -> AppResult.Error(
                message = "No network connection or server unreachable.",
                isNetworkError = true
            )
            is SerializationException -> AppResult.Error(
                message = "Unable to parse remote response."
            )
            else -> AppResult.Error(
                message = throwable.localizedMessage ?: "An unexpected error occurred."
            )
        }
    }
}
