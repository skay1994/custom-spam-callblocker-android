package dev.skay1994.callblocker.domain

/** Resultado da normalização: formas candidatas do mesmo número e a origem. */
data class NormalizedNumber(
    val candidates: List<String>,
    val isBrazilian: Boolean = false,
)
