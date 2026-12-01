package dev.skay1994.callblocker.data

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.preferencesOf
import dev.skay1994.callblocker.domain.AccentColor
import java.io.IOException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
    fun `accent defaults to gray and is persisted`() {
        assertEquals(AccentColor.GRAY, emptyPreferences().toAppSettings().accentColor)

        val preferences = mutablePreferencesOf()
        preferences.applyAccentColor(AccentColor.BLUE)

        assertEquals(AccentColor.BLUE, preferences.toAppSettings().accentColor)
    }

    @Test
    fun `unknown stored accent falls back to gray`() {
        val preferences = preferencesOf(SettingsKeys.ACCENT_COLOR to "MAGENTA")

        assertEquals(AccentColor.GRAY, preferences.toAppSettings().accentColor)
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
    fun `read failure keeps the last known settings`() = runBlocking {
        val off = AppSettings(notifyBlockedCalls = false, useSystemColor = false)
        val failing = flow<AppSettings> {
            emit(off)
            throw IOException("leitura falhou")
        }

        val emissions = failing.keepLastOnFailure().toList()

        assertEquals(listOf(off, off), emissions)
    }

    @Test
    fun `read failure before any value falls back to defaults`() = runBlocking {
        val failing = flow<AppSettings> { throw IOException("leitura falhou") }

        val emissions = failing.keepLastOnFailure().toList()

        assertEquals(listOf(DefaultAppSettings), emissions)
    }

    @Test
    fun `single stored value keeps the other default`() {
        val preferences = preferencesOf(SettingsKeys.NOTIFY_BLOCKED_CALLS to false)

        val settings = preferences.toAppSettings()

        assertFalse(settings.notifyBlockedCalls)
        assertTrue(settings.useSystemColor)
    }
}
