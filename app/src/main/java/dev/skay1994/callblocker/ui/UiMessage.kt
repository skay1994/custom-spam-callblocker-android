package dev.skay1994.callblocker.ui

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.domain.FilterRule

sealed interface UiMessage {

    val id: Long

    @get:StringRes
    val actionLabelResId: Int? get() = null

    val actionPayload: String? get() = null

    fun resolve(context: Context): String

    data class Text(
        @StringRes val textResId: Int,
        val args: List<Any> = emptyList(),
        override val id: Long = 0L,
        @StringRes override val actionLabelResId: Int? = null,
        override val actionPayload: String? = null,
    ) : UiMessage {
        override fun resolve(context: Context): String =
            context.getString(textResId, *args.toTypedArray())
    }

    data class Quantity(
        @PluralsRes val textResId: Int,
        val quantity: Int,
        val args: List<Any> = emptyList(),
        override val id: Long = 0L,
    ) : UiMessage {
        override fun resolve(context: Context): String =
            context.resources.getQuantityString(textResId, quantity, *args.toTypedArray())
    }

    data class BlockRemoved(
        @StringRes val textResId: Int,
        val entry: BlockLogEntry,
        val epoch: Long = 0L,
        override val id: Long = 0L,
        @StringRes override val actionLabelResId: Int? = null,
    ) : UiMessage {
        override fun resolve(context: Context): String = context.getString(textResId)
    }

    data class AllowRuleRemoved(
        @StringRes val textResId: Int,
        val rule: FilterRule,
        override val id: Long = 0L,
        @StringRes override val actionLabelResId: Int? = null,
    ) : UiMessage {
        override fun resolve(context: Context): String = context.getString(textResId)
    }
}
