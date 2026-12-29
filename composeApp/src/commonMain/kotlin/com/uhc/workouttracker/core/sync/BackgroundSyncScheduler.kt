package com.uhc.workouttracker.core.sync

/**
 * Asks the OS to run [ProgressionSyncer.flush] later, once the device is online,
 * even if the app process is gone. Platforms without such a facility use a no-op.
 */
interface BackgroundSyncScheduler {
    fun scheduleProgressionSync()
}

object NoOpBackgroundSyncScheduler : BackgroundSyncScheduler {
    override fun scheduleProgressionSync() = Unit
}
