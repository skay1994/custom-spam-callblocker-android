package dev.skay1994.callblocker.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DataStoreBlockLogTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private suspend fun DataStoreBlockLog.snapshot(): BlockLogState = state.first()

    @Test
    fun `remove deletes exactly one legacy duplicate`() = runBlocking {
        val log = DataStoreBlockLog(context)
        log.clear()
        val entry = legacyEntry(blockedAt = 1L)
        log.record(entry)
        log.record(entry)

        log.remove(entry)

        assertEquals(listOf(entry), log.snapshot().entries)
    }

    @Test
    fun `insertIfMissing keeps concurrent blocks and does not duplicate`() = runBlocking {
        val log = DataStoreBlockLog(context)
        log.clear()
        val first = entry("b1", blockedAt = 1L)
        val second = entry("b2", blockedAt = 2L)
        log.record(first)
        log.record(second)

        log.remove(first)
        val third = entry("b3", blockedAt = 3L)
        log.record(third)
        log.insertIfMissing(first)
        log.insertIfMissing(first)

        assertEquals(listOf(first, second, third), log.snapshot().entries)
    }

    @Test
    fun `record increments the lifetime total and remove does not decrement`() = runBlocking {
        val log = DataStoreBlockLog(context)
        log.clear()
        val first = entry("b1", blockedAt = 1L)
        val second = entry("b2", blockedAt = 2L)
        log.record(first)
        log.record(second)

        assertEquals(2L, log.snapshot().totalBlocked)

        log.remove(first)

        assertEquals(2L, log.snapshot().totalBlocked)
        assertEquals(listOf(second), log.snapshot().entries)
    }

    @Test
    fun `clear resets the lifetime total`() = runBlocking {
        val log = DataStoreBlockLog(context)
        log.clear()
        log.record(entry("b1", blockedAt = 1L))

        log.clear()

        assertEquals(0L, log.snapshot().totalBlocked)
        assertEquals(emptyList<BlockLogEntry>(), log.snapshot().entries)
    }

    @Test
    fun `missing total migrates from the stored entries`() = runBlocking {
        val log = DataStoreBlockLog(context)
        log.clear()
        context.applicationContext.blockLogDataStore.edit { preferences ->
            preferences[BlockLogKeys.ENTRIES] = BlockLogCodec.encode(
                listOf(entry("l1", blockedAt = 1L), entry("l2", blockedAt = 2L)),
            )
            preferences.remove(BlockLogKeys.TOTAL_BLOCKED)
        }

        assertEquals(2L, log.snapshot().totalBlocked)

        log.record(entry("l3", blockedAt = 3L))

        assertEquals(3L, log.snapshot().totalBlocked)
        assertEquals(3, log.snapshot().entries.size)
    }

    @Test
    fun `removing an unknown entry still migrates the legacy total`() = runBlocking {
        val log = DataStoreBlockLog(context)
        log.clear()
        context.applicationContext.blockLogDataStore.edit { preferences ->
            preferences[BlockLogKeys.ENTRIES] = BlockLogCodec.encode(
                listOf(entry("l1", blockedAt = 1L), entry("l2", blockedAt = 2L)),
            )
            preferences.remove(BlockLogKeys.TOTAL_BLOCKED)
        }

        log.remove(entry("missing", blockedAt = 3L))

        val stored = context.applicationContext.blockLogDataStore.data.first()
        assertEquals(2L, stored[BlockLogKeys.TOTAL_BLOCKED])
    }

    @Test
    fun `clear then replace fifty entries keeps the total at fifty`() = runBlocking {
        val log = DataStoreBlockLog(context)
        log.clear()
        val entries = (1..50).map { index -> entry("r$index", blockedAt = index.toLong()) }

        log.replace(entries)

        val state = log.snapshot()
        assertEquals(50, state.entries.size)
        assertEquals(50L, state.totalBlocked)
    }

    @Test
    fun `replace preserves a larger existing total`() = runBlocking {
        val log = DataStoreBlockLog(context)
        log.clear()
        repeat(5) { index -> log.record(entry("r$index", blockedAt = index.toLong())) }

        log.replace(listOf(entry("x", blockedAt = 10L)))

        val state = log.snapshot()
        assertEquals(1, state.entries.size)
        assertEquals(5L, state.totalBlocked)
    }

    @Test
    fun `fifty one records keep fifty entries and total fifty one`() = runBlocking {
        val log = DataStoreBlockLog(context)
        log.clear()

        (1..51).forEach { index -> log.record(entry("r$index", blockedAt = index.toLong())) }

        val state = log.snapshot()
        assertEquals(50, state.entries.size)
        assertEquals(51L, state.totalBlocked)
    }

    @Test
    fun `undo after clear keeps the invariant`() = runBlocking {
        val log = DataStoreBlockLog(context)
        log.clear()
        val entry = entry("u1", blockedAt = 1L)
        log.record(entry)
        log.remove(entry)
        log.clear()

        log.insertIfMissing(entry)

        val state = log.snapshot()
        assertEquals(listOf(entry), state.entries)
        assertEquals(1L, state.totalBlocked)
    }

    private fun entry(id: String, blockedAt: Long) = BlockLogEntry(
        number = "5511988887777",
        pattern = "550303*",
        blockedAt = blockedAt,
        id = id,
    )

    private fun legacyEntry(blockedAt: Long) = BlockLogEntry(
        number = "5511988887777",
        pattern = "550303*",
        blockedAt = blockedAt,
        id = "",
    )
}
