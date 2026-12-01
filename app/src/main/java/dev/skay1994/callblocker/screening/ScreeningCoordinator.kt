package dev.skay1994.callblocker.screening

import android.telecom.Call
import dev.skay1994.callblocker.data.RuleStoreState
import kotlinx.coroutines.withTimeout

/**
 * Coordena a leitura do snapshot e a decisão. Chamadas que não são recebidas respondem
 * permitidas sem nenhuma leitura de estado.
 */
class ScreeningCoordinator(
    private val snapshot: suspend () -> RuleStoreState,
    private val timeoutMillis: Long = STATE_TIMEOUT_MS,
) {

    suspend fun decide(direction: Int, rawNumber: String?): ScreeningOutcome {
        if (direction != Call.Details.DIRECTION_INCOMING) return ScreeningOutcome.Allow

        return runCatching {
            withTimeout(timeoutMillis) {
                ScreeningRequest.plan(direction, rawNumber, snapshot())
            }
        }.getOrDefault(ScreeningOutcome.Allow)
    }

    companion object {
        const val STATE_TIMEOUT_MS = 2_000L
    }
}
