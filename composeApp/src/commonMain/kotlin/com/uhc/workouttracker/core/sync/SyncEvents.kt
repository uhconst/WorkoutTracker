package com.uhc.workouttracker.core.sync

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * One-shot, user-facing messages raised by background work (e.g. a rejected upload).
 * Messages are buffered until the UI collects them, so one raised while no screen
 * is observing is still shown once the app is visible.
 */
class SyncEvents {
    private val channel = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = channel.receiveAsFlow()

    fun post(message: String) {
        channel.trySend(message)
    }
}
