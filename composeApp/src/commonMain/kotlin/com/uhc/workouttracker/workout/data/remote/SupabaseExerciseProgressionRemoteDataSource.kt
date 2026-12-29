package com.uhc.workouttracker.workout.data.remote

import com.uhc.workouttracker.workout.domain.model.ProgressionReadiness
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class SupabaseExerciseProgressionRemoteDataSource(
    private val client: SupabaseClient
) : ExerciseProgressionRemoteDataSource {

    override fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    override suspend fun upsert(userId: String, exerciseId: Long, readiness: ProgressionReadiness) {
        try {
            client.from("exercise_progression").upsert(
                ExerciseProgressionDto(userId = userId, exerciseId = exerciseId, readiness = readiness.name)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: RestException) {
            // 401 (token refresh), 408 and 429 are worth retrying; other 4xx are final.
            val status = e.statusCode
            if (status in 400..499 && status != 401 && status != 408 && status != 429) {
                throw RemoteRejectedException(e)
            }
            throw e
        }
    }
}

@Serializable
private data class ExerciseProgressionDto(
    @SerialName("user_id") val userId: String,
    @SerialName("exercise_id") val exerciseId: Long,
    val readiness: String
)
