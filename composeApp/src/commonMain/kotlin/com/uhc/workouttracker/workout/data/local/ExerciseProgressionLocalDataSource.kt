package com.uhc.workouttracker.workout.data.local

import com.uhc.workouttracker.workout.domain.model.ProgressionReadiness
import kotlinx.coroutines.flow.Flow

/** A readiness change that still has to be uploaded. */
data class PendingProgression(val exerciseId: Long, val readiness: ProgressionReadiness)

interface ExerciseProgressionLocalDataSource {
    fun observeAll(): Flow<Map<Long, ProgressionReadiness>>

    /** Saves the user's choice locally and queues it for upload. */
    suspend fun setReadiness(exerciseId: Long, readiness: ProgressionReadiness)

    suspend fun getPending(): List<PendingProgression>

    /** The server accepted [readiness]; clears the pending flag unless the user changed it again meanwhile. */
    suspend fun markSynced(exerciseId: Long, readiness: ProgressionReadiness)

    /** The server rejected [readiness]; restores the last confirmed value. */
    suspend fun rollback(exerciseId: Long, rejected: ProgressionReadiness)

    suspend fun clear()
}
