package dev.skay1994.callblocker.domain

/**
 * Número brasileiro com DDD (formato canônico E.164 sem "+") que pode virar um filtro
 * ALLOW exato. Chamadas internacionais não entram: regras de padrão só valem para números
 * brasileiros.
 */
fun isAllowableNumber(number: String): Boolean =
    number.length in 12..13 && number.startsWith("55")
