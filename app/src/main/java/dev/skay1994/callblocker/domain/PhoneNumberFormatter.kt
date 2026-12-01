package dev.skay1994.callblocker.domain

object PhoneNumberFormatter {

    private const val COUNTRY_CODE = "55"

    fun forDisplay(e164Digits: String): String {
        val digits = e164Digits.removePrefix("00")

        if (!digits.startsWith(COUNTRY_CODE) || digits.length !in 12..13) {
            return "+$digits"
        }

        val national = digits.removePrefix(COUNTRY_CODE)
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
