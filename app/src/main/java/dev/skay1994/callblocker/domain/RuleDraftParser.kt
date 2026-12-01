package dev.skay1994.callblocker.domain

object RuleDraftParser {

    /**
     * Converte a entrada nacional do construtor nos padrões canônicos a gravar, ou devolve
     * null quando a entrada do tipo selecionado é inválida.
     */
    fun parse(kind: RuleKind, input: String): List<String>? = when (kind) {
        RuleKind.DDD -> parseDdds(input.trim())
        else -> RulePatternCodec.fromNational(input, kind)?.let(::listOf)
    }

    /** Contrato da edição: só aceita uma regra por vez. */
    fun parseSingle(kind: RuleKind, input: String): String? = parse(kind, input)?.singleOrNull()

    fun isValid(kind: RuleKind, input: String): Boolean = parse(kind, input) != null

    fun isValidSingle(kind: RuleKind, input: String): Boolean = parseSingle(kind, input) != null

    private fun parseDdds(input: String): List<String>? {
        val tokens = input.split(',', ' ', '\t', '\n').filter { it.isNotBlank() }
        if (tokens.isEmpty()) return null

        val patterns = tokens.map { token ->
            RulePatternCodec.fromNational(token, RuleKind.DDD) ?: return null
        }
        return patterns.distinct()
    }
}
