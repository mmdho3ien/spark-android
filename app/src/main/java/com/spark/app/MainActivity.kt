package com.spark.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spark.app.core.designsystem.DesignSystemShowcaseScreen
import com.spark.app.core.designsystem.SparkTheme
import com.spark.app.core.feedback.FeedbackController
import com.spark.app.data.local.SparkPreferencesDataStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesDataStore: SparkPreferencesDataStore

    @Inject
    lateinit var feedbackController: FeedbackController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        setContent {
            val hapticsEnabled by preferencesDataStore.hapticsEnabled.collectAsStateWithLifecycle(
                initialValue = true,
            )
            val soundEnabled by preferencesDataStore.soundEnabled.collectAsStateWithLifecycle(
                initialValue = true,
            )
            val scope = rememberCoroutineScope()

            SparkTheme(feedbackController = feedbackController) {
                DesignSystemShowcaseScreen(
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    onHapticsChanged = { enabled ->
                        scope.launch { preferencesDataStore.setHapticsEnabled(enabled) }
                    },
                    onSoundChanged = { enabled ->
                        scope.launch { preferencesDataStore.setSoundEnabled(enabled) }
                    },
                )
            }
        }
    }
}
