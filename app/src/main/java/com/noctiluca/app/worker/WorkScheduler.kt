package com.noctiluca.app.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class WorkScheduler(private val context: Context) {
    companion object {
        private const val PERIODIC_SPACE_WEATHER_WORK = "noctiluca_periodic_space_weather"
        private const val MANUAL_SPACE_WEATHER_WORK = "noctiluca_manual_space_weather"
        private const val EXPEDITION_SYNC_WORK = "noctiluca_expedition_sync"
    }

    fun schedulePeriodicSpaceWeather() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<SpaceWeatherSyncWorker>(3, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_SPACE_WEATHER_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun triggerImmediateSpaceWeatherCheck() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<SpaceWeatherSyncWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(SpaceWeatherSyncWorker.KEY_MANUAL_TRIGGER to true))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            MANUAL_SPACE_WEATHER_WORK,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun scheduleExpeditionSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<ExpeditionSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            EXPEDITION_SYNC_WORK,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
