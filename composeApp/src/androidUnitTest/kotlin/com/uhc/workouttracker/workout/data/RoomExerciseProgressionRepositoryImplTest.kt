package com.uhc.workouttracker.workout.data

import com.uhc.workouttracker.core.sync.ProgressionSyncer
import com.uhc.workouttracker.workout.data.local.ExerciseProgressionLocalDataSource
import com.uhc.workouttracker.workout.data.repository.RoomExerciseProgressionRepositoryImpl
import com.uhc.workouttracker.workout.domain.model.ProgressionReadiness
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test

class RoomExerciseProgressionRepositoryImplTest {

    private val local = mockk<ExerciseProgressionLocalDataSource>(relaxed = true)
    private val syncer = mockk<ProgressionSyncer>(relaxed = true)
    private val repo = RoomExerciseProgressionRepositoryImpl(local, syncer)

    @Test
    fun `update saves locally then requests a background sync`() = runTest {
        repo.update(3L, ProgressionReadiness.INCREASE_WEIGHT)
        coVerifyOrder {
            local.setReadiness(3L, ProgressionReadiness.INCREASE_WEIGHT)
            syncer.requestSync()
        }
    }

    @Test
    fun `update never waits for the network`() = runTest {
        repo.update(3L, ProgressionReadiness.INCREASE_WEIGHT)
        coVerify(exactly = 0) { syncer.flush() }
    }

    @Test
    fun `reset stores ON_TRACK and syncs it`() = runTest {
        repo.reset(4L)
        coVerify { local.setReadiness(4L, ProgressionReadiness.ON_TRACK) }
        verify { syncer.requestSync() }
    }
}
