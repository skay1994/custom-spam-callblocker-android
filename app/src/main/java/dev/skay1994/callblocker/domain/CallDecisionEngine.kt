package dev.skay1994.callblocker.domain

object CallDecisionEngine {

    fun decide(
        number: NormalizedNumber,
        protectionEnabled: Boolean,
        rules: List<FilterRule>,
    ): Decision {
        if (!protectionEnabled) return Decision(FilterAction.ALLOW)
        val e164Digits = number.e164Digits ?: return Decision(FilterAction.ALLOW)

        var blockMatch: FilterRule? = null
        for (rule in rules) {
            if (!rule.enabled || !rule.matches(number, e164Digits)) continue
            if (rule.action == FilterAction.ALLOW) return Decision(FilterAction.ALLOW, rule)
            if (blockMatch == null) blockMatch = rule
        }

        return blockMatch?.let { rule -> Decision(FilterAction.BLOCK, rule) }
            ?: Decision(FilterAction.ALLOW)
    }

    private fun FilterRule.matches(number: NormalizedNumber, e164Digits: String): Boolean = when (kind) {
        // Chega ao serviço o que o Android não entregou da agenda; vale para qualquer número
        // com dígitos, brasileiro ou não.
        RuleKind.NOT_IN_CONTACTS -> true
        RuleKind.INTERNATIONAL -> !number.isBrazilian
        else -> number.isBrazilian && PatternCache.of(pattern)?.matches(e164Digits) == true
    }
}
