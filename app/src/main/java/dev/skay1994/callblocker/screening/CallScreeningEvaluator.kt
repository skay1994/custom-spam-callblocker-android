package dev.skay1994.callblocker.screening

import dev.skay1994.callblocker.domain.FilterRule

/**
 * Decide a resposta da triagem: só chamadas recebidas passam pela lista de filtros.
 */
object CallScreeningEvaluator {

    fun evaluate(
        isIncoming: Boolean,
        protectionEnabled: Boolean,
        rules: List<FilterRule>,
        rawNumber: String?,
    ): ScreeningOutcome = if (isIncoming) {
        ScreeningDecision.decide(protectionEnabled, rules, rawNumber)
    } else {
        ScreeningOutcome.Allow
    }
}
