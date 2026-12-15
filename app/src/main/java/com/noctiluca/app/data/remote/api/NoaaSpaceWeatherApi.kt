package com.noctiluca.app.data.remote.api

import com.noctiluca.app.data.remote.dto.NoaaAlertDto
import com.noctiluca.app.data.remote.dto.NoaaKpReadingDto
import retrofit2.http.GET

interface NoaaSpaceWeatherApi {
    @GET("products/noaa-planetary-k-index.json")
    suspend fun getPlanetaryKIndex(): List<NoaaKpReadingDto>

    @GET("products/alerts.json")
    suspend fun getSpaceWeatherAlerts(): List<NoaaAlertDto>
}
