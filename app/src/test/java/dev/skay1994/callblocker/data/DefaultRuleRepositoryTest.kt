package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultRuleRepositoryTest {

    private class FakeRuleStorage(initial: StoredRules = StoredRules(backup = null)) : RuleStorage {

        private val state = MutableStateFlow(initial)

        override val stored: Flow<StoredRules> = state

        override suspend fun edit(transform: (FilterBackup?) -> FilterBackup) {
            state.value = StoredRules(backup = transform(state.value.backup))
        }
    }

    private fun rule(
        pattern: String,
        action: FilterAction = FilterAction.BLOCK,
        id: String = "id-$pattern",
        kind: RuleKind = RuleKind.PATTERN,
    ) = FilterRule(id = id, pattern = pattern, action = action, kind = kind)

    @Test
    fun `first use exposes exactly the two default filters`() = runBlocking {
        val state = DefaultRuleRepository(FakeRuleStorage()).state.first()

        assertEquals(2, state.rules.size)
        assertTrue(state.rules.all { rule -> rule.enabled })
        assertEquals(FilterAction.BLOCK, state.rules.map { it.action }.distinct().single())
        assertTrue(state.protectionEnabled)
        assertFalse(state.storageCorrupted)

        val prefix = state.rules.single { rule -> rule.kind == RuleKind.PREFIX }
        assertEquals(DefaultFilters.TELEMARKETING_PATTERN, prefix.pattern)
        assertNull(prefix.sourceId)
        assertNull(prefix.label)

        val international = state.rules.single { rule -> rule.kind == RuleKind.INTERNATIONAL }
        assertEquals("", international.pattern)
    }

    @Test
    fun `deleting every rule does not bring the defaults back`() = runBlocking {
        val storage = FakeRuleStorage()
        val repository = DefaultRuleRepository(storage)

        repository.replaceAll(emptyList(), protectionEnabled = true)
        assertTrue(repository.state.first().rules.isEmpty())

        val restarted = DefaultRuleRepository(storage)
        assertTrue(restarted.state.first().rules.isEmpty())
    }

    @Test
    fun `paused protection and disabled rule survive a restart`() = runBlocking {
        val storage = FakeRuleStorage()
        val repository = DefaultRuleRepository(storage)
        val ruleId = repository.state.first().rules.first().id

        repository.setProtectionEnabled(false)
        repository.setEnabled(ruleId, false)

        val restarted = DefaultRuleRepository(storage)
        val state = restarted.state.first()

        assertFalse(state.protectionEnabled)
        assertFalse(state.rules.single { rule -> rule.id == ruleId }.enabled)
    }

    @Test
    fun `duplicate pattern and action is rejected`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        assertEquals(RuleAddResult(added = 1, duplicates = 0), repository.add(rule("3199*")))
        assertEquals(RuleAddResult(added = 0, duplicates = 1), repository.add(rule("3199*", id = "other")))
        assertEquals(RuleAddResult(added = 1, duplicates = 0), repository.add(rule("3199*", FilterAction.ALLOW)))
        assertEquals(4, repository.state.first().rules.size)
    }

    @Test
    fun `addAll counts duplicates inside the batch`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        val result = repository.addAll(listOf(rule("11*", id = "a"), rule("11*", id = "b"), rule("12*", id = "c")))

        assertEquals(RuleAddResult(added = 2, duplicates = 1), result)
        assertEquals(4, repository.state.first().rules.size)
    }

    @Test
    fun `international rule is deduplicated by kind`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        assertEquals(
            RuleAddResult(added = 0, duplicates = 1),
            repository.add(rule("", id = "international", kind = RuleKind.INTERNATIONAL)),
        )
        assertEquals(
            RuleAddResult(added = 1, duplicates = 0),
            repository.add(rule("", action = FilterAction.ALLOW, id = "international-allow", kind = RuleKind.INTERNATIONAL)),
        )
        assertEquals(3, repository.state.first().rules.size)
    }

    @Test
    fun `corrupted storage falls back to defaults and flags the problem`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage(StoredRules(backup = null, corrupted = true)))
        val state = repository.state.first()

        assertTrue(state.storageCorrupted)
        assertEquals(2, state.rules.size)
    }

    @Test
    fun `import from a newer version is refused without touching the rules`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        val result = repository.importJson(
            """{"version":99,"filters":[{"id":"a","pattern":"11*","action":"BLOCK"}]}""",
        )

        assertEquals(JsonImportResult.UnsupportedVersion, result)
        assertEquals(2, repository.state.first().rules.size)
    }

    @Test
    fun `import keeps protection when the file omits it`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())
        repository.setProtectionEnabled(false)

        val result = repository.importJson(
            """[{"id":"a","pattern":"11*","action":"BLOCK"}]""",
        )

        assertTrue(result is JsonImportResult.Imported)
        val state = repository.state.first()
        assertFalse(state.protectionEnabled)
        assertEquals(listOf("11*"), state.rules.map { it.pattern })
    }

    @Test
    fun `import replaces protection when the file declares it`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())
        repository.setProtectionEnabled(false)

        repository.importJson(
            """{"version":1,"protectionEnabled":true,"filters":[{"id":"a","pattern":"11*","action":"BLOCK"}]}""",
        )

        assertTrue(repository.state.first().protectionEnabled)
    }

    @Test
    fun `import counts discarded rules and duplicates`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        val result = repository.importJson(
            """
            {
              "version": 1,
              "protectionEnabled": true,
              "filters": [
                {"id": "1", "pattern": "11*", "action": "BLOCK"},
                {"id": "2", "pattern": "11*", "action": "BLOCK"},
                {"id": "3", "pattern": "abc", "action": "BLOCK"}
              ]
            }
            """.trimIndent(),
        )

        assertEquals(JsonImportResult.Imported(ruleCount = 1, discardedRules = 1, duplicateRules = 1), result)
        assertEquals(listOf("11*"), repository.state.first().rules.map { it.pattern })
    }

    @Test
    fun `import accepts the international kind without a pattern`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        val result = repository.importJson(
            """
            [
              {"id": "i1", "pattern": "", "action": "BLOCK", "kind": "INTERNATIONAL"},
              {"id": "i2", "pattern": "", "action": "BLOCK", "kind": "INTERNATIONAL"},
              {"id": "p1", "pattern": "0303*", "action": "BLOCK", "kind": "PREFIX"}
            ]
            """.trimIndent(),
        )

        assertEquals(JsonImportResult.Imported(ruleCount = 2, discardedRules = 0, duplicateRules = 1), result)
        val rules = repository.state.first().rules
        assertEquals(2, rules.size)
        assertEquals(RuleKind.INTERNATIONAL, rules.first().kind)
        assertEquals("", rules.first().pattern)
        assertEquals(RuleKind.PREFIX, rules.last().kind)
    }

    @Test
    fun `import without any valid rule keeps the current filters`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        val result = repository.importJson(
            """{"version":1,"filters":[{"id":"3","pattern":"abc","action":"BLOCK"}]}""",
        )

        assertEquals(JsonImportResult.Invalid, result)
        assertEquals(2, repository.state.first().rules.size)
    }

    @Test
    fun `export contains the document header and both defaults`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        val exported = repository.exportJson()
        val document = RuleJsonCodec.decodeDocument(exported)

        assertEquals(FilterBackup.CURRENT_VERSION, document?.version)
        assertEquals(true, document?.protectionEnabled)
        assertEquals(2, document?.filters?.size)
        assertTrue(document?.filters.orEmpty().any { rule -> rule.kind == RuleKind.INTERNATIONAL })
        assertTrue(document?.filters.orEmpty().any { rule -> rule.pattern == DefaultFilters.TELEMARKETING_PATTERN })
        assertTrue(exported.contains("exportedAt"))
    }
}
