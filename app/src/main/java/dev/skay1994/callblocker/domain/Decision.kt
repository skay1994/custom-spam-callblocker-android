package dev.skay1994.callblocker.domain

data class Decision(
    val action: FilterAction,
    val matchedRule: FilterRule? = null,
)
