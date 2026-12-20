package com.spark.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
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
 * Local preferences DataStore for instant reads of user feedback settings and lightweight app state.
 */
@Singleton
class SparkPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : SparkPreferences {
    private val dataStore: DataStore<Preferences>
        get() = context.sparkPreferencesDataStore

    override val hapticsEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_HAPTICS_ENABLED] ?: true
    }

    override val soundEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_SOUND_ENABLED] ?: true
    }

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

    private companion object {
        val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    }
}
