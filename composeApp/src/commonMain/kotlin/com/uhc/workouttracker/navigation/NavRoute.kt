package com.uhc.workouttracker.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed class NavRoute {
    @Serializable
    data object AuthenticationDestination: NavRoute()
    @Serializable
    data object WorkoutListDestination: NavRoute()
    @Serializable
    data object MuscleGroupsDestination: NavRoute()
    @Serializable
    data object GymsDestination: NavRoute()
    @Serializable
    data class AddExerciseDestination(
        val exerciseId: Long? = null,
        val muscleGroupId: Long? = null
    ): NavRoute()
    @Serializable
    data class ExerciseProgressionGraphDestination(val exerciseId: Long, val exerciseName: String): NavRoute()
    @Serializable
    data class ProgressionReadinessDestination(
        val exerciseId: Long,
        val exerciseName: String
    ) : NavRoute()
}