package dev.skay1994.callblocker.domain

/** Rótulo do filtro exibido no registro e na notificação. */
object BlockFilterLabel {

    fun of(description: String?, pattern: String, internationalLabel: String): String =
        description?.trim()?.takeIf { it.isNotEmpty() }
            ?: pattern.trim().takeIf { it.isNotEmpty() }
            ?: internationalLabel
}
