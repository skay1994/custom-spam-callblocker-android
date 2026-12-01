package dev.skay1994.callblocker.domain

/**
 * Chave de deduplicação de um filtro: padrão canônico + ação, e kind + ação para o
 * filtro Internacional (que não tem padrão).
 */
data class RuleKey(
    val kind: RuleKind?,
    val pattern: String,
    val action: FilterAction,
) {
    companion object {

        fun of(rule: FilterRule): RuleKey = of(rule.kind, rule.pattern, rule.action)

        fun of(kind: RuleKind, pattern: String, action: FilterAction): RuleKey =
            if (kind == RuleKind.INTERNATIONAL || kind == RuleKind.NOT_IN_CONTACTS) {
                RuleKey(kind = kind, pattern = "", action = action)
            } else {
                RuleKey(
                    kind = null,
                    pattern = RulePatternCodec.fromStored(pattern, kind) ?: pattern,
                    action = action,
                )
            }
    }
}

fun FilterRule.hasSameKeyAs(other: FilterRule): Boolean = RuleKey.of(this) == RuleKey.of(other)
