package dev.skay1994.callblocker.ui

import android.content.Intent
import androidx.core.net.toUri
import dev.skay1994.callblocker.domain.isAllowableNumber

enum class AllowActionState { ALLOW, ALREADY_ALLOWED, UNAVAILABLE }

data class BlockLogActions(
    val allow: AllowActionState,
    val canCall: Boolean,
)

/** Disponibilidade das ações do menu de um registro de bloqueio. */
fun blockLogActions(number: String, alreadyAllowed: Boolean): BlockLogActions = BlockLogActions(
    allow = when {
        !isAllowableNumber(number) -> AllowActionState.UNAVAILABLE
        alreadyAllowed -> AllowActionState.ALREADY_ALLOWED
        else -> AllowActionState.ALLOW
    },
    canCall = number.any { char -> char in '0'..'9' },
)

/** Abre o discador (ACTION_DIAL), sem permissão de telefonia e sem extras. */
fun dialIntent(number: String): Intent? {
    val digits = number.filter { char -> char in '0'..'9' }
    if (digits.isEmpty()) return null

    return Intent(Intent.ACTION_DIAL, "tel:$digits".toUri())
}
