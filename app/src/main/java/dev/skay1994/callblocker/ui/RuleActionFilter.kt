package dev.skay1994.callblocker.ui

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule

enum class RuleActionFilter { ALL, BLOCK, ALLOW }

fun RuleActionFilter.next(): RuleActionFilter =
    RuleActionFilter.entries.getOrElse(ordinal + 1) { this }

fun RuleActionFilter.previous(): RuleActionFilter =
    RuleActionFilter.entries.getOrElse(ordinal - 1) { this }

fun rulesForFilter(rules: List<FilterRule>, filter: RuleActionFilter): List<FilterRule> = when (filter) {
    RuleActionFilter.ALL -> rules
    RuleActionFilter.BLOCK -> rules.filter { rule -> rule.action == FilterAction.BLOCK }
    RuleActionFilter.ALLOW -> rules.filter { rule -> rule.action == FilterAction.ALLOW }
}
