package dev.skay1994.callblocker.screening

/**
 * Triagens aguardando resposta. Em onDestroy todas são respondidas Allow de imediato, sem
 * esperar nenhum join (fail-open).
 */
class PendingResponses {

    private val responses = mutableSetOf<SingleDelivery>()

    fun add(delivery: SingleDelivery) {
        synchronized(responses) { responses += delivery }
    }

    fun remove(delivery: SingleDelivery) {
        synchronized(responses) { responses -= delivery }
    }

    fun answerAll(outcome: ScreeningOutcome) {
        val pending = synchronized(responses) {
            responses.toList().also { responses.clear() }
        }
        pending.forEach { delivery -> delivery.tryDeliver(outcome) }
    }
}
