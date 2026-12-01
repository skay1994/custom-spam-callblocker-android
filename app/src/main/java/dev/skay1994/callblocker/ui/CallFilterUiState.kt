package dev.skay1994.callblocker.ui

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule

data class CallFilterUiState(
    val protectionEnabled: Boolean = true,
    val rules: List<FilterRule> = emptyList(),
    val draftPattern: String = "",
    val draftAction: FilterAction = FilterAction.BLOCK,
    val message: UiMessage? = null,
)
