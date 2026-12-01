package dev.skay1994.callblocker.domain

/**
 * Converte a entrada do usuário no padrão canônico armazenado: 55 + número nacional + "*".
 *
 * Um padrão que já começa com 55 é mantido quando:
 * - o corpo depois do 55 não começa com um DDD válido (ex.: 550303*, 550800*), ou
 * - o corpo tem no máximo 2 dígitos (55 + DDD), ou
 * - o corpo tem ao menos 6 dígitos (55 + DDD + número/prefixo).
 *
 * Corpo de 3 a 5 dígitos começando com DDD válido é lido como padrão nacional do DDD 55
 * (ex.: 5591234* vira 555591234*), que é o único caso ambíguo que precisa do prefixo.
 */
object RulePatternCodec {

    const val COUNTRY_CODE = "55"
    const val WILDCARD = "*"

    private const val DDD_LENGTH = 2
    private const val MIN_PREFIX_LENGTH = 2
    private const val PREFIX_WITH_COUNTRY_CODE_LENGTH = 12
    private const val MIN_CANONICAL_BODY_LENGTH = 6

    fun toCanonical(input: String, kind: RuleKind): String? {
        val trimmed = input.trim()
        return when (kind) {
            RuleKind.DDD -> dddCanonical(trimmed)
            RuleKind.PREFIX -> prefixCanonical(trimmed)
            RuleKind.PATTERN -> patternCanonical(trimmed)
            RuleKind.INTERNATIONAL -> ""
        }
    }

    fun fromStoredPattern(pattern: String, kind: RuleKind): String? = when (kind) {
        RuleKind.DDD, RuleKind.PREFIX -> toCanonical(toInput(pattern, kind), kind)
        RuleKind.PATTERN -> toCanonical(pattern, RuleKind.PATTERN)
        RuleKind.INTERNATIONAL -> ""
    }

    /** Parte amigável exibida no formulário de edição. */
    fun toInput(pattern: String, kind: RuleKind): String = when (kind) {
        RuleKind.DDD, RuleKind.PREFIX -> pattern.removeSuffix(WILDCARD).removePrefix(COUNTRY_CODE)
        RuleKind.PATTERN -> pattern
        RuleKind.INTERNATIONAL -> ""
    }

    private fun dddCanonical(input: String): String? {
        if (input.length != DDD_LENGTH || input.any { it !in '0'..'9' }) return null
        if (!BrazilianDdds.isValid(input)) return null
        return COUNTRY_CODE + input + WILDCARD
    }

    private fun prefixCanonical(input: String): String? {
        if (input.length < MIN_PREFIX_LENGTH || input.any { it !in '0'..'9' }) return null
        val digits = if (input.startsWith(COUNTRY_CODE) && input.length >= PREFIX_WITH_COUNTRY_CODE_LENGTH) {
            input
        } else {
            COUNTRY_CODE + input
        }
        return digits + WILDCARD
    }

    private fun patternCanonical(input: String): String? {
        if (!WildcardPattern.isValid(input)) return null
        if (!input.startsWith(COUNTRY_CODE)) return COUNTRY_CODE + input

        val body = input.removeSuffix(WILDCARD).removePrefix(COUNTRY_CODE)
        val bodyStartsWithDdd = body.length >= DDD_LENGTH && BrazilianDdds.isValid(body.take(DDD_LENGTH))

        return when {
            !bodyStartsWithDdd -> input
            body.length <= DDD_LENGTH -> input
            body.length >= MIN_CANONICAL_BODY_LENGTH -> input
            else -> COUNTRY_CODE + input
        }
    }
}
