package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.RuleKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun `new metadata round trips`() {
        val entries = listOf(
            BlockLogEntry(
                number = "5531983334444",
                pattern = "553198333*",
                blockedAt = 10L,
                description = "Trabalho",
                kind = RuleKind.DDD,
                id = "entry-1",
            ),
        )

        val decoded = BlockLogCodec.decode(BlockLogCodec.encode(entries))

        assertEquals(entries, decoded)
        assertEquals("entry-1", decoded.single().id)
    }

    @Test
    fun `legacy entry without metadata is read`() {
        val legacy = """[{"number":"5511983334444","pattern":"553198333*","blockedAt":5}]"""

        val entry = BlockLogCodec.decode(legacy).single()

        assertEquals("5511983334444", entry.number)
        assertEquals("553198333*", entry.pattern)
        assertNull(entry.description)
        assertNull(entry.kind)
        assertEquals("", entry.id)
    }

    @Test
    fun `encode is idempotent`() {
        val entries = listOf(
            BlockLogEntry("5531983334444", "553198333*", 10L, description = "Trabalho", kind = RuleKind.DDD),
        )

        val encoded = BlockLogCodec.encode(entries)

        assertEquals(encoded, BlockLogCodec.encode(BlockLogCodec.decode(encoded)))
    }

    @Test
    fun `invalid json decodes to an empty list`() {
        assertTrue(BlockLogCodec.decode("não é json").isEmpty())
    }
}
