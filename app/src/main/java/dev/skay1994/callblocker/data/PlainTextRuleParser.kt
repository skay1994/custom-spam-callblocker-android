package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
import dev.skay1994.callblocker.domain.RulePatternCodec
import dev.skay1994.callblocker.domain.stripBom
import java.util.UUID

data class PlainTextImport(
    val rules: List<FilterRule>,
    val ignoredLines: Int,
)

object PlainTextRuleParser {

    private const val COMMENT_PREFIX = "#"

    fun parse(text: String): PlainTextImport {
        val rules = mutableListOf<FilterRule>()
        var ignoredLines = 0

        text.stripBom().lineSequence().forEach { line ->
            val candidate = line.trim()
            when {
                candidate.isEmpty() || candidate.startsWith(COMMENT_PREFIX) -> Unit
                else -> {
                    val pattern = RulePatternCodec.fromNational(candidate, RuleKind.PATTERN)
                    if (pattern == null) {
                        ignoredLines++
                    } else {
                        rules += FilterRule(
                            id = UUID.randomUUID().toString(),
                            pattern = pattern,
                            action = FilterAction.BLOCK,
                        )
                    }
                }
            }
        }

        return PlainTextImport(rules, ignoredLines)
    }
}
