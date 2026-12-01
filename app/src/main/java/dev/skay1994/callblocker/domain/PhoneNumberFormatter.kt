package dev.skay1994.callblocker.domain

object PhoneNumberFormatter {

    private const val COUNTRY_CODE = "55"

    fun forDisplay(e164Digits: String): String {
        if (!e164Digits.startsWith(COUNTRY_CODE) || e164Digits.length !in 12..13) {
            return "+$e164Digits"
        }

        val national = e164Digits.removePrefix(COUNTRY_CODE)
        if (national.startsWith("0")) return "+$COUNTRY_CODE $national"

        val ddd = national.take(2)
        val subscriber = national.drop(2)
        val formatted = when (subscriber.length) {
            9 -> "${subscriber.take(5)}-${subscriber.drop(5)}"
            8 -> "${subscriber.take(4)}-${subscriber.drop(4)}"
            else -> subscriber
        }
        return "+$COUNTRY_CODE $ddd $formatted"
    }
}
