package com.uhc.workouttracker.gym.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class GymDto(val id: Long, val name: String)

@Serializable
data class NewGymDto(val name: String)
