package dev.skay1994.callblocker.data

private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L

/**
 * Recorta a lista exibida: só entradas dos últimos [days] dias até [now].
 * A borda é inclusiva — `blockedAt == now - days * 24h` entra.
 */
fun recentEntries(entries: List<BlockLogEntry>, now: Long, days: Int = 7): List<BlockLogEntry> {
    val cutoff = now - days * MILLIS_PER_DAY
    return entries.filter { entry -> entry.blockedAt >= cutoff }
}
