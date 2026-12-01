package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterRule
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ImportDocument(
    val version: Int = FilterBackup.CURRENT_VERSION,
    val exportedAt: String? = null,
    val protectionEnabled: Boolean? = null,
    val filters: List<FilterRule> = emptyList(),
)

object RuleJsonCodec {

    private const val BYTE_ORDER_MARK = "\uFEFF"
    private const val OBJECT_PREFIX = '{'
    private const val ARRAY_PREFIX = '['

    private val storageJson = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private val exportJson = Json {
        encodeDefaults = true
        prettyPrint = true
    }

    fun encodeStorage(backup: FilterBackup): String = storageJson.encodeToString(backup)

    fun encodeExport(backup: FilterBackup): String = exportJson.encodeToString(backup)

    fun decodeBackup(json: String): FilterBackup? =
        runCatching { storageJson.decodeFromString<FilterBackup>(json) }.getOrNull()

    fun decodeDocument(json: String): ImportDocument? {
        val content = json.removePrefix(BYTE_ORDER_MARK).trim()
        if (content.isEmpty()) return null

        return when (content.first()) {
            OBJECT_PREFIX -> runCatching { storageJson.decodeFromString<ImportDocument>(content) }.getOrNull()
            ARRAY_PREFIX -> runCatching { storageJson.decodeFromString<List<FilterRule>>(content) }
                .getOrNull()
                ?.let { filters -> ImportDocument(filters = filters) }
            else -> null
        }
    }
}
