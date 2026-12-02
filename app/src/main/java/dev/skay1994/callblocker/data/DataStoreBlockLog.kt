package dev.skay1994.callblocker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

internal val Context.blockLogDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "block_log",
    corruptionHandler = ReplaceFileCorruptionHandler { preferencesOf() },
)

internal object BlockLogKeys {
    val ENTRIES = stringPreferencesKey("block_log_json")
    val TOTAL_BLOCKED = longPreferencesKey("total_blocked")
}

internal fun Flow<Preferences>.blockLogEntries(): Flow<List<BlockLogEntry>> =
    catch { emit(emptyPreferences()) }
        .map { preferences ->
            preferences[BlockLogKeys.ENTRIES]?.let(BlockLogCodec::decode).orEmpty()
        }

internal fun Flow<Preferences>.blockLogTotal(): Flow<Long> =
    catch { emit(emptyPreferences()) }
        .map { preferences ->
            preferences[BlockLogKeys.TOTAL_BLOCKED]
                ?: preferences[BlockLogKeys.ENTRIES]
                    ?.let(BlockLogCodec::decode)
                    .orEmpty()
                    .size
                    .toLong()
        }

private fun BlockLogEntry.matchesRecord(other: BlockLogEntry): Boolean =
    blockedAt == other.blockedAt && number == other.number && pattern == other.pattern

private fun BlockLogEntry.matchesIdentity(other: BlockLogEntry): Boolean =
    if (id.isNotEmpty()) id == other.id else matchesRecord(other)

private fun Preferences.decodeEntries(): List<BlockLogEntry> =
    this[BlockLogKeys.ENTRIES]?.let(BlockLogCodec::decode).orEmpty()

private fun MutablePreferences.migrateTotal(current: List<BlockLogEntry>): Long {
    val total = this[BlockLogKeys.TOTAL_BLOCKED] ?: current.size.toLong()
    this[BlockLogKeys.TOTAL_BLOCKED] = total
    return total
}

class DataStoreBlockLog(context: Context) : BlockLog {

    private val dataStore = context.applicationContext.blockLogDataStore

    override val entries: Flow<List<BlockLogEntry>> = dataStore.data.blockLogEntries()

    override val totalBlocked: Flow<Long> = dataStore.data.blockLogTotal()

    override suspend fun record(entry: BlockLogEntry) {
        dataStore.edit { preferences ->
            val current = preferences.decodeEntries()
            val total = preferences.migrateTotal(current)
            preferences[BlockLogKeys.TOTAL_BLOCKED] = total + 1
            preferences[BlockLogKeys.ENTRIES] = BlockLogCodec.encode(BlockLogCodec.append(current, entry))
        }
    }

    override suspend fun replace(entries: List<BlockLogEntry>) {
        dataStore.edit { preferences ->
            preferences.migrateTotal(entries)
            preferences[BlockLogKeys.ENTRIES] = BlockLogCodec.encode(entries)
        }
    }

    override suspend fun remove(entry: BlockLogEntry) {
        dataStore.edit { preferences ->
            val current = preferences.decodeEntries()
            preferences.migrateTotal(current)
            val index = current.indexOfFirst { stored ->
                if (entry.id.isNotEmpty()) stored.id == entry.id else stored.matchesRecord(entry)
            }
            if (index < 0) return@edit

            preferences[BlockLogKeys.ENTRIES] = BlockLogCodec.encode(
                current.filterIndexed { position, _ -> position != index },
            )
        }
    }

    override suspend fun insertIfMissing(entry: BlockLogEntry) {
        dataStore.edit { preferences ->
            val current = preferences.decodeEntries()
            preferences.migrateTotal(current)
            if (current.any { stored -> stored.matchesIdentity(entry) }) return@edit

            val next = (current + entry)
                .sortedBy { block -> block.blockedAt }
                .takeLast(BlockLogCodec.MAX_ENTRIES)
            preferences[BlockLogKeys.ENTRIES] = BlockLogCodec.encode(next)
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(BlockLogKeys.ENTRIES)
            preferences[BlockLogKeys.TOTAL_BLOCKED] = 0L
        }
    }
}
