package com.uhc.workouttracker.core.sync

import com.uhc.workouttracker.workout.data.local.ExerciseProgressionLocalDataSource
import com.uhc.workouttracker.workout.data.remote.ExerciseProgressionRemoteDataSource
import com.uhc.workouttracker.workout.data.remote.RemoteRejectedException
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.min

enum class FlushResult { DONE, RETRY }

/** Uploads locally saved readiness changes (the outbox) to the server. */
interface ProgressionSyncer {
    /** Non-blocking: wakes the background loop, which uploads and retries with backoff until done. */
    fun requestSync()

    /** Uploads everything pending once. Safe to call concurrently; also used by the WorkManager worker. */
    suspend fun flush(): FlushResult
}

class ExerciseProgressionSyncer(
    private val local: ExerciseProgressionLocalDataSource,
    private val remote: ExerciseProgressionRemoteDataSource,
    private val scheduler: BackgroundSyncScheduler,
    private val events: SyncEvents,
    private val applicationScope: CoroutineScope,
    private val sessionClient: SupabaseClient? = null
) : ProgressionSyncer {

    private val flushLock = Mutex()
    private val triggers = Channel<Unit>(Channel.CONFLATED)

    init {
        applicationScope.launch {
            for (ignored in triggers) {
                var backoffMs = INITIAL_BACKOFF_MS
                while (true) {
                    val result = runCatching { flush() }
                        .onFailure { if (it is CancellationException) throw it }
                        .getOrDefault(FlushResult.RETRY)
                    if (result == FlushResult.DONE) break
                    // Offline or server trouble: let the OS retry when the network is back,
                    // and keep retrying in-process meanwhile (a new request cuts the wait short).
                    runCatching { scheduler.scheduleProgressionSync() }
                    withTimeoutOrNull(backoffMs) { triggers.receive() }?.let { backoffMs = INITIAL_BACKOFF_MS }
                    backoffMs = min(backoffMs * 2, MAX_BACKOFF_MS)
                }
            }
        }
        // Pick up changes left over from a previous run as soon as a session exists.
        sessionClient?.let { client ->
            applicationScope.launch {
                runCatching {
                    client.auth.sessionStatus.collect { status ->
                        if (status is SessionStatus.Authenticated) requestSync()
                    }
                }.onFailure { if (it is CancellationException) throw it }
            }
        }
    }

    override fun requestSync() {
        triggers.trySend(Unit)
    }

    override suspend fun flush(): FlushResult = flushLock.withLock {
        val pending = local.getPending()
        if (pending.isEmpty()) return FlushResult.DONE
        // Signed out: nothing can be uploaded now; the session listener re-triggers after sign-in.
        val userId = remote.currentUserId() ?: return FlushResult.DONE

        for (item in pending) {
            try {
                remote.upsert(userId, item.exerciseId, item.readiness)
                local.markSynced(item.exerciseId, item.readiness)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RemoteRejectedException) {
                local.rollback(item.exerciseId, item.readiness)
                events.post(REJECTED_MESSAGE)
            } catch (e: Exception) {
                // Transient (offline, timeout, 5xx): keep the local value and try again later.
                return FlushResult.RETRY
            }
        }
        FlushResult.DONE
    }

    companion object {
        const val REJECTED_MESSAGE = "Couldn't save your readiness change to the server. It was reverted."
        private const val INITIAL_BACKOFF_MS = 5_000L
        private const val MAX_BACKOFF_MS = 60_000L
    }
}
