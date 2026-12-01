package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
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

    private fun rule(pattern: String, action: FilterAction = FilterAction.BLOCK, id: String = "id-$pattern") =
        FilterRule(id = id, pattern = pattern, action = action)

    @Test
    fun `first use exposes the 0303 default with protection enabled`() = runBlocking {
        val state = DefaultRuleRepository(FakeRuleStorage()).state.first()

        assertEquals(1, state.rules.size)
        state.rules.single().let { rule ->
            assertEquals(DefaultFilters.TELEMARKETING_PATTERN, rule.pattern)
            assertEquals(FilterAction.BLOCK, rule.action)
            assertTrue(rule.enabled)
            assertNull(rule.sourceId)
            assertNull(rule.label)
        }
        assertTrue(state.protectionEnabled)
        assertFalse(state.storageCorrupted)
    }

    @Test
    fun `deleting every rule does not bring the default back`() = runBlocking {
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
        val defaultId = repository.state.first().rules.single().id

        repository.setProtectionEnabled(false)
        repository.setEnabled(defaultId, false)

        val restarted = DefaultRuleRepository(storage)
        val state = restarted.state.first()

        assertFalse(state.protectionEnabled)
        assertFalse(state.rules.single().enabled)
    }

    @Test
    fun `duplicate pattern and action is rejected`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        assertEquals(RuleAddResult(added = 1, duplicates = 0), repository.add(rule("3199*")))
        assertEquals(RuleAddResult(added = 0, duplicates = 1), repository.add(rule("3199*", id = "other")))
        assertEquals(RuleAddResult(added = 1, duplicates = 0), repository.add(rule("3199*", FilterAction.ALLOW)))
        assertEquals(3, repository.state.first().rules.size)
    }

    @Test
    fun `addAll counts duplicates inside the batch`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        val result = repository.addAll(listOf(rule("11*", id = "a"), rule("11*", id = "b"), rule("12*", id = "c")))

        assertEquals(RuleAddResult(added = 2, duplicates = 1), result)
        assertEquals(3, repository.state.first().rules.size)
    }

    @Test
    fun `corrupted storage falls back to defaults and flags the problem`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage(StoredRules(backup = null, corrupted = true)))
        val state = repository.state.first()

        assertTrue(state.storageCorrupted)
        assertEquals(DefaultFilters.TELEMARKETING_PATTERN, state.rules.single().pattern)
    }

    @Test
    fun `import from a newer version is refused without touching the rules`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        val result = repository.importJson(
            """{"version":99,"filters":[{"id":"a","pattern":"11*","action":"BLOCK"}]}""",
        )

        assertEquals(JsonImportResult.UnsupportedVersion, result)
        assertEquals(DefaultFilters.TELEMARKETING_PATTERN, repository.state.first().rules.single().pattern)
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
    fun `import without any valid rule keeps the current filters`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        val result = repository.importJson(
            """{"version":1,"filters":[{"id":"3","pattern":"abc","action":"BLOCK"}]}""",
        )

        assertEquals(JsonImportResult.Invalid, result)
        assertEquals(DefaultFilters.TELEMARKETING_PATTERN, repository.state.first().rules.single().pattern)
    }

    @Test
    fun `export contains the document header and the current rules`() = runBlocking {
        val repository = DefaultRuleRepository(FakeRuleStorage())

        val exported = repository.exportJson()
        val document = RuleJsonCodec.decodeDocument(exported)

        assertEquals(FilterBackup.CURRENT_VERSION, document?.version)
        assertEquals(true, document?.protectionEnabled)
        assertEquals(DefaultFilters.TELEMARKETING_PATTERN, document?.filters?.single()?.pattern)
        assertTrue(exported.contains("exportedAt"))
    }
}
