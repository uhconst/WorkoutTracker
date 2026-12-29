package com.uhc.workouttracker.workout.data.remote

import com.uhc.workouttracker.workout.domain.model.ProgressionReadiness

/** Thrown when the server understood the request and refused it; retrying will not help. */
class RemoteRejectedException(cause: Throwable) : Exception(cause)

interface ExerciseProgressionRemoteDataSource {
    /** Id of the signed-in user, or null when signed out. */
    fun currentUserId(): String?

    /**
     * Upserts the readiness. Throws [RemoteRejectedException] for permanent (4xx) refusals;
     * any other exception means a transient failure (offline, timeout, 5xx...).
     */
    suspend fun upsert(userId: String, exerciseId: Long, readiness: ProgressionReadiness)
}
