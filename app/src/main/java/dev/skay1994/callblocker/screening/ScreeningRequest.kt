package dev.skay1994.callblocker.screening

import android.telecom.Call
import dev.skay1994.callblocker.data.RuleStoreState

/**
 * Planeja a resposta da triagem a partir da direção da chamada e do snapshot de regras.
 * Função pura, sem Android além das constantes de direção.
 */
object ScreeningRequest {

    fun plan(
        direction: Int,
        rawNumber: String?,
        snapshot: RuleStoreState,
    ): ScreeningOutcome {
        if (direction != Call.Details.DIRECTION_INCOMING) return ScreeningOutcome.Allow

        return ScreeningDecision.decide(
            protectionEnabled = snapshot.protectionEnabled,
            rules = snapshot.rules,
            rawNumber = rawNumber,
        )
    }
}
