package dev.skay1994.callblocker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockLogCodecTest {

    @Test
    fun `append keeps only the last fifty entries`() {
        var current = emptyList<BlockLogEntry>()

        (1..60).forEach { index ->
            current = BlockLogCodec.append(
                current,
                BlockLogEntry(number = "55$index", pattern = "550303*", blockedAt = index.toLong()),
            )
        }

        assertEquals(50, current.size)
        assertEquals("5511", current.first().number)
        assertEquals("5560", current.last().number)
    }

    @Test
    fun `encode and decode round trip`() {
        val entries = listOf(
            BlockLogEntry(number = "5511983334444", pattern = "553198333*", blockedAt = 123L),
            BlockLogEntry(number = "14155550100", pattern = "", blockedAt = 456L),
        )

        assertEquals(entries, BlockLogCodec.decode(BlockLogCodec.encode(entries)))
    }

    @Test
    fun `invalid json decodes to an empty list`() {
        assertTrue(BlockLogCodec.decode("não é json").isEmpty())
    }
}
