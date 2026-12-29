package com.uhc.workouttracker.core.sync

import app.cash.turbine.test
import com.uhc.workouttracker.workout.data.local.ExerciseProgressionLocalDataSource
import com.uhc.workouttracker.workout.data.local.PendingProgression
import com.uhc.workouttracker.workout.data.remote.ExerciseProgressionRemoteDataSource
import com.uhc.workouttracker.workout.data.remote.RemoteRejectedException
import com.uhc.workouttracker.workout.domain.model.ProgressionReadiness
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseProgressionSyncerTest {

    private val local = mockk<ExerciseProgressionLocalDataSource>(relaxed = true)
    private val remote = mockk<ExerciseProgressionRemoteDataSource>(relaxed = true)
    private val scheduler = mockk<BackgroundSyncScheduler>(relaxed = true)
    private val events = SyncEvents()

    private val increase = PendingProgression(1L, ProgressionReadiness.INCREASE_WEIGHT)
    private val reduce = PendingProgression(2L, ProgressionReadiness.REDUCE_WEIGHT)

    @Before
    fun setUp() {
        every { remote.currentUserId() } returns "user-1"
        coEvery { local.getPending() } returns listOf(increase)
    }

    private fun kotlinx.coroutines.test.TestScope.syncer() =
        ExerciseProgressionSyncer(local, remote, scheduler, events, backgroundScope)

    @Test
    fun `flush with nothing pending is done and makes no network call`() = runTest {
        coEvery { local.getPending() } returns emptyList()
        assertEquals(FlushResult.DONE, syncer().flush())
        coVerify(exactly = 0) { remote.upsert(any(), any(), any()) }
    }

    @Test
    fun `flush uploads pending and marks it synced`() = runTest {
        assertEquals(FlushResult.DONE, syncer().flush())
        coVerify { remote.upsert("user-1", 1L, ProgressionReadiness.INCREASE_WEIGHT) }
        coVerify { local.markSynced(1L, ProgressionReadiness.INCREASE_WEIGHT) }
    }

    @Test
    fun `transient failure keeps local value and asks for a retry`() = runTest {
        coEvery { remote.upsert(any(), any(), any()) } throws IOException("offline")
        assertEquals(FlushResult.RETRY, syncer().flush())
        coVerify(exactly = 0) { local.markSynced(any(), any()) }
        coVerify(exactly = 0) { local.rollback(any(), any()) }
    }

    @Test
    fun `transient failure stops the batch`() = runTest {
        coEvery { local.getPending() } returns listOf(increase, reduce)
        coEvery { remote.upsert(any(), 1L, any()) } throws IOException("offline")
        syncer().flush()
        coVerify(exactly = 0) { remote.upsert(any(), 2L, any()) }
    }

    @Test
    fun `rejected change is rolled back and a message is posted`() = runTest {
        coEvery { remote.upsert(any(), any(), any()) } throws RemoteRejectedException(RuntimeException("403"))
        events.messages.test {
            assertEquals(FlushResult.DONE, syncer().flush())
            assertEquals(ExerciseProgressionSyncer.REJECTED_MESSAGE, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
        coVerify { local.rollback(1L, ProgressionReadiness.INCREASE_WEIGHT) }
        coVerify(exactly = 0) { local.markSynced(any(), any()) }
    }

    @Test
    fun `rejection of one item does not block the next`() = runTest {
        coEvery { local.getPending() } returns listOf(increase, reduce)
        coEvery { remote.upsert(any(), 1L, any()) } throws RemoteRejectedException(RuntimeException("403"))
        assertEquals(FlushResult.DONE, syncer().flush())
        coVerify { local.markSynced(2L, ProgressionReadiness.REDUCE_WEIGHT) }
    }

    @Test
    fun `signed out - nothing is uploaded and pending is kept`() = runTest {
        every { remote.currentUserId() } returns null
        assertEquals(FlushResult.DONE, syncer().flush())
        coVerify(exactly = 0) { remote.upsert(any(), any(), any()) }
        coVerify(exactly = 0) { local.rollback(any(), any()) }
    }

    @Test
    fun `requestSync uploads in the background`() = runTest {
        val s = syncer()
        s.requestSync()
        testScheduler.runCurrent()
        coVerify { remote.upsert("user-1", 1L, ProgressionReadiness.INCREASE_WEIGHT) }
    }

    @Test
    fun `requestSync while offline schedules the background job`() = runTest {
        coEvery { remote.upsert(any(), any(), any()) } throws IOException("offline")
        val s = syncer()
        s.requestSync()
        testScheduler.runCurrent()
        io.mockk.verify { scheduler.scheduleProgressionSync() }
    }
}
