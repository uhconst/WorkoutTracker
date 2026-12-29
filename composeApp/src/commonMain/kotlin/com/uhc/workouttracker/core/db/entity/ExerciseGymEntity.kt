package com.uhc.workouttracker.core.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Link row: the exercise is available in the gym. */
@Entity(
    tableName = "exercise_gyms",
    primaryKeys = ["exercise_id", "gym_id"],
    foreignKeys = [ForeignKey(
        entity = ExerciseEntity::class,
        parentColumns = ["id"],
        childColumns = ["exercise_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("gym_id")]
)
data class ExerciseGymEntity(
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "gym_id") val gymId: Long
)
