package com.noctiluca.app.domain.util

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt

enum class SensorPreset(
    val label: String,
    val cropFactor: Double,
    val defaultPixelPitchUm: Double
) {
    FULL_FRAME("Full Frame (35mm)", 1.0, 5.9),
    APS_C("APS-C (1.5x)", 1.5, 3.9),
    MICRO_FOUR_THIRDS("Micro 4/3 (2.0x)", 2.0, 3.7),
    ASTRO_DEDICATED("Cooled Astro (3.76µm)", 1.5, 3.76)
}

data class ExposureRecommendation(
    val rule500Seconds: Double,
    val npfStrictSeconds: Double,
    val npfRelaxedSeconds: Double,
    val suggestedIso: Int,
    val suggestedFramesFor30Min: Int
)

object ExposureCalculator {
    fun calculate(
        focalLengthMm: Double,
        apertureF: Double,
        pixelPitchUm: Double,
        cropFactor: Double,
        declinationDeg: Double
    ): ExposureRecommendation {
        val safeFocal = focalLengthMm.coerceIn(8.0, 1200.0)
        val safeAperture = apertureF.coerceIn(1.0, 16.0)
        val safePitch = pixelPitchUm.coerceIn(1.2, 12.0)
        val safeCrop = cropFactor.coerceIn(0.8, 3.0)
        val safeDeclination = declinationDeg.coerceIn(-85.0, 85.0)

        val rule500 = 500.0 / (safeFocal * safeCrop)
        val declCos = max(0.15, cos(Math.toRadians(safeDeclination)))
        val npfNumerator = (35.0 * safeAperture) + (30.0 * safePitch)
        val npfStrict = (npfNumerator / safeFocal) / declCos
        val npfRelaxed = npfStrict * 1.45

        val suggestedIso = when {
            safeAperture <= 2.0 -> 800
            safeAperture <= 3.5 -> 1600
            else -> 3200
        }

        val frames = max(1, (1800.0 / max(1.0, npfRelaxed)).roundToInt())

        return ExposureRecommendation(
            rule500Seconds = (rule500 * 10.0).roundToInt() / 10.0,
            npfStrictSeconds = (npfStrict * 10.0).roundToInt() / 10.0,
            npfRelaxedSeconds = (npfRelaxed * 10.0).roundToInt() / 10.0,
            suggestedIso = suggestedIso,
            suggestedFramesFor30Min = frames
        )
    }
}
