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
            .filter { it.enabled }
            .mapNotNull { rule -> WildcardPattern.of(rule.pattern)?.let { MatchedRule(rule, it) } }
            .filter { it.pattern.matches(number) }
            .toList()

        matches.firstOrNull { it.rule.action == FilterAction.ALLOW }
            ?.let { return Decision(FilterAction.ALLOW, it.rule) }

        matches.firstOrNull { it.rule.action == FilterAction.BLOCK }
            ?.let { return Decision(FilterAction.BLOCK, it.rule) }

        return Decision(FilterAction.ALLOW)
    }

    private class MatchedRule(val rule: FilterRule, val pattern: WildcardPattern)
}
