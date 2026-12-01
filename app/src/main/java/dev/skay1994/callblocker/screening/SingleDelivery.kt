package dev.skay1994.callblocker.screening

import java.util.concurrent.atomic.AtomicBoolean

/** Garante que uma resposta ao Telecom é entregue no máximo uma vez. */
class SingleDelivery(private val deliver: (ScreeningOutcome) -> Unit) {

    private val delivered = AtomicBoolean(false)

    fun tryDeliver(outcome: ScreeningOutcome): Boolean {
        if (!delivered.compareAndSet(false, true)) return false

        deliver(outcome)
        return true
    }
}
