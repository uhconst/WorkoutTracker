package com.uhc.workouttracker.workout.data.local

import com.uhc.workouttracker.core.db.dao.ExerciseDao
import com.uhc.workouttracker.core.db.mapper.toDomain
import com.uhc.workouttracker.core.db.mapper.toEntity
import com.uhc.workouttracker.core.db.mapper.toExerciseEntities
import com.uhc.workouttracker.core.db.mapper.toExerciseGymEntities
import com.uhc.workouttracker.core.db.mapper.toMuscleGroupEntity
import com.uhc.workouttracker.core.db.mapper.toWeightLogEntities
import com.uhc.workouttracker.gym.domain.model.Gym
import com.uhc.workouttracker.workout.domain.model.Exercise
import com.uhc.workouttracker.workout.domain.model.MuscleWithExercises
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class RoomExerciseLocalDataSource(
    private val dao: ExerciseDao
) : ExerciseLocalDataSource {

    override fun observeGroupedByMuscle(gymId: Long): Flow<List<MuscleWithExercises>> =
        combine(dao.observeMuscleGroups(), dao.observeByGym(gymId)) { muscles, exercises ->
            val byMuscle = exercises.map { it.toDomain() }.groupBy { it.muscleGroupId }
            muscles.map { muscle ->
                MuscleWithExercises(
                    id = muscle.id,
                    muscleName = muscle.name,
                    exercises = byMuscle[muscle.id].orEmpty()
                )
            }
        }

    override suspend fun getById(id: Long): Exercise? =
        dao.getById(id)?.toDomain()

    override suspend fun deleteById(id: Long) =
        dao.deleteById(id)

    override suspend fun replaceAll(gyms: List<Gym>, groups: List<MuscleWithExercises>) {
        dao.replaceAll(
            gyms = gyms.map { it.toEntity() },
            muscleGroups = groups.map { it.toMuscleGroupEntity() },
            exercises = groups.flatMap { it.toExerciseEntities() },
            weightLogs = groups.flatMap { it.toWeightLogEntities() },
            exerciseGyms = groups.flatMap { it.toExerciseGymEntities() }
        )
    }
}
