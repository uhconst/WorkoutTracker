package com.uhc.workouttracker.workout.presentation

import com.uhc.workouttracker.authentication.domain.repository.AuthRepository
import com.uhc.workouttracker.muscle.domain.repository.MuscleGroupRepository
import com.uhc.workouttracker.workout.domain.model.Exercise
import com.uhc.workouttracker.workout.domain.model.MuscleWithExercises
import com.uhc.workouttracker.workout.domain.model.ProgressionReadiness
import com.uhc.workouttracker.workout.domain.model.WeightLog
import com.uhc.workouttracker.workout.domain.repository.ExerciseProgressionRepository
import com.uhc.workouttracker.workout.domain.repository.ExerciseRepository
import app.cash.turbine.test
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import com.uhc.workouttracker.gym.domain.model.Gym
import com.uhc.workouttracker.gym.domain.repository.GymRepository
import org.junit.Before
import org.junit.Test

class ExerciseListViewModelTest {

    private val exerciseRepo = mockk<ExerciseRepository>(relaxed = true)
    private val authRepo = mockk<AuthRepository>(relaxed = true)
    private val progressionRepo = mockk<ExerciseProgressionRepository>(relaxed = true)
    private val muscleRepo = mockk<MuscleGroupRepository>(relaxed = true)
    private val gymRepo = mockk<GymRepository>(relaxed = true)
    private val activeGymFlow = MutableStateFlow<Gym?>(Gym(1L, "Default"))
    private lateinit var vm: ExerciseListViewModel

    private val weightLog1 = WeightLog(id = 1L, weight = 20f, exerciseId = 1L)
    private val exercise1 = Exercise(id = 1L, name = "Bench Press", muscleGroupId = 1L, weightLogs = listOf(weightLog1))
    private val bicepsGroup = MuscleWithExercises(id = 1L, muscleName = "Biceps", exercises = listOf(exercise1))
    private val chestGroup  = MuscleWithExercises(id = 2L, muscleName = "Chest",  exercises = emptyList())

    // Backing flows used to simulate Room/cache emissions
    private val exercisesFlow = MutableStateFlow<List<MuscleWithExercises>>(emptyList())
    private val progressionsFlow = MutableStateFlow<Map<Long, ProgressionReadiness>>(emptyMap())

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { muscleRepo.observeMuscleGroups() } returns flowOf(emptyList())
        every { gymRepo.observeActiveGym() } returns activeGymFlow
        every { exerciseRepo.observeExercisesGroupedByMuscle(any()) } returns exercisesFlow
        every { progressionRepo.observeAll() } returns progressionsFlow
        coEvery { authRepo.refreshSession() } just Runs
        vm = ExerciseListViewModel(exerciseRepo, authRepo, progressionRepo, muscleRepo, gymRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `filteredExercises initial is empty`() {
        assertEquals(emptyList<MuscleWithExercises>(), vm.filteredExercises.value)
    }

    @Test
    fun `selectedMuscleIds initial is empty set`() {
        assertEquals(emptySet<Long>(), vm.selectedMuscleIds.value)
    }

    @Test
    fun `error initial is null`() {
        assertNull(vm.error.value)
    }

    @Test
    fun `isLoading is false after init fetch completes`() {
        assertFalse(vm.isLoading.value)
    }

    @Test
    fun `filteredExercises reflects data from observe flow`() = runTest {
        exercisesFlow.value = listOf(bicepsGroup, chestGroup)
        assertEquals(listOf(bicepsGroup, chestGroup), vm.filteredExercises.value)
    }

    @Test
    fun `fetchExercises success - error is null`() = runTest {
        vm.fetchExercises()
        assertNull(vm.error.value)
    }

    @Test
    fun `fetchExercises failure - error is set`() = runTest {
        coEvery { exerciseRepo.getExercisesGroupedByMuscle() } throws RuntimeException("network error")
        vm.fetchExercises()
        assertNotNull(vm.error.value)
    }

    @Test
    fun `fetchExercises failure - does not clear existing data from flow`() = runTest {
        exercisesFlow.value = listOf(bicepsGroup)
        coEvery { exerciseRepo.getExercisesGroupedByMuscle() } throws RuntimeException("network error")
        vm.fetchExercises()
        assertEquals(listOf(bicepsGroup), vm.filteredExercises.value)
    }

    @Test
    fun `selectMuscleFilter - adds id to set`() {
        vm.selectMuscleFilter(1L)
        assertEquals(setOf(1L), vm.selectedMuscleIds.value)
    }

    @Test
    fun `selectMuscleFilter same id twice - toggles off`() {
        vm.selectMuscleFilter(1L)
        vm.selectMuscleFilter(1L)
        assertEquals(emptySet<Long>(), vm.selectedMuscleIds.value)
    }

    @Test
    fun `selectMuscleFilter multiple ids - accumulates`() {
        vm.selectMuscleFilter(1L)
        vm.selectMuscleFilter(2L)
        assertEquals(setOf(1L, 2L), vm.selectedMuscleIds.value)
    }

    @Test
    fun `selectMuscleFilter null - clears all`() {
        vm.selectMuscleFilter(1L)
        vm.selectMuscleFilter(2L)
        vm.selectMuscleFilter(null)
        assertEquals(emptySet<Long>(), vm.selectedMuscleIds.value)
    }

    @Test
    fun `filteredExercises filters by selected muscle`() = runTest {
        exercisesFlow.value = listOf(bicepsGroup, chestGroup)
        vm.selectMuscleFilter(1L)
        assertEquals(listOf(bicepsGroup), vm.filteredExercises.value)
    }

    @Test
    fun `filteredExercises shows all when filter cleared after being set`() = runTest {
        exercisesFlow.value = listOf(bicepsGroup, chestGroup)
        vm.selectMuscleFilter(1L)
        vm.selectMuscleFilter(null)
        assertEquals(listOf(bicepsGroup, chestGroup), vm.filteredExercises.value)
    }

    @Test
    fun `filteredExercises filters correctly when data arrives after filter set`() = runTest {
        vm.selectMuscleFilter(1L)
        exercisesFlow.value = listOf(bicepsGroup, chestGroup)
        assertEquals(listOf(bicepsGroup), vm.filteredExercises.value)
    }

    @Test
    fun `fetchExercises failure with non-empty cache - error is null`() = runTest {
        exercisesFlow.value = listOf(bicepsGroup)
        coEvery { exerciseRepo.getExercisesGroupedByMuscle() } throws RuntimeException("offline")
        vm.fetchExercises()
        assertNull(vm.error.value)
    }

    @Test
    fun `fetchExercises failure with empty cache - error is set`() = runTest {
        exercisesFlow.value = emptyList()
        coEvery { exerciseRepo.getExercisesGroupedByMuscle() } throws RuntimeException("offline")
        vm.fetchExercises()
        assertNotNull(vm.error.value)
    }

    @Test
    fun `progressions initial is empty map`() {
        assertEquals(emptyMap<Long, ProgressionReadiness>(), vm.progressions.value)
    }

    @Test
    fun `progressions reflects data from observeAll flow`() = runTest {
        progressionsFlow.value = mapOf(1L to ProgressionReadiness.INCREASE_WEIGHT)
        assertEquals(mapOf(1L to ProgressionReadiness.INCREASE_WEIGHT), vm.progressions.value)
    }

    @Test
    fun `isRefreshing initial is false`() {
        assertFalse(vm.isRefreshing.value)
    }

    @Test
    fun `refresh success - isRefreshing resets to false`() = runTest {
        vm.refresh()
        assertFalse(vm.isRefreshing.value)
    }

    @Test
    fun `refresh failure - isRefreshing still resets to false`() = runTest {
        coEvery { exerciseRepo.getExercisesGroupedByMuscle() } throws RuntimeException("network error")
        vm.refresh()
        assertFalse(vm.isRefreshing.value)
    }

    @Test
    fun `refresh - isRefreshing transitions true then false`() = runTest {
        vm.isRefreshing.test {
            assertEquals(false, awaitItem()) // initial
            vm.refresh()
            assertEquals(true, awaitItem())  // during refresh
            assertEquals(false, awaitItem()) // after refresh
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `refresh failure with empty cache - error is set`() = runTest {
        exercisesFlow.value = emptyList()
        coEvery { exerciseRepo.getExercisesGroupedByMuscle() } throws RuntimeException("offline")
        vm.refresh()
        assertNotNull(vm.error.value)
    }

    @Test
    fun `refresh failure with non-empty cache - error is null`() = runTest {
        exercisesFlow.value = listOf(bicepsGroup)
        coEvery { exerciseRepo.getExercisesGroupedByMuscle() } throws RuntimeException("offline")
        vm.refresh()
        assertNull(vm.error.value)
    }

    @Test
    fun `switching gym re-queries exercises for the new gym`() = runTest {
        val gym2Flow = MutableStateFlow(listOf(chestGroup))
        every { exerciseRepo.observeExercisesGroupedByMuscle(2L) } returns gym2Flow
        exercisesFlow.value = listOf(bicepsGroup)
        vm.filteredExercises.test {
            assertEquals(listOf(bicepsGroup), awaitItem())
            activeGymFlow.value = Gym(2L, "Downtown")
            assertEquals(listOf(chestGroup), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `no active gym yields an empty list`() = runTest {
        activeGymFlow.value = null
        vm.filteredExercises.test {
            assertEquals(emptyList<MuscleWithExercises>(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
