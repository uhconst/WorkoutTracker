package com.uhc.workouttracker.gym.data.repository

import com.uhc.workouttracker.gym.data.dto.GymDto
import com.uhc.workouttracker.gym.data.dto.NewGymDto
import com.uhc.workouttracker.gym.data.local.GymLocalDataSource
import com.uhc.workouttracker.gym.domain.model.Gym
import com.uhc.workouttracker.gym.domain.repository.GymNameTakenException
import com.uhc.workouttracker.gym.domain.repository.GymRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class RoomGymRepositoryImpl(
    private val client: SupabaseClient,
    private val local: GymLocalDataSource
) : GymRepository {

    override fun observeGyms(): Flow<List<Gym>> = local.observeGyms()

    override fun observeActiveGym(): Flow<Gym?> =
        combine(local.observeGyms(), local.observeActiveGymId()) { gyms, activeId ->
            gyms.firstOrNull { it.id == activeId } ?: gyms.firstOrNull()
        }

    override suspend fun setActiveGym(id: Long) = local.setActiveGymId(id)

    override suspend fun createGym(name: String): Gym {
        val created = try {
            client.from("gyms")
                .insert(NewGymDto(name = name.trim())) { select() }
                .decodeSingle<GymDto>()
        } catch (e: RestException) {
            if (e.statusCode == 409) throw GymNameTakenException()
            throw e
        }
        return Gym(id = created.id, name = created.name).also { local.upsert(it) }
    }

    override suspend fun renameGym(id: Long, name: String) {
        val trimmed = name.trim()
        try {
            client.from("gyms").update({ set("name", trimmed) }) { filter { eq("id", id) } }
        } catch (e: RestException) {
            if (e.statusCode == 409) throw GymNameTakenException()
            throw e
        }
        local.upsert(Gym(id = id, name = trimmed))
    }
}
