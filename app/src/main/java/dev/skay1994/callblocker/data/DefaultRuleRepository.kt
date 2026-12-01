package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
import dev.skay1994.callblocker.domain.WildcardPattern
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class DefaultRuleRepository(private val storage: RuleStorage) : RuleRepository {

    override val state: Flow<RuleStoreState> = storage.stored.map { stored ->
        val backup = stored.backup ?: defaultBackup()
        RuleStoreState(
            rules = backup.filters,
            protectionEnabled = backup.protectionEnabled,
            storageCorrupted = stored.corrupted,
        )
    }

    override suspend fun add(rule: FilterRule): RuleAddResult = addAll(listOf(rule))

    override suspend fun addAll(rules: List<FilterRule>): RuleAddResult {
        if (rules.isEmpty()) return RuleAddResult(added = 0, duplicates = 0)

        var result = RuleAddResult(added = 0, duplicates = 0)
        storage.edit { current ->
            val base = current ?: defaultBackup()
            val known = base.filters.map { it.dedupeKey }.toMutableSet()
            val accepted = mutableListOf<FilterRule>()
            var duplicates = 0

            rules.forEach { rule ->
                if (known.add(rule.dedupeKey)) accepted += rule else duplicates++
            }

            result = RuleAddResult(added = accepted.size, duplicates = duplicates)
            if (accepted.isEmpty()) base else base.copy(filters = base.filters + accepted)
        }
        return result
    }

    override suspend fun remove(ruleId: String) {
        storage.edit { current ->
            val base = current ?: defaultBackup()
            base.copy(filters = base.filters.filterNot { rule -> rule.id == ruleId })
        }
    }

    override suspend fun setEnabled(ruleId: String, enabled: Boolean) {
        storage.edit { current ->
            val base = current ?: defaultBackup()
            base.copy(
                filters = base.filters.map { rule ->
                    if (rule.id == ruleId) rule.copy(enabled = enabled) else rule
                },
            )
        }
    }

    override suspend fun setProtectionEnabled(enabled: Boolean) {
        storage.edit { current ->
            (current ?: defaultBackup()).copy(protectionEnabled = enabled)
        }
    }

    override suspend fun replaceAll(rules: List<FilterRule>, protectionEnabled: Boolean) {
        storage.edit {
            FilterBackup(protectionEnabled = protectionEnabled, filters = rules)
        }
    }

    override suspend fun exportJson(): String {
        val current = state.first()
        return RuleJsonCodec.encodeExport(
            FilterBackup(
                version = FilterBackup.CURRENT_VERSION,
                exportedAt = Instant.now().toString(),
                protectionEnabled = current.protectionEnabled,
                filters = current.rules,
            ),
        )
    }

    override suspend fun importJson(json: String): JsonImportResult {
        val document = RuleJsonCodec.decodeDocument(json) ?: return JsonImportResult.Invalid
        if (document.version > FilterBackup.CURRENT_VERSION) return JsonImportResult.UnsupportedVersion

        val normalizedRules = document.filters.map { rule ->
            if (rule.kind == RuleKind.INTERNATIONAL) rule.copy(pattern = "") else rule
        }
        val validRules = normalizedRules.filter { rule ->
            rule.kind == RuleKind.INTERNATIONAL || WildcardPattern.of(rule.pattern) != null
        }
        val discardedRules = normalizedRules.size - validRules.size
        val uniqueRules = validRules.distinctBy { it.dedupeKey }
        val duplicateRules = validRules.size - uniqueRules.size
        if (uniqueRules.isEmpty()) return JsonImportResult.Invalid

        val currentProtection = state.first().protectionEnabled
        storage.edit {
            FilterBackup(
                protectionEnabled = document.protectionEnabled ?: currentProtection,
                filters = uniqueRules,
            )
        }
        return JsonImportResult.Imported(
            ruleCount = uniqueRules.size,
            discardedRules = discardedRules,
            duplicateRules = duplicateRules,
        )
    }

    private fun defaultBackup(): FilterBackup =
        FilterBackup(protectionEnabled = true, filters = DefaultFilters.create())

    private val FilterRule.dedupeKey: RuleKey
        get() = if (kind == RuleKind.INTERNATIONAL) {
            RuleKey(kind = RuleKind.INTERNATIONAL, pattern = "", action = action)
        } else {
            RuleKey(kind = null, pattern = pattern, action = action)
        }

    private data class RuleKey(
        val kind: RuleKind?,
        val pattern: String,
        val action: FilterAction,
    )
}
