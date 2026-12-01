package dev.skay1994.callblocker.screening

import dev.skay1994.callblocker.domain.CallDecisionEngine
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.PhoneNumberNormalizer

/**
 * Decisão pura da triagem para uma chamada recebida. Nunca acessa rede, disco ou Android.
 */
object ScreeningDecision {

    fun decide(
        protectionEnabled: Boolean,
        rules: List<FilterRule>,
        rawNumber: String?,
    ): ScreeningOutcome {
        val number = PhoneNumberNormalizer.normalize(rawNumber.orEmpty())
        val decision = CallDecisionEngine.decide(number, protectionEnabled, rules)
        val matchedRule = decision.matchedRule

        return if (decision.action == FilterAction.BLOCK && matchedRule != null) {
            ScreeningOutcome.Block(matchedRule)
        } else {
            ScreeningOutcome.Allow
        }
    }
}
