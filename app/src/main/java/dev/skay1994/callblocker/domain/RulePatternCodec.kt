package dev.skay1994.callblocker.domain

/**
 * Converte padrões entre a forma nacional digitada pelo usuário e a forma canônica
 * armazenada: 55 + número nacional + "*".
 *
 * A origem decide a operação: entrada da UI e importação de texto são nacionais e recebem
 * o 55; JSON e armazenamento já são canônicos e não são prefixados de novo (apenas valores
 * legados, sem o 55, recebem a migração). Não existe heurística de conteúdo.
 */
object RulePatternCodec {

    const val COUNTRY_CODE = "55"
    const val WILDCARD = "*"

    private const val DDD_LENGTH = 2
    private const val MIN_PREFIX_LENGTH = 2

    /** Entrada nacional do usuário (criar, editar, texto): sempre prefixa 55. */
    fun fromNational(input: String, kind: RuleKind): String? {
        val trimmed = input.trim()
        return when (kind) {
            RuleKind.DDD -> dddCanonical(trimmed)
            RuleKind.PREFIX -> prefixCanonical(trimmed)
            RuleKind.PATTERN -> patternCanonical(trimmed)
            RuleKind.INTERNATIONAL, RuleKind.NOT_IN_CONTACTS -> ""
        }
    }

    /**
     * Valor já canônico vindo do armazenamento ou de JSON: não prefixa de novo. Só
     * migra o formato legado, que não começa com 55.
     */
    fun fromStored(pattern: String, kind: RuleKind): String? {
        if (kind == RuleKind.INTERNATIONAL || kind == RuleKind.NOT_IN_CONTACTS) return ""
        if (!WildcardPattern.isValid(pattern)) return null

        return when (kind) {
            RuleKind.PATTERN -> if (pattern.startsWith(COUNTRY_CODE)) {
                pattern
            } else {
                patternCanonical(pattern)
            }
            RuleKind.DDD, RuleKind.PREFIX -> fromNational(toNational(pattern, kind), kind) ?: pattern
            RuleKind.INTERNATIONAL, RuleKind.NOT_IN_CONTACTS -> ""
        }
    }

    /** Parte nacional exibida no formulário de edição. */
    fun toNational(pattern: String, kind: RuleKind): String = when (kind) {
        RuleKind.DDD, RuleKind.PREFIX -> pattern.removeSuffix(WILDCARD).removePrefix(COUNTRY_CODE)
        RuleKind.PATTERN -> pattern.removePrefix(COUNTRY_CODE)
        RuleKind.INTERNATIONAL, RuleKind.NOT_IN_CONTACTS -> ""
    }

    private fun dddCanonical(input: String): String? {
        if (input.length != DDD_LENGTH || input.any { it !in '0'..'9' }) return null
        if (!BrazilianDdds.isValid(input)) return null
        return COUNTRY_CODE + input + WILDCARD
    }

    private fun prefixCanonical(input: String): String? {
        if (input.length < MIN_PREFIX_LENGTH || input.any { it !in '0'..'9' }) return null
        return COUNTRY_CODE + input + WILDCARD
    }

    private fun patternCanonical(input: String): String? {
        if (!WildcardPattern.isValid(input)) return null
        return COUNTRY_CODE + input
    }
}
