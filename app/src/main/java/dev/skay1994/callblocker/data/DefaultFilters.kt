package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule

object DefaultFilters {

    const val PREFIX_RULE_ID = "default-0303"
    const val TELEMARKETING_PATTERN = "0303*"

    fun create(): List<FilterRule> = listOf(
        FilterRule(
            id = PREFIX_RULE_ID,
            pattern = TELEMARKETING_PATTERN,
            action = FilterAction.BLOCK,
        ),
    )
}
