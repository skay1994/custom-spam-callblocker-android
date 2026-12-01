package dev.skay1994.callblocker.domain

object RuleDraftParser {

    const val INTERNATIONAL_PATTERN = ""
    const val DDD_LENGTH = 2
    const val MIN_DDD = 11
    const val MAX_DDD = 99
    const val MIN_PREFIX_LENGTH = 2

    /**
     * Converte a entrada do construtor nos padrões a gravar, ou devolve null quando a
     * entrada do tipo selecionado é inválida.
     */
    fun parse(kind: RuleKind, input: String): List<String>? {
        val trimmed = input.trim()
        return when (kind) {
            RuleKind.DDD -> parseDdds(trimmed)
            RuleKind.PREFIX -> parsePrefix(trimmed)
            RuleKind.PATTERN -> trimmed.takeIf(WildcardPattern::isValid)?.let(::listOf)
            RuleKind.INTERNATIONAL -> listOf(INTERNATIONAL_PATTERN)
        }
    }

    fun isValid(kind: RuleKind, input: String): Boolean = parse(kind, input) != null

    private fun parseDdds(input: String): List<String>? {
        val tokens = input.split(',', ' ', '\t', '\n').filter { it.isNotBlank() }
        if (tokens.isEmpty()) return null

        val patterns = tokens.map { token ->
            if (token.length != DDD_LENGTH || token.any { char -> char !in '0'..'9' }) return null
            if (token.toInt() !in MIN_DDD..MAX_DDD) return null
            "$token*"
        }
        return patterns.distinct()
    }

    private fun parsePrefix(input: String): List<String>? {
        if (input.length < MIN_PREFIX_LENGTH || input.any { char -> char !in '0'..'9' }) return null
        return listOf("$input*")
    }
}
