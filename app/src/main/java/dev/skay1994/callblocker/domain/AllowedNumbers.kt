package dev.skay1994.callblocker.domain

/**
 * Regra ALLOW habilitada que cobre o número (inclusive com curinga), ou null. É a mesma
 * regra que acende o chip "Permitido" e que o "Bloquear número" pode remover.
 */
fun allowRuleCovering(number: String, rules: List<FilterRule>): FilterRule? {
    if (!isAllowableNumber(number)) return null

    return rules.firstOrNull { rule ->
        rule.enabled &&
            rule.action == FilterAction.ALLOW &&
            PatternCache.of(rule.pattern)?.matches(number) == true
    }
}

/** Um número do registro pode ser "permitido" quando é brasileiro e alguma regra ALLOW o cobre. */
fun isNumberAllowed(number: String, rules: List<FilterRule>): Boolean =
    allowRuleCovering(number, rules) != null
