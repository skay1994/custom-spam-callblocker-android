package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.WildcardPattern
import java.util.UUID

data class PlainTextImport(
    val rules: List<FilterRule>,
    val ignoredLines: Int,
)

object PlainTextRuleParser {

    private const val COMMENT_PREFIX = "#"
    private const val BYTE_ORDER_MARK = "\uFEFF"

    fun parse(text: String): PlainTextImport {
        val rules = mutableListOf<FilterRule>()
        var ignoredLines = 0

        text.removePrefix(BYTE_ORDER_MARK).lineSequence().forEach { line ->
            val pattern = line.trim()
            when {
                pattern.isEmpty() || pattern.startsWith(COMMENT_PREFIX) -> Unit
                WildcardPattern.isValid(pattern) -> rules += FilterRule(
                    id = UUID.randomUUID().toString(),
                    pattern = pattern,
                    action = FilterAction.BLOCK,
                )
                else -> ignoredLines++
            }
        }

        return PlainTextImport(rules, ignoredLines)
    }
}
