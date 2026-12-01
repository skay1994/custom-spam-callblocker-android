package dev.skay1994.callblocker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { preferencesOf() },
)

internal object SettingsKeys {
    val NOTIFY_BLOCKED_CALLS = booleanPreferencesKey("notify_blocked_calls")
    val USE_SYSTEM_COLOR = booleanPreferencesKey("use_system_color")
}

internal fun Preferences.toAppSettings(): AppSettings = AppSettings(
    notifyBlockedCalls = this[SettingsKeys.NOTIFY_BLOCKED_CALLS] ?: true,
    useSystemColor = this[SettingsKeys.USE_SYSTEM_COLOR] ?: true,
)

class DataStoreSettingsRepository(context: Context) : SettingsRepository {

    private val dataStore = context.applicationContext.settingsDataStore

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences -> preferences.toAppSettings() }

    override suspend fun setNotifyBlockedCalls(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SettingsKeys.NOTIFY_BLOCKED_CALLS] = enabled
        }
    }

    override suspend fun setUseSystemColor(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[SettingsKeys.USE_SYSTEM_COLOR] = enabled
        }
    }
}
