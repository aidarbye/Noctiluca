package com.noctiluca.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.noctiluca.app.NoctilucaApplication
import com.noctiluca.app.domain.model.AppResult
import kotlinx.coroutines.flow.first
import java.util.Locale

class SpaceWeatherSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_MANUAL_TRIGGER = "manual_trigger"
        private const val MAX_RETRY_ATTEMPTS = 3
    }

    override suspend fun doWork(): Result {
        val container = (applicationContext as NoctilucaApplication).container
        val manualTrigger = inputData.getBoolean(KEY_MANUAL_TRIGGER, false)
        val result = container.spaceWeatherRepository.refreshSpaceWeather(force = true)

        return when (result) {
            is AppResult.Success -> {
                val readings = result.data.ifEmpty {
                    container.spaceWeatherRepository.observeKpReadings().first()
                }
                val latest = readings.lastOrNull()
                val settings = container.preferencesStore.settingsFlow.first()
                val now = System.currentTimeMillis()

                if (latest != null) {
                    val kpFormatted = String.format(Locale.US, "%.1f", latest.kpValue)
                    val thresholdFormatted = String.format(Locale.US, "%.1f", settings.kpAlertThreshold)
                    val crossedThreshold = latest.kpValue >= settings.kpAlertThreshold
                    val lastTag = container.preferencesStore.getLastNotifiedKpTag()

                    if (crossedThreshold && (manualTrigger || lastTag != latest.timeTag)) {
                        container.notificationHelper.showSpaceWeatherAlert(
                            title = "Aurora Alert: Kp $kpFormatted (${latest.stormScale})",
                            body = "Geomagnetic index crossed your Kp $thresholdFormatted threshold. ${latest.auroraLatitudeHint}."
                        )
                        container.preferencesStore.setLastNotifiedKpTag(latest.timeTag)
                    } else if (manualTrigger) {
                        container.notificationHelper.showSpaceWeatherAlert(
                            title = "Space Weather Check: Kp $kpFormatted (${latest.stormScale})",
                            body = "Cached ${readings.size} NOAA readings. Alert threshold is Kp $thresholdFormatted."
                        )
                    }
                    container.preferencesStore.recordBackgroundRun(
                        timestamp = now,
                        summary = "Kp $kpFormatted (${latest.stormScale}) synced via WorkManager"
                    )
                } else {
                    container.preferencesStore.recordBackgroundRun(
                        timestamp = now,
                        summary = "Background sync completed with empty feed"
                    )
                }
                Result.success()
            }
            is AppResult.Error -> {
                if (result.isNetworkError && runAttemptCount < MAX_RETRY_ATTEMPTS) {
                    Result.retry()
                } else {
                    container.preferencesStore.recordBackgroundRun(
                        timestamp = System.currentTimeMillis(),
                        summary = "Background check failed: ${result.message}"
                    )
                    Result.failure()
                }
            }
        }
    }
}
