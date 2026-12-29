package com.uhc.workouttracker.workout.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExerciseDto(
    val id: Long,
    val name: String,
    val description: String? = null,
    @SerialName("muscle_groups_id")
    val muscleGroupsId: Long? = null,
    @SerialName("weight_logs")
    val weightLogs: List<WeightLogDto>? = null,
    @SerialName("exercise_gyms")
    val exerciseGyms: List<ExerciseGymDto>? = null
)

@Serializable
data class ExerciseGymDto(
    @SerialName("gym_id")
    val gymId: Long
)
