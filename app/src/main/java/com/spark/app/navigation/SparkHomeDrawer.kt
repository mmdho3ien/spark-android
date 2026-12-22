package com.spark.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.FontDisplay
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.components.InvertedToggleSwitch
import com.spark.app.core.designsystem.components.SparkConfirmSheet
import com.spark.app.core.designsystem.components.TactileCard
import com.spark.app.core.designsystem.components.TactileCardVariant
import com.spark.app.feature.settings.SettingsUiState
import com.spark.app.feature.settings.SettingsViewModel
import kotlinx.coroutines.launch

/**
 * In-window Left Slide-Over Navigation Drawer built strictly on Compose Foundation & Animation
 * (zero Material 3 `ModalNavigationDrawer`, zero `Dialog`).
 *
 * Slides in from the left (`~82%` screen width) over a dimmed `#0B0B14` scrim with a subtle
 * right-edge peek of Home. Supports scrim tap, horizontal left-swipe drag, and system Back dismissal.
 */
@Composable
fun SparkHomeDrawer(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onNavigateFocusTimer: () -> Unit,
    onNavigateProjects: () -> Unit,
    onNavigateProgress: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SparkHomeDrawerOverlay(
        isOpen = isOpen,
        uiState = uiState,
        onDismiss = onDismiss,
        onNavigateFocusTimer = onNavigateFocusTimer,
        onNavigateProjects = onNavigateProjects,
        onNavigateProgress = onNavigateProgress,
        onHapticsChange = viewModel::setHapticsEnabled,
        onSoundChange = viewModel::setSoundEnabled,
        onSignOut = onSignOut,
        modifier = modifier,
    )
}

@Composable
private fun SparkHomeDrawerOverlay(
    isOpen: Boolean,
    uiState: SettingsUiState,
    onDismiss: () -> Unit,
    onNavigateFocusTimer: () -> Unit,
    onNavigateProjects: () -> Unit,
    onNavigateProgress: () -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SparkTheme.colors
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var showSignOutConfirm by remember { mutableStateOf(false) }

    val openFraction = remember { Animatable(if (isOpen) 1f else 0f) }

    LaunchedEffect(isOpen) {
        openFraction.animateTo(
            targetValue = if (isOpen) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f),
        )
    }

    BackHandler(enabled = isOpen) {
        onDismiss()
    }

    val currentFraction = openFraction.value
    if (isOpen || currentFraction > 0.005f) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val drawerWidth = (maxWidth * 0.82f).coerceAtMost(340.dp)
            val drawerWidthPx = with(density) { drawerWidth.toPx() }.coerceAtLeast(1f)

            // Dimmed scrim with right-edge peek of Home (tap anywhere on scrim to close)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.bgCanvas.copy(alpha = 0.68f * currentFraction))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )

            // Sliding drawer panel on Midnight Ink (#0B0B14)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = -drawerWidthPx * (1f - openFraction.value)
                    }
                    .pointerInput(drawerWidthPx, isOpen) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (openFraction.value < 0.72f) {
                                    onDismiss()
                                } else {
                                    scope.launch {
                                        openFraction.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f),
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    openFraction.animateTo(
                                        targetValue = if (isOpen) 1f else 0f,
                                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f),
                                    )
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val next = (openFraction.value + dragAmount / drawerWidthPx).coerceIn(0f, 1f)
                                scope.launch {
                                    openFraction.snapTo(next)
                                }
                            },
                        )
                    }
                    // Consume taps inside the drawer so they don't fall through to the scrim
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .background(colors.bgCanvas),
            ) {
                DrawerContentColumn(
                    uiState = uiState,
                    onNavigateFocusTimer = {
                        onDismiss()
                        onNavigateFocusTimer()
                    },
                    onNavigateProjects = {
                        onDismiss()
                        onNavigateProjects()
                    },
                    onNavigateProgress = {
                        onDismiss()
                        onNavigateProgress()
                    },
                    onHapticsChange = onHapticsChange,
                    onSoundChange = onSoundChange,
                    onRequestSignOut = { showSignOutConfirm = true },
                )

                // Crisp 1dp right edge hairline against the dimmed Home peek
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(colors.borderSubtle),
                )
            }
        }
    }

    if (showSignOutConfirm) {
        SparkConfirmSheet(
            title = "Sign Out?",
            message = "Your streaks and progress stay safely synced to your Google account.",
            confirmLabel = "Sign Out",
            onConfirm = {
                showSignOutConfirm = false
                onDismiss()
                onSignOut()
            },
            onDismiss = { showSignOutConfirm = false },
        )
    }
}

@Composable
private fun DrawerContentColumn(
    uiState: SettingsUiState,
    onNavigateFocusTimer: () -> Unit,
    onNavigateProjects: () -> Unit,
    onNavigateProgress: () -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onRequestSignOut: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val radii = SparkTheme.radii

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(22.dp))

            // 1. User Header: circular initial avatar, display name, email, Rank pill
            val initial = uiState.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceFeatured)
                        .border(1.5.dp, colors.accentPrimary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = initial,
                        style = typography.displayMedium.copy(
                            fontFamily = FontDisplay,
                            fontSize = 22.sp,
                            color = colors.accentPrimaryGlow,
                        ),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    BasicText(
                        text = uiState.displayName,
                        style = typography.sectionTitle.copy(
                            fontFamily = FontDisplay,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!uiState.email.isNullOrBlank()) {
                        BasicText(
                            text = uiState.email,
                            style = typography.bodySmall.copy(
                                color = colors.textSecondary,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            val rankInfo = uiState.rankInfo
            if (rankInfo != null) {
                Spacer(modifier = Modifier.height(14.dp))
                val badgeShape = RoundedCornerShape(radii.pill)
                Box(
                    modifier = Modifier
                        .clip(badgeShape)
                        .background(colors.semanticXp.copy(alpha = 0.14f))
                        .border(
                            width = 1.dp,
                            color = colors.semanticXp.copy(alpha = 0.35f),
                            shape = badgeShape,
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    BasicText(
                        text = "Rank ${rankInfo.rank} · ${rankInfo.title}",
                        style = typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.semanticXp,
                        ),
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            DrawerDivider()
            Spacer(modifier = Modifier.height(16.dp))

            // 2. Open-Canvas Quick Links
            BasicText(
                text = "JUMP TO",
                style = typography.sectionOverline.copy(color = colors.textMuted),
                modifier = Modifier.padding(bottom = 6.dp),
            )
            DrawerNavLinkRow(
                label = "Focus Timer",
                icon = { DrawerTimerIcon(tint = colors.accentPrimaryGlow, size = 20.dp) },
                onClick = onNavigateFocusTimer,
            )
            DrawerNavLinkRow(
                label = "Projects",
                icon = { DrawerProjectsIcon(tint = colors.subjectMint, size = 20.dp) },
                onClick = onNavigateProjects,
            )
            DrawerNavLinkRow(
                label = "Progress",
                icon = { DrawerProgressIcon(tint = colors.semanticXp, size = 20.dp) },
                onClick = onNavigateProgress,
            )

            Spacer(modifier = Modifier.height(16.dp))
            DrawerDivider()
            Spacer(modifier = Modifier.height(18.dp))

            // 3. Inline Feedback Preferences (wired to SparkPreferencesDataStore)
            BasicText(
                text = "FEEDBACK",
                style = typography.sectionOverline.copy(color = colors.textMuted),
                modifier = Modifier.padding(bottom = 12.dp),
            )
            DrawerPreferenceRow(
                label = "Haptic feedback",
                checked = uiState.hapticsEnabled,
                onCheckedChange = onHapticsChange,
            )
            Spacer(modifier = Modifier.height(16.dp))
            DrawerPreferenceRow(
                label = "Sound effects",
                checked = uiState.soundEnabled,
                onCheckedChange = onSoundChange,
            )

            Spacer(modifier = Modifier.height(24.dp))
        }

        // 4. Bottom Sign Out CTA + subtle version caption
        TactileCard(
            modifier = Modifier.fillMaxWidth(),
            variant = TactileCardVariant.Compact,
            containerColor = colors.surfaceTactile,
            borderColor = colors.semanticDanger.copy(alpha = 0.50f),
            lipColor = colors.semanticDangerLip.copy(alpha = 0.45f),
            onClick = onRequestSignOut,
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "Sign Out",
                    style = typography.titleMedium.copy(
                        color = colors.semanticDanger,
                        textAlign = TextAlign.Center,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        BasicText(
            text = uiState.appVersionLabel,
            style = typography.bodySmall.copy(
                fontSize = 11.sp,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
        )
    }
}

@Composable
private fun DrawerDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(SparkTheme.colors.borderSubtle),
    )
}

@Composable
private fun DrawerNavLinkRow(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(SparkTheme.radii.badge))
            .clickable(role = Role.Button) {
                feedback.performLightClick(view)
                onClick()
            }
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        icon()
        BasicText(
            text = label,
            style = typography.titleMedium.copy(
                fontSize = 16.sp,
                color = colors.textPrimary,
            ),
            modifier = Modifier.weight(1f),
        )
        DrawerChevronIcon(tint = colors.textMuted, size = 14.dp)
    }
}

@Composable
private fun DrawerPreferenceRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            style = typography.bodyMedium.copy(
                fontSize = 15.sp,
                color = colors.textPrimary,
            ),
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        InvertedToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun DrawerTimerIcon(
    tint: Color,
    size: Dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()
        val r = minOf(w, h) * 0.36f
        val center = Offset(w * 0.50f, h * 0.55f)
        drawCircle(color = tint.copy(alpha = 0.18f), radius = r, center = center)
        drawCircle(color = tint, radius = r, center = center, style = Stroke(width = stroke))
        drawLine(
            color = tint,
            start = Offset(w * 0.38f, h * 0.14f),
            end = Offset(w * 0.62f, h * 0.14f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x, center.y - r * 0.52f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x + r * 0.42f, center.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun DrawerProjectsIcon(
    tint: Color,
    size: Dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 1.9.dp.toPx()
        val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        val tileW = w * 0.34f
        val tileH = h * 0.34f
        val positions = listOf(
            Offset(w * 0.13f, h * 0.13f),
            Offset(w * 0.53f, h * 0.13f),
            Offset(w * 0.13f, h * 0.53f),
            Offset(w * 0.53f, h * 0.53f),
        )
        positions.forEachIndexed { idx, pos ->
            if (idx == 0) {
                drawRoundRect(color = tint.copy(alpha = 0.22f), topLeft = pos, size = Size(tileW, tileH), cornerRadius = corner)
            }
            drawRoundRect(color = tint, topLeft = pos, size = Size(tileW, tileH), cornerRadius = corner, style = Stroke(width = stroke))
        }
    }
}

@Composable
private fun DrawerProgressIcon(
    tint: Color,
    size: Dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barW = w * 0.18f
        val radius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        drawRoundRect(
            color = tint.copy(alpha = 0.45f),
            topLeft = Offset(w * 0.16f, h * 0.52f),
            size = Size(barW, h * 0.34f),
            cornerRadius = radius,
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.72f),
            topLeft = Offset(w * 0.41f, h * 0.34f),
            size = Size(barW, h * 0.52f),
            cornerRadius = radius,
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.66f, h * 0.16f),
            size = Size(barW, h * 0.70f),
            cornerRadius = radius,
        )
    }
}

@Composable
private fun DrawerChevronIcon(
    tint: Color,
    size: Dp,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.36f, h * 0.22f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.78f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}
