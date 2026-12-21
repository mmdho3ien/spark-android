package com.spark.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sparkPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "spark_preferences",
)

/**
 * Abstraction over local user feedback preferences for clean ViewModel injection and JVM testing.
 */
interface SparkPreferences {
    val hapticsEnabled: Flow<Boolean>
    val soundEnabled: Flow<Boolean>
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setSoundEnabled(enabled: Boolean)
}

/**
 * Local preferences DataStore for instant reads of user feedback settings and widget snapshot cache.
 */
@Singleton
class SparkPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : SparkPreferences, WidgetSnapshotStore {
    private val dataStore: DataStore<Preferences>
        get() = context.sparkPreferencesDataStore

    override val hapticsEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_HAPTICS_ENABLED] ?: true
    }

    override val soundEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_SOUND_ENABLED] ?: true
    }

    override val widgetSnapshot: Flow<WidgetSnapshot> = dataStore.data.map(::mapWidgetSnapshot)

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_HAPTICS_ENABLED] = enabled
        }
    }

    override suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_SOUND_ENABLED] = enabled
        }
    }

    override suspend fun readWidgetSnapshot(): WidgetSnapshot =
        mapWidgetSnapshot(dataStore.data.first())

    override suspend fun updateWidgetSnapshot(snapshot: WidgetSnapshot) {
        dataStore.edit { preferences ->
            preferences[KEY_WIDGET_STREAK] = snapshot.currentStreak.coerceAtLeast(0)
            preferences[KEY_WIDGET_FLAME_MOOD] = snapshot.flameMood.name
            preferences[KEY_WIDGET_STREAK_STATE] = snapshot.streakState.name
            preferences[KEY_WIDGET_STATUS_SUBTITLE] = snapshot.statusSubtitle
            preferences[KEY_WIDGET_SNAPSHOT_DATE] = snapshot.snapshotDate
            preferences[KEY_WIDGET_UPDATED_AT] = snapshot.updatedAtEpochMs
        }
    }

    companion object {
        private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        private val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")

        private val KEY_WIDGET_STREAK = intPreferencesKey("widget_current_streak")
        private val KEY_WIDGET_FLAME_MOOD = stringPreferencesKey("widget_flame_mood")
        private val KEY_WIDGET_STREAK_STATE = stringPreferencesKey("widget_streak_state")
        private val KEY_WIDGET_STATUS_SUBTITLE = stringPreferencesKey("widget_status_subtitle")
        private val KEY_WIDGET_SNAPSHOT_DATE = stringPreferencesKey("widget_snapshot_date")
        private val KEY_WIDGET_UPDATED_AT = longPreferencesKey("widget_updated_at_epoch_ms")

        /**
         * Observes the cached [WidgetSnapshot] directly from the shared `spark_preferences`
         * DataStore for non-Hilt entry points such as `SparkGlanceWidget`.
         */
        fun observeWidgetSnapshot(context: Context): Flow<WidgetSnapshot> =
            context.applicationContext.sparkPreferencesDataStore.data.map(::mapWidgetSnapshot)

        /**
         * Reads the current cached [WidgetSnapshot] once for immediate cold-start Glance rendering.
         */
        suspend fun readWidgetSnapshot(context: Context): WidgetSnapshot =
            mapWidgetSnapshot(context.applicationContext.sparkPreferencesDataStore.data.first())

        internal fun mapWidgetSnapshot(preferences: Preferences): WidgetSnapshot = WidgetSnapshot(
            currentStreak = (preferences[KEY_WIDGET_STREAK] ?: 0).coerceAtLeast(0),
            flameMood = WidgetSnapshot.parseFlameMood(preferences[KEY_WIDGET_FLAME_MOOD]),
            streakState = WidgetSnapshot.parseStreakState(preferences[KEY_WIDGET_STREAK_STATE]),
            statusSubtitle = preferences[KEY_WIDGET_STATUS_SUBTITLE]
                ?.takeIf { it.isNotBlank() }
                ?: WidgetSnapshot.DEFAULT_STATUS_SUBTITLE,
            snapshotDate = preferences[KEY_WIDGET_SNAPSHOT_DATE].orEmpty(),
            updatedAtEpochMs = preferences[KEY_WIDGET_UPDATED_AT] ?: 0L,
        )
    }
}
