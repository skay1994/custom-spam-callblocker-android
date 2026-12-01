package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterRule
import kotlinx.coroutines.flow.Flow

sealed interface JsonImportResult {
    data class Imported(val ruleCount: Int) : JsonImportResult
    data object Invalid : JsonImportResult
}

interface RuleRepository {

    val rules: Flow<List<FilterRule>>
    val protectionEnabled: Flow<Boolean>

    suspend fun add(rule: FilterRule)
    suspend fun addAll(rules: List<FilterRule>)
    suspend fun remove(ruleId: String)
    suspend fun setEnabled(ruleId: String, enabled: Boolean)
    suspend fun setProtectionEnabled(enabled: Boolean)
    suspend fun replaceAll(rules: List<FilterRule>, protectionEnabled: Boolean)
    suspend fun exportJson(): String
    suspend fun importJson(json: String): JsonImportResult
}
