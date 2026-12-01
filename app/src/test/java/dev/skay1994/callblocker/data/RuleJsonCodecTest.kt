package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleJsonCodecTest {

    private val rules = listOf(
        FilterRule(
            id = "8f1c",
            pattern = "3198333*",
            action = FilterAction.BLOCK,
            enabled = true,
            sourceId = "lista-anatel",
            label = "Celular",
        ),
        FilterRule(
            id = "2b7d",
            pattern = "0303*",
            action = FilterAction.ALLOW,
            enabled = false,
            sourceId = null,
        ),
    )

    @Test
    fun `export and import round trip preserves every field`() {
        val exported = RuleJsonCodec.encodeExport(
            FilterBackup(
                exportedAt = "2026-12-01T10:00:00Z",
                protectionEnabled = false,
                filters = rules,
            ),
        )

        val decoded = RuleJsonCodec.decode(exported)

        assertNotNull(decoded)
        assertEquals(FilterBackup.CURRENT_VERSION, decoded?.version)
        assertEquals("2026-12-01T10:00:00Z", decoded?.exportedAt)
        assertEquals(false, decoded?.protectionEnabled)
        assertEquals(rules, decoded?.filters)
        assertEquals(FilterAction.BLOCK, decoded?.filters?.first()?.action)
        assertEquals(true, decoded?.filters?.first()?.enabled)
        assertEquals("lista-anatel", decoded?.filters?.first()?.sourceId)
    }

    @Test
    fun `exported document carries version protection and filters`() {
        val exported = RuleJsonCodec.encodeExport(
            FilterBackup(
                exportedAt = "2026-12-01T10:00:00Z",
                protectionEnabled = true,
                filters = rules,
            ),
        )

        assertTrue(exported.contains("\"version\""))
        assertTrue(exported.contains("\"exportedAt\""))
        assertTrue(exported.contains("\"protectionEnabled\""))
        assertTrue(exported.contains("\"filters\""))
    }

    @Test
    fun `storage round trip keeps rules`() {
        val stored = RuleJsonCodec.encodeStorage(FilterBackup(protectionEnabled = true, filters = rules))

        assertEquals(rules, RuleJsonCodec.decode(stored)?.filters)
    }

    @Test
    fun `invalid json decodes to null`() {
        assertNull(RuleJsonCodec.decode("não é json"))
        assertNull(RuleJsonCodec.decode(""))
        assertNull(RuleJsonCodec.decode("{"))
        assertNull(RuleJsonCodec.decode("[1,2]"))
    }
}
