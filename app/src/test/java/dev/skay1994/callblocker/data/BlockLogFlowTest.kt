package dev.skay1994.callblocker.data

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockLogFlowTest {

    @Test
    fun `failing storage flow falls back to an empty list`() = runBlocking {
        val failing = flow<Preferences> { throw IOException("arquivo corrompido") }

        val emissions = failing.blockLogEntries().toList()

        assertEquals(1, emissions.size)
        assertTrue(emissions.single().isEmpty())
    }

    @Test
    fun `valid storage flow is decoded`() = runBlocking {
        val entries = listOf(BlockLogEntry("5511983334444", "553198333*", 123L))
        val preferences = preferencesOf(
            stringPreferencesKey("block_log_json") to BlockLogCodec.encode(entries),
        )

        val emissions = flow { emit(preferences) }.blockLogEntries().toList()

        assertEquals(entries, emissions.single())
    }
}
