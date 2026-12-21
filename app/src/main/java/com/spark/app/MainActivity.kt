package com.spark.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.feedback.FeedbackController
import com.spark.app.navigation.SparkNavHost
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var feedbackController: FeedbackController

    private var navigateToTodayTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        if (savedInstanceState == null) {
            consumeOpenTodayIntent(intent)
        }

        setContent {
            SparkTheme(feedbackController = feedbackController) {
                SparkNavHost(
                    navigateToTodayTrigger = navigateToTodayTrigger,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeOpenTodayIntent(intent)
    }

    private fun consumeOpenTodayIntent(intent: Intent?) {
        if (intent == null) return
        val shouldOpenToday = intent.action == ACTION_OPEN_TODAY ||
            intent.getBooleanExtra(EXTRA_OPEN_TODAY, false)
        if (shouldOpenToday) {
            intent.removeExtra(EXTRA_OPEN_TODAY)
            if (intent.action == ACTION_OPEN_TODAY) {
                intent.action = null
            }
            navigateToTodayTrigger += 1
        }
    }

    companion object {
        const val ACTION_OPEN_TODAY: String = "com.spark.app.action.OPEN_TODAY"
        const val EXTRA_OPEN_TODAY: String = "com.spark.app.extra.OPEN_TODAY"
    }
}
