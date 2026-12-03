package dev.skay1994.callblocker.ui

import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.data.AppSettings
import dev.skay1994.callblocker.data.BackupCodec
import dev.skay1994.callblocker.data.BackupDecodeResult
import dev.skay1994.callblocker.data.BackupEnvelope
import dev.skay1994.callblocker.data.BackupKind
import dev.skay1994.callblocker.data.BackupSettings
import dev.skay1994.callblocker.data.BlockLog
import dev.skay1994.callblocker.data.BlockLogCodec
import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.data.DecodedBackup
import dev.skay1994.callblocker.data.DefaultFilters
import dev.skay1994.callblocker.data.DefaultRules
import dev.skay1994.callblocker.data.DocumentContent
import dev.skay1994.callblocker.data.DocumentIO
import dev.skay1994.callblocker.data.FilterImportResult
import dev.skay1994.callblocker.data.PlainTextRuleParser
import dev.skay1994.callblocker.data.recentEntries
import dev.skay1994.callblocker.data.RuleImportLimits
import dev.skay1994.callblocker.data.RuleRepository
import dev.skay1994.callblocker.data.RuleStoreState
import dev.skay1994.callblocker.data.RuleUpdateResult
import dev.skay1994.callblocker.data.SettingsRepository
import dev.skay1994.callblocker.domain.AccentColor
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleDraftParser
import dev.skay1994.callblocker.domain.RuleInputSanitizer
import dev.skay1994.callblocker.domain.RuleKey
import dev.skay1994.callblocker.domain.RuleKind
import dev.skay1994.callblocker.domain.RulePatternCodec
import dev.skay1994.callblocker.domain.allowRuleCovering
import dev.skay1994.callblocker.domain.isAllowableNumber
import dev.skay1994.callblocker.domain.stripBom
import dev.skay1994.callblocker.screening.ScreeningRoleChecker
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Stable
class CallFilterViewModel(
    private val repository: RuleRepository,
    private val documents: DocumentIO,
    private val defaultRules: DefaultRules,
    private val screeningRole: ScreeningRoleChecker,
    private val blockLog: BlockLog,
    private val settingsRepository: SettingsRepository,
    private val dynamicColorAvailable: Boolean,
    private val permitDescription: String,
    private val notInContactsDescription: String,
    private val nowProvider: () -> Long = System::currentTimeMillis,
    scope: CoroutineScope? = null,
    private val backgroundDispatcher: CoroutineDispatcher = Dispatchers.Default,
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
    private val exportSheetVisible = MutableStateFlow(false)
    private val pendingImport = MutableStateFlow<DecodedBackup?>(null)
    private val clearSignal = MutableStateFlow(0L)
    private val roleState = MutableStateFlow(RoleState())
    private val screen = MutableStateFlow(Screen.HOME)
    private val nowRefresh = MutableStateFlow(0L)
    private var logEpoch = 0L
    private var isBlockLogClearing = false
    private var lastBlockRemoved: UiMessage.BlockRemoved? = null
    private val settingsLoaded = MutableStateFlow(false)
    private var lastMessageId = 0L

    private val telemarketingKey =
        RuleKey.of(RuleKind.PREFIX, DefaultFilters.TELEMARKETING_PATTERN, FilterAction.BLOCK)
    private val internationalKey = RuleKey.of(RuleKind.INTERNATIONAL, "", FilterAction.BLOCK)
    private val notInContactsKey =
        RuleKey.of(RuleKind.NOT_IN_CONTACTS, "", FilterAction.BLOCK)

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
        val blocks: ImmutableList<BlockLogItem> = persistentListOf(),
        val totalBlocked: Long = 0,
    )

    private data class Chrome(
        val frame: Frame = Frame(),
        val sheet: SheetDraft = SheetDraft(),
        val scrollSignal: Long = 0L,
        val role: RoleState = RoleState(),
        val settings: SettingsUi = SettingsUi(),
    )

    private data class Overlay(
        val exportSheetVisible: Boolean = false,
        val pendingImport: ImportPreview? = null,
        val clearSignal: Long = 0L,
    )

    private val overlay: Flow<Overlay> = combine(
        exportSheetVisible,
        pendingImport,
        clearSignal,
    ) { visible, backup, signal ->
        Overlay(
            exportSheetVisible = visible,
            pendingImport = backup?.let { decoded ->
                ImportPreview(
                    hasSettings = decoded.settings != null,
                    hasLog = decoded.blockLog != null,
                )
            },
            clearSignal = signal,
        )
    }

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

    private val settingsUi: Flow<SettingsUi> = combine(
        settingsState,
        blockLog.state,
        nowRefresh,
    ) { settings, log, _ ->
        val now = nowProvider()
        SettingsUi(
            notifyBlockedCalls = settings.notifyBlockedCalls,
            useSystemColor = settings.useSystemColor,
            accentColor = settings.accentColor,
            blocks = recentEntries(log.entries, now).map { entry ->
                BlockLogItem(
                    entry = entry,
                    relativeTime = DateUtils.getRelativeTimeSpanString(
                        entry.blockedAt,
                        now,
                        DateUtils.MINUTE_IN_MILLIS,
                    ).toString(),
                )
            }.toImmutableList(),
            totalBlocked = log.totalBlocked,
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
        overlay,
    ) { state, current, currentMessage, currentOverlay ->
        CallFilterUiState(
            isLoading = !current.frame.loaded,
            currentScreen = current.frame.screen,
            settingsLoaded = current.frame.settingsLoaded,
            protectionEnabled = state.protectionEnabled,
            rules = state.rules.toImmutableList(),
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
            totalBlocked = current.settings.totalBlocked,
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
            notInContactsModelAvailable = state.rules.none { rule ->
                RuleKey.of(rule) == notInContactsKey
            },
            hasNotInContactsBlock = state.rules.any { rule ->
                rule.kind == RuleKind.NOT_IN_CONTACTS && rule.action == FilterAction.BLOCK
            },
            exportSheetVisible = currentOverlay.exportSheetVisible,
            pendingImport = currentOverlay.pendingImport,
            clearSignal = currentOverlay.clearSignal,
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
        when (message) {
            is UiMessage.BlockRemoved -> {
                if (!isBlockLogClearing && message.epoch == logEpoch) {
                    // Desfazer consumido: ele não está mais visível e não pode suprimir o aviso
                    // de falha de uma limpeza (apenas no ramo aceito, não no recusado).
                    if (lastBlockRemoved?.id == message.id) lastBlockRemoved = null
                    restoreBlock(message.entry)
                }
            }
            is UiMessage.AllowRuleRemoved -> {
                coroutineScope.launch {
                    runCatching { repository.add(message.rule) }
                        .onSuccess { postText(R.string.snackbar_number_allowed) }
                        .onFailure { postText(R.string.snackbar_save_failed) }
                }
            }
            is UiMessage.Text -> {
                val ruleId = message.actionPayload ?: return
                coroutineScope.launch {
                    runCatching { repository.remove(ruleId) }
                        .onSuccess { postText(R.string.snackbar_allow_undone) }
                        .onFailure { postText(R.string.snackbar_save_failed) }
                }
            }
            else -> Unit
        }
    }

    fun onBlockNumberFromLog(entry: BlockLogEntry) {
        val rule = allowRuleCovering(entry.number, ruleState.value.rules) ?: return

        coroutineScope.launch {
            runCatching { repository.remove(rule.id) }
                .onSuccess {
                    lastMessageId += 1
                    message.value = UiMessage.AllowRuleRemoved(
                        textResId = R.string.snackbar_number_blocked_again,
                        rule = rule,
                        id = lastMessageId,
                        actionLabelResId = R.string.action_undo,
                    )
                }
                .onFailure { postText(R.string.snackbar_save_failed) }
        }
    }

    fun onBlockLogEntryRemove(entry: BlockLogEntry) {
        val epoch = logEpoch
        coroutineScope.launch {
            runCatching { blockLog.remove(entry) }
                .onSuccess {
                    if (epoch != logEpoch) return@onSuccess
                    lastMessageId += 1
                    val removedMessage = UiMessage.BlockRemoved(
                        textResId = R.string.snackbar_block_removed,
                        entry = entry,
                        epoch = epoch,
                        id = lastMessageId,
                        actionLabelResId = R.string.action_undo,
                    )
                    message.value = removedMessage
                    lastBlockRemoved = removedMessage
                }
                .onFailure { postText(R.string.snackbar_save_failed) }
        }
    }

    private fun restoreBlock(entry: BlockLogEntry) {
        coroutineScope.launch {
            runCatching { blockLog.insertIfMissing(entry) }
                .onSuccess { postText(R.string.snackbar_block_restored) }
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

    fun onTestNotificationResult(sent: Boolean) {
        postText(
            if (sent) R.string.settings_test_notification_sent
            else R.string.settings_test_notification_denied,
        )
    }

    fun onDialFailed() {
        postText(R.string.snackbar_dial_failed)
    }

    fun onOpenBrowserFailed() {
        postText(R.string.snackbar_browser_failed)
    }

    fun onSelectScreen(screen: Screen) {
        if (screen == Screen.BLOCKS) {
            // Recalcula "agora" ao abrir a tela, para o recorte e o "há X" não congelarem.
            nowRefresh.value += 1
        }
        this.screen.value = screen
    }

    fun onScreenResumed() {
        if (screen.value == Screen.BLOCKS) {
            nowRefresh.value += 1
        }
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
        if (isBlockLogClearing) return
        isBlockLogClearing = true

        coroutineScope.launch {
            try {
                blockLog.clear()
                // A limpeza venceu: agora sim o Desfazer pendente perde a validade.
                logEpoch += 1
                lastBlockRemoved = null
                message.value = null
                clearSignal.value += 1
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: Throwable) {
                // A lista continua na tela; se havia um Desfazer válido, ele segue funcionando
                // (a época não mudou). Sem Desfazer, avisa que a limpeza falhou.
                val undoPending = lastBlockRemoved?.epoch == logEpoch
                if (!undoPending) postText(R.string.snackbar_save_failed)
            } finally {
                isBlockLogClearing = false
            }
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
        val kind = sheet.value.kind
        sheet.value = sheet.value.copy(input = RuleInputSanitizer.sanitize(kind, input))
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

    fun addNotInContactsModel() {
        val exists = ruleState.value.rules.any { rule -> RuleKey.of(rule) == notInContactsKey }
        if (exists) return

        createRules(
            listOf(
                defaultRules.notInContacts(
                    id = UUID.randomUUID().toString(),
                    description = notInContactsDescription,
                ),
            ),
        )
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

    fun onOpenExportSheet() {
        exportSheetVisible.value = true
    }

    fun onDismissExportSheet() {
        exportSheetVisible.value = false
    }

    fun exportTo(uri: Uri, kind: BackupKind) {
        coroutineScope.launch {
            val json = runCatching { exportDocument(kind) }.getOrNull()
            val written = json != null && documents.write(uri, json)
            postText(if (written) R.string.snackbar_export_done else R.string.snackbar_export_failed)
        }
    }

    suspend fun exportDocument(kind: BackupKind): String = withContext(backgroundDispatcher) {
        BackupCodec.encode(buildEnvelope(kind))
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

    fun confirmImport() {
        val backup = pendingImport.value ?: return
        pendingImport.value = null
        coroutineScope.launch { applyBackup(backup) }
    }

    fun cancelImport() {
        pendingImport.value = null
    }

    fun onMessageShown() {
        message.value = null
    }

    /**
     * O snackbar saiu da tela sem ação (toque fora, gesto ou tempo): o Desfazer não está mais
     * visível, então deixa de suprimir o aviso de falha de uma limpeza.
     */
    fun onMessageDismissed(id: Long) {
        if (lastBlockRemoved?.id == id) lastBlockRemoved = null
    }

    private suspend fun buildEnvelope(kind: BackupKind): BackupEnvelope {
        // Antes da primeira coleta valem os valores iniciais vazios: espera o estado real.
        val rules = repository.state.first()
        val settings = settingsRepository.settings.first()

        val settingsSection = if (kind == BackupKind.LOG) {
            null
        } else {
            BackupSettings(
                filters = rules.rules,
                protectionEnabled = rules.protectionEnabled,
                notifyBlockedCalls = settings.notifyBlockedCalls,
                useSystemColor = settings.useSystemColor,
                accentColor = settings.accentColor.name,
            )
        }
        val logSection = if (kind == BackupKind.SETTINGS) {
            null
        } else {
            blockLog.state.first().entries.takeLast(BlockLogCodec.MAX_ENTRIES)
        }

        return BackupEnvelope(
            version = BackupEnvelope.CURRENT_VERSION,
            exportedAt = Instant.now().toString(),
            kind = kind,
            settings = settingsSection,
            blockLog = logSection,
        )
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
        when (val result = withContext(backgroundDispatcher) { BackupCodec.decode(content) }) {
            BackupDecodeResult.Invalid -> postText(R.string.snackbar_invalid_file)
            BackupDecodeResult.UnsupportedVersion -> postText(R.string.snackbar_unsupported_version)
            is BackupDecodeResult.Success -> {
                val backup = result.backup
                val filters = backup.settings?.filters.orEmpty()
                if (backup.hasSettings && filters.size > RuleImportLimits.MAX_RULES) {
                    postText(R.string.snackbar_too_many_rules)
                } else {
                    pendingImport.value = backup
                }
            }
        }
    }

    private suspend fun applyBackup(backup: DecodedBackup) {
        val settings = backup.settings
        if (settings != null) {
            val result = runCatching {
                withContext(backgroundDispatcher) {
                    repository.importFilters(settings.filters.orEmpty(), settings.protectionEnabled)
                }
            }.getOrNull()
            val failure = when (result) {
                null -> R.string.snackbar_save_failed
                FilterImportResult.Invalid -> R.string.snackbar_invalid_file
                FilterImportResult.TooManyRules -> R.string.snackbar_too_many_rules
                is FilterImportResult.Imported -> null
            }
            if (failure != null) {
                postText(failure)
                return
            }

            var preferencesFailed = false
            settings.notifyBlockedCalls?.let { enabled ->
                if (runCatching { settingsRepository.setNotifyBlockedCalls(enabled) }.isFailure) {
                    preferencesFailed = true
                }
            }
            settings.useSystemColor?.let { enabled ->
                if (runCatching { settingsRepository.setUseSystemColor(enabled) }.isFailure) {
                    preferencesFailed = true
                }
            }
            settings.accentColor
                ?.let { stored -> AccentColor.entries.firstOrNull { color -> color.name == stored } }
                ?.let { color ->
                    if (runCatching { settingsRepository.setAccentColor(color) }.isFailure) {
                        preferencesFailed = true
                    }
                }
            if (preferencesFailed) {
                postText(R.string.snackbar_save_failed)
                return
            }
        }

        backup.blockLog?.let { entries ->
            val kept = entries.sortedBy { entry -> entry.blockedAt }.takeLast(BlockLogCodec.MAX_ENTRIES)
            if (runCatching { blockLog.replace(kept) }.isFailure) {
                postText(R.string.snackbar_save_failed)
                return
            }
        }

        if (backup.blockLog != null) {
            // Importou um histórico novo: o Desfazer de uma remoção anterior não vale mais.
            logEpoch += 1
            lastBlockRemoved = null
        }
        postText(R.string.snackbar_import_done)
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
        // A mensagem nova substitui o snackbar na tela: o Desfazer deixa de estar visível.
        lastBlockRemoved = null
        message.value = UiMessage.Text(
            textResId = resId,
            id = lastMessageId,
            actionLabelResId = actionLabelResId,
            actionPayload = actionPayload,
        )
    }

    private fun postText(@StringRes resId: Int, vararg args: Any) {
        lastMessageId += 1
        lastBlockRemoved = null
        message.value = UiMessage.Text(resId, args.toList(), lastMessageId)
    }

    private fun postQuantity(@PluralsRes resId: Int, quantity: Int, vararg args: Any) {
        lastMessageId += 1
        lastBlockRemoved = null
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
            notInContactsDescription: String,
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
                    notInContactsDescription = notInContactsDescription,
                )
            }
        }
    }
}
