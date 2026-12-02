package dev.skay1994.callblocker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.blockLogDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "block_log",
    corruptionHandler = ReplaceFileCorruptionHandler { preferencesOf() },
)

internal object BlockLogKeys {
    val ENTRIES = stringPreferencesKey("block_log_json")
}

internal fun Flow<Preferences>.blockLogEntries(): Flow<List<BlockLogEntry>> =
    catch { emit(emptyPreferences()) }
        .map { preferences ->
            preferences[BlockLogKeys.ENTRIES]?.let(BlockLogCodec::decode).orEmpty()
        }

private fun BlockLogEntry.sameRecordAs(other: BlockLogEntry): Boolean =
    if (id.isNotEmpty() || other.id.isNotEmpty()) {
        id == other.id
    } else {
        blockedAt == other.blockedAt && number == other.number && pattern == other.pattern
    }

class DataStoreBlockLog(context: Context) : BlockLog {

    private val dataStore = context.applicationContext.blockLogDataStore

    override val entries: Flow<List<BlockLogEntry>> = dataStore.data.blockLogEntries()

    override suspend fun record(entry: BlockLogEntry) {
        dataStore.edit { preferences ->
            val current = preferences[BlockLogKeys.ENTRIES]?.let(BlockLogCodec::decode).orEmpty()
            preferences[BlockLogKeys.ENTRIES] = BlockLogCodec.encode(BlockLogCodec.append(current, entry))
        }
    }

    override suspend fun replace(entries: List<BlockLogEntry>) {
        dataStore.edit { preferences ->
            preferences[BlockLogKeys.ENTRIES] = BlockLogCodec.encode(entries)
        }
    }

    override suspend fun remove(entry: BlockLogEntry) {
        dataStore.edit { preferences ->
            val current = preferences[BlockLogKeys.ENTRIES]?.let(BlockLogCodec::decode).orEmpty()
            preferences[BlockLogKeys.ENTRIES] = BlockLogCodec.encode(
                current.filterNot { stored -> stored.sameRecordAs(entry) },
            )
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences -> preferences.remove(BlockLogKeys.ENTRIES) }
    }
}
