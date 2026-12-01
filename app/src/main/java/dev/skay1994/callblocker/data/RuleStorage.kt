package dev.skay1994.callblocker.data

import kotlinx.coroutines.flow.Flow

data class StoredRules(
    val backup: FilterBackup?,
    val corrupted: Boolean = false,
)

interface RuleStorage {

    val stored: Flow<StoredRules>

    suspend fun edit(transform: (FilterBackup?) -> FilterBackup)
}
