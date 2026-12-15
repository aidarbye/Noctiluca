package com.noctiluca.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.noctiluca.app.NoctilucaApplication
import com.noctiluca.app.domain.model.AppResult

class ExpeditionSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        private const val MAX_RETRY_ATTEMPTS = 3
    }

    override suspend fun doWork(): Result {
        val container = (applicationContext as NoctilucaApplication).container
        val session = container.authRepository.initializeSession()
        if (!session.isAuthenticated) {
            return Result.success()
        }

        return when (val result = container.expeditionRepository.syncWithCloud()) {
            is AppResult.Success -> {
                val summary = result.data
                if (summary.totalChanges > 0) {
                    container.notificationHelper.showExpeditionSyncNotification(
                        title = "Field Log Synced",
                        body = "Uploaded ${summary.uploadedCount}, pulled ${summary.pulledCount}, removed ${summary.deletedCount} expedition records."
                    )
                }
                Result.success()
            }
            is AppResult.Error -> {
                if (result.isNetworkError && runAttemptCount < MAX_RETRY_ATTEMPTS) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            }
        }
    }
}
