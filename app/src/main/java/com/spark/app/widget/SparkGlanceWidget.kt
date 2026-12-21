package com.spark.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.spark.app.MainActivity
import com.spark.app.R
import com.spark.app.data.local.SparkPreferencesDataStore
import com.spark.app.data.local.WidgetSnapshot

/**
 * Spark Living Home Screen Widget built with Jetpack Glance (zero Material 3 stock chrome).
 *
 * Behavioral contract:
 * - Renders the Purple Flame mascot mood artwork, current streak count, and subtle status subtitle
 *   on a Midnight Ink (`#0B0B14`) rounded container.
 * - Contains ZERO quick-complete buttons or task checkboxes.
 * - Tapping anywhere on the widget launches [MainActivity] directly to the `Today` tab.
 */
class SparkGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            COMPACT_SQUARE_SIZE,
            WIDE_CARD_SIZE,
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialSnapshot = SparkPreferencesDataStore.readWidgetSnapshot(context)
        val snapshotFlow = SparkPreferencesDataStore.observeWidgetSnapshot(context)

        provideContent {
            val snapshot by snapshotFlow.collectAsState(initial = initialSnapshot)
            SparkWidgetContent(snapshot = snapshot)
        }
    }

    companion object {
        private val COMPACT_SQUARE_SIZE = DpSize(110.dp, 110.dp)
        private val WIDE_CARD_SIZE = DpSize(210.dp, 110.dp)
        private val WIDE_BREAKPOINT_WIDTH = 200.dp

        internal fun createOpenTodayIntent(context: Context): Intent =
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_TODAY
                putExtra(MainActivity.EXTRA_OPEN_TODAY, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
    }
}

@Composable
private fun SparkWidgetContent(snapshot: WidgetSnapshot) {
    val context = LocalContext.current
    val size = LocalSize.current
    val isWide = size.width >= 200.dp
    val openTodayAction = actionStartActivity(SparkGlanceWidget.createOpenTodayIntent(context))

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(ImageProvider(SparkWidgetAssets.containerDrawableRes(snapshot.flameMood)))
            .cornerRadius(22.dp)
            .clickable(openTodayAction)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isWide) {
            WideWidgetLayout(snapshot = snapshot)
        } else {
            CompactWidgetLayout(snapshot = snapshot)
        }
    }
}

@Composable
private fun CompactWidgetLayout(snapshot: WidgetSnapshot) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            provider = ImageProvider(SparkWidgetAssets.mascotDrawableRes(snapshot.flameMood)),
            contentDescription = "Spark mascot: ${snapshot.flameMood.displayName}",
            modifier = GlanceModifier.size(62.dp),
            contentScale = ContentScale.Fit,
        )

        Spacer(modifier = GlanceModifier.height(4.dp))

        Text(
            text = SparkWidgetAssets.compactStreakLabel(snapshot),
            style = TextStyle(
                color = ColorProvider(SparkWidgetAssets.TextPrimary),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )

        Spacer(modifier = GlanceModifier.height(2.dp))

        Text(
            text = SparkWidgetAssets.resolvedSubtitle(snapshot),
            style = TextStyle(
                color = ColorProvider(SparkWidgetAssets.subtitleColor(snapshot)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun WideWidgetLayout(snapshot: WidgetSnapshot) {
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.Start,
    ) {
        Image(
            provider = ImageProvider(SparkWidgetAssets.mascotDrawableRes(snapshot.flameMood)),
            contentDescription = "Spark mascot: ${snapshot.flameMood.displayName}",
            modifier = GlanceModifier.size(76.dp),
            contentScale = ContentScale.Fit,
        )

        Spacer(modifier = GlanceModifier.width(12.dp))

        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.Start,
        ) {
            Box(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.bg_widget_streak_pill))
                    .cornerRadius(999.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = SparkWidgetAssets.moodEyebrow(snapshot),
                    style = TextStyle(
                        color = ColorProvider(SparkWidgetAssets.eyebrowColor(snapshot)),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Text(
                text = SparkWidgetAssets.wideStreakLabel(snapshot),
                modifier = GlanceModifier.fillMaxWidth(),
                style = TextStyle(
                    color = ColorProvider(SparkWidgetAssets.TextPrimary),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )

            Spacer(modifier = GlanceModifier.height(2.dp))

            Text(
                text = SparkWidgetAssets.resolvedSubtitle(snapshot),
                modifier = GlanceModifier.fillMaxWidth(),
                style = TextStyle(
                    color = ColorProvider(SparkWidgetAssets.subtitleColor(snapshot)),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 2,
            )
        }
    }
}
