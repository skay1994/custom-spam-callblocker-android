package dev.skay1994.callblocker.domain

import kotlinx.serialization.Serializable

@Serializable
data class FilterRule(
    val id: String,
    val pattern: String,
    val action: FilterAction,
    val kind: RuleKind = RuleKind.PATTERN,
    val enabled: Boolean = true,
    val sourceId: String? = null,
    val label: String? = null,
)
