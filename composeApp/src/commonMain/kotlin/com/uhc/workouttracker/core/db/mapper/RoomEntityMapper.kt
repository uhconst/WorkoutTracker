package com.uhc.workouttracker.core.db.mapper

import com.uhc.workouttracker.core.db.entity.ExerciseEntity
import com.uhc.workouttracker.core.db.entity.ExerciseGymEntity
import com.uhc.workouttracker.core.db.entity.GymEntity
import com.uhc.workouttracker.core.db.entity.MuscleGroupEntity
import com.uhc.workouttracker.core.db.entity.WeightLogEntity
import com.uhc.workouttracker.core.db.relation.ExerciseWithWeightLogs
import com.uhc.workouttracker.gym.domain.model.Gym
import com.uhc.workouttracker.muscle.domain.model.MuscleGroup
import com.uhc.workouttracker.workout.domain.model.Exercise
import com.uhc.workouttracker.workout.domain.model.MuscleWithExercises
import com.uhc.workouttracker.workout.domain.model.WeightLog

fun MuscleGroupEntity.toDomain(): MuscleGroup = MuscleGroup(id = id, name = name)

fun MuscleGroup.toEntity(): MuscleGroupEntity = MuscleGroupEntity(id = id, name = name)

fun WeightLogEntity.toDomain(): WeightLog = WeightLog(id = id, weight = weight, exerciseId = exerciseId, date = date)

fun ExerciseWithWeightLogs.toDomain(): Exercise = Exercise(
    id = exercise.id,
    name = exercise.name,
    description = exercise.description,
    muscleGroupId = exercise.muscleGroupId,
    weightLogs = weightLogs.sortedBy { it.date }.map { it.toDomain() },
    gymIds = gyms.map { it.gymId }.sorted()
)

fun MuscleWithExercises.toMuscleGroupEntity(): MuscleGroupEntity =
    MuscleGroupEntity(id = id, name = muscleName)

fun MuscleWithExercises.toExerciseEntities(): List<ExerciseEntity> =
    exercises.map { exercise ->
        ExerciseEntity(
            id = exercise.id,
            name = exercise.name,
            description = exercise.description,
            muscleGroupId = id
        )
    }

fun MuscleWithExercises.toWeightLogEntities(): List<WeightLogEntity> =
    exercises.flatMap { exercise ->
        exercise.weightLogs.map { log ->
            WeightLogEntity(id = log.id, weight = log.weight, exerciseId = exercise.id, date = log.date)
        }
    }


fun GymEntity.toDomain(): Gym = Gym(id = id, name = name)

fun Gym.toEntity(): GymEntity = GymEntity(id = id, name = name)

fun MuscleWithExercises.toExerciseGymEntities(): List<ExerciseGymEntity> =
    exercises.flatMap { exercise -> exercise.gymIds.map { ExerciseGymEntity(exerciseId = exercise.id, gymId = it) } }
