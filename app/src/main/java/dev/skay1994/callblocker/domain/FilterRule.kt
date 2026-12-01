package dev.skay1994.callblocker.domain

import kotlinx.serialization.Serializable

@Serializable
data class FilterRule(
    val id: String,
    val pattern: String,
    val action: FilterAction,
    val kind: RuleKind = RuleKind.PATTERN,
    val description: String? = null,
    val enabled: Boolean = true,
    val sourceId: String? = null,
    val label: String? = null,
) {
    companion object {

        const val MAX_DESCRIPTION_LENGTH = 80

        fun normalizeDescription(value: String?): String? =
            value?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_DESCRIPTION_LENGTH)
    }
}
