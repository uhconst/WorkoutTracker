package com.uhc.workouttracker.core.sync

import com.uhc.workouttracker.gym.data.dto.GymDto
import com.uhc.workouttracker.gym.data.dto.NewGymDto
import com.uhc.workouttracker.gym.domain.model.Gym
import com.uhc.workouttracker.muscle.data.dto.MuscleGroupDto
import com.uhc.workouttracker.muscle.data.local.MuscleGroupLocalDataSource
import com.uhc.workouttracker.muscle.data.mapper.toDomain
import com.uhc.workouttracker.workout.data.dto.MuscleWithExercisesDto
import com.uhc.workouttracker.workout.data.local.ExerciseLocalDataSource
import com.uhc.workouttracker.workout.data.mapper.toDomain
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.realtime.selectAsFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.min

@OptIn(SupabaseExperimental::class)
class ExerciseSyncManager(
    private val client: SupabaseClient,
    private val muscleGroupLocal: MuscleGroupLocalDataSource,
    private val exerciseLocal: ExerciseLocalDataSource,
    private val applicationScope: CoroutineScope
) : SyncManager {

    init {
        applicationScope.launch {
            var retryDelayMs = 5_000L
            while (isActive) {
                runCatching {
                    client.from("muscle_groups")
                        .selectAsFlow(MuscleGroupDto::id)
                        .collect { dtos ->
                            muscleGroupLocal.replaceAll(dtos.map { it.toDomain() })
                        }
                }.onSuccess {
                    retryDelayMs = 5_000L  // reset backoff after a clean disconnect
                }.onFailure {
                    delay(retryDelayMs)
                    retryDelayMs = min(retryDelayMs * 2, 60_000L)
                }
            }
        }
    }

    override suspend fun syncExercises() {
        val columns = Columns.raw(
            """
    id,
    name,
    exercises(
        id,
        name,
        weight_logs(
            id,
            created_at,
            weight
        ),
        exercise_gyms(
            gym_id
        )
    )
""".trimIndent()
        )
        val gyms = fetchGymsEnsuringDefault()
        val groups = client.from("muscle_groups")
            .select(columns = columns)
            .decodeList<MuscleWithExercisesDto>()
            .map { it.toDomain() }
        exerciseLocal.replaceAll(gyms, groups)
    }

    /** Every user needs at least one gym; accounts created after the gym migration get "Default" here. */
    private suspend fun fetchGymsEnsuringDefault(): List<Gym> {
        var gyms = client.from("gyms").select().decodeList<GymDto>()
        if (gyms.isEmpty()) {
            // A parallel device may create it first; the unique name index makes that harmless.
            runCatching { client.from("gyms").insert(NewGymDto(name = "Default")) }
            gyms = client.from("gyms").select().decodeList<GymDto>()
        }
        return gyms.sortedBy { it.id }.map { Gym(id = it.id, name = it.name) }
    }
}
