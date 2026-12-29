package com.uhc.workouttracker.core.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.uhc.workouttracker.core.db.entity.AppSettingEntity
import com.uhc.workouttracker.core.db.entity.GymEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GymDao {
    @Query("SELECT * FROM gyms ORDER BY id ASC")
    fun observeAll(): Flow<List<GymEntity>>

    @Upsert
    suspend fun upsert(gym: GymEntity)

    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    fun observeSetting(key: String): Flow<String?>

    @Upsert
    suspend fun upsertSetting(setting: AppSettingEntity)
}
