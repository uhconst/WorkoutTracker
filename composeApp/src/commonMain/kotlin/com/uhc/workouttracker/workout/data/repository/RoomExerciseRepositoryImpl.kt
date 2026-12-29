package com.uhc.workouttracker.workout.data.repository

import com.uhc.workouttracker.core.sync.SyncManager
import com.uhc.workouttracker.workout.data.dto.WeightLogDto
import com.uhc.workouttracker.workout.data.local.ExerciseLocalDataSource
import com.uhc.workouttracker.workout.domain.model.Exercise
import com.uhc.workouttracker.workout.domain.model.MuscleWithExercises
import com.uhc.workouttracker.workout.domain.repository.ExerciseRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.put

class RoomExerciseRepositoryImpl(
    private val client: SupabaseClient,
    private val local: ExerciseLocalDataSource,
    private val syncManager: SyncManager
) : ExerciseRepository {

    override fun observeExercisesGroupedByMuscle(gymId: Long): Flow<List<MuscleWithExercises>> =
        local.observeGroupedByMuscle(gymId)

    override suspend fun getExercisesGroupedByMuscle(): List<MuscleWithExercises> {
        syncManager.syncExercises()
        return emptyList()
    }

    override suspend fun getExerciseById(id: Long): Exercise? =
        local.getById(id)

    override suspend fun saveExercise(
        name: String,
        muscleGroupId: Long,
        weight: Double,
        gymIds: List<Long>,
        shared: Boolean
    ) {
        createInGyms(name, muscleGroupId, weight, gymIds, shared)
        syncManager.syncExercises()
    }

    override suspend fun updateExercise(id: Long, name: String, muscleGroupId: Long, weight: Double) {
        val exercise = RoomExerciseUpsertDto(id = id, name = name, muscleGroupsId = muscleGroupId)
        val updated = client.from("exercises")
            .upsert(exercise) { select() }
            .decodeSingle<RoomUpsertedExerciseDto>()

        updated.id?.let {
            client.from("weight_logs").insert(WeightLogDto(weight = weight.toFloat(), exerciseId = it))
        }
        syncManager.syncExercises()
    }

    override suspend fun linkExerciseToGyms(exerciseId: Long, gymIds: List<Long>) {
        if (gymIds.isEmpty()) return
        client.from("exercise_gyms").upsert(gymIds.map { ExerciseGymLinkDto(exerciseId = exerciseId, gymId = it) }) {
            onConflict = "exercise_id,gym_id"
            ignoreDuplicates = true
        }
        syncManager.syncExercises()
    }

    override suspend fun unlinkExerciseFromGyms(exerciseId: Long, gymIds: List<Long>) {
        if (gymIds.isEmpty()) return
        val remaining = local.getById(exerciseId)?.gymIds.orEmpty() - gymIds.toSet()
        check(remaining.isNotEmpty()) { "An exercise must stay available in at least one gym" }
        client.from("exercise_gyms").delete {
            filter {
                eq("exercise_id", exerciseId)
                isIn("gym_id", gymIds)
            }
        }
        syncManager.syncExercises()
    }

    override suspend fun copyExerciseToGyms(exerciseId: Long, gymIds: List<Long>) {
        if (gymIds.isEmpty()) return
        val source = checkNotNull(local.getById(exerciseId)) { "Exercise not found" }
        val muscleGroupId = checkNotNull(source.muscleGroupId) { "Exercise has no muscle group" }
        val weight = source.weightLogs.lastOrNull()?.weight?.toDouble() ?: 0.0
        createInGyms(source.name, muscleGroupId, weight, gymIds, shared = false)
        syncManager.syncExercises()
    }

    private suspend fun createInGyms(
        name: String,
        muscleGroupId: Long,
        weight: Double,
        gymIds: List<Long>,
        shared: Boolean
    ) {
        client.postgrest.rpc(
            "create_exercise",
            buildJsonObject {
                put("p_name", name)
                put("p_muscle_group_id", muscleGroupId)
                put("p_weight", weight)
                put("p_gym_ids", buildJsonArray { gymIds.forEach { add(JsonPrimitive(it)) } })
                put("p_shared", shared)
            }
        )
    }

    override suspend fun deleteExercise(id: Long) {
        client.from("exercises").delete { filter { eq("id", id) } }
        local.deleteById(id)
    }
}

@Serializable
private data class ExerciseGymLinkDto(
    @SerialName("exercise_id") val exerciseId: Long,
    @SerialName("gym_id") val gymId: Long
)

@Serializable
private data class RoomExerciseUpsertDto(
    val id: Long,
    val name: String,
    val description: String? = null,
    @SerialName("muscle_groups_id")
    val muscleGroupsId: Long? = null
)

@Serializable
private data class RoomUpsertedExerciseDto(val id: Long? = null)
