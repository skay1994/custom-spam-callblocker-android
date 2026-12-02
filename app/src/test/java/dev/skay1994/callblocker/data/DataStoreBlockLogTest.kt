package dev.skay1994.callblocker.data

import android.content.Context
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

    @Test
    fun `remove deletes exactly one legacy duplicate`() = runBlocking {
        val log = DataStoreBlockLog(context)
        log.clear()
        val entry = legacyEntry(blockedAt = 1L)
        log.record(entry)
        log.record(entry)

        log.remove(entry)

        assertEquals(listOf(entry), log.entries.first())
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

        assertEquals(listOf(first, second, third), log.entries.first())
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
