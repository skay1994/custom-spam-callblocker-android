package dev.skay1994.callblocker.domain

object PhoneNumberNormalizer {

    private const val COUNTRY_CODE = "55"
    private const val BRAZILIAN_NATIONAL_LENGTH = 10

    fun normalize(raw: String): NormalizedNumber {
        val digits = raw.filter { it in '0'..'9' }
        if (digits.isEmpty()) return NormalizedNumber(emptyList())

        val candidates = LinkedHashSet<String>()
        candidates += digits

        withoutCountryCode(digits)?.let(candidates::add)

        val withoutTrunkPrefix = digits.removePrefix("0").takeIf { it != digits && it.isNotEmpty() }
        if (withoutTrunkPrefix != null) {
            candidates += withoutTrunkPrefix
            withoutCountryCode(withoutTrunkPrefix)?.let(candidates::add)
        }

        return NormalizedNumber(candidates.toList())
    }

    private fun withoutCountryCode(digits: String): String? {
        if (digits.length <= BRAZILIAN_NATIONAL_LENGTH) return null
        val stripped = digits.removePrefix(COUNTRY_CODE)
        return stripped.takeIf { it != digits && it.isNotEmpty() }
    }
}
