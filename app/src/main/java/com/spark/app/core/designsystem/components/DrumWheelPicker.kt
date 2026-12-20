package com.spark.app.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.SparkTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val VISIBLE_ROW_COUNT = 5
private const val SIDE_PADDING_ROWS = VISIBLE_ROW_COUNT / 2

/**
 * Convenience overload for integer range picking (Exam scores 1..20, Book chapters 1..30,
 * Pomodoro durations 15..90).
 */
@Composable
fun DrumWheelPicker(
    range: IntRange,
    selectedValue: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 52.dp,
    labelFormatter: (Int) -> String = { it.toString() },
) {
    val items = remember(range) { range.toList() }
    val clampedIndex = (selectedValue - range.first).coerceIn(0, (items.lastIndex).coerceAtLeast(0))

    DrumWheelPicker(
        items = items,
        selectedIndex = clampedIndex,
        onSelectedIndexChange = { index ->
            items.getOrNull(index)?.let(onValueChange)
        },
        modifier = modifier,
        itemHeight = itemHeight,
        itemLabel = labelFormatter,
    )
}

/**
 * Vertical snap-scrolling drum wheel picker built on Compose Foundation.
 * Shows 5 visible rows with a centered #232436 (TrackBg) 22dp-radius selection pill,
 * scaled/faded neighbor rows (alpha 0.45 -> 0.15), and crisp wheel-tick haptics on center change.
 */
@Composable
fun <T> DrumWheelPicker(
    items: List<T>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 52.dp,
    itemLabel: (T) -> String = { it.toString() },
) {
    if (items.isEmpty()) return

    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val safeInitialIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeInitialIndex)
    val flingBehavior = rememberSnapFlingBehavior(
        lazyListState = listState,
        snapPosition = SnapPosition.Center,
    )
    val latestOnSelectedIndexChange by rememberUpdatedState(onSelectedIndexChange)

    val centeredIndex by remember(items.size) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                safeInitialIndex
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                visibleItems.minByOrNull { info ->
                    val itemCenter = info.offset + info.size / 2f
                    abs(itemCenter - viewportCenter)
                }?.index?.coerceIn(0, items.lastIndex) ?: safeInitialIndex
            }
        }
    }

    // Fire tick feedback and propagate selection whenever the centered item changes.
    LaunchedEffect(listState, items.size) {
        snapshotFlow { centeredIndex }
            .distinctUntilChanged()
            .drop(1)
            .collect { newIndex ->
                feedback.performWheelTick(view)
                latestOnSelectedIndexChange(newIndex)
            }
    }

    // Keep list synced if caller updates selectedIndex externally while idle.
    LaunchedEffect(selectedIndex, items.size) {
        val target = selectedIndex.coerceIn(0, items.lastIndex)
        if (!listState.isScrollInProgress && centeredIndex != target) {
            listState.animateScrollToItem(target)
        }
    }

    val totalHeight = itemHeight * VISIBLE_ROW_COUNT

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight),
        contentAlignment = Alignment.Center,
    ) {
        // Static centered TrackBg pill behind the selected item
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .clip(RoundedCornerShape(radii.card))
                .background(colors.trackBg),
        )

        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(vertical = itemHeight * SIDE_PADDING_ROWS),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
        ) {
            items(
                count = items.size,
                key = { index -> index },
            ) { index ->
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                if (index != centeredIndex) {
                                    scope.launch {
                                        listState.animateScrollToItem(index)
                                    }
                                }
                            },
                        )
                        .graphicsLayer {
                            val layoutInfo = listState.layoutInfo
                            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                            val distanceRows = if (itemInfo != null && itemInfo.size > 0) {
                                val viewportCenter =
                                    (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                                val itemCenter = itemInfo.offset + itemInfo.size / 2f
                                abs(itemCenter - viewportCenter) / itemInfo.size.toFloat()
                            } else {
                                abs(index - centeredIndex).toFloat()
                            }

                            val visualAlpha = when {
                                distanceRows <= 1f -> lerpFloat(1f, 0.45f, distanceRows)
                                distanceRows <= 2f -> lerpFloat(0.45f, 0.15f, distanceRows - 1f)
                                else -> 0.10f
                            }
                            val visualScale = when {
                                distanceRows <= 1f -> lerpFloat(1f, 0.78f, distanceRows)
                                distanceRows <= 2f -> lerpFloat(0.78f, 0.62f, distanceRows - 1f)
                                else -> 0.56f
                            }

                            alpha = visualAlpha
                            scaleX = visualScale
                            scaleY = visualScale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = itemLabel(items[index]),
                        style = typography.displayLarge.copy(color = colors.textPrimary),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun lerpFloat(start: Float, end: Float, fraction: Float): Float {
    val clamped = fraction.coerceIn(0f, 1f)
    return start + (end - start) * clamped
}
