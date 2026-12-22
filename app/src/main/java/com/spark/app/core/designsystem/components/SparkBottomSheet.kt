package com.spark.app.core.designsystem.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.SparkTheme
import java.util.concurrent.atomic.AtomicLong

private val nextSheetId = AtomicLong(1L)

/**
 * Snapshot-backed payload for an active [SparkBottomSheet] rendered in the root in-window overlay.
 */
@Stable
internal class SparkSheetEntry(
    val id: Long,
    title: String,
    onDismiss: () -> Unit,
    onCloseClick: () -> Unit,
    showCloseButton: Boolean,
    modifier: Modifier,
    maxHeightFraction: Float,
    bodySpacing: Dp,
    horizontalAlignment: Alignment.Horizontal,
    footer: (@Composable ColumnScope.() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    var title by mutableStateOf(title)
    var onDismiss by mutableStateOf(onDismiss)
    var onCloseClick by mutableStateOf(onCloseClick)
    var showCloseButton by mutableStateOf(showCloseButton)
    var modifier by mutableStateOf(modifier)
    var maxHeightFraction by androidx.compose.runtime.mutableFloatStateOf(maxHeightFraction)
    var bodySpacing by mutableStateOf(bodySpacing)
    var horizontalAlignment by mutableStateOf(horizontalAlignment)
    var footer by mutableStateOf(footer)
    var content by mutableStateOf(content)
}

/**
 * Stack-backed state holder for the root in-window [SparkSheetOverlayHost].
 *
 * Maintains a LIFO stack of registered [SparkSheetEntry] instances so stacked or rapidly
 * transitioning sheets never overwrite an underlying sheet or leave an orphaned overlay.
 */
@Stable
class SparkSheetHostState {
    private val entries = mutableStateListOf<SparkSheetEntry>()

    internal val activeEntry: SparkSheetEntry?
        get() = entries.lastOrNull()

    internal val entryCount: Int
        get() = entries.size

    internal fun show(entry: SparkSheetEntry) {
        entries.removeAll { it.id == entry.id }
        entries.add(entry)
    }

    internal fun dismiss(id: Long) {
        entries.removeAll { it.id == id }
    }

    internal fun clear() {
        entries.clear()
    }
}

val LocalSparkSheetHost = compositionLocalOf<SparkSheetHostState?> { null }

/**
 * Root container that provides [LocalSparkSheetHost] and renders any active [SparkBottomSheet]
 * in an in-window overlay directly above all screen content and [MinimalBottomBar].
 *
 * Avoids Android's separate `Dialog` window so `WindowInsets.navigationBars` and `WindowInsets.ime`
 * are always reported accurately on Android 14/15 and HyperOS.
 */
@Composable
fun SparkSheetOverlayHost(
    modifier: Modifier = Modifier,
    hostState: SparkSheetHostState = remember { SparkSheetHostState() },
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalSparkSheetHost provides hostState) {
        Box(modifier = modifier.fillMaxSize()) {
            content()
            SparkSheetOverlayLayer(hostState = hostState)
        }
    }
}

/**
 * Shared Midnight Ink bottom sheet built strictly on Compose Foundation.
 *
 * Renders inside the root [SparkSheetOverlayHost] in-window overlay above [MinimalBottomBar]
 * with `BackHandler`, smooth `fadeIn`/`slideInVertically` animation,
 * `WindowInsets.navigationBars.union(WindowInsets.ime)` + `24.dp` extra bottom clearance,
 * consistent `20.dp` horizontal padding matching the screen grid, `16.dp` default body spacing,
 * and an `85%` viewport height cap with independently scrollable body and pinned footer CTA.
 */
@Composable
fun SparkBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onCloseClick: () -> Unit = onDismiss,
    showCloseButton: Boolean = true,
    maxHeightFraction: Float = 0.85f,
    bodySpacing: Dp = 16.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val hostState = LocalSparkSheetHost.current

    val entry = remember {
        SparkSheetEntry(
            id = nextSheetId.getAndIncrement(),
            title = title,
            onDismiss = onDismiss,
            onCloseClick = onCloseClick,
            showCloseButton = showCloseButton,
            modifier = modifier,
            maxHeightFraction = maxHeightFraction,
            bodySpacing = bodySpacing,
            horizontalAlignment = horizontalAlignment,
            footer = footer,
            content = content,
        )
    }

    SideEffect {
        entry.title = title
        entry.onDismiss = onDismiss
        entry.onCloseClick = onCloseClick
        entry.showCloseButton = showCloseButton
        entry.modifier = modifier
        entry.maxHeightFraction = maxHeightFraction
        entry.bodySpacing = bodySpacing
        entry.horizontalAlignment = horizontalAlignment
        entry.footer = footer
        entry.content = content
    }

    if (hostState != null) {
        DisposableEffect(hostState, entry) {
            hostState.show(entry)
            onDispose {
                hostState.dismiss(entry.id)
            }
        }
    } else {
        // Preview / standalone fallback when rendered without SparkSheetOverlayHost
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SparkTheme.colors.bgCanvas.copy(alpha = 0.76f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                SparkBottomSheetCard(
                    entry = entry,
                    maxSheetHeight = maxHeight * entry.maxHeightFraction,
                )
            }
        }
    }
}

@Composable
private fun SparkSheetOverlayLayer(
    hostState: SparkSheetHostState,
) {
    val colors = SparkTheme.colors
    val activeEntry = hostState.activeEntry
    var renderedEntry by remember { mutableStateOf<SparkSheetEntry?>(null) }

    if (activeEntry != null) {
        renderedEntry = activeEntry
    }

    BackHandler(enabled = activeEntry != null) {
        activeEntry?.onDismiss?.invoke()
    }

    AnimatedVisibility(
        visible = activeEntry != null,
        enter = fadeIn(animationSpec = tween(durationMillis = 220)),
        exit = fadeOut(animationSpec = tween(durationMillis = 180)),
        modifier = Modifier.fillMaxSize(),
    ) {
        DisposableEffect(Unit) {
            onDispose {
                if (hostState.activeEntry == null) {
                    renderedEntry = null
                }
            }
        }

        val entry = renderedEntry ?: return@AnimatedVisibility

        val scrimClickModifier = if (activeEntry != null) {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { hostState.activeEntry?.onDismiss?.invoke() },
            )
        } else {
            Modifier
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgCanvas.copy(alpha = 0.76f))
                .then(scrimClickModifier),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val maxSheetHeight = maxHeight * entry.maxHeightFraction

            key(entry.id) {
                SparkBottomSheetCard(
                    entry = entry,
                    maxSheetHeight = maxSheetHeight,
                    modifier = Modifier.animateEnterExit(
                        enter = slideInVertically(
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = 460f),
                            initialOffsetY = { fullHeight -> fullHeight },
                        ),
                        exit = slideOutVertically(
                            animationSpec = tween(durationMillis = 180),
                            targetOffsetY = { fullHeight -> fullHeight },
                        ),
                    ),
                )
            }
        }
    }
}

@Composable
private fun SparkBottomSheetCard(
    entry: SparkSheetEntry,
    maxSheetHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val spacing = SparkTheme.spacing
    val radii = SparkTheme.radii
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val sheetShape = RoundedCornerShape(topStart = radii.sheetTop, topEnd = radii.sheetTop)

    Column(
        modifier = modifier
            .then(entry.modifier)
            .fillMaxWidth()
            .heightIn(max = maxSheetHeight)
            .clip(sheetShape)
            .background(colors.surfaceTactile)
            .border(width = spacing.tactileBorderWidth, color = colors.borderTactile, shape = sheetShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = 12.dp,
                bottom = 24.dp,
            ),
    ) {
        // Slim drag handle
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 38.dp, height = 4.dp)
                .clip(RoundedCornerShape(radii.pill))
                .background(colors.borderTactile),
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Centered DisplayMedium title with optional 44dp touch-target close button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp),
        ) {
            BasicText(
                text = entry.title,
                style = typography.displayMedium.copy(
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = if (entry.showCloseButton) 48.dp else 8.dp),
            )

            if (entry.showCloseButton) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(44.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = "Close" }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                        ) {
                            feedback.performLightClick(view)
                            entry.onCloseClick()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        SheetCloseIcon(tint = colors.textSecondary, size = 14.dp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Independently scrollable body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(entry.bodySpacing),
            horizontalAlignment = entry.horizontalAlignment,
            content = entry.content,
        )

        // Pinned footer CTA with guaranteed 24.dp clearance above navigationBars/IME insets
        val footerContent = entry.footer
        if (footerContent != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = entry.horizontalAlignment,
                content = footerContent,
            )
        }
    }
}

@Composable
private fun SheetCloseIcon(
    tint: Color,
    size: Dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = 2.dp.toPx()
        drawLine(
            color = tint,
            start = Offset(w * 0.24f, h * 0.24f),
            end = Offset(w * 0.76f, h * 0.76f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.76f, h * 0.24f),
            end = Offset(w * 0.24f, h * 0.76f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}
