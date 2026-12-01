package dev.skay1994.callblocker.screening

object NumberExtractor {

    private const val TEL_SCHEME = "tel:"

    /**
     * Extrai o número do handle da chamada, aceitando "tel:".
     *
     * @param schemeSpecificPart de `details.handle?.schemeSpecificPart`
     * @param lastPathSegment de `details.handle?.lastPathSegment`
     */
    fun fromHandle(schemeSpecificPart: String?, lastPathSegment: String?): String? {
        val candidate = schemeSpecificPart?.takeIf { it.isNotBlank() }
            ?: lastPathSegment?.takeIf { it.isNotBlank() }
            ?: return null

        val trimmed = candidate.trim()
        val withoutScheme = if (trimmed.startsWith(TEL_SCHEME, ignoreCase = true)) {
            trimmed.substring(TEL_SCHEME.length)
        } else {
            trimmed
        }
        return withoutScheme.trim().takeIf { it.isNotEmpty() }
    }
}
