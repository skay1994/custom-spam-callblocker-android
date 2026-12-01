package dev.skay1994.callblocker.domain

/**
 * Um número do registro pode ser "permitido" quando é brasileiro e alguma regra ALLOW
 * habilitada o cobre (inclusive com curinga).
 */
fun isNumberAllowed(number: String, rules: List<FilterRule>): Boolean {
    if (!isAllowableNumber(number)) return false

    return rules.any { rule ->
        rule.enabled &&
            rule.action == FilterAction.ALLOW &&
            PatternCache.of(rule.pattern)?.matches(number) == true
    }
}
