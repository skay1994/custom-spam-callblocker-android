package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class RuleStoreState(
    val rules: List<FilterRule> = emptyList(),
    val protectionEnabled: Boolean = true,
    val storageCorrupted: Boolean = false,
)

data class RuleAddResult(
    val added: Int,
    val duplicates: Int,
)

sealed interface JsonImportResult {
    data class Imported(
        val ruleCount: Int,
        val discardedRules: Int,
        val duplicateRules: Int,
    ) : JsonImportResult

    data object Invalid : JsonImportResult

    data object UnsupportedVersion : JsonImportResult
}

interface RuleRepository {

    val state: Flow<RuleStoreState>
    val rules: Flow<List<FilterRule>> get() = state.map { it.rules }
    val protectionEnabled: Flow<Boolean> get() = state.map { it.protectionEnabled }

    suspend fun add(rule: FilterRule): RuleAddResult
    suspend fun addAll(rules: List<FilterRule>): RuleAddResult
    suspend fun remove(ruleId: String)
    suspend fun setEnabled(ruleId: String, enabled: Boolean)
    suspend fun setProtectionEnabled(enabled: Boolean)
    suspend fun replaceAll(rules: List<FilterRule>, protectionEnabled: Boolean)
    suspend fun exportJson(): String
    suspend fun importJson(json: String): JsonImportResult
}
