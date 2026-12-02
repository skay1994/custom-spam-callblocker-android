package dev.skay1994.callblocker.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RecentEntriesTest {

    private val day = 24L * 60L * 60L * 1000L
    private val now = 1_700_000_000_000L

    private fun entry(blockedAt: Long, id: String = blockedAt.toString()) = BlockLogEntry(
        number = "5511988887777",
        pattern = "",
        blockedAt = blockedAt,
        id = id,
    )

    @Test
    fun `keeps entries inside the seven day window`() {
        val inside = listOf(entry(now), entry(now - 6 * day), entry(now - day))
        val outside = entry(now - 8 * day)

        assertEquals(inside, recentEntries(inside + outside, now))
    }

    @Test
    fun `the exact seven day border is included`() {
        val border = entry(now - 7 * day)

        assertEquals(listOf(border), recentEntries(listOf(border), now))
    }

    @Test
    fun `one millisecond before the border is dropped`() {
        val outside = entry(now - 7 * day - 1)

        assertEquals(emptyList<BlockLogEntry>(), recentEntries(listOf(outside), now))
    }

    @Test
    fun `empty list stays empty`() {
        assertEquals(emptyList<BlockLogEntry>(), recentEntries(emptyList(), now))
    }
}
