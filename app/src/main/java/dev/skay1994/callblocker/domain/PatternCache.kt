package dev.skay1994.callblocker.domain

import java.util.concurrent.ConcurrentHashMap

object PatternCache {

    private val cache = ConcurrentHashMap<String, WildcardPattern>()

    fun of(pattern: String): WildcardPattern? {
        cache[pattern]?.let { return it }
        val compiled = WildcardPattern.of(pattern) ?: return null
        return cache.putIfAbsent(pattern, compiled) ?: compiled
    }
}
