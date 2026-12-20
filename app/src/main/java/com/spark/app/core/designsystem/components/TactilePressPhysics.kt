package com.spark.app.core.designsystem.components

import android.os.SystemClock
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tracks tactile press state directly from [InteractionSource.interactions] with a minimum
 * visual hold impulse (~90ms) so rapid quick-taps (including inside scrollable containers)
 * visibly depress the full 3dp lip before springing back, while continuous press-and-hold
 * remains depressed until finger-up with zero extra release delay.
 */
@Composable
internal fun rememberTactilePressedState(
    interactionSource: InteractionSource,
    enabled: Boolean,
    minHoldMs: Long = 90L,
): Boolean {
    var isVisuallyPressed by remember { mutableStateOf(false) }

    LaunchedEffect(interactionSource, enabled) {
        if (!enabled) {
            isVisuallyPressed = false
            return@LaunchedEffect
        }

        var releaseJob: Job? = null
        var pressedAtMs = 0L

        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    releaseJob?.cancel()
                    pressedAtMs = SystemClock.uptimeMillis()
                    isVisuallyPressed = true
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val elapsed = SystemClock.uptimeMillis() - pressedAtMs
                    val remaining = (minHoldMs - elapsed).coerceAtLeast(0L)
                    releaseJob?.cancel()
                    if (remaining > 0L) {
                        releaseJob = launch {
                            delay(remaining)
                            isVisuallyPressed = false
                        }
                    } else {
                        isVisuallyPressed = false
                    }
                }
            }
        }
    }

    return isVisuallyPressed
}
