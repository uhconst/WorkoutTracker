package com.uhc.workouttracker.core.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.uhc.workouttracker.core.db.entity.ExerciseEntity
import com.uhc.workouttracker.core.db.entity.ExerciseGymEntity
import com.uhc.workouttracker.core.db.entity.GymEntity
import com.uhc.workouttracker.core.db.entity.MuscleGroupEntity
import com.uhc.workouttracker.core.db.entity.WeightLogEntity
import com.uhc.workouttracker.core.db.relation.ExerciseWithWeightLogs
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM muscle_groups ORDER BY name ASC")
    fun observeMuscleGroups(): Flow<List<MuscleGroupEntity>>

    /**
     * Exercises available in [gymId]. While no gym links exist at all (cache from before gyms
     * existed, not yet synced) every exercise is returned so the list is never blank.
     */
    @Transaction
    @Query(
        "SELECT * FROM exercises WHERE id IN (SELECT exercise_id FROM exercise_gyms WHERE gym_id = :gymId) " +
            "OR NOT EXISTS (SELECT 1 FROM exercise_gyms) ORDER BY id ASC"
    )
    fun observeByGym(gymId: Long): Flow<List<ExerciseWithWeightLogs>>

    @Transaction
    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getById(id: Long): ExerciseWithWeightLogs?

    @Upsert
    suspend fun upsertMuscleGroups(groups: List<MuscleGroupEntity>)

    @Upsert
    suspend fun upsertExercises(exercises: List<ExerciseEntity>)

    @Upsert
    suspend fun upsertWeightLogs(logs: List<WeightLogEntity>)

    @Upsert
    suspend fun upsertGyms(gyms: List<GymEntity>)

    @Upsert
    suspend fun upsertExerciseGyms(links: List<ExerciseGymEntity>)

    @Query("DELETE FROM exercises WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM weight_logs")
    suspend fun deleteAllWeightLogs()

    @Query("DELETE FROM exercise_gyms")
    suspend fun deleteAllExerciseGyms()

    @Query("DELETE FROM exercises")
    suspend fun deleteAllExercises()

    @Query("DELETE FROM muscle_groups")
    suspend fun deleteAllMuscleGroups()

    @Query("DELETE FROM gyms")
    suspend fun deleteAllGyms()

    @Transaction
    suspend fun replaceAll(
        gyms: List<GymEntity>,
        muscleGroups: List<MuscleGroupEntity>,
        exercises: List<ExerciseEntity>,
        weightLogs: List<WeightLogEntity>,
        exerciseGyms: List<ExerciseGymEntity>
    ) {
        deleteAllWeightLogs()
        deleteAllExerciseGyms()
        deleteAllExercises()
        deleteAllMuscleGroups()
        deleteAllGyms()
        upsertGyms(gyms)
        upsertMuscleGroups(muscleGroups)
        upsertExercises(exercises)
        upsertWeightLogs(weightLogs)
        upsertExerciseGyms(exerciseGyms)
    }
}
