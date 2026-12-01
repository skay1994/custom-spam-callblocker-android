package dev.skay1994.callblocker.ui

import android.content.Intent
import android.net.Uri
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.data.AppSettings
import dev.skay1994.callblocker.data.BlockLog
import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.data.DefaultFilters
import dev.skay1994.callblocker.data.DefaultRules
import dev.skay1994.callblocker.data.DocumentContent
import dev.skay1994.callblocker.data.DocumentIO
import dev.skay1994.callblocker.data.JsonImportResult
import dev.skay1994.callblocker.data.PlainTextRuleParser
import dev.skay1994.callblocker.data.RuleImportLimits
import dev.skay1994.callblocker.data.RuleRepository
import dev.skay1994.callblocker.data.RuleStoreState
import dev.skay1994.callblocker.data.RuleUpdateResult
import dev.skay1994.callblocker.data.SettingsRepository
import dev.skay1994.callblocker.domain.AccentColor
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleDraftParser
import dev.skay1994.callblocker.domain.RuleKey
import dev.skay1994.callblocker.domain.RuleKind
import dev.skay1994.callblocker.domain.RulePatternCodec
import dev.skay1994.callblocker.domain.isAllowableNumber
import dev.skay1994.callblocker.domain.stripBom
import dev.skay1994.callblocker.screening.ScreeningRoleChecker
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CallFilterViewModel(
    private val repository: RuleRepository,
    private val documents: DocumentIO,
    private val defaultRules: DefaultRules,
    private val screeningRole: ScreeningRoleChecker,
    private val blockLog: BlockLog,
    private val settingsRepository: SettingsRepository,
    private val dynamicColorAvailable: Boolean,
    private val permitDescription: String,
    scope: CoroutineScope? = null,
) : ViewModel() {

    private data class SheetDraft(
        val visible: Boolean = false,
        val editingId: String? = null,
        val kind: RuleKind = RuleKind.DDD,
        val input: String = "",
        val description: String = "",
        val action: FilterAction = FilterAction.BLOCK,
    )

    private val coroutineScope: CoroutineScope = scope ?: viewModelScope

    private val loaded = MutableStateFlow(false)
    private val sheet = MutableStateFlow(SheetDraft())
    private val scrollToEndSignal = MutableStateFlow(0L)
    private val message = MutableStateFlow<UiMessage?>(null)
    private val roleState = MutableStateFlow(RoleState())
    private val screen = MutableStateFlow(Screen.HOME)
    private val settingsLoaded = MutableStateFlow(false)
    private var lastMessageId = 0L

    private val telemarketingKey =
        RuleKey.of(RuleKind.PREFIX, DefaultFilters.TELEMARKETING_PATTERN, FilterAction.BLOCK)
    private val internationalKey = RuleKey.of(RuleKind.INTERNATIONAL, "", FilterAction.BLOCK)

    private val ruleState: StateFlow<RuleStoreState> = repository.state
        .onEach { loaded.value = true }
        .stateIn(
            scope = coroutineScope,
            started = SharingStarted.Eagerly,
            initialValue = RuleStoreState(),
        )

    private data class RoleState(
        val available: Boolean = false,
        val held: Boolean = false,
    )

    private data class Frame(
        val loaded: Boolean = false,
        val screen: Screen = Screen.HOME,
        val settingsLoaded: Boolean = false,
    )

    private data class SettingsUi(
        val notifyBlockedCalls: Boolean = true,
        val useSystemColor: Boolean = true,
        val accentColor: AccentColor = AccentColor.GRAY,
        val blocks: List<BlockLogEntry> = emptyList(),
    )

    private data class Chrome(
        val frame: Frame = Frame(),
        val sheet: SheetDraft = SheetDraft(),
        val scrollSignal: Long = 0L,
        val role: RoleState = RoleState(),
        val settings: SettingsUi = SettingsUi(),
    )

    private val settingsState: StateFlow<AppSettings> = settingsRepository.settings
        .onEach { settingsLoaded.value = true }
        .stateIn(
            scope = coroutineScope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettings(),
        )

    private val frame: Flow<Frame> = combine(loaded, screen, settingsLoaded) { isLoaded, current, ready ->
        Frame(loaded = isLoaded, screen = current, settingsLoaded = ready)
    }

    private val settingsUi: Flow<SettingsUi> = combine(settingsState, blockLog.entries) { settings, blocks ->
        SettingsUi(
            notifyBlockedCalls = settings.notifyBlockedCalls,
            useSystemColor = settings.useSystemColor,
            accentColor = settings.accentColor,
            blocks = blocks,
        )
    }

    private val chrome: Flow<Chrome> = combine(
        frame,
        sheet,
        scrollToEndSignal,
        roleState,
        settingsUi,
    ) { currentFrame, draft, scrollSignal, role, settings ->
        Chrome(
            frame = currentFrame,
            sheet = draft,
            scrollSignal = scrollSignal,
            role = role,
            settings = settings,
        )
    }

    val uiState: StateFlow<CallFilterUiState> = combine(
        ruleState,
        chrome,
        message,
    ) { state, current, currentMessage ->
        CallFilterUiState(
            isLoading = !current.frame.loaded,
            currentScreen = current.frame.screen,
            settingsLoaded = current.frame.settingsLoaded,
            protectionEnabled = state.protectionEnabled,
            rules = state.rules,
            sheetVisible = current.sheet.visible,
            editingId = current.sheet.editingId,
            draftKind = current.sheet.kind,
            draftInput = current.sheet.input,
            draftDescription = current.sheet.description,
            draftAction = current.sheet.action,
            scrollToEndSignal = current.scrollSignal,
            screeningRoleAvailable = current.role.available,
            screeningRoleHeld = current.role.held,
            recentBlocks = current.settings.blocks,
            notifyBlockedCalls = current.settings.notifyBlockedCalls,
            useSystemColor = current.settings.useSystemColor,
            systemColorAvailable = dynamicColorAvailable,
            accentColor = current.settings.accentColor,
            telemarketingModelAvailable = state.rules.none { rule ->
                RuleKey.of(rule) == telemarketingKey
            },
            internationalModelAvailable = state.rules.none { rule ->
                RuleKey.of(rule) == internationalKey
            },
            message = currentMessage,
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.Eagerly,
        initialValue = CallFilterUiState(),
    )

    init {
        refreshScreeningRole()
        coroutineScope.launch {
            ruleState.map { state -> state.storageCorrupted }
                .distinctUntilChanged()
                .collect { corrupted ->
                    if (corrupted) postText(R.string.snackbar_storage_corrupted)
                }
        }
    }

    fun onAllowNumberFromLog(entry: BlockLogEntry) {
        // Chamadas internacionais ficam sem a ação; só número brasileiro vira ALLOW exato.
        if (!isAllowableNumber(entry.number)) return

        val canonicalNumber = RulePatternCodec.fromStored(entry.number, RuleKind.PATTERN) ?: return
        if (!isAllowableNumber(canonicalNumber)) return

        val ruleId = UUID.randomUUID().toString()
        val rule = FilterRule(
            id = ruleId,
            pattern = canonicalNumber,
            action = FilterAction.ALLOW,
            kind = RuleKind.PATTERN,
            description = permitDescription,
        )

        coroutineScope.launch {
            runCatching { repository.add(rule) }.onSuccess { result ->
                if (result.added > 0) {
                    postTextWithAction(
                        resId = R.string.snackbar_number_allowed,
                        actionLabelResId = R.string.action_undo,
                        actionPayload = ruleId,
                    )
                } else {
                    postText(R.string.snackbar_duplicate_rule)
                }
            }.onFailure {
                postText(R.string.snackbar_save_failed)
            }
        }
    }

    fun onMessageAction(message: UiMessage) {
        val ruleId = message.actionPayload ?: return

        coroutineScope.launch {
            runCatching { repository.remove(ruleId) }
                .onSuccess { postText(R.string.snackbar_allow_undone) }
                .onFailure { postText(R.string.snackbar_save_failed) }
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        if (granted) return

        onNotifyBlockedCallsChange(false)
        postText(R.string.snackbar_notification_permission_denied)
    }

    fun onScreeningRoleRequestFailed() {
        postText(R.string.snackbar_screening_role_failed)
    }

    fun onSelectScreen(screen: Screen) {
        this.screen.value = screen
    }

    fun onNotifyBlockedCallsChange(enabled: Boolean) {
        coroutineScope.launch {
            runCatching { settingsRepository.setNotifyBlockedCalls(enabled) }
                .onFailure { postText(R.string.snackbar_save_failed) }
        }
    }

    fun onUseSystemColorChange(enabled: Boolean) {
        coroutineScope.launch {
            runCatching { settingsRepository.setUseSystemColor(enabled) }
                .onFailure { postText(R.string.snackbar_save_failed) }
        }
    }

    fun onAccentColorChange(color: AccentColor) {
        coroutineScope.launch {
            runCatching { settingsRepository.setAccentColor(color) }
                .onFailure { postText(R.string.snackbar_save_failed) }
        }
    }

    fun refreshScreeningRole() {
        coroutineScope.launch {
            val available = runCatching { screeningRole.isAvailable() }.getOrDefault(false)
            val held = available && runCatching { screeningRole.isHeld() }.getOrDefault(false)
            roleState.value = RoleState(available = available, held = held)
        }
    }

    fun requestScreeningRoleIntent(): Intent? =
        runCatching { screeningRole.requestRoleIntent() }.getOrNull()

    fun clearBlockLog() {
        coroutineScope.launch {
            runCatching { blockLog.clear() }.onFailure { postText(R.string.snackbar_save_failed) }
        }
    }

    fun openCreateSheet() {
        sheet.value = SheetDraft(visible = true)
    }

    fun openEditSheet(ruleId: String) {
        val rule = ruleState.value.rules.firstOrNull { it.id == ruleId } ?: return
        sheet.value = SheetDraft(
            visible = true,
            editingId = rule.id,
            kind = rule.kind,
            input = RulePatternCodec.toNational(rule.pattern, rule.kind),
            description = rule.description.orEmpty(),
            action = rule.action,
        )
    }

    fun dismissSheet() {
        sheet.value = SheetDraft()
    }

    fun onDraftKindChange(kind: RuleKind) {
        if (sheet.value.editingId != null) return
        sheet.value = sheet.value.copy(kind = kind)
    }

    fun onDraftInputChange(input: String) {
        sheet.value = sheet.value.copy(input = input)
    }

    fun onDraftDescriptionChange(description: String) {
        sheet.value = sheet.value.copy(description = description)
    }

    fun onDraftActionChange(action: FilterAction) {
        sheet.value = sheet.value.copy(action = action)
    }

    fun addTelemarketingModel() {
        val exists = ruleState.value.rules.any { rule -> RuleKey.of(rule) == telemarketingKey }
        if (exists) return

        createRules(listOf(defaultRules.telemarketing(UUID.randomUUID().toString())))
    }

    fun addInternationalModel() {
        val exists = ruleState.value.rules.any { rule -> RuleKey.of(rule) == internationalKey }
        if (exists) return

        createRules(listOf(defaultRules.international(UUID.randomUUID().toString())))
    }

    fun submitDraft() {
        val draft = sheet.value
        val patterns = RuleDraftParser.parse(draft.kind, draft.input) ?: return
        val description = FilterRule.normalizeDescription(draft.description)
        val editingId = draft.editingId

        if (editingId != null) {
            val pattern = patterns.singleOrNull()
            if (pattern == null) {
                postText(R.string.snackbar_single_pattern_edit)
                return
            }

            val original = ruleState.value.rules.firstOrNull { it.id == editingId } ?: return
            val updated = original.copy(
                pattern = pattern,
                action = draft.action,
                description = description,
            )
            coroutineScope.launch {
                runCatching { repository.update(updated) }.onSuccess { result ->
                    when (result) {
                        RuleUpdateResult.Updated -> {
                            sheet.value = SheetDraft()
                            postText(R.string.snackbar_rule_updated)
                        }
                        RuleUpdateResult.Duplicate -> postText(R.string.snackbar_duplicate_rule)
                        RuleUpdateResult.NotFound -> postText(R.string.snackbar_save_failed)
                    }
                }.onFailure {
                    postText(R.string.snackbar_save_failed)
                }
            }
        } else {
            createRules(draftModels(patterns, draft, description))
        }
    }

    private fun createRules(rules: List<FilterRule>) {
        if (rules.isEmpty()) return

        coroutineScope.launch {
            runCatching { repository.addAll(rules) }.onSuccess { result ->
                if (result.added > 0) {
                    sheet.value = SheetDraft()
                    scrollToEndSignal.value += 1
                    postQuantity(R.plurals.added_filters, result.added, result.added)
                } else {
                    postText(R.string.snackbar_duplicate_rule)
                }
            }.onFailure {
                postText(R.string.snackbar_save_failed)
            }
        }
    }

    fun deleteEditingRule() {
        val ruleId = sheet.value.editingId ?: return
        coroutineScope.launch {
            runCatching { repository.remove(ruleId) }.onSuccess {
                sheet.value = SheetDraft()
                postText(R.string.snackbar_rule_deleted)
            }.onFailure {
                postText(R.string.snackbar_save_failed)
            }
        }
    }

    fun onRuleEnabledChange(ruleId: String, enabled: Boolean) {
        persist { repository.setEnabled(ruleId, enabled) }
    }

    fun onRuleRemove(ruleId: String) {
        persist { repository.remove(ruleId) }
    }

    fun onProtectionChange(enabled: Boolean) {
        persist { repository.setProtectionEnabled(enabled) }
    }

    fun exportTo(uri: Uri) {
        coroutineScope.launch {
            val json = runCatching { repository.exportJson() }.getOrNull()
            val written = json != null && documents.write(uri, json)
            postText(if (written) R.string.snackbar_export_done else R.string.snackbar_export_failed)
        }
    }

    fun importFrom(uri: Uri) {
        coroutineScope.launch {
            when (val content = documents.read(uri)) {
                is DocumentContent.Text -> handleImport(content.value)
                DocumentContent.TooLarge -> postText(R.string.snackbar_file_too_large)
                DocumentContent.Unreadable -> postText(R.string.snackbar_import_unreadable)
            }
        }
    }

    fun importContent(content: String) {
        coroutineScope.launch { handleImport(content) }
    }

    fun onMessageShown() {
        message.value = null
    }

    private fun draftModels(
        patterns: List<String>,
        draft: SheetDraft,
        description: String?,
    ): List<FilterRule> = patterns.map { pattern ->
        FilterRule(
            id = UUID.randomUUID().toString(),
            pattern = pattern,
            action = draft.action,
            kind = draft.kind,
            description = description,
        )
    }

    private suspend fun handleImport(content: String) {
        if (looksLikeJson(content)) {
            importJsonDocument(content)
        } else {
            importPlainText(content)
        }
    }

    private fun looksLikeJson(content: String): Boolean {
        val trimmed = content.stripBom()
        return trimmed.startsWith(OBJECT_PREFIX) || trimmed.startsWith(ARRAY_PREFIX)
    }

    private suspend fun importJsonDocument(content: String) {
        val result = runCatching { repository.importJson(content) }.getOrNull()
        when (result) {
            null -> postText(R.string.snackbar_save_failed)
            is JsonImportResult.Imported -> {
                if (result.discardedRules == 0 && result.duplicateRules == 0) {
                    postQuantity(R.plurals.imported_filters, result.ruleCount, result.ruleCount)
                } else {
                    postText(
                        R.string.snackbar_import_details,
                        result.ruleCount,
                        result.discardedRules,
                        result.duplicateRules,
                    )
                }
            }
            JsonImportResult.Invalid -> postText(R.string.snackbar_invalid_file)
            JsonImportResult.UnsupportedVersion -> postText(R.string.snackbar_unsupported_version)
            JsonImportResult.TooManyRules -> postText(R.string.snackbar_too_many_rules)
        }
    }

    private suspend fun importPlainText(content: String) {
        val parsed = PlainTextRuleParser.parse(content)
        if (parsed.rules.isEmpty()) {
            postText(R.string.snackbar_invalid_file)
            return
        }
        if (parsed.rules.size > RuleImportLimits.MAX_RULES) {
            postText(R.string.snackbar_too_many_rules)
            return
        }

        val result = runCatching { repository.addAll(parsed.rules) }.getOrNull()
        if (result == null) {
            postText(R.string.snackbar_save_failed)
            return
        }

        postText(
            R.string.snackbar_text_import,
            result.added,
            parsed.ignoredLines,
            result.duplicates,
        )
    }

    private fun persist(write: suspend () -> Unit) {
        coroutineScope.launch {
            runCatching { write() }.onFailure { postText(R.string.snackbar_save_failed) }
        }
    }

    private fun postTextWithAction(
        @StringRes resId: Int,
        @StringRes actionLabelResId: Int,
        actionPayload: String,
    ) {
        lastMessageId += 1
        message.value = UiMessage.Text(
            textResId = resId,
            id = lastMessageId,
            actionLabelResId = actionLabelResId,
            actionPayload = actionPayload,
        )
    }

    private fun postText(@StringRes resId: Int, vararg args: Any) {
        lastMessageId += 1
        message.value = UiMessage.Text(resId, args.toList(), lastMessageId)
    }

    private fun postQuantity(@PluralsRes resId: Int, quantity: Int, vararg args: Any) {
        lastMessageId += 1
        message.value = UiMessage.Quantity(resId, quantity, args.toList(), lastMessageId)
    }

    companion object {

        private const val OBJECT_PREFIX = "{"
        private const val ARRAY_PREFIX = "["

        fun factory(
            repository: RuleRepository,
            documents: DocumentIO,
            defaultRules: DefaultRules,
            screeningRole: ScreeningRoleChecker,
            blockLog: BlockLog,
            settingsRepository: SettingsRepository,
            dynamicColorAvailable: Boolean,
            permitDescription: String,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CallFilterViewModel(
                    repository = repository,
                    documents = documents,
                    defaultRules = defaultRules,
                    screeningRole = screeningRole,
                    blockLog = blockLog,
                    settingsRepository = settingsRepository,
                    dynamicColorAvailable = dynamicColorAvailable,
                    permitDescription = permitDescription,
                )
            }
        }
    }
}
