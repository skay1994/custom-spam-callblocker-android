package dev.skay1994.callblocker.domain

import java.util.concurrent.ConcurrentHashMap

object PatternCache {

    private const val MAX_ENTRIES = 8192

    private val cache = ConcurrentHashMap<String, WildcardPattern>()

    fun of(pattern: String): WildcardPattern? {
        cache[pattern]?.let { return it }

        val compiled = WildcardPattern.of(pattern) ?: return null
        if (cache.size >= MAX_ENTRIES) cache.clear()
        return cache.putIfAbsent(pattern, compiled) ?: compiled
    }
}
