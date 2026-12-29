package com.uhc.workouttracker.gym.domain.repository

import com.uhc.workouttracker.gym.domain.model.Gym
import kotlinx.coroutines.flow.Flow

/** Thrown when the user already has a gym with that name. */
class GymNameTakenException : Exception()

interface GymRepository {
    /** All gyms, oldest first. */
    fun observeGyms(): Flow<List<Gym>>

    /** The gym the user is currently working in on this device; falls back to the oldest gym. */
    fun observeActiveGym(): Flow<Gym?>

    suspend fun setActiveGym(id: Long)
    suspend fun createGym(name: String): Gym
    suspend fun renameGym(id: Long, name: String)
}
