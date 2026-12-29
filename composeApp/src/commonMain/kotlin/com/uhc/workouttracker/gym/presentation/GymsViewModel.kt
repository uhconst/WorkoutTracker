package com.uhc.workouttracker.gym.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uhc.workouttracker.gym.domain.model.Gym
import com.uhc.workouttracker.gym.domain.repository.GymNameTakenException
import com.uhc.workouttracker.gym.domain.repository.GymRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Backs both the toolbar gym switcher and the "Gyms" management screen. */
class GymsViewModel(
    private val gymRepository: GymRepository
) : ViewModel() {

    val gyms: StateFlow<List<Gym>> = gymRepository.observeGyms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeGym: StateFlow<Gym?> = gymRepository.observeActiveGym()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    /** Emits after a create/rename succeeded so the dialog can close. */
    private val _saved = MutableSharedFlow<Unit>()
    val saved = _saved.asSharedFlow()

    fun selectGym(id: Long) {
        viewModelScope.launch {
            runCatching { gymRepository.setActiveGym(id) }
        }
    }

    fun createGym(name: String, activate: Boolean) {
        if (!validate(name)) return
        viewModelScope.launch {
            runCatching {
                val gym = gymRepository.createGym(name)
                if (activate) gymRepository.setActiveGym(gym.id)
            }.onSuccess {
                _saved.emit(Unit)
            }.onFailure { _error.value = errorFor(it, "Couldn't add the gym. Please try again.") }
        }
    }

    fun renameGym(id: Long, name: String) {
        if (!validate(name)) return
        viewModelScope.launch {
            runCatching { gymRepository.renameGym(id, name) }
                .onSuccess { _saved.emit(Unit) }
                .onFailure { _error.value = errorFor(it, "Couldn't rename the gym. Please try again.") }
        }
    }

    fun clearError() {
        _error.value = null
    }

    private fun validate(name: String): Boolean {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> { _error.value = "Please enter a gym name"; false }
            trimmed.length > MAX_NAME_LENGTH -> { _error.value = "Name is too long (max $MAX_NAME_LENGTH characters)"; false }
            else -> { _error.value = null; true }
        }
    }

    private fun errorFor(throwable: Throwable, fallback: String): String =
        if (throwable is GymNameTakenException) "You already have a gym with this name" else fallback

    companion object {
        const val MAX_NAME_LENGTH = 60
    }
}
