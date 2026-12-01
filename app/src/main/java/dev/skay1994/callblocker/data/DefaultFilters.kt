package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind

object DefaultFilters {

    const val PREFIX_RULE_ID = "default-0303"
    const val INTERNATIONAL_RULE_ID = "default-international"
    const val TELEMARKETING_PATTERN = "550303*"

    fun create(prefixDescription: String?): List<FilterRule> = listOf(
        FilterRule(
            id = PREFIX_RULE_ID,
            pattern = TELEMARKETING_PATTERN,
            action = FilterAction.BLOCK,
            kind = RuleKind.PREFIX,
            description = FilterRule.normalizeDescription(prefixDescription),
        ),
        FilterRule(
            id = INTERNATIONAL_RULE_ID,
            pattern = "",
            action = FilterAction.BLOCK,
            kind = RuleKind.INTERNATIONAL,
        ),
    )
}
