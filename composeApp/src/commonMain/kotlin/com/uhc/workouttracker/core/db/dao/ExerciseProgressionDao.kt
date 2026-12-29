package com.uhc.workouttracker.core.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.uhc.workouttracker.core.db.entity.ExerciseProgressionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseProgressionDao {
    @Query("SELECT * FROM exercise_progressions")
    fun observeAll(): Flow<List<ExerciseProgressionEntity>>

    @Query("SELECT * FROM exercise_progressions WHERE pending = 1")
    suspend fun getPending(): List<ExerciseProgressionEntity>

    /** Sets the user's choice and queues it for upload. Returns the number of rows touched (0 = no row yet). */
    @Query("UPDATE exercise_progressions SET readiness = :readiness, pending = 1 WHERE exercise_id = :exerciseId")
    suspend fun updateReadiness(exerciseId: Long, readiness: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: ExerciseProgressionEntity): Long

    /**
     * Records that [pushed] reached the server. The row stays pending if the user has
     * picked another value while the request was in flight.
     */
    @Query(
        "UPDATE exercise_progressions SET synced_readiness = :pushed, pending = (readiness != :pushed) " +
            "WHERE exercise_id = :exerciseId"
    )
    suspend fun markSynced(exerciseId: Long, pushed: String)

    /** Reverts a rejected change to the last server-confirmed value (only if the user hasn't changed it again). */
    @Query(
        "UPDATE exercise_progressions SET readiness = synced_readiness, pending = 0 " +
            "WHERE exercise_id = :exerciseId AND synced_readiness IS NOT NULL AND readiness = :rejected"
    )
    suspend fun revertToSynced(exerciseId: Long, rejected: String)

    /** A rejected change on a row the server never confirmed: drop it so the default (ON_TRACK) applies. */
    @Query(
        "DELETE FROM exercise_progressions " +
            "WHERE exercise_id = :exerciseId AND synced_readiness IS NULL AND readiness = :rejected"
    )
    suspend fun deleteUnsynced(exerciseId: Long, rejected: String)

    @Query("DELETE FROM exercise_progressions WHERE exercise_id = :exerciseId")
    suspend fun deleteByExerciseId(exerciseId: Long)

    @Query("DELETE FROM exercise_progressions")
    suspend fun deleteAll()
}
