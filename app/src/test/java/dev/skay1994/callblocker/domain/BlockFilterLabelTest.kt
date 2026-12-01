package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BlockFilterLabelTest {

    private val internationalLabel = "Chamadas de fora do Brasil"

    @Test
    fun `description wins and is trimmed`() {
        assertEquals(
            "Trabalho",
            BlockFilterLabel.of(" Trabalho ", "553198333*", internationalLabel),
        )
    }

    @Test
    fun `pattern is the fallback`() {
        assertEquals(
            "553198333*",
            BlockFilterLabel.of(null, " 553198333* ", internationalLabel),
        )
        assertEquals(
            "553198333*",
            BlockFilterLabel.of("   ", "553198333*", internationalLabel),
        )
    }

    @Test
    fun `international label is the last fallback`() {
        assertEquals(
            internationalLabel,
            BlockFilterLabel.of(null, "", internationalLabel),
        )
    }
}
