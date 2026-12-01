package dev.skay1994.callblocker.data

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
data class BlockLogEntry(
    val number: String,
    val pattern: String,
    val blockedAt: Long,
)

interface BlockLog {

    val entries: Flow<List<BlockLogEntry>>

    suspend fun record(entry: BlockLogEntry)

    suspend fun clear()
}
