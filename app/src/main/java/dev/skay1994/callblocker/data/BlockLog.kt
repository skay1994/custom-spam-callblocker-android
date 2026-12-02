package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.RuleKind
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
data class BlockLogEntry(
    val number: String,
    val pattern: String,
    val blockedAt: Long,
    val description: String? = null,
    val kind: RuleKind? = null,
    val id: String = "",
)

interface BlockLog {

    val entries: Flow<List<BlockLogEntry>>

    /** Total vitalício de bloqueios registrados neste aparelho. */
    val totalBlocked: Flow<Long>

    suspend fun record(entry: BlockLogEntry)

    suspend fun replace(entries: List<BlockLogEntry>)

    suspend fun remove(entry: BlockLogEntry)

    suspend fun insertIfMissing(entry: BlockLogEntry)

    suspend fun clear()
}
