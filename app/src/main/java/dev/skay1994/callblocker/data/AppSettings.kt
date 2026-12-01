package dev.skay1994.callblocker.data

import kotlinx.coroutines.flow.Flow

data class AppSettings(
    val notifyBlockedCalls: Boolean = true,
    val useSystemColor: Boolean = true,
)

interface SettingsRepository {

    val settings: Flow<AppSettings>

    suspend fun setNotifyBlockedCalls(enabled: Boolean)

    suspend fun setUseSystemColor(enabled: Boolean)
}
