package com.uhc.workouttracker.core.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.koin.core.context.GlobalContext
import java.util.concurrent.TimeUnit

class AndroidBackgroundSyncScheduler(private val context: Context) : BackgroundSyncScheduler {
    override fun scheduleProgressionSync() {
        val request = OneTimeWorkRequestBuilder<ProgressionSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        // The worker flushes everything pending, so one queued job is enough.
        WorkManager.getInstance(context)
            .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    private companion object {
        const val WORK_NAME = "progression_sync"
    }
}

class ProgressionSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val syncer = GlobalContext.get().get<ProgressionSyncer>()
        return when (runCatching { syncer.flush() }.getOrDefault(FlushResult.RETRY)) {
            FlushResult.DONE -> Result.success()
            FlushResult.RETRY -> Result.retry()
        }
    }
}
