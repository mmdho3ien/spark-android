package com.spark.app.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.designsystem.tabular

/**
 * Tab descriptor for [SparkUnderlineTabs].
 */
@Immutable
data class UnderlineTabItem<T>(
    val value: T,
    val label: String,
    val badge: String? = null,
)

/**
 * Lightweight horizontal underline tab bar built strictly on Compose Foundation & Animation.
 *
 * Renders a crisp 1dp [SparkColors.borderSubtle] bottom track and a smoothly animated 2.5dp
 * Lavender ([SparkColors.accentPrimary]) active indicator bar with zero heavy box chrome.
 */
@Composable
fun <T> SparkUnderlineTabs(
    tabs: List<UnderlineTabItem<T>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) return

    val colors = SparkTheme.colors
    val typography = SparkTheme.typography
    val feedback = SparkTheme.feedback
    val view = LocalView.current

    val selectedIndex = tabs.indexOfFirst { it.value == selected }.coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp),
    ) {
        val tabWidth = maxWidth / tabs.size
        val indicatorOffsetX by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
            label = "underlineTabIndicatorOffset",
        )

        // Subtle 1dp full-width baseline track
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.borderSubtle),
        )

        // Crisp 2.5dp Lavender active underline bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset { IntOffset(x = indicatorOffsetX.roundToPx(), y = 0) }
                .width(tabWidth)
                .height(2.5.dp)
                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                .background(colors.accentPrimary),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val isSelected = tab.value == selected
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
                    label = "underlineTabLabelColor",
                )
                val badgeColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accentPrimaryGlow else colors.textMuted,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 500f),
                    label = "underlineTabBadgeColor",
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics { this.selected = isSelected }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) {
                            feedback.performLightClick(view)
                            if (!isSelected) {
                                onSelected(tab.value)
                            }
                        }
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = tab.label,
                        style = typography.bodyMedium.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = labelColor,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (tab.badge != null) {
                        BasicText(
                            text = tab.badge,
                            style = typography.bodySmall.tabular().copy(
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
