package com.spark.app.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spark.app.core.designsystem.SparkTheme

/**
 * Open-canvas centered empty state rendered directly on Midnight Ink (#0B0B14) with zero
 * surrounding card box chrome.
 *
 * Features an optional subtle icon/emblem, bold condensed display headline, short muted subtitle,
 * and an optional centered [PrimaryPillButton] call-to-action.
 */
@Composable
fun SparkEmptyState(
    headline: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    ctaLeadingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = SparkTheme.colors
    val typography = SparkTheme.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Box(contentAlignment = Alignment.Center) {
                icon()
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        BasicText(
            text = headline,
            style = typography.displayMedium.copy(
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            ),
        )

        Spacer(modifier = Modifier.height(8.dp))

        BasicText(
            text = subtitle,
            style = typography.bodyMedium.copy(
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            ),
            modifier = Modifier.widthIn(max = 300.dp),
        )

        if (ctaLabel != null && onCtaClick != null) {
            Spacer(modifier = Modifier.height(24.dp))
            PrimaryPillButton(
                text = ctaLabel,
                onClick = onCtaClick,
                leadingIcon = ctaLeadingIcon,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .fillMaxWidth(),
            )
        }
    }
}
