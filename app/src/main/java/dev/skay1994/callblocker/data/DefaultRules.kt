package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind

/**
 * Fonte única dos filtros padrão e dos modelos do modal de criação.
 */
class DefaultRules(private val prefixDescription: String) {

    fun create(): List<FilterRule> = listOf(
        telemarketing(DefaultFilters.PREFIX_RULE_ID),
        international(DefaultFilters.INTERNATIONAL_RULE_ID),
    )

    fun telemarketing(id: String): FilterRule = FilterRule(
        id = id,
        pattern = DefaultFilters.TELEMARKETING_PATTERN,
        action = FilterAction.BLOCK,
        kind = RuleKind.PREFIX,
        description = FilterRule.normalizeDescription(prefixDescription),
    )

    fun international(id: String): FilterRule = FilterRule(
        id = id,
        pattern = "",
        action = FilterAction.BLOCK,
        kind = RuleKind.INTERNATIONAL,
    )

    fun notInContacts(id: String, description: String): FilterRule = FilterRule(
        id = id,
        pattern = "",
        action = FilterAction.BLOCK,
        kind = RuleKind.NOT_IN_CONTACTS,
        description = FilterRule.normalizeDescription(description),
    )
}
