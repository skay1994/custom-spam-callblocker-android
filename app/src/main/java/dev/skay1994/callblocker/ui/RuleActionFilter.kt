package dev.skay1994.callblocker.ui

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule

enum class RuleActionFilter { ALL, BLOCK, ALLOW }

fun RuleActionFilter.next(): RuleActionFilter =
    RuleActionFilter.entries.getOrElse(ordinal + 1) { this }

fun RuleActionFilter.previous(): RuleActionFilter =
    RuleActionFilter.entries.getOrElse(ordinal - 1) { this }

/**
 * Um passo por gesto: decide no fim do arrasto, olhando o deslocamento total. Esquerda
 * (negativo) avança, direita volta; abaixo do limiar mantém o filtro atual.
 */
fun swipeTarget(
    totalPx: Float,
    thresholdPx: Float,
    current: RuleActionFilter,
): RuleActionFilter = when {
    totalPx <= -thresholdPx -> current.next()
    totalPx >= thresholdPx -> current.previous()
    else -> current
}

fun rulesForFilter(rules: List<FilterRule>, filter: RuleActionFilter): List<FilterRule> = when (filter) {
    RuleActionFilter.ALL -> rules
    RuleActionFilter.BLOCK -> rules.filter { rule -> rule.action == FilterAction.BLOCK }
    RuleActionFilter.ALLOW -> rules.filter { rule -> rule.action == FilterAction.ALLOW }
}
