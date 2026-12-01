package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    private val rule = FilterRule(
        id = "rule-1",
        pattern = "553198333*",
        action = FilterAction.BLOCK,
        kind = RuleKind.PATTERN,
        description = "Trabalho",
    )

    private val block = BlockLogEntry(
        number = "5531983334444",
        pattern = "553198333*",
        blockedAt = 10L,
        description = "Trabalho",
        kind = RuleKind.PATTERN,
        id = "block-1",
    )

    private val settings = BackupSettings(
        filters = listOf(rule),
        protectionEnabled = false,
        notifyBlockedCalls = false,
        useSystemColor = true,
        accentColor = "TEAL",
    )

    private fun decode(text: String): BackupDecodeResult.Success =
        BackupCodec.decode(text) as BackupDecodeResult.Success

    @Test
    fun `round trip of every kind preserves only its sections`() {
        listOf(BackupKind.ALL, BackupKind.SETTINGS, BackupKind.LOG).forEach { kind ->
            val envelope = BackupEnvelope(
                kind = kind,
                exportedAt = "2026-12-01T18:00:00Z",
                settings = if (kind == BackupKind.LOG) null else settings,
                blockLog = if (kind == BackupKind.SETTINGS) null else listOf(block),
            )

            val decoded = decode(BackupCodec.encode(envelope)).backup

            assertEquals(kind, decoded.kind)
            assertEquals(BackupEnvelope.CURRENT_VERSION, decoded.version)
            if (kind == BackupKind.LOG) {
                assertNull(decoded.settings)
            } else {
                assertEquals(settings, decoded.settings)
            }
            if (kind == BackupKind.SETTINGS) {
                assertNull(decoded.blockLog)
            } else {
                assertEquals(listOf(block), decoded.blockLog)
            }
        }
    }

    @Test
    fun `v1 document is read as settings without preferences`() {
        val decoded = decode(
            """
            {
              "version": 1,
              "protectionEnabled": false,
              "filters": [{"id":"a","pattern":"5511*","action":"BLOCK"}]
            }
            """.trimIndent(),
        ).backup

        assertEquals(BackupKind.SETTINGS, decoded.kind)
        assertEquals(1, decoded.version)
        assertEquals(false, decoded.settings?.protectionEnabled)
        assertEquals(listOf("5511*"), decoded.settings?.filters?.map { rule -> rule.pattern })
        assertNull(decoded.settings?.notifyBlockedCalls)
        assertNull(decoded.settings?.useSystemColor)
        assertNull(decoded.settings?.accentColor)
        assertNull(decoded.blockLog)
    }

    @Test
    fun `v1 document without a version is still read as settings`() {
        val decoded = decode(
            """{"protectionEnabled":true,"filters":[{"id":"a","pattern":"5511*","action":"BLOCK"}]}""",
        ).backup

        assertEquals(BackupKind.SETTINGS, decoded.kind)
        assertEquals(listOf("5511*"), decoded.settings?.filters?.map { rule -> rule.pattern })
    }

    @Test
    fun `legacy array is read as settings`() {
        val decoded = decode("""[{"id":"a","pattern":"5511*","action":"BLOCK"}]""").backup

        assertEquals(BackupKind.SETTINGS, decoded.kind)
        assertEquals(listOf("5511*"), decoded.settings?.filters?.map { rule -> rule.pattern })
    }

    @Test
    fun `future version is refused`() {
        assertEquals(
            BackupDecodeResult.UnsupportedVersion,
            BackupCodec.decode("""{"version":3,"kind":"SETTINGS","settings":{"filters":[]}}"""),
        )
    }

    @Test
    fun `malformed content is invalid`() {
        assertEquals(BackupDecodeResult.Invalid, BackupCodec.decode(""))
        assertEquals(BackupDecodeResult.Invalid, BackupCodec.decode("{ não é json }"))
        assertEquals(BackupDecodeResult.Invalid, BackupCodec.decode("texto puro"))
    }

    @Test
    fun `kind must match the sections that came`() {
        assertEquals(
            BackupDecodeResult.Invalid,
            BackupCodec.decode("""{"version":2,"kind":"SETTINGS"}"""),
        )
        assertEquals(
            BackupDecodeResult.Invalid,
            BackupCodec.decode(
                """{"version":2,"kind":"SETTINGS","settings":{"filters":[]},"blockLog":[]}""",
            ),
        )
        assertEquals(
            BackupDecodeResult.Invalid,
            BackupCodec.decode("""{"version":2,"kind":"LOG","settings":{"filters":[]}}"""),
        )
        assertEquals(
            BackupDecodeResult.Invalid,
            BackupCodec.decode("""{"version":2,"kind":"ALL","blockLog":[]}"""),
        )
        assertEquals(
            BackupDecodeResult.Invalid,
            BackupCodec.decode(
                """{"version":2,"kind":"ALL","settings":{"filters":[]},"blockLog":null}""",
            ),
        )
    }

    @Test
    fun `v2 settings without a filters key is invalid`() {
        assertEquals(
            BackupDecodeResult.Invalid,
            BackupCodec.decode(
                """{"version":2,"kind":"SETTINGS","settings":{"protectionEnabled":true}}""",
            ),
        )
    }

    @Test
    fun `v2 settings accepts an explicit empty filter list`() {
        val decoded = decode("""{"version":2,"kind":"SETTINGS","settings":{"filters":[]}}""").backup

        assertTrue(decoded.hasSettings)
        assertFalse(decoded.hasLog)
        assertEquals(emptyList<FilterRule>(), decoded.settings?.filters)
    }

    @Test
    fun `not in contacts rule round trips with an empty pattern`() {
        val notInContacts = FilterRule(
            id = "not-in-contacts",
            pattern = "",
            action = FilterAction.BLOCK,
            kind = RuleKind.NOT_IN_CONTACTS,
        )
        val envelope = BackupEnvelope(
            kind = BackupKind.SETTINGS,
            settings = BackupSettings(filters = listOf(notInContacts)),
        )

        val decoded = decode(BackupCodec.encode(envelope)).backup

        assertEquals(listOf(notInContacts), decoded.settings?.filters)
    }

    @Test
    fun `each kind has its own export file name`() {
        assertEquals("bloqueio-tudo.json", BackupKind.ALL.fileName())
        assertEquals("bloqueio-config.json", BackupKind.SETTINGS.fileName())
        assertEquals("bloqueio-registro.json", BackupKind.LOG.fileName())
    }
}
