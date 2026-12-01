package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.CallDecisionEngine
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.PhoneNumberNormalizer
import dev.skay1994.callblocker.domain.RuleKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

    private val defaultDescription = "Telemarketing (prefixo 0303)"

    private fun repository(storage: RuleStorage = FakeRuleStorage()): DefaultRuleRepository =
        DefaultRuleRepository(storage, DefaultRules(defaultDescription))

    private suspend fun DefaultRuleRepository.importDocument(json: String): FilterImportResult {
        val decoded = BackupCodec.decode(json)
        if (decoded !is BackupDecodeResult.Success) return FilterImportResult.Invalid
        val settings = decoded.backup.settings ?: return FilterImportResult.Invalid
        return importFilters(settings.filters.orEmpty(), settings.protectionEnabled)
    }

    private fun rule(
        pattern: String,
        action: FilterAction = FilterAction.BLOCK,
        id: String = "id-$pattern",
        kind: RuleKind = RuleKind.PATTERN,
        description: String? = null,
    ) = FilterRule(
        id = id,
        pattern = pattern,
        action = action,
        kind = kind,
        description = description,
    )

    @Test
    fun `first use exposes exactly the two default filters`() = runBlocking {
        val state = repository().state.first()

        assertEquals(2, state.rules.size)
        assertTrue(state.rules.all { rule -> rule.enabled })
        assertEquals(FilterAction.BLOCK, state.rules.map { it.action }.distinct().single())
        assertTrue(state.protectionEnabled)
        assertFalse(state.storageCorrupted)

        val prefix = state.rules.single { rule -> rule.kind == RuleKind.PREFIX }
        assertEquals(DefaultFilters.TELEMARKETING_PATTERN, prefix.pattern)
        assertEquals("550303*", prefix.pattern)
        assertEquals(defaultDescription, prefix.description)
        assertNull(prefix.sourceId)

        val international = state.rules.single { rule -> rule.kind == RuleKind.INTERNATIONAL }
        assertEquals("", international.pattern)
        assertNull(international.description)
    }

    @Test
    fun `stored legacy patterns are canonicalized on read without losing fields`() = runBlocking {
        val storage = FakeRuleStorage(
            StoredRules(
                backup = FilterBackup(
                    protectionEnabled = false,
                    filters = listOf(
                        FilterRule(
                            id = "legacy-prefix",
                            pattern = "0303*",
                            action = FilterAction.BLOCK,
                            kind = RuleKind.PREFIX,
                            description = "Telemarketing",
                        ),
                        FilterRule(
                            id = "legacy-ddd",
                            pattern = "11*",
                            action = FilterAction.ALLOW,
                            kind = RuleKind.DDD,
                        ),
                        FilterRule(
                            id = "legacy-pattern",
                            pattern = "3198333*",
                            action = FilterAction.BLOCK,
                            kind = RuleKind.PATTERN,
                            description = "Trabalho",
                        ),
                    ),
                ),
            ),
        )
        val repository = repository(storage)

        val first = repository.state.first()

        assertEquals(listOf("550303*", "5511*", "553198333*"), first.rules.map { rule -> rule.pattern })
        assertEquals(
            listOf("legacy-prefix", "legacy-ddd", "legacy-pattern"),
            first.rules.map { rule -> rule.id },
        )
        assertEquals(
            listOf(RuleKind.PREFIX, RuleKind.DDD, RuleKind.PATTERN),
            first.rules.map { rule -> rule.kind },
        )
        assertEquals(
            listOf(FilterAction.BLOCK, FilterAction.ALLOW, FilterAction.BLOCK),
            first.rules.map { rule -> rule.action },
        )
        assertEquals(listOf("Telemarketing", null, "Trabalho"), first.rules.map { rule -> rule.description })
        assertFalse(first.protectionEnabled)

        val second = repository.state.first()
        assertEquals(first.rules.map { rule -> rule.pattern }, second.rules.map { rule -> rule.pattern })
    }

    @Test
    fun `legacy and canonical patterns share the same dedupe key`() = runBlocking {
        val storage = FakeRuleStorage(
            StoredRules(
                backup = FilterBackup(
                    protectionEnabled = true,
                    filters = listOf(
                        FilterRule(
                            id = "legacy",
                            pattern = "0303*",
                            action = FilterAction.BLOCK,
                            kind = RuleKind.PREFIX,
                        ),
                    ),
                ),
            ),
        )
        val repository = repository(storage)

        val result = repository.add(
            FilterRule(
                id = "new",
                pattern = "550303*",
                action = FilterAction.BLOCK,
                kind = RuleKind.PREFIX,
            ),
        )

        assertEquals(RuleAddResult(added = 0, duplicates = 1), result)
        assertEquals(1, repository.state.first().rules.size)
    }

    @Test
    fun `deleting every rule does not bring the defaults back`() = runBlocking {
        val storage = FakeRuleStorage()
        val repository = repository(storage)

        repository.replaceAll(emptyList(), protectionEnabled = true)
        assertTrue(repository.state.first().rules.isEmpty())

        val restarted = repository(storage)
        assertTrue(restarted.state.first().rules.isEmpty())
    }

    @Test
    fun `paused protection and disabled rule survive a restart`() = runBlocking {
        val storage = FakeRuleStorage()
        val repository = repository(storage)
        val ruleId = repository.state.first().rules.first().id

        repository.setProtectionEnabled(false)
        repository.setEnabled(ruleId, false)

        val restarted = repository(storage)
        val state = restarted.state.first()

        assertFalse(state.protectionEnabled)
        assertFalse(state.rules.single { rule -> rule.id == ruleId }.enabled)
    }

    @Test
    fun `duplicate pattern and action is rejected`() = runBlocking {
        val repository = repository()

        assertEquals(RuleAddResult(added = 1, duplicates = 0), repository.add(rule("5551*")))
        assertEquals(RuleAddResult(added = 0, duplicates = 1), repository.add(rule("5551*", id = "other")))
        assertEquals(RuleAddResult(added = 1, duplicates = 0), repository.add(rule("5551*", FilterAction.ALLOW)))
        assertEquals(4, repository.state.first().rules.size)
    }

    @Test
    fun `addAll counts duplicates inside the batch`() = runBlocking {
        val repository = repository()

        val result = repository.addAll(listOf(rule("5511*", id = "a"), rule("5511*", id = "b"), rule("5512*", id = "c")))

        assertEquals(RuleAddResult(added = 2, duplicates = 1), result)
        assertEquals(4, repository.state.first().rules.size)
    }

    @Test
    fun `international rule is deduplicated by kind and action`() = runBlocking {
        val repository = repository()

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
    fun `editing a pattern keeps id and kind and changes the decision`() = runBlocking {
        val repository = repository()
        val prefix = repository.state.first().rules.single { rule -> rule.kind == RuleKind.PREFIX }

        val updated = prefix.copy(pattern = "5541*")
        assertEquals(RuleUpdateResult.Updated, repository.update(updated))

        val stored = repository.state.first().rules.single { rule -> rule.id == prefix.id }
        assertEquals("5541*", stored.pattern)
        assertEquals(RuleKind.PREFIX, stored.kind)

        val number = PhoneNumberNormalizer.normalize("41999998888")
        assertEquals(
            FilterAction.BLOCK,
            CallDecisionEngine.decide(number, protectionEnabled = true, rules = listOf(stored)).action,
        )
        assertEquals(
            FilterAction.ALLOW,
            CallDecisionEngine.decide(
                PhoneNumberNormalizer.normalize("0303 1234 567"),
                protectionEnabled = true,
                rules = listOf(stored),
            ).action,
        )
    }

    @Test
    fun `editing ddd and pattern rules changes the decision`() = runBlocking {
        val repository = repository()
        repository.add(rule("5511*", id = "ddd-11", kind = RuleKind.DDD))
        repository.add(rule("553198333*", id = "custom"))

        val ddd = repository.state.first().rules.single { it.id == "ddd-11" }
        assertEquals(RuleUpdateResult.Updated, repository.update(ddd.copy(pattern = "5521*")))
        val custom = repository.state.first().rules.single { it.id == "custom" }
        assertEquals(RuleUpdateResult.Updated, repository.update(custom.copy(pattern = "553198334*")))

        val rules = repository.state.first().rules
        assertEquals(
            FilterAction.BLOCK,
            CallDecisionEngine.decide(
                PhoneNumberNormalizer.normalize("21999998888"),
                protectionEnabled = true,
                rules = rules,
            ).action,
        )
        assertEquals(
            FilterAction.ALLOW,
            CallDecisionEngine.decide(
                PhoneNumberNormalizer.normalize("11983334444"),
                protectionEnabled = true,
                rules = rules,
            ).action,
        )
        assertEquals(
            FilterAction.BLOCK,
            CallDecisionEngine.decide(
                PhoneNumberNormalizer.normalize("31983340000"),
                protectionEnabled = true,
                rules = rules,
            ).action,
        )
        assertEquals(
            FilterAction.ALLOW,
            CallDecisionEngine.decide(
                PhoneNumberNormalizer.normalize("31983330000"),
                protectionEnabled = true,
                rules = rules,
            ).action,
        )
    }

    @Test
    fun `saving without changes is not blocked by deduplication`() = runBlocking {
        val repository = repository()
        val prefix = repository.state.first().rules.single { rule -> rule.kind == RuleKind.PREFIX }

        assertEquals(RuleUpdateResult.Updated, repository.update(prefix))
        assertEquals(2, repository.state.first().rules.size)
    }

    @Test
    fun `editing into an existing pattern is rejected`() = runBlocking {
        val repository = repository()
        repository.add(rule("5541*", id = "existing", kind = RuleKind.DDD))
        val prefix = repository.state.first().rules.single { rule -> rule.id == DefaultFilters.PREFIX_RULE_ID }

        val result = repository.update(prefix.copy(pattern = "5541*"))

        assertEquals(RuleUpdateResult.Duplicate, result)
        assertEquals("550303*", repository.state.first().rules.single { it.id == prefix.id }.pattern)
    }

    @Test
    fun `editing the international action to allow passes foreign calls`() = runBlocking {
        val repository = repository()
        val international = repository.state.first().rules.single { rule -> rule.kind == RuleKind.INTERNATIONAL }

        assertEquals(
            RuleUpdateResult.Updated,
            repository.update(international.copy(action = FilterAction.ALLOW)),
        )

        val stored = repository.state.first().rules.single { rule -> rule.kind == RuleKind.INTERNATIONAL }
        val decision = CallDecisionEngine.decide(
            PhoneNumberNormalizer.normalize("+1 415 555 0100"),
            protectionEnabled = true,
            rules = listOf(stored),
        )
        assertEquals(FilterAction.ALLOW, decision.action)
    }

    @Test
    fun `editing only the description keeps the other fields`() = runBlocking {
        val repository = repository()
        val before = repository.state.first().rules.single { rule -> rule.kind == RuleKind.PREFIX }

        val result = repository.update(before.copy(description = "  Telemarketing  "))

        assertEquals(RuleUpdateResult.Updated, result)
        val after = repository.state.first().rules.single { rule -> rule.id == before.id }
        assertEquals("Telemarketing", after.description?.trim())
        assertEquals(before.id, after.id)
        assertEquals(before.kind, after.kind)
        assertEquals(before.pattern, after.pattern)
        assertEquals(before.action, after.action)
    }

    @Test
    fun `updating an unknown rule reports not found`() = runBlocking {
        val repository = repository()

        assertEquals(
            RuleUpdateResult.NotFound,
            repository.update(rule("5511*", id = "missing", kind = RuleKind.DDD)),
        )
    }

    @Test
    fun `import canonicalizes patterns and regenerates the rule ids`() = runBlocking {
        val repository = repository()

        val result = repository.importDocument(
            """
            [
              {"id": "same", "pattern": "3198333*", "action": "BLOCK"},
              {"id": "same", "pattern": "11*", "action": "BLOCK", "kind": "DDD"},
              {"id": "same", "pattern": "0303*", "action": "BLOCK", "kind": "PREFIX"}
            ]
            """.trimIndent(),
        )

        assertTrue(result is FilterImportResult.Imported)
        val rules = repository.state.first().rules
        assertEquals(3, rules.size)
        assertEquals(listOf("553198333*", "5511*", "550303*"), rules.map { it.pattern })
        assertEquals(3, rules.map { it.id }.distinct().size)
        assertTrue(rules.none { it.id == "same" })
    }

    @Test
    fun `imported canonical pattern is not prefixed again`() = runBlocking {
        val repository = repository()

        repository.importDocument("""[{"id":"a","pattern":"5555123*","action":"BLOCK"}]""")

        assertEquals(listOf("5555123*"), repository.state.first().rules.map { it.pattern })
    }

    @Test
    fun `import from a newer version is refused by the codec without touching the rules`() = runBlocking {
        val repository = repository()

        val result = BackupCodec.decode(
            """{"version":99,"filters":[{"id":"a","pattern":"5511*","action":"BLOCK"}]}""",
        )

        assertEquals(BackupDecodeResult.UnsupportedVersion, result)
        assertEquals(2, repository.state.first().rules.size)
    }

    @Test
    fun `import with too many rules is refused`() = runBlocking {
        val repository = repository()
        val filters = (1..(RuleImportLimits.MAX_RULES + 1)).joinToString(",") { index ->
            """{"id":"$index","pattern":"5511*","action":"BLOCK"}"""
        }

        val result = repository.importDocument("""{"version":1,"filters":[$filters]}""")

        assertEquals(FilterImportResult.TooManyRules, result)
        assertEquals(2, repository.state.first().rules.size)
    }

    @Test
    fun `import keeps protection when the file omits it`() = runBlocking {
        val repository = repository()
        repository.setProtectionEnabled(false)

        val result = repository.importDocument(
            """[{"id":"a","pattern":"5511*","action":"BLOCK"}]""",
        )

        assertTrue(result is FilterImportResult.Imported)
        val state = repository.state.first()
        assertFalse(state.protectionEnabled)
        assertEquals(listOf("5511*"), state.rules.map { it.pattern })
    }

    @Test
    fun `import replaces protection when the file declares it`() = runBlocking {
        val repository = repository()
        repository.setProtectionEnabled(false)

        repository.importDocument(
            """{"version":1,"protectionEnabled":true,"filters":[{"id":"a","pattern":"5511*","action":"BLOCK"}]}""",
        )

        assertTrue(repository.state.first().protectionEnabled)
    }

    @Test
    fun `import counts discarded rules and duplicates after canonicalization`() = runBlocking {
        val repository = repository()

        val result = repository.importDocument(
            """
            {
              "version": 1,
              "protectionEnabled": true,
              "filters": [
                {"id": "1", "pattern": "3198333*", "action": "BLOCK"},
                {"id": "2", "pattern": "553198333*", "action": "BLOCK"},
                {"id": "3", "pattern": "abc", "action": "BLOCK"}
              ]
            }
            """.trimIndent(),
        )

        assertEquals(FilterImportResult.Imported(ruleCount = 1, discardedRules = 1, duplicateRules = 1), result)
        assertEquals(listOf("553198333*"), repository.state.first().rules.map { it.pattern })
    }

    @Test
    fun `import accepts not in contacts and canonicalizes any pattern to empty`() = runBlocking {
        val repository = repository()

        val result = repository.importDocument(
            """
            {
              "version": 2,
              "kind": "SETTINGS",
              "settings": {
                "filters": [
                  {"id":"a","pattern":"5511*","action":"BLOCK","kind":"NOT_IN_CONTACTS"}
                ]
              }
            }
            """.trimIndent(),
        )

        assertTrue(result is FilterImportResult.Imported)
        val rule = repository.state.first().rules.single()
        assertEquals("", rule.pattern)
        assertEquals(RuleKind.NOT_IN_CONTACTS, rule.kind)
        assertEquals(FilterAction.BLOCK, rule.action)
    }

    @Test
    fun `import accepts the international kind without a pattern`() = runBlocking {
        val repository = repository()

        val result = repository.importDocument(
            """
            [
              {"id": "i1", "pattern": "", "action": "BLOCK", "kind": "INTERNATIONAL"},
              {"id": "i2", "pattern": "", "action": "BLOCK", "kind": "INTERNATIONAL"},
              {"id": "p1", "pattern": "0303*", "action": "BLOCK", "kind": "PREFIX"}
            ]
            """.trimIndent(),
        )

        assertEquals(FilterImportResult.Imported(ruleCount = 2, discardedRules = 0, duplicateRules = 1), result)
        val rules = repository.state.first().rules
        assertEquals(2, rules.size)
        assertEquals(RuleKind.INTERNATIONAL, rules.first().kind)
        assertEquals("", rules.first().pattern)
        assertEquals("550303*", rules.last().pattern)
    }

    @Test
    fun `import without any valid rule keeps the current filters`() = runBlocking {
        val repository = repository()

        val result = repository.importDocument(
            """{"version":1,"filters":[{"id":"3","pattern":"abc","action":"BLOCK"}]}""",
        )

        assertEquals(FilterImportResult.Invalid, result)
        assertEquals(2, repository.state.first().rules.size)
    }

    @Test
    fun `import normalizes a blank description to null`() = runBlocking {
        val repository = repository()

        repository.importDocument(
            """[{"id":"a","pattern":"5511*","action":"BLOCK","description":"   "}]""",
        )

        assertNull(repository.state.first().rules.single().description)
    }

    @Test
    fun `import accepts a v2 settings envelope and keeps its filters`() = runBlocking {
        val repository = repository()

        val result = repository.importDocument(
            """
            {
              "version": 2,
              "kind": "SETTINGS",
              "settings": {
                "filters": [
                  {"id":"a","pattern":"5511*","action":"BLOCK"},
                  {"id":"b","pattern":"","action":"BLOCK","kind":"INTERNATIONAL"}
                ],
                "protectionEnabled": false
              }
            }
            """.trimIndent(),
        )

        assertTrue(result is FilterImportResult.Imported)
        val state = repository.state.first()
        assertFalse(state.protectionEnabled)
        assertEquals(2, state.rules.size)
        assertTrue(state.rules.any { rule -> rule.kind == RuleKind.INTERNATIONAL })
        assertEquals(listOf("5511*", ""), state.rules.map { rule -> rule.pattern })
    }

    @Test
    fun `corrupted storage falls back to defaults and flags the problem`() = runBlocking {
        val repository = repository(FakeRuleStorage(StoredRules(backup = null, corrupted = true)))
        val state = repository.state.first()

        assertTrue(state.storageCorrupted)
        assertEquals(2, state.rules.size)
    }

    @Test
    fun `update never lets two rules share an id`() = runBlocking {
        val repository = repository()
        val rules = repository.state.first().rules
        assertNotEquals(rules[0].id, rules[1].id)

        val updated = rules[0].copy(description = "Novo")
        repository.update(updated)

        val stored = repository.state.first().rules
        assertEquals(stored.map { it.id }.distinct().size, stored.size)
    }
}
