package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.AccentColor
import kotlinx.coroutines.flow.Flow

data class AppSettings(
    val notifyBlockedCalls: Boolean = true,
    val useSystemColor: Boolean = true,
    val accentColor: AccentColor = AccentColor.GRAY,
)

interface SettingsRepository {

    val settings: Flow<AppSettings>

    suspend fun setNotifyBlockedCalls(enabled: Boolean)

    suspend fun setUseSystemColor(enabled: Boolean)

    suspend fun setAccentColor(color: AccentColor)
}
