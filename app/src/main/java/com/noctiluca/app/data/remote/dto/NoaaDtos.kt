package com.noctiluca.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NoaaKpReadingDto(
    @SerialName("time_tag") val timeTag: String,
    @SerialName("Kp") val kp: Double,
    @SerialName("a_running") val aRunning: Int = 0,
    @SerialName("station_count") val stationCount: Int = 0
)

@Serializable
data class NoaaAlertDto(
    @SerialName("product_id") val productId: String,
    @SerialName("issue_datetime") val issueDatetime: String,
    @SerialName("message") val message: String
)
