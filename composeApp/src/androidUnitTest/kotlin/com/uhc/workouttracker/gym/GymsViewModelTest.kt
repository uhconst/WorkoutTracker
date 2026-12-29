package com.uhc.workouttracker.gym

import app.cash.turbine.test
import com.uhc.workouttracker.gym.domain.model.Gym
import com.uhc.workouttracker.gym.domain.repository.GymNameTakenException
import com.uhc.workouttracker.gym.domain.repository.GymRepository
import com.uhc.workouttracker.gym.presentation.GymsViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GymsViewModelTest {

    private val repo = mockk<GymRepository>(relaxed = true)
    private val gymsFlow = MutableStateFlow(listOf(Gym(1, "Default")))
    private val activeFlow = MutableStateFlow<Gym?>(Gym(1, "Default"))
    private lateinit var vm: GymsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repo.observeGyms() } returns gymsFlow
        every { repo.observeActiveGym() } returns activeFlow
        vm = GymsViewModel(repo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `selectGym sets the active gym`() {
        vm.selectGym(2L)
        coVerify { repo.setActiveGym(2L) }
    }

    @Test
    fun `blank name is rejected without calling the repository`() {
        vm.createGym("   ", activate = true)
        assertEquals("Please enter a gym name", vm.error.value)
        coVerify(exactly = 0) { repo.createGym(any()) }
    }

    @Test
    fun `too long name is rejected`() {
        vm.renameGym(1L, "x".repeat(GymsViewModel.MAX_NAME_LENGTH + 1))
        assertEquals("Name is too long (max ${GymsViewModel.MAX_NAME_LENGTH} characters)", vm.error.value)
        coVerify(exactly = 0) { repo.renameGym(any(), any()) }
    }

    @Test
    fun `createGym with activate switches to the new gym and emits saved`() = runTest {
        coEvery { repo.createGym("Downtown") } returns Gym(2, "Downtown")
        vm.saved.test {
            vm.createGym("Downtown", activate = true)
            awaitItem()
            coVerify { repo.setActiveGym(2L) }
            assertNull(vm.error.value)
        }
    }

    @Test
    fun `createGym without activate keeps the current gym`() = runTest {
        coEvery { repo.createGym("Downtown") } returns Gym(2, "Downtown")
        vm.createGym("Downtown", activate = false)
        coVerify(exactly = 0) { repo.setActiveGym(any()) }
    }

    @Test
    fun `duplicate name shows a friendly static error`() {
        coEvery { repo.createGym(any()) } throws GymNameTakenException()
        vm.createGym("Default", activate = true)
        assertEquals("You already have a gym with this name", vm.error.value)
    }

    @Test
    fun `network failure shows a static error not the exception message`() {
        coEvery { repo.renameGym(any(), any()) } throws RuntimeException("socket timeout 10.0.0.1")
        vm.renameGym(1L, "New name")
        assertEquals("Couldn't rename the gym. Please try again.", vm.error.value)
    }

    @Test
    fun `renameGym success emits saved`() = runTest {
        vm.saved.test {
            vm.renameGym(1L, "Home")
            awaitItem()
            coVerify { repo.renameGym(1L, "Home") }
        }
    }
}
