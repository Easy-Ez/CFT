package cc.wecando.cft.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Define the DataStore instance at the top level, tied to the application context
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Repository for handling all application settings, backed by Jetpack DataStore.
 * This class provides a clean API for other parts of the app to read and write settings.
 */
class SettingsRepository(private val context: Context) {

    // Using a companion object to hold keys is a good practice for centralization.
    private object SettingsKeys {
        // General Settings
        val THEME = stringPreferencesKey("theme_preference")

        // Default Test Values
        val DEFAULT_MAX_LATENCY = intPreferencesKey("default_max_latency")
        val DEFAULT_TAKE_COUNT = intPreferencesKey("default_take_count")

        // ... other keys will be added here
    }

    // --- Theme Setting --- //
    val themeFlow: Flow<String> = context.dataStore.data
        .map { preferences ->
            // Read the theme, defaulting to "SYSTEM"
            preferences[SettingsKeys.THEME] ?: "SYSTEM"
        }

    suspend fun saveTheme(theme: String) {
        context.dataStore.edit {
            it[SettingsKeys.THEME] = theme
        }
    }

    // --- Default Max Latency Setting --- //
    val defaultMaxLatencyFlow: Flow<Int> = context.dataStore.data
        .map { preferences ->
            // Read the value, defaulting to 400
            preferences[SettingsKeys.DEFAULT_MAX_LATENCY] ?: 400
        }

    suspend fun saveDefaultMaxLatency(latency: Int) {
        context.dataStore.edit {
            it[SettingsKeys.DEFAULT_MAX_LATENCY] = latency
        }
    }

    // --- Default Take Count Setting --- //
    val defaultTakeCountFlow: Flow<Int> = context.dataStore.data
        .map { preferences ->
            // Read the value, defaulting to 20
            preferences[SettingsKeys.DEFAULT_TAKE_COUNT] ?: 20
        }

    suspend fun saveDefaultTakeCount(count: Int) {
        context.dataStore.edit {
            it[SettingsKeys.DEFAULT_TAKE_COUNT] = count
        }
    }

    // Add other settings accessors here...
}
