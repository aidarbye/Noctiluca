package com.noctiluca.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpenMeteoResponseDto(
    @SerialName("latitude") val latitude: Double = 0.0,
    @SerialName("longitude") val longitude: Double = 0.0,
    @SerialName("timezone") val timezone: String = "UTC",
    @SerialName("current") val current: OpenMeteoCurrentDto? = null,
    @SerialName("hourly") val hourly: OpenMeteoHourlyDto? = null,
    @SerialName("daily") val daily: OpenMeteoDailyDto? = null
)

@Serializable
data class OpenMeteoCurrentDto(
    @SerialName("time") val time: String = "",
    @SerialName("temperature_2m") val temperature2m: Double = 0.0,
    @SerialName("cloud_cover") val cloudCover: Int = 0,
    @SerialName("wind_speed_10m") val windSpeed10m: Double = 0.0,
    @SerialName("visibility") val visibility: Double = 10000.0
)

@Serializable
data class OpenMeteoHourlyDto(
    @SerialName("time") val time: List<String> = emptyList(),
    @SerialName("cloud_cover") val cloudCover: List<Int> = emptyList(),
    @SerialName("temperature_2m") val temperature2m: List<Double> = emptyList(),
    @SerialName("visibility") val visibility: List<Double> = emptyList()
)

@Serializable
data class OpenMeteoDailyDto(
    @SerialName("sunrise") val sunrise: List<String> = emptyList(),
    @SerialName("sunset") val sunset: List<String> = emptyList()
)
