package dev.skay1994.callblocker.ui

object RulePresentation {

    fun supporting(actionLabel: String, description: String?, template: String): String =
        if (description.isNullOrBlank()) actionLabel else template.format(actionLabel, description)

    fun origin(sourceId: String?): String? = sourceId?.trim()?.takeIf { it.isNotEmpty() }
}
