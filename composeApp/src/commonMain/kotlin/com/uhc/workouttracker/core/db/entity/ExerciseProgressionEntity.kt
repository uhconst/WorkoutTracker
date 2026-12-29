package com.uhc.workouttracker.core.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Local readiness for an exercise, doubling as an outbox row for the remote copy.
 *
 * - [readiness] is what the UI shows (optimistic, always the user's latest choice).
 * - [syncedReadiness] is the last value the server confirmed; `null` means never confirmed.
 * - [pending] is true while [readiness] still has to be pushed to the server.
 */
@Entity(tableName = "exercise_progressions")
data class ExerciseProgressionEntity(
    @PrimaryKey @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    val readiness: String = "ON_TRACK",
    @ColumnInfo(name = "synced_readiness") val syncedReadiness: String? = null,
    val pending: Boolean = false
)
