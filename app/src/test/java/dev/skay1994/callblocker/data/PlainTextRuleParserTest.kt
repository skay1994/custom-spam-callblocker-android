package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlainTextRuleParserTest {

    @Test
    fun `valid lines become canonical enabled block rules`() {
        val content = """
            # Lista de telemarketing
            0303*
            3198333*

            0800*
        """.trimIndent()

        val parsed = PlainTextRuleParser.parse(content)

        assertEquals(listOf("550303*", "553198333*", "550800*"), parsed.rules.map { it.pattern })
        assertTrue(parsed.rules.all { it.action == FilterAction.BLOCK })
        assertTrue(parsed.rules.all { it.enabled })
        assertEquals(0, parsed.ignoredLines)
    }

    @Test
    fun `invalid lines are ignored and counted`() {
        val content = """
            0303*
            31a
            3
            3199*
        """.trimIndent()

        val parsed = PlainTextRuleParser.parse(content)

        assertEquals(listOf("550303*", "553199*"), parsed.rules.map { it.pattern })
        assertEquals(2, parsed.ignoredLines)
    }

    @Test
    fun `blank lines and comments are neither imported nor counted as invalid`() {
        val parsed = PlainTextRuleParser.parse("\n# comentário\n\n")

        assertTrue(parsed.rules.isEmpty())
        assertEquals(0, parsed.ignoredLines)
    }

    @Test
    fun `byte order mark is not treated as part of the first pattern`() {
        val parsed = PlainTextRuleParser.parse("\uFEFF0303*")

        assertEquals(listOf("550303*"), parsed.rules.map { it.pattern })
        assertEquals(0, parsed.ignoredLines)
    }
}
