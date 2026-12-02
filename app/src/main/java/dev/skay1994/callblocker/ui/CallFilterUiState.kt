package dev.skay1994.callblocker.ui

import androidx.compose.runtime.Immutable
import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.domain.AccentColor
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/** Registro de bloqueio já pronto para exibição (tempo relativo calculado fora da composição). */
@Immutable
data class BlockLogItem(
    val entry: BlockLogEntry,
    val relativeTime: String,
)

/** Seções realmente presentes no arquivo que aguarda confirmação. */
@Immutable
data class ImportPreview(
    val hasSettings: Boolean,
    val hasLog: Boolean,
)

@Immutable
data class CallFilterUiState(
    val isLoading: Boolean = true,
    val currentScreen: Screen = Screen.HOME,
    val settingsLoaded: Boolean = false,
    val protectionEnabled: Boolean = true,
    val rules: ImmutableList<FilterRule> = persistentListOf(),
    val sheetVisible: Boolean = false,
    val editingId: String? = null,
    val draftKind: RuleKind = RuleKind.DDD,
    val draftInput: String = "",
    val draftDescription: String = "",
    val draftAction: FilterAction = FilterAction.BLOCK,
    val scrollToEndSignal: Long = 0L,
    val screeningRoleAvailable: Boolean = false,
    val screeningRoleHeld: Boolean = false,
    val recentBlocks: ImmutableList<BlockLogItem> = persistentListOf(),
    val totalBlocked: Long = 0,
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
    val clearSignal: Long = 0L,
    val message: UiMessage? = null,
)
