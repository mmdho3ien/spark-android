package com.spark.app.core.celebration

import androidx.compose.runtime.Immutable
import com.spark.app.core.feedback.FeedbackController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Snapshot of the FIFO celebration queue observed by the root in-window overlay host.
 */
@Immutable
data class CelebrationQueueState(
    val queue: List<CelebrationEvent> = emptyList(),
) {
    val activeEvent: CelebrationEvent?
        get() = queue.firstOrNull()

    val remainingAfterActive: Int
        get() = (queue.size - 1).coerceAtLeast(0)

    val totalQueued: Int
        get() = queue.size
}

/**
 * App-wide FIFO queue for high-impact celebration overlays.
 * Ensures simultaneous unlocks (e.g., Project Clear + Achievement Level-Up + Rank-Up)
 * display sequentially without dropping any event and trigger feedback haptics/sound.
 */
interface CelebrationDispatcher {
    val state: StateFlow<CelebrationQueueState>

    fun enqueue(event: CelebrationEvent)
    fun enqueueAll(events: List<CelebrationEvent>)
    fun dismissCurrent()
    fun clear()
}

/**
 * No-op dispatcher for Compose Previews and isolated unit tests.
 */
object NoOpCelebrationDispatcher : CelebrationDispatcher {
    private val emptyState = MutableStateFlow(CelebrationQueueState())
    override val state: StateFlow<CelebrationQueueState> = emptyState.asStateFlow()
    override fun enqueue(event: CelebrationEvent) = Unit
    override fun enqueueAll(events: List<CelebrationEvent>) = Unit
    override fun dismissCurrent() = Unit
    override fun clear() = Unit
}

@Singleton
class DefaultCelebrationDispatcher @Inject constructor(
    private val feedbackController: FeedbackController,
) : CelebrationDispatcher {

    private val _state = MutableStateFlow(CelebrationQueueState())
    override val state: StateFlow<CelebrationQueueState> = _state.asStateFlow()

    override fun enqueue(event: CelebrationEvent) {
        enqueueAll(listOf(event))
    }

    override fun enqueueAll(events: List<CelebrationEvent>) {
        if (events.isEmpty()) return
        var becameActive = false
        _state.update { current ->
            becameActive = current.queue.isEmpty()
            current.copy(queue = current.queue + events)
        }
        if (becameActive) {
            feedbackController.performSuccess()
        }
    }

    override fun dismissCurrent() {
        var advancedToNext = false
        _state.update { current ->
            if (current.queue.isEmpty()) {
                current
            } else {
                val remaining = current.queue.drop(1)
                advancedToNext = remaining.isNotEmpty()
                current.copy(queue = remaining)
            }
        }
        if (advancedToNext) {
            feedbackController.performSuccess()
        }
    }

    override fun clear() {
        _state.value = CelebrationQueueState()
    }
}
