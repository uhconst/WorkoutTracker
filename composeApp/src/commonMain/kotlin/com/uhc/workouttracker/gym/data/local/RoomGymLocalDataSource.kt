package com.uhc.workouttracker.gym.data.local

import com.uhc.workouttracker.core.db.dao.GymDao
import com.uhc.workouttracker.core.db.entity.AppSettingEntity
import com.uhc.workouttracker.core.db.mapper.toDomain
import com.uhc.workouttracker.core.db.mapper.toEntity
import com.uhc.workouttracker.gym.domain.model.Gym
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomGymLocalDataSource(private val dao: GymDao) : GymLocalDataSource {

    override fun observeGyms(): Flow<List<Gym>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun upsert(gym: Gym) = dao.upsert(gym.toEntity())

    override fun observeActiveGymId(): Flow<Long?> =
        dao.observeSetting(ACTIVE_GYM_KEY).map { it?.toLongOrNull() }

    override suspend fun setActiveGymId(id: Long) =
        dao.upsertSetting(AppSettingEntity(key = ACTIVE_GYM_KEY, value = id.toString()))

    private companion object {
        const val ACTIVE_GYM_KEY = "active_gym_id"
    }
}
