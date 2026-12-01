package dev.skay1994.callblocker.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object RuleJsonCodec {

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

    fun decode(backupJson: String): FilterBackup? =
        runCatching { storageJson.decodeFromString<FilterBackup>(backupJson) }.getOrNull()
}
