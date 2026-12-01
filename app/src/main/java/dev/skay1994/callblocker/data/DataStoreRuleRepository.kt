package dev.skay1994.callblocker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.WildcardPattern
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.rulesDataStore: DataStore<Preferences> by preferencesDataStore(name = "call_filters")

class DataStoreRuleRepository(context: Context) : RuleRepository {

    private val dataStore = context.applicationContext.rulesDataStore

    override val rules: Flow<List<FilterRule>> = dataStore.data.map { it.readBackup().filters }

    override val protectionEnabled: Flow<Boolean> = dataStore.data.map { it.readBackup().protectionEnabled }

    override suspend fun add(rule: FilterRule) {
        updateBackup { backup -> backup.copy(filters = backup.filters + rule) }
    }

    override suspend fun addAll(rules: List<FilterRule>) {
        if (rules.isEmpty()) return
        updateBackup { backup -> backup.copy(filters = backup.filters + rules) }
    }

    override suspend fun remove(ruleId: String) {
        updateBackup { backup -> backup.copy(filters = backup.filters.filterNot { it.id == ruleId }) }
    }

    override suspend fun setEnabled(ruleId: String, enabled: Boolean) {
        updateBackup { backup ->
            backup.copy(
                filters = backup.filters.map { rule ->
                    if (rule.id == ruleId) rule.copy(enabled = enabled) else rule
                },
            )
        }
    }

    override suspend fun setProtectionEnabled(enabled: Boolean) {
        updateBackup { backup -> backup.copy(protectionEnabled = enabled) }
    }

    override suspend fun replaceAll(rules: List<FilterRule>, protectionEnabled: Boolean) {
        write(FilterBackup(protectionEnabled = protectionEnabled, filters = rules))
    }

    override suspend fun exportJson(): String {
        val backup = dataStore.data.first().readBackup()
        return RuleJsonCodec.encodeExport(
            backup.copy(
                version = FilterBackup.CURRENT_VERSION,
                exportedAt = Instant.now().toString(),
            ),
        )
    }

    override suspend fun importJson(json: String): JsonImportResult {
        val parsed = RuleJsonCodec.decode(json) ?: return JsonImportResult.Invalid
        val imported = parsed.filters
            .filter { rule -> WildcardPattern.of(rule.pattern) != null }
            .distinctBy { rule -> rule.id }
        write(FilterBackup(protectionEnabled = parsed.protectionEnabled, filters = imported))
        return JsonImportResult.Imported(imported.size)
    }

    private suspend fun updateBackup(transform: (FilterBackup) -> FilterBackup) {
        dataStore.edit { preferences ->
            preferences[Keys.BACKUP] = RuleJsonCodec.encodeStorage(transform(preferences.readBackup()))
        }
    }

    private suspend fun write(backup: FilterBackup) {
        dataStore.edit { preferences ->
            preferences[Keys.BACKUP] = RuleJsonCodec.encodeStorage(backup)
        }
    }

    private fun Preferences.readBackup(): FilterBackup {
        val stored = this[Keys.BACKUP] ?: return defaultBackup()
        return RuleJsonCodec.decode(stored) ?: defaultBackup()
    }

    private fun defaultBackup(): FilterBackup =
        FilterBackup(protectionEnabled = true, filters = DefaultFilters.create())

    private object Keys {
        val BACKUP = stringPreferencesKey("rule_backup_json")
    }
}
