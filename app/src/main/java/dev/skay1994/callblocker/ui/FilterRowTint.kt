package dev.skay1994.callblocker.ui

import androidx.compose.ui.graphics.Color
import dev.skay1994.callblocker.domain.FilterAction

/** Alpha do fundo tintado das linhas de filtro, aplicado sobre a superfície neutra. */
const val FILTER_ROW_TINT_ALPHA = 0.15f

data class FilterRowTint(val container: Color, val alpha: Float) {
    fun applied(): Color = container.copy(alpha = alpha)
}

/** Escolhe o container da linha pela ação; as cores vêm do tema, nunca do accent. */
fun filterRowTint(
    action: FilterAction,
    errorContainer: Color,
    successContainer: Color,
): FilterRowTint = when (action) {
    FilterAction.BLOCK -> FilterRowTint(errorContainer, FILTER_ROW_TINT_ALPHA)
    FilterAction.ALLOW -> FilterRowTint(successContainer, FILTER_ROW_TINT_ALPHA)
}
