package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterRule
import kotlinx.serialization.Serializable

@Serializable
data class FilterBackup(
    val version: Int = CURRENT_VERSION,
    val exportedAt: String? = null,
    val protectionEnabled: Boolean = true,
    val filters: List<FilterRule> = emptyList(),
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}
