package com.uhc.workouttracker.workout.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uhc.workouttracker.gym.domain.model.Gym
import com.uhc.workouttracker.gym.domain.repository.GymRepository
import com.uhc.workouttracker.muscle.domain.model.MuscleGroup
import com.uhc.workouttracker.muscle.domain.repository.MuscleGroupRepository
import com.uhc.workouttracker.workout.domain.model.Exercise
import com.uhc.workouttracker.workout.domain.repository.ExerciseProgressionRepository
import com.uhc.workouttracker.workout.domain.repository.ExerciseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AddExerciseViewModel(
    muscleGroupRepository: MuscleGroupRepository,
    private val exerciseRepository: ExerciseRepository,
    private val progressionRepository: ExerciseProgressionRepository,
    private val gymRepository: GymRepository,
    private val applicationScope: CoroutineScope
) : ViewModel() {

    val muscles: StateFlow<List<MuscleGroup>> = muscleGroupRepository.observeMuscleGroups()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gyms: StateFlow<List<Gym>> = gymRepository.observeGyms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeGym: StateFlow<Gym?> = gymRepository.observeActiveGym()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _editingExercise = MutableStateFlow<Exercise?>(null)
    val editingExercise = _editingExercise.asStateFlow()

    private val _saveSuccess = MutableSharedFlow<String>()
    val saveSuccess = _saveSuccess.asSharedFlow()

    private val _saveError = MutableSharedFlow<String>()
    val saveError = _saveError.asSharedFlow()

    private val _navigateBack = MutableSharedFlow<Unit>()
    val navigateBack = _navigateBack.asSharedFlow()

    private val _navigateToList = MutableSharedFlow<Unit>()
    val navigateToList = _navigateToList.asSharedFlow()

    /**
     * @param gymIds gyms to add the exercise to when creating (ignored when editing).
     * @param shared one exercise with one weight shared by all [gymIds] vs. an independent exercise per gym.
     * @param gymChanges when editing: gym availability changes to apply alongside the edit.
     */
    fun saveExercise(
        name: String,
        muscleGroupId: Long,
        weight: Double,
        gymIds: List<Long> = emptyList(),
        shared: Boolean = false,
        gymChanges: GymChanges = GymChanges()
    ) {
        val editing = _editingExercise.value
        if (editing == null) {
            viewModelScope.launch {
                runCatching {
                    exerciseRepository.saveExercise(
                        name = name,
                        muscleGroupId = muscleGroupId,
                        weight = weight,
                        gymIds = gymIds.ifEmpty { listOfNotNull(gymRepository.observeActiveGym().first()?.id) },
                        shared = shared
                    )
                }.onSuccess {
                    _saveSuccess.emit("Exercise added")
                }.onFailure {
                    _saveError.emit("Failed to save exercise. Please try again.")
                }
            }
        } else {
            // Navigate back immediately; save runs in applicationScope so it survives ViewModel clearing.
            viewModelScope.launch { _navigateBack.emit(Unit) }
            applicationScope.launch {
                runCatching {
                    exerciseRepository.updateExercise(
                        id = editing.id,
                        name = name,
                        muscleGroupId = muscleGroupId,
                        weight = weight
                    )
                    progressionRepository.reset(editing.id)
                    if (gymChanges.copyTo.isNotEmpty()) exerciseRepository.copyExerciseToGyms(editing.id, gymChanges.copyTo)
                    if (gymChanges.linkTo.isNotEmpty()) exerciseRepository.linkExerciseToGyms(editing.id, gymChanges.linkTo)
                    if (gymChanges.unlinkFrom.isNotEmpty()) exerciseRepository.unlinkExerciseFromGyms(editing.id, gymChanges.unlinkFrom)
                }
            }
        }
    }

    fun setExerciseToEdit(exerciseId: Long) {
        viewModelScope.launch {
            _editingExercise.value = exerciseRepository.getExerciseById(exerciseId)
        }
    }

    /** @param fromAllGyms false removes a shared exercise from the active gym only. */
    fun deleteExercise(fromAllGyms: Boolean = true) {
        val editing = _editingExercise.value ?: return
        val id = editing.id
        viewModelScope.launch {
            runCatching {
                val activeGymId = gymRepository.observeActiveGym().first()?.id
                if (!fromAllGyms && editing.gymIds.size > 1 && activeGymId != null) {
                    exerciseRepository.unlinkExerciseFromGyms(id, listOf(activeGymId))
                } else {
                    exerciseRepository.deleteExercise(id)
                }
            }.onSuccess {
                _navigateToList.emit(Unit)
            }.onFailure {
                _saveError.emit("Failed to delete exercise. Please try again.")
            }
        }
    }
}

/** Gym availability edits for an existing exercise. */
data class GymChanges(
    /** Independent copies (own weight) created in these gyms. */
    val copyTo: List<Long> = emptyList(),
    /** Existing shared exercise made available in these gyms. */
    val linkTo: List<Long> = emptyList(),
    /** Existing shared exercise removed from these gyms. */
    val unlinkFrom: List<Long> = emptyList()
)
