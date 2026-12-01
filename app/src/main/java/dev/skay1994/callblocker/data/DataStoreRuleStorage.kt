package dev.skay1994.callblocker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.rulesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "call_filters",
    corruptionHandler = ReplaceFileCorruptionHandler {
        preferencesOf(StorageKeys.CORRUPTED to true)
    },
)

class DataStoreRuleStorage(context: Context) : RuleStorage {

    private val dataStore = context.applicationContext.rulesDataStore

    override val stored: Flow<StoredRules> = dataStore.data
        .catch { emit(preferencesOf(StorageKeys.CORRUPTED to true)) }
        .map { preferences -> preferences.toStoredRules() }

    override suspend fun edit(transform: (FilterBackup?) -> FilterBackup) {
        dataStore.edit { preferences ->
            val current = preferences[StorageKeys.BACKUP]?.let(RuleJsonCodec::decodeBackup)
            preferences[StorageKeys.BACKUP] = RuleJsonCodec.encodeStorage(transform(current))
            preferences.remove(StorageKeys.CORRUPTED)
        }
    }
}

private object StorageKeys {
    val BACKUP = stringPreferencesKey("rule_backup_json")
    val CORRUPTED = booleanPreferencesKey("storage_corrupted")
}

private fun Preferences.toStoredRules(): StoredRules {
    val raw = this[StorageKeys.BACKUP]
    val backup = raw?.let(RuleJsonCodec::decodeBackup)
    return StoredRules(
        backup = backup,
        corrupted = this[StorageKeys.CORRUPTED] == true || (raw != null && backup == null),
    )
}
