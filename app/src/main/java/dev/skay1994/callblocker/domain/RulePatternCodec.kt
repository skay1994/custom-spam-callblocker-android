package dev.skay1994.callblocker.domain

/**
 * Converte a entrada do usuário no padrão canônico armazenado: 55 + número nacional + "*".
 *
 * Padrões personalizados que já começam com 55 são tratados como canônicos. A regra
 * literal de "12+ dígitos" do brief duplicaria o prefixo em padrões canônicos curtos
 * como 553198333* ao reeditar, então a detecção usa o próprio prefixo de armazenamento.
 */
object RulePatternCodec {

    const val COUNTRY_CODE = "55"
    const val WILDCARD = "*"

    private const val DDD_LENGTH = 2
    private const val MIN_PREFIX_LENGTH = 2
    private const val PREFIX_WITH_COUNTRY_CODE_LENGTH = 12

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
        return if (input.startsWith(COUNTRY_CODE)) input else COUNTRY_CODE + input
    }
}
