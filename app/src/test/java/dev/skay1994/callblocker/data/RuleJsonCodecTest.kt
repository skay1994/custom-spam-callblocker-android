package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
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
            kind = RuleKind.PATTERN,
            enabled = true,
            sourceId = "lista-anatel",
            label = "Celular",
        ),
        FilterRule(
            id = "2b7d",
            pattern = "0303*",
            action = FilterAction.ALLOW,
            kind = RuleKind.PREFIX,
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

        val document = RuleJsonCodec.decodeDocument(exported)

        assertNotNull(document)
        assertEquals(FilterBackup.CURRENT_VERSION, document?.version)
        assertEquals(false, document?.protectionEnabled)
        assertEquals(rules, document?.filters)
        assertEquals(FilterAction.BLOCK, document?.filters?.first()?.action)
        assertEquals(RuleKind.PREFIX, document?.filters?.last()?.kind)
        assertEquals(true, document?.filters?.first()?.enabled)
        assertEquals("lista-anatel", document?.filters?.first()?.sourceId)
    }

    @Test
    fun `legacy filter without kind decodes as pattern`() {
        val legacy = """{"version":1,"protectionEnabled":true,"filters":[{"id":"a","pattern":"0303*","action":"BLOCK","enabled":true}]}"""

        val document = RuleJsonCodec.decodeDocument(legacy)

        assertEquals(RuleKind.PATTERN, document?.filters?.single()?.kind)
        assertEquals("0303*", document?.filters?.single()?.pattern)
    }

    @Test
    fun `international rule round trip keeps the kind`() {
        val rules = listOf(
            FilterRule(id = "i", pattern = "", action = FilterAction.BLOCK, kind = RuleKind.INTERNATIONAL),
            FilterRule(id = "d", pattern = "11*", action = FilterAction.ALLOW, kind = RuleKind.DDD),
        )

        val exported = RuleJsonCodec.encodeExport(FilterBackup(protectionEnabled = true, filters = rules))
        val decoded = RuleJsonCodec.decodeDocument(exported)

        assertEquals(rules, decoded?.filters)
        assertEquals(RuleKind.INTERNATIONAL, decoded?.filters?.first()?.kind)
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
        assertTrue(exported.contains("\"kind\""))
    }

    @Test
    fun `bare array document is accepted`() {
        val document = RuleJsonCodec.decodeDocument(
            """[{"id":"a","pattern":"11*","action":"BLOCK","enabled":true}]""",
        )

        assertNotNull(document)
        assertEquals(listOf("11*"), document?.filters?.map { it.pattern })
        assertEquals(RuleKind.PATTERN, document?.filters?.single()?.kind)
        assertNull(document?.protectionEnabled)
    }

    @Test
    fun `document without protection key stays null`() {
        val document = RuleJsonCodec.decodeDocument(
            """{"version":1,"filters":[{"id":"a","pattern":"11*","action":"BLOCK"}]}""",
        )

        assertNull(document?.protectionEnabled)
        assertEquals(1, document?.version)
    }

    @Test
    fun `storage round trip keeps rules`() {
        val stored = RuleJsonCodec.encodeStorage(FilterBackup(protectionEnabled = true, filters = rules))

        assertEquals(rules, RuleJsonCodec.decodeBackup(stored)?.filters)
    }

    @Test
    fun `invalid json decodes to null`() {
        assertNull(RuleJsonCodec.decodeBackup("não é json"))
        assertNull(RuleJsonCodec.decodeBackup(""))
        assertNull(RuleJsonCodec.decodeDocument("não é json"))
        assertNull(RuleJsonCodec.decodeDocument(""))
        assertNull(RuleJsonCodec.decodeDocument("[1,2]"))
    }
}
