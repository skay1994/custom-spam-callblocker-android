package dev.skay1994.callblocker.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.blockLogDataStore: DataStore<Preferences> by preferencesDataStore(name = "block_log")

class DataStoreBlockLog(context: Context) : BlockLog {

    private val dataStore = context.applicationContext.blockLogDataStore

    override val entries: Flow<List<BlockLogEntry>> = dataStore.data.map { preferences ->
        preferences[Keys.ENTRIES]?.let(BlockLogCodec::decode).orEmpty()
    }

    override suspend fun record(entry: BlockLogEntry) {
        dataStore.edit { preferences ->
            val current = preferences[Keys.ENTRIES]?.let(BlockLogCodec::decode).orEmpty()
            preferences[Keys.ENTRIES] = BlockLogCodec.encode(BlockLogCodec.append(current, entry))
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences -> preferences.remove(Keys.ENTRIES) }
    }

    private object Keys {
        val ENTRIES = stringPreferencesKey("block_log_json")
    }
}
