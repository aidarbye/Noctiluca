package com.noctiluca.app.domain.model

data class DarkSkySite(
    val id: String,
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val bortleClass: Int,
    val elevationMeters: Int,
    val description: String,
    val addedByHandle: String,
    val createdAt: String,
    val reportCount: Int,
    val isFavorite: Boolean,
    val lastCloudCover: Int?,
    val lastVisibilityKm: Double?,
    val lastTempC: Double?,
    val lastWindKmh: Double?,
    val lastSunset: String?,
    val lastForecastFetchedAt: Long?
) {
    val bortleLabel: String
        get() = when (bortleClass) {
            1 -> "Excellent Dark Sky"
            2 -> "Truly Dark Site"
            3 -> "Rural Sky"
            4 -> "Rural/Suburban"
            5 -> "Suburban Sky"
            6 -> "Bright Suburban"
            7 -> "Suburban/Urban"
            8 -> "City Sky"
            else -> "Inner-City Sky"
        }

    val observingScore: Int?
        get() {
            val cloud = lastCloudCover ?: return null
            val bortlePenalty = (bortleClass - 1) * 7
            val cloudPenalty = (cloud * 0.65).toInt()
            return (100 - bortlePenalty - cloudPenalty).coerceIn(5, 100)
        }
}

data class HourlySkySlot(
    val timeLabel: String,
    val cloudCoverPercent: Int,
    val temperatureC: Double,
    val visibilityKm: Double
)

data class SkyForecast(
    val siteId: String,
    val currentCloudCover: Int,
    val currentTempC: Double,
    val currentWindKmh: Double,
    val currentVisibilityKm: Double,
    val sunsetTime: String,
    val sunriseTime: String,
    val hourlySlots: List<HourlySkySlot>,
    val fetchedAt: Long
)

data class SkyReport(
    val id: String,
    val siteId: String,
    val authorHandle: String,
    val observedBortle: Int,
    val transparencyRating: Int,
    val seeingRating: Int,
    val notes: String,
    val createdAt: String
)
