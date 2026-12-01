package dev.skay1994.callblocker.ui

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind

data class CallFilterUiState(
    val protectionEnabled: Boolean = true,
    val rules: List<FilterRule> = emptyList(),
    val draftKind: RuleKind = RuleKind.DDD,
    val draftInput: String = "",
    val draftAction: FilterAction = FilterAction.BLOCK,
    val message: UiMessage? = null,
)
