package com.uhc.workouttracker.workout.data.local

import com.uhc.workouttracker.gym.domain.model.Gym
import com.uhc.workouttracker.workout.domain.model.Exercise
import com.uhc.workouttracker.workout.domain.model.MuscleWithExercises
import kotlinx.coroutines.flow.Flow

interface ExerciseLocalDataSource {
    /** Every muscle group, each with the exercises available in [gymId]. */
    fun observeGroupedByMuscle(gymId: Long): Flow<List<MuscleWithExercises>>
    suspend fun getById(id: Long): Exercise?
    suspend fun deleteById(id: Long)
    suspend fun replaceAll(gyms: List<Gym>, groups: List<MuscleWithExercises>)
}
