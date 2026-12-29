package com.uhc.workouttracker.gym.data.local

import com.uhc.workouttracker.gym.domain.model.Gym
import kotlinx.coroutines.flow.Flow

interface GymLocalDataSource {
    fun observeGyms(): Flow<List<Gym>>
    suspend fun upsert(gym: Gym)
    fun observeActiveGymId(): Flow<Long?>
    suspend fun setActiveGymId(id: Long)
}
