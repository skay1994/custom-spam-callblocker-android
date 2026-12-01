package dev.skay1994.callblocker.ui

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule

enum class RuleActionFilter { ALL, BLOCK, ALLOW }

fun rulesForFilter(rules: List<FilterRule>, filter: RuleActionFilter): List<FilterRule> = when (filter) {
    // Só apresentação: ALLOW primeiro, ordem de criação preservada dentro de cada grupo.
    RuleActionFilter.ALL -> rules.sortedBy { rule -> if (rule.action == FilterAction.ALLOW) 0 else 1 }
    RuleActionFilter.BLOCK -> rules.filter { rule -> rule.action == FilterAction.BLOCK }
    RuleActionFilter.ALLOW -> rules.filter { rule -> rule.action == FilterAction.ALLOW }
}
