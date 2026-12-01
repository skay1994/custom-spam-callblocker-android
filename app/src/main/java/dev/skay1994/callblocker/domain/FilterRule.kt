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

        fun normalizeDescription(value: String?): String? {
            val trimmed = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            if (trimmed.codePointCount(0, trimmed.length) <= MAX_DESCRIPTION_LENGTH) return trimmed

            val end = trimmed.offsetByCodePoints(0, MAX_DESCRIPTION_LENGTH)
            return trimmed.substring(0, end)
        }
    }
}
