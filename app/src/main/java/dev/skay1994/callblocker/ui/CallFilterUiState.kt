package dev.skay1994.callblocker.ui

import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.domain.AccentColor
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind

/** Seções realmente presentes no arquivo que aguarda confirmação. */
data class ImportPreview(
    val hasSettings: Boolean,
    val hasLog: Boolean,
)

data class CallFilterUiState(
    val isLoading: Boolean = true,
    val currentScreen: Screen = Screen.HOME,
    val settingsLoaded: Boolean = false,
    val protectionEnabled: Boolean = true,
    val rules: List<FilterRule> = emptyList(),
    val sheetVisible: Boolean = false,
    val editingId: String? = null,
    val draftKind: RuleKind = RuleKind.DDD,
    val draftInput: String = "",
    val draftDescription: String = "",
    val draftAction: FilterAction = FilterAction.BLOCK,
    val scrollToEndSignal: Long = 0L,
    val screeningRoleAvailable: Boolean = false,
    val screeningRoleHeld: Boolean = false,
    val recentBlocks: List<BlockLogEntry> = emptyList(),
    val notifyBlockedCalls: Boolean = true,
    val useSystemColor: Boolean = true,
    val systemColorAvailable: Boolean = true,
    val accentColor: AccentColor = AccentColor.GRAY,
    val telemarketingModelAvailable: Boolean = false,
    val internationalModelAvailable: Boolean = false,
    val notInContactsModelAvailable: Boolean = false,
    val hasNotInContactsBlock: Boolean = false,
    val exportSheetVisible: Boolean = false,
    val pendingImport: ImportPreview? = null,
    val message: UiMessage? = null,
)
