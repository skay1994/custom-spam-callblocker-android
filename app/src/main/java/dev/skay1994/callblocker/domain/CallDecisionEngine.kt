package dev.skay1994.callblocker.domain

object CallDecisionEngine {

    fun decide(
        number: NormalizedNumber,
        protectionEnabled: Boolean,
        rules: List<FilterRule>,
    ): Decision {
        if (!protectionEnabled) return Decision(FilterAction.ALLOW)

        val matches = rules
            .asSequence()
            .filter { rule -> rule.enabled }
            .filter { rule -> rule.matches(number) }
            .toList()

        matches.firstOrNull { rule -> rule.action == FilterAction.ALLOW }
            ?.let { rule -> return Decision(FilterAction.ALLOW, rule) }

        matches.firstOrNull { rule -> rule.action == FilterAction.BLOCK }
            ?.let { rule -> return Decision(FilterAction.BLOCK, rule) }

        return Decision(FilterAction.ALLOW)
    }

    private fun FilterRule.matches(number: NormalizedNumber): Boolean = when (kind) {
        RuleKind.INTERNATIONAL -> !number.isBrazilian
        else -> PatternCache.of(pattern)?.matches(number) == true
    }
}
