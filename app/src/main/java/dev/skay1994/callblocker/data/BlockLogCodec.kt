package dev.skay1994.callblocker.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object BlockLogCodec {

    const val MAX_ENTRIES = 50

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun append(current: List<BlockLogEntry>, entry: BlockLogEntry): List<BlockLogEntry> =
        (current + entry).takeLast(MAX_ENTRIES)

    fun encode(entries: List<BlockLogEntry>): String = json.encodeToString(entries)

    fun decode(text: String): List<BlockLogEntry> =
        runCatching { json.decodeFromString<List<BlockLogEntry>>(text) }.getOrDefault(emptyList())
}
