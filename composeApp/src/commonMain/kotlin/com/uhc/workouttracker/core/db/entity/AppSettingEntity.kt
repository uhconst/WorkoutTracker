package com.uhc.workouttracker.core.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Small key/value store for per-device preferences (e.g. the active gym). */
@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String
)
