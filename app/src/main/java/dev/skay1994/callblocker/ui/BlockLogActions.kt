package dev.skay1994.callblocker.ui

import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.net.toUri
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.domain.PhoneNumberNormalizer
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

@StringRes
fun allowActionLabel(state: AllowActionState): Int = when (state) {
    AllowActionState.ALLOW -> R.string.action_allow_number
    AllowActionState.ALREADY_ALLOWED -> R.string.action_already_allowed
    AllowActionState.UNAVAILABLE -> R.string.action_not_allowable
}

/**
 * Abre o discador (ACTION_DIAL), sem permissão de telefonia e sem extras. Números
 * brasileiros vão sem "+" e os estrangeiros com "+", como o discador espera.
 */
fun dialIntent(number: String): Intent? {
    val digits = number.filter { char -> char in '0'..'9' }
    if (digits.isEmpty()) return null

    val brazilian = PhoneNumberNormalizer.normalize("+$digits").isBrazilian
    val tel = if (brazilian) "tel:$digits" else "tel:+$digits"
    return Intent(Intent.ACTION_DIAL, tel.toUri())
}
