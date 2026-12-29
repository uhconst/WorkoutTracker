package com.uhc.workouttracker.workout.data.local

import com.uhc.workouttracker.core.db.dao.ExerciseProgressionDao
import com.uhc.workouttracker.core.db.entity.ExerciseProgressionEntity
import com.uhc.workouttracker.workout.domain.model.ProgressionReadiness
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomExerciseProgressionLocalDataSource(
    private val dao: ExerciseProgressionDao
) : ExerciseProgressionLocalDataSource {

    override fun observeAll(): Flow<Map<Long, ProgressionReadiness>> =
        dao.observeAll().map { list ->
            list.associate { it.exerciseId to it.readiness.toProgressionReadiness() }
        }

    override suspend fun setReadiness(exerciseId: Long, readiness: ProgressionReadiness) {
        // UPDATE first so an existing row keeps its synced_readiness; both statements are atomic on their own.
        if (dao.updateReadiness(exerciseId, readiness.name) == 0) {
            dao.insertIfAbsent(
                ExerciseProgressionEntity(
                    exerciseId = exerciseId,
                    readiness = readiness.name,
                    syncedReadiness = null,
                    pending = true
                )
            )
            // Lost an insert race with another writer: apply our value on top of their row.
            dao.updateReadiness(exerciseId, readiness.name)
        }
    }

    override suspend fun getPending(): List<PendingProgression> =
        dao.getPending().map { PendingProgression(it.exerciseId, it.readiness.toProgressionReadiness()) }

    override suspend fun markSynced(exerciseId: Long, readiness: ProgressionReadiness) {
        dao.markSynced(exerciseId, readiness.name)
    }

    override suspend fun rollback(exerciseId: Long, rejected: ProgressionReadiness) {
        dao.revertToSynced(exerciseId, rejected.name)
        dao.deleteUnsynced(exerciseId, rejected.name)
    }

    override suspend fun clear() {
        dao.deleteAll()
    }

    private fun String.toProgressionReadiness(): ProgressionReadiness =
        ProgressionReadiness.entries.firstOrNull { it.name == this } ?: ProgressionReadiness.ON_TRACK
}
