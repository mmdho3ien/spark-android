package com.spark.app.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.spark.app.core.time.SystemClockProvider

/**
 * BroadcastReceiver entry point for the Spark Living Home Screen Widget.
 */
class SparkWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SparkGlanceWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetMoodSchedulerWorker.scheduleNextAnchor(context, SystemClockProvider())
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetMoodSchedulerWorker.cancelScheduledAnchors(context)
    }
}
