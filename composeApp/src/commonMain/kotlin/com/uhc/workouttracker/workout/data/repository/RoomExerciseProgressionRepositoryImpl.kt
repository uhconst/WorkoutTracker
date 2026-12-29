package com.uhc.workouttracker.workout.data.repository

import com.uhc.workouttracker.core.sync.ProgressionSyncer
import com.uhc.workouttracker.workout.data.local.ExerciseProgressionLocalDataSource
import com.uhc.workouttracker.workout.domain.model.ProgressionReadiness
import com.uhc.workouttracker.workout.domain.repository.ExerciseProgressionRepository
import kotlinx.coroutines.flow.Flow

/**
 * Offline-first: writes only touch Room and return immediately. The upload runs in the
 * background through [ProgressionSyncer], which retries when offline and reverts the
 * local value (with a message) if the server rejects it.
 */
class RoomExerciseProgressionRepositoryImpl(
    private val local: ExerciseProgressionLocalDataSource,
    private val syncer: ProgressionSyncer
) : ExerciseProgressionRepository {

    override fun observeAll(): Flow<Map<Long, ProgressionReadiness>> = local.observeAll()

    override suspend fun update(exerciseId: Long, readiness: ProgressionReadiness) {
        local.setReadiness(exerciseId, readiness)
        syncer.requestSync()
    }

    override suspend fun reset(exerciseId: Long) {
        update(exerciseId, ProgressionReadiness.ON_TRACK)
    }
}
