package dev.skay1994.callblocker.domain

object PhoneNumberNormalizer {

    private const val COUNTRY_CODE = "55"
    private const val PLUS_PREFIX = "+"
    private const val INTERNATIONAL_DIALING_PREFIX = "00"
    private const val BRAZILIAN_INTERNATIONAL_PREFIX = "0055"
    private const val TRUNK_PREFIX = "0"
    private const val TEL_SCHEME = "tel:"
    private const val BRAZILIAN_WITH_COUNTRY_CODE_MIN_LENGTH = 12
    private const val BRAZILIAN_WITH_COUNTRY_CODE_MAX_LENGTH = 13
    private const val NATIONAL_MIN_LENGTH = 10
    private const val NATIONAL_MAX_LENGTH = 11
    private const val DDD_LENGTH = 2

    fun normalize(raw: String): NormalizedNumber {
        val digits = raw.filter { char -> char in '0'..'9' }
        if (digits.isEmpty()) return NormalizedNumber(e164Digits = null, isBrazilian = false)

        val start = significantStart(raw)
        return when {
            start.startsWith(PLUS_PREFIX) -> if (digits.startsWith(COUNTRY_CODE)) {
                brazilian(digits.removePrefix(COUNTRY_CODE))
            } else {
                foreign(digits)
            }
            start.startsWith(INTERNATIONAL_DIALING_PREFIX) -> if (digits.startsWith(BRAZILIAN_INTERNATIONAL_PREFIX)) {
                brazilian(digits.removePrefix(BRAZILIAN_INTERNATIONAL_PREFIX))
            } else {
                foreign(digits)
            }
            else -> {
                val withoutTrunk = digits.removePrefix(TRUNK_PREFIX)
                val carriesCountryCode = withoutTrunk.startsWith(COUNTRY_CODE) &&
                    withoutTrunk.length in
                    BRAZILIAN_WITH_COUNTRY_CODE_MIN_LENGTH..BRAZILIAN_WITH_COUNTRY_CODE_MAX_LENGTH
                if (carriesCountryCode) {
                    brazilian(withoutTrunk.removePrefix(COUNTRY_CODE))
                } else {
                    brazilian(digits)
                }
            }
        }
    }

    /** Remove só um esquema conhecido no início; ":" no meio dos dígitos não é esquema. */
    private fun significantStart(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith(TEL_SCHEME, ignoreCase = true)) {
            trimmed.substring(TEL_SCHEME.length).trimStart()
        } else {
            trimmed
        }
    }

    private fun brazilian(national: String): NormalizedNumber {
        val normalized = stripTrunkPrefix(national)
        return NormalizedNumber(e164Digits = COUNTRY_CODE + normalized, isBrazilian = true)
    }

    private fun foreign(digits: String): NormalizedNumber =
        NormalizedNumber(e164Digits = digits, isBrazilian = false)

    /** Remove no máximo um 0 inicial quando o resto é um número geográfico válido. */
    private fun stripTrunkPrefix(national: String): String {
        if (!national.startsWith(TRUNK_PREFIX)) return national

        val rest = national.removePrefix(TRUNK_PREFIX)
        val looksGeographic = rest.length in NATIONAL_MIN_LENGTH..NATIONAL_MAX_LENGTH &&
            BrazilianDdds.isValid(rest.take(DDD_LENGTH))
        return if (looksGeographic) rest else national
    }
}
