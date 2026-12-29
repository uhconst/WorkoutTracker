package com.uhc.workouttracker.workout.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uhc.workouttracker.authentication.domain.repository.AuthRepository
import com.uhc.workouttracker.gym.domain.repository.GymRepository
import com.uhc.workouttracker.muscle.domain.model.MuscleGroup
import com.uhc.workouttracker.muscle.domain.repository.MuscleGroupRepository
import com.uhc.workouttracker.workout.domain.model.MuscleWithExercises
import com.uhc.workouttracker.workout.domain.model.ProgressionReadiness
import com.uhc.workouttracker.workout.domain.repository.ExerciseProgressionRepository
import com.uhc.workouttracker.workout.domain.repository.ExerciseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseListViewModel(
    private val exerciseRepository: ExerciseRepository,
    private val authRepository: AuthRepository,
    private val progressionRepository: ExerciseProgressionRepository,
    muscleGroupRepository: MuscleGroupRepository,
    gymRepository: GymRepository
) : ViewModel() {

    val muscles: StateFlow<List<MuscleGroup>> = muscleGroupRepository.observeMuscleGroups()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _exercisesGroupedByMuscle: StateFlow<List<MuscleWithExercises>> =
        gymRepository.observeActiveGym()
            .map { it?.id }
            .distinctUntilChanged()
            .flatMapLatest { gymId ->
                if (gymId == null) flowOf(emptyList()) else exerciseRepository.observeExercisesGroupedByMuscle(gymId)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val progressions: StateFlow<Map<Long, ProgressionReadiness>> =
        progressionRepository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _selectedMuscleIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedMuscleIds = _selectedMuscleIds.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val filteredExercises: StateFlow<List<MuscleWithExercises>> = combine(
        _selectedMuscleIds,
        _exercisesGroupedByMuscle
    ) { selectedIds, exercises ->
        if (selectedIds.isEmpty()) {
            exercises
        } else {
            exercises.filter { it.id in selectedIds }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        fetchExercises()
    }

    fun fetchExercises() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            runCatching { authRepository.refreshSession() }
            runCatching {
                exerciseRepository.getExercisesGroupedByMuscle()
            }.onFailure {
                if (_exercisesGroupedByMuscle.value.isEmpty()) {
                    _error.value = "Failed to load exercises. Please try again."
                }
            }
            _isLoading.value = false
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                _error.value = null
                runCatching { authRepository.refreshSession() }
                runCatching {
                    exerciseRepository.getExercisesGroupedByMuscle()
                }.onFailure {
                    if (_exercisesGroupedByMuscle.value.isEmpty()) {
                        _error.value = "Failed to load exercises. Please try again."
                    }
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun selectMuscleFilter(muscleId: Long?) {
        if (muscleId == null) {
            _selectedMuscleIds.value = emptySet()
        } else {
            _selectedMuscleIds.value = _selectedMuscleIds.value.toMutableSet().apply {
                if (muscleId in this) {
                    remove(muscleId)
                } else {
                    add(muscleId)
                }
            }
        }
    }
}
