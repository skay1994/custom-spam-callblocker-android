package dev.skay1994.callblocker.domain

/**
 * Sanitiza a entrada do construtor antes de guardar no estado. O teclado é só uma
 * conveniência: texto colado passa pelo mesmo filtro.
 */
object RuleInputSanitizer {

    fun sanitize(kind: RuleKind, input: String): String = when (kind) {
        RuleKind.DDD -> input.filter { char -> char in '0'..'9' || char == ',' || char == ' ' }
        RuleKind.PREFIX -> input.filter { char -> char in '0'..'9' }
        RuleKind.PATTERN -> input.filter { char -> char in '0'..'9' || char == '*' }
        RuleKind.INTERNATIONAL, RuleKind.NOT_IN_CONTACTS -> ""
    }
}
