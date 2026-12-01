package dev.skay1994.callblocker.ui

import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.domain.RuleKind
import org.junit.Assert.assertEquals
import org.junit.Test

class BlockLogPresentationTest {

    private val internationalLabel = "Chamadas de fora do Brasil"

    @Test
    fun `description wins over the pattern`() {
        val entry = BlockLogEntry(
            number = "5531983334444",
            pattern = "553198333*",
            blockedAt = 1L,
            description = "Trabalho",
            kind = RuleKind.DDD,
        )

        assertEquals("Trabalho", BlockLogPresentation.filterLabel(entry, internationalLabel))
    }

    @Test
    fun `pattern is the fallback`() {
        val entry = BlockLogEntry(number = "5531983334444", pattern = "553198333*", blockedAt = 1L)

        assertEquals("553198333*", BlockLogPresentation.filterLabel(entry, internationalLabel))
    }

    @Test
    fun `international entries use the label`() {
        val entry = BlockLogEntry(
            number = "14155550100",
            pattern = "",
            blockedAt = 1L,
            kind = RuleKind.INTERNATIONAL,
        )

        assertEquals(internationalLabel, BlockLogPresentation.filterLabel(entry, internationalLabel))
    }
}
