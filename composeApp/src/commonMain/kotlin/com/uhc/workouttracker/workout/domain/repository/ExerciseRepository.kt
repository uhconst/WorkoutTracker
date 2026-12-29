package com.uhc.workouttracker.workout.domain.repository

import com.uhc.workouttracker.workout.domain.model.Exercise
import com.uhc.workouttracker.workout.domain.model.MuscleWithExercises
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {
    /** Every muscle group, each with the exercises available in [gymId]. */
    fun observeExercisesGroupedByMuscle(gymId: Long): Flow<List<MuscleWithExercises>>
    suspend fun getExercisesGroupedByMuscle(): List<MuscleWithExercises>
    suspend fun getExerciseById(id: Long): Exercise?

    /**
     * Creates the exercise in [gymIds]. [shared] = true makes one exercise available in all of them
     * (one shared weight); false creates an independent exercise per gym (separate weights).
     */
    suspend fun saveExercise(name: String, muscleGroupId: Long, weight: Double, gymIds: List<Long>, shared: Boolean)
    suspend fun updateExercise(id: Long, name: String, muscleGroupId: Long, weight: Double)
    suspend fun deleteExercise(id: Long)

    /** Makes an existing exercise (and its shared weight) available in more gyms. */
    suspend fun linkExerciseToGyms(exerciseId: Long, gymIds: List<Long>)

    /** Removes the exercise from some gyms; it must stay available in at least one. */
    suspend fun unlinkExerciseFromGyms(exerciseId: Long, gymIds: List<Long>)

    /** Creates an independent copy (own weight history, starting at the current weight) in each gym. */
    suspend fun copyExerciseToGyms(exerciseId: Long, gymIds: List<Long>)
}
