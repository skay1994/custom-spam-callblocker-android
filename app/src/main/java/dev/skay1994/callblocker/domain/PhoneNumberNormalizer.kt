package dev.skay1994.callblocker.domain

object PhoneNumberNormalizer {

    private const val COUNTRY_CODE = "55"
    private const val INTERNATIONAL_DIALING_PREFIX = "00"
    private const val TRUNK_PREFIX = "0"
    private const val BRAZILIAN_NATIONAL_MIN_LENGTH = 10
    private const val BRAZILIAN_NATIONAL_MAX_LENGTH = 11
    private const val BRAZILIAN_WITH_COUNTRY_CODE_MIN_LENGTH = 12
    private const val BRAZILIAN_WITH_COUNTRY_CODE_MAX_LENGTH = 13

    fun normalize(raw: String): NormalizedNumber {
        val digits = raw.filter { char -> char in '0'..'9' }
        if (digits.isEmpty()) return NormalizedNumber(emptyList(), isBrazilian = false)
        if (!isBrazilian(raw, digits)) return NormalizedNumber(listOf(digits), isBrazilian = false)

        val candidates = LinkedHashSet<String>()
        addCandidates(digits, candidates)
        if (digits.startsWith(INTERNATIONAL_DIALING_PREFIX)) {
            addCandidates(digits.removePrefix(INTERNATIONAL_DIALING_PREFIX), candidates)
        }
        return NormalizedNumber(candidates.toList(), isBrazilian = true)
    }

    private fun isBrazilian(raw: String, digits: String): Boolean {
        val trimmed = raw.trimStart()
        val startsWithPlus = trimmed.startsWith("+")
        val startsWithDialingPrefix = trimmed.startsWith(INTERNATIONAL_DIALING_PREFIX)
        val international = if (startsWithDialingPrefix) {
            digits.removePrefix(INTERNATIONAL_DIALING_PREFIX)
        } else {
            digits
        }

        val carriesCountryCode = international.startsWith(COUNTRY_CODE) &&
            international.length in BRAZILIAN_WITH_COUNTRY_CODE_MIN_LENGTH..BRAZILIAN_WITH_COUNTRY_CODE_MAX_LENGTH &&
            (startsWithPlus || startsWithDialingPrefix || digits.startsWith(COUNTRY_CODE))
        if (carriesCountryCode) return true

        if (startsWithPlus || startsWithDialingPrefix) return false

        val national = digits.removePrefix(TRUNK_PREFIX)
        return national.length in BRAZILIAN_NATIONAL_MIN_LENGTH..BRAZILIAN_NATIONAL_MAX_LENGTH
    }

    private fun addCandidates(digits: String, candidates: MutableSet<String>) {
        candidates += digits

        withoutCountryCode(digits)?.let(candidates::add)

        val withoutTrunkPrefix = digits.removePrefix(TRUNK_PREFIX).takeIf { it != digits && it.isNotEmpty() }
        if (withoutTrunkPrefix != null) {
            candidates += withoutTrunkPrefix
            withoutCountryCode(withoutTrunkPrefix)?.let(candidates::add)
        }
    }

    private fun withoutCountryCode(digits: String): String? {
        if (digits.length <= BRAZILIAN_NATIONAL_MAX_LENGTH) return null
        val stripped = digits.removePrefix(COUNTRY_CODE)
        return stripped.takeIf { it != digits && it.isNotEmpty() }
    }
}
