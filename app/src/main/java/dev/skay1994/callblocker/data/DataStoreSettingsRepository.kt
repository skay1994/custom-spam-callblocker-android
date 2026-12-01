package dev.skay1994.callblocker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.skay1994.callblocker.domain.AccentColor
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { preferencesOf() },
)

internal object SettingsKeys {
    val NOTIFY_BLOCKED_CALLS = booleanPreferencesKey("notify_blocked_calls")
    val USE_SYSTEM_COLOR = booleanPreferencesKey("use_system_color")
    val ACCENT_COLOR = stringPreferencesKey("accent_color")
}

internal val DefaultAppSettings = AppSettings()

internal fun Preferences.toAppSettings(): AppSettings = AppSettings(
    notifyBlockedCalls = this[SettingsKeys.NOTIFY_BLOCKED_CALLS] ?: DefaultAppSettings.notifyBlockedCalls,
    useSystemColor = this[SettingsKeys.USE_SYSTEM_COLOR] ?: DefaultAppSettings.useSystemColor,
    accentColor = this[SettingsKeys.ACCENT_COLOR]
        ?.let { stored -> AccentColor.entries.firstOrNull { color -> color.name == stored } }
        ?: DefaultAppSettings.accentColor,
)

internal fun MutablePreferences.applyNotifyBlockedCalls(enabled: Boolean) {
    this[SettingsKeys.NOTIFY_BLOCKED_CALLS] = enabled
}

internal fun MutablePreferences.applyUseSystemColor(enabled: Boolean) {
    this[SettingsKeys.USE_SYSTEM_COLOR] = enabled
}

internal fun MutablePreferences.applyAccentColor(color: AccentColor) {
    this[SettingsKeys.ACCENT_COLOR] = color.name
}

/**
 * Falha de leitura não volta para os defaults: emite o último valor conhecido, para nunca
 * reativar preferências que o usuário desligou.
 */
internal fun Flow<AppSettings>.keepLastOnFailure(): Flow<AppSettings> {
    val lastKnown = AtomicReference(DefaultAppSettings)

    return onEach { settings -> lastKnown.set(settings) }
        .catch { emit(lastKnown.get()) }
}

class DataStoreSettingsRepository(context: Context) : SettingsRepository {

    private val dataStore = context.applicationContext.settingsDataStore

    override val settings: Flow<AppSettings> = dataStore.data
        .map { preferences -> preferences.toAppSettings() }
        .keepLastOnFailure()

    override suspend fun setNotifyBlockedCalls(enabled: Boolean) {
        dataStore.edit { preferences -> preferences.applyNotifyBlockedCalls(enabled) }
    }

    override suspend fun setUseSystemColor(enabled: Boolean) {
        dataStore.edit { preferences -> preferences.applyUseSystemColor(enabled) }
    }

    override suspend fun setAccentColor(color: AccentColor) {
        dataStore.edit { preferences -> preferences.applyAccentColor(color) }
    }
}
