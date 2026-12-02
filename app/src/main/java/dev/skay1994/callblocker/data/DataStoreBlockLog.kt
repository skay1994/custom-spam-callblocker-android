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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal val Context.blockLogDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "block_log",
    corruptionHandler = ReplaceFileCorruptionHandler { preferencesOf() },
)

internal object BlockLogKeys {
    val ENTRIES = stringPreferencesKey("block_log_json")
    val TOTAL_BLOCKED = longPreferencesKey("total_blocked")
}

/** Uma única leitura do DataStore: entradas e total sempre coerentes entre si. */
internal fun Flow<Preferences>.blockLogState(): Flow<BlockLogState> =
    catch { emit(emptyPreferences()) }
        .map { preferences ->
            val entries = preferences.decodeEntries()
            BlockLogState(
                entries = entries,
                totalBlocked = maxOf(
                    preferences[BlockLogKeys.TOTAL_BLOCKED] ?: 0L,
                    entries.size.toLong(),
                ),
            )
        }
        .distinctUntilChanged()

private fun BlockLogEntry.matchesRecord(other: BlockLogEntry): Boolean =
    blockedAt == other.blockedAt && number == other.number && pattern == other.pattern

private fun BlockLogEntry.matchesIdentity(other: BlockLogEntry): Boolean =
    if (id.isNotEmpty()) id == other.id else matchesRecord(other)

private fun Preferences.decodeEntries(): List<BlockLogEntry> =
    this[BlockLogKeys.ENTRIES]?.let(BlockLogCodec::decode).orEmpty()

/** Mantém o invariante total >= quantidade de entradas guardadas. */
private fun MutablePreferences.migrateTotal(current: List<BlockLogEntry>): Long {
    val stored = this[BlockLogKeys.TOTAL_BLOCKED] ?: 0L
    val total = maxOf(stored, current.size.toLong())
    if (stored < total) {
        this[BlockLogKeys.TOTAL_BLOCKED] = total
    }
    return total
}

class DataStoreBlockLog(context: Context) : BlockLog {

    private val dataStore = context.applicationContext.blockLogDataStore

    override val state: Flow<BlockLogState> = dataStore.data.blockLogState()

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
            // Migra o total legado mesmo quando a entrada não é encontrada; o helper só grava
            // quando o valor realmente muda.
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
            if (current.any { stored -> stored.matchesIdentity(entry) }) return@edit

            val next = (current + entry)
                .sortedBy { block -> block.blockedAt }
                .takeLast(BlockLogCodec.MAX_ENTRIES)
            preferences.migrateTotal(next)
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
