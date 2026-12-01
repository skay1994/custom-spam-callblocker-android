package dev.skay1994.callblocker.data

import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.stripBom
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull

@Serializable
enum class BackupKind { ALL, SETTINGS, LOG }

@Serializable
data class BackupSettings(
    val filters: List<FilterRule> = emptyList(),
    val protectionEnabled: Boolean? = null,
    val notifyBlockedCalls: Boolean? = null,
    val useSystemColor: Boolean? = null,
    val accentColor: String? = null,
)

@Serializable
data class BackupEnvelope(
    val version: Int = CURRENT_VERSION,
    val exportedAt: String? = null,
    val kind: BackupKind = BackupKind.SETTINGS,
    val settings: BackupSettings? = null,
    val blockLog: List<BlockLogEntry>? = null,
) {
    companion object {
        const val CURRENT_VERSION = 2
    }
}

data class DecodedBackup(
    val version: Int,
    val kind: BackupKind,
    val settings: BackupSettings?,
    val blockLog: List<BlockLogEntry>?,
) {
    val hasSettings: Boolean get() = settings != null
    val hasLog: Boolean get() = blockLog != null
}

sealed interface BackupDecodeResult {
    data class Success(val backup: DecodedBackup) : BackupDecodeResult
    data object UnsupportedVersion : BackupDecodeResult
    data object Invalid : BackupDecodeResult
}

fun BackupKind.fileName(): String = when (this) {
    BackupKind.ALL -> "bloqueio-tudo.json"
    BackupKind.SETTINGS -> "bloqueio-config.json"
    BackupKind.LOG -> "bloqueio-registro.json"
}

/** Importa somente a seção de filtros de um documento (v1 ou v2), sem tocar no registro. */
suspend fun RuleRepository.importJson(json: String): FilterImportResult =
    when (val result = BackupCodec.decode(json)) {
        BackupDecodeResult.Invalid -> FilterImportResult.Invalid
        BackupDecodeResult.UnsupportedVersion -> FilterImportResult.UnsupportedVersion
        is BackupDecodeResult.Success -> {
            val settings = result.backup.settings ?: return FilterImportResult.Invalid
            importFilters(settings.filters, settings.protectionEnabled)
        }
    }

object BackupCodec {

    private const val OBJECT_PREFIX = '{'
    private const val ARRAY_PREFIX = '['
    private const val LEGACY_VERSION = 1

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encode(envelope: BackupEnvelope): String = json.encodeToString(envelope)

    fun decode(text: String): BackupDecodeResult {
        val content = text.stripBom()
        if (content.isEmpty()) return BackupDecodeResult.Invalid
        if (content.first() == ARRAY_PREFIX) return decodeLegacy(content)
        if (content.first() != OBJECT_PREFIX) return BackupDecodeResult.Invalid

        val element = runCatching { json.parseToJsonElement(content) }.getOrNull() as? JsonObject
            ?: return BackupDecodeResult.Invalid

        val version = (element["version"] as? JsonPrimitive)?.intOrNull ?: LEGACY_VERSION
        if (version > BackupEnvelope.CURRENT_VERSION) return BackupDecodeResult.UnsupportedVersion
        if (version < BackupEnvelope.CURRENT_VERSION) return decodeLegacy(content)

        val envelope = runCatching {
            json.decodeFromJsonElement<BackupEnvelope>(element)
        }.getOrNull() ?: return BackupDecodeResult.Invalid

        val consistent = when (envelope.kind) {
            BackupKind.SETTINGS -> envelope.settings != null
            BackupKind.LOG -> envelope.blockLog != null
            BackupKind.ALL -> envelope.settings != null && envelope.blockLog != null
        }
        if (!consistent) return BackupDecodeResult.Invalid

        return BackupDecodeResult.Success(
            DecodedBackup(
                version = envelope.version,
                kind = envelope.kind,
                settings = envelope.settings,
                blockLog = envelope.blockLog,
            ),
        )
    }

    /** v1 (filtros na raiz) e listas soltas continuam entrando como SETTINGS sem preferências. */
    private fun decodeLegacy(content: String): BackupDecodeResult {
        val legacy = RuleJsonCodec.decodeDocument(content) ?: return BackupDecodeResult.Invalid
        if (legacy.version > BackupEnvelope.CURRENT_VERSION) {
            return BackupDecodeResult.UnsupportedVersion
        }
        // Um v1 sem nenhum filtro é tratado como arquivo inválido e não apaga os existentes.
        if (legacy.filters.isEmpty()) return BackupDecodeResult.Invalid

        return BackupDecodeResult.Success(
            DecodedBackup(
                version = legacy.version,
                kind = BackupKind.SETTINGS,
                settings = BackupSettings(
                    filters = legacy.filters,
                    protectionEnabled = legacy.protectionEnabled,
                ),
                blockLog = null,
            ),
        )
    }
}
