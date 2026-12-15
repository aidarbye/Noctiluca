package com.noctiluca.app.domain.model

enum class AlertSeverity {
    INFO,
    WATCH,
    WARNING,
    STORM
}

data class KpReading(
    val timeTag: String,
    val kpValue: Double,
    val aRunning: Int,
    val stationCount: Int,
    val fetchedAt: Long
) {
    val stormScale: String
        get() = when {
            kpValue >= 9.0 -> "G5 Extreme"
            kpValue >= 8.0 -> "G4 Severe"
            kpValue >= 7.0 -> "G3 Strong"
            kpValue >= 6.0 -> "G2 Moderate"
            kpValue >= 5.0 -> "G1 Minor Storm"
            kpValue >= 4.0 -> "Active"
            else -> "Quiet"
        }

    val auroraLatitudeHint: String
        get() = when {
            kpValue >= 7.0 -> "Visible down to ~45° geomagnetic latitude"
            kpValue >= 5.0 -> "Visible down to ~52° geomagnetic latitude"
            kpValue >= 4.0 -> "Visible near ~58° geomagnetic latitude"
            else -> "Confined to high polar latitudes (>64°)"
        }
}

data class SpaceAlert(
    val id: String,
    val productId: String,
    val issuedAt: String,
    val title: String,
    val summary: String,
    val severity: AlertSeverity,
    val fetchedAt: Long
)
