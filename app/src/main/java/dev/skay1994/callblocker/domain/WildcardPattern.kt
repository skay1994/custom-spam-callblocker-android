package dev.skay1994.callblocker.domain

class WildcardPattern private constructor(private val regex: Regex) {

    fun matches(number: NormalizedNumber): Boolean = number.candidates.any(regex::matches)

    companion object {

        private const val MIN_LENGTH = 2
        private const val WILDCARD = '*'
        private const val ANY_DIGITS = "[0-9]*"
        private const val ANY_PATTERN = "*"

        fun isValid(pattern: String): Boolean =
            isWellFormed(pattern) && (pattern == ANY_PATTERN || pattern.length >= MIN_LENGTH)

        fun of(pattern: String): WildcardPattern? =
            if (isWellFormed(pattern)) WildcardPattern(compile(pattern)) else null

        private fun isWellFormed(pattern: String): Boolean =
            pattern.isNotEmpty() && pattern.all { it in '0'..'9' || it == '*' }

        private fun compile(pattern: String): Regex {
            val expression = buildString(pattern.length + 2) {
                append('^')
                pattern.forEach { char ->
                    if (char == WILDCARD) append(ANY_DIGITS) else append(char)
                }
                append('$')
            }
            return Regex(expression)
        }
    }
}
