package dev.skay1994.callblocker.data

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.preferencesOf
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsPreferencesTest {

    @Test
    fun `defaults are enabled`() {
        val settings = emptyPreferences().toAppSettings()

        assertTrue(settings.notifyBlockedCalls)
        assertTrue(settings.useSystemColor)
    }

    @Test
    fun `stored values are read`() {
        val preferences = preferencesOf(
            SettingsKeys.NOTIFY_BLOCKED_CALLS to false,
            SettingsKeys.USE_SYSTEM_COLOR to false,
        )

        val settings = preferences.toAppSettings()

        assertFalse(settings.notifyBlockedCalls)
        assertFalse(settings.useSystemColor)
    }

    @Test
    fun `writing the notification toggle is persisted`() {
        val preferences = mutablePreferencesOf()

        preferences.applyNotifyBlockedCalls(false)
        assertFalse(preferences.toAppSettings().notifyBlockedCalls)

        preferences.applyNotifyBlockedCalls(true)
        assertTrue(preferences.toAppSettings().notifyBlockedCalls)
    }

    @Test
    fun `writing the system color toggle is persisted`() {
        val preferences = mutablePreferencesOf()

        preferences.applyUseSystemColor(false)
        assertFalse(preferences.toAppSettings().useSystemColor)

        preferences.applyUseSystemColor(true)
        assertTrue(preferences.toAppSettings().useSystemColor)
    }

    @Test
    fun `single stored value keeps the other default`() {
        val preferences = preferencesOf(SettingsKeys.NOTIFY_BLOCKED_CALLS to false)

        val settings = preferences.toAppSettings()

        assertFalse(settings.notifyBlockedCalls)
        assertTrue(settings.useSystemColor)
    }
}
