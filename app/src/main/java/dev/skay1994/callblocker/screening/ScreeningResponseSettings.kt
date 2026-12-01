package dev.skay1994.callblocker.screening

data class ScreeningResponseSettings(
    val disallowCall: Boolean,
    val rejectCall: Boolean,
    val skipCallLog: Boolean,
    val skipNotification: Boolean,
) {
    companion object {

        val Allow = ScreeningResponseSettings(
            disallowCall = false,
            rejectCall = false,
            skipCallLog = false,
            skipNotification = false,
        )

        private val Blocked = ScreeningResponseSettings(
            disallowCall = true,
            rejectCall = true,
            skipCallLog = false,
            skipNotification = false,
        )

        fun forOutcome(outcome: ScreeningOutcome): ScreeningResponseSettings = when (outcome) {
            is ScreeningOutcome.Block -> Blocked
            ScreeningOutcome.Allow -> Allow
        }
    }
}
