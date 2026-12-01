package dev.skay1994.callblocker.screening

import dev.skay1994.callblocker.domain.FilterRule

sealed interface ScreeningOutcome {
    data class Block(val rule: FilterRule) : ScreeningOutcome
    data object Allow : ScreeningOutcome
}
