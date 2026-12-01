package dev.skay1994.callblocker.domain

/** Número normalizado: forma canônica E.164 sem "+" e origem. */
data class NormalizedNumber(
    val e164Digits: String?,
    val isBrazilian: Boolean,
)
