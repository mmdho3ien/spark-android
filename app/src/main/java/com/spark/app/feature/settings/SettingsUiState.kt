package com.spark.app.feature.settings

import androidx.compose.runtime.Immutable
import com.spark.app.BuildConfig
import com.spark.app.domain.engine.RankInfo

/**
 * Immutable MVI UI state for the full-screen center-aligned Settings screen (T6.3).
 */
@Immutable
data class SettingsUiState(
    val isLoading: Boolean = true,
    val displayName: String = "Spark User",
    val email: String? = null,
    val rankInfo: RankInfo? = null,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val appVersionLabel: String = "Spark v${BuildConfig.VERSION_NAME}",
)
