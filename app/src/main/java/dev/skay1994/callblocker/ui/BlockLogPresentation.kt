package dev.skay1994.callblocker.ui

import dev.skay1994.callblocker.data.BlockLogEntry

object BlockLogPresentation {

    fun filterLabel(entry: BlockLogEntry, internationalLabel: String): String =
        entry.description?.trim()?.takeIf { it.isNotEmpty() }
            ?: entry.pattern.trim().takeIf { it.isNotEmpty() }
            ?: internationalLabel
}
