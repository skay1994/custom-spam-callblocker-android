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
    fun `failing storage flow falls back to an empty state`() = runBlocking {
        val failing = flow<Preferences> { throw IOException("arquivo corrompido") }

        val emissions = failing.blockLogState().toList()

        assertEquals(1, emissions.size)
        assertTrue(emissions.single().entries.isEmpty())
        assertEquals(0L, emissions.single().totalBlocked)
    }

    @Test
    fun `valid storage flow is decoded with its total`() = runBlocking {
        val entries = listOf(BlockLogEntry("5511983334444", "553198333*", 123L))
        val preferences = preferencesOf(
            stringPreferencesKey("block_log_json") to BlockLogCodec.encode(entries),
        )

        val emissions = flow { emit(preferences) }.blockLogState().toList()

        assertEquals(entries, emissions.single().entries)
        assertEquals(1L, emissions.single().totalBlocked)
    }
}
