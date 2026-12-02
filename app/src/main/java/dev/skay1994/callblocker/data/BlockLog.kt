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

/**
 * [totalBlocked] é o acumulado desde a última limpeza: nunca menor que [entries] size,
 * zerado por clear() e não entra no JSON exportado.
 */
data class BlockLogState(
    val entries: List<BlockLogEntry> = emptyList(),
    val totalBlocked: Long = 0,
)

interface BlockLog {

    val state: Flow<BlockLogState>

    suspend fun record(entry: BlockLogEntry)

    suspend fun replace(entries: List<BlockLogEntry>)

    suspend fun remove(entry: BlockLogEntry)

    suspend fun insertIfMissing(entry: BlockLogEntry)

    suspend fun clear()
}
