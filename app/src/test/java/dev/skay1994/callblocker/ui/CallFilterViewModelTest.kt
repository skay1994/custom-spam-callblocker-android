package dev.skay1994.callblocker.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.data.AppSettings
import dev.skay1994.callblocker.data.BackupCodec
import dev.skay1994.callblocker.data.BackupDecodeResult
import dev.skay1994.callblocker.data.BackupKind
import dev.skay1994.callblocker.data.BlockLog
import dev.skay1994.callblocker.data.BlockLogCodec
import dev.skay1994.callblocker.data.BlockLogState
import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.data.DefaultRules
import dev.skay1994.callblocker.data.DocumentContent
import dev.skay1994.callblocker.data.DocumentIO
import dev.skay1994.callblocker.data.FilterImportResult
import dev.skay1994.callblocker.data.RuleAddResult
import dev.skay1994.callblocker.data.RuleRepository
import dev.skay1994.callblocker.data.RuleStoreState
import dev.skay1994.callblocker.data.RuleUpdateResult
import dev.skay1994.callblocker.data.SettingsRepository
import dev.skay1994.callblocker.domain.AccentColor
import dev.skay1994.callblocker.domain.CallDecisionEngine
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.PhoneNumberNormalizer
import dev.skay1994.callblocker.domain.RuleKind
import dev.skay1994.callblocker.screening.ScreeningRoleChecker
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CallFilterViewModelTest {

    private class FakeRuleRepository(
        initialState: RuleStoreState = RuleStoreState(
            rules = DefaultRules(DEFAULT_DESCRIPTION).create(),
            protectionEnabled = true,
        ),
    ) : RuleRepository {

        private val stateFlow = MutableStateFlow(initialState)

        override val state: Flow<RuleStoreState> = stateFlow

        var importedFilters: List<FilterRule>? = null
        var importedProtection: Boolean? = null
        var addedRules: List<FilterRule>? = null
        var updatedRule: FilterRule? = null
        var removedId: String? = null
        val removedIds = mutableListOf<String>()
        var importResult: FilterImportResult = FilterImportResult.Imported(1, 0, 0)
        var addResult: RuleAddResult = RuleAddResult(added = 1, duplicates = 0)
        var updateResult: RuleUpdateResult = RuleUpdateResult.Updated
        var failure: Throwable? = null

        override suspend fun add(rule: FilterRule): RuleAddResult {
            failure?.let { throw it }
            addedRules = listOf(rule)
            return addResult
        }

        override suspend fun addAll(rules: List<FilterRule>): RuleAddResult {
            failure?.let { throw it }
            addedRules = rules
            return addResult
        }

        override suspend fun update(rule: FilterRule): RuleUpdateResult {
            failure?.let { throw it }
            updatedRule = rule
            return updateResult
        }

        override suspend fun remove(ruleId: String) {
            failure?.let { throw it }
            removedId = ruleId
            removedIds += ruleId
        }

        override suspend fun setEnabled(ruleId: String, enabled: Boolean) {
            failure?.let { throw it }
        }

        override suspend fun setProtectionEnabled(enabled: Boolean) {
            failure?.let { throw it }
        }

        override suspend fun replaceAll(rules: List<FilterRule>, protectionEnabled: Boolean) {
            failure?.let { throw it }
        }

        override suspend fun importFilters(
            filters: List<FilterRule>,
            protectionEnabled: Boolean?,
        ): FilterImportResult {
            failure?.let { throw it }
            importedFilters = filters
            importedProtection = protectionEnabled
            return importResult
        }
    }

    private class DeferredRuleRepository : RuleRepository {
        val states = MutableSharedFlow<RuleStoreState>(replay = 1)

        override val state: Flow<RuleStoreState> = states

        override suspend fun add(rule: FilterRule): RuleAddResult = RuleAddResult(0, 0)
        override suspend fun addAll(rules: List<FilterRule>): RuleAddResult = RuleAddResult(0, 0)
        override suspend fun update(rule: FilterRule): RuleUpdateResult = RuleUpdateResult.NotFound
        override suspend fun remove(ruleId: String) = Unit
        override suspend fun setEnabled(ruleId: String, enabled: Boolean) = Unit
        override suspend fun setProtectionEnabled(enabled: Boolean) = Unit
        override suspend fun replaceAll(rules: List<FilterRule>, protectionEnabled: Boolean) = Unit
        override suspend fun importFilters(
            filters: List<FilterRule>,
            protectionEnabled: Boolean?,
        ): FilterImportResult = FilterImportResult.Invalid
    }

    private class FakeSettingsRepository(
        initial: AppSettings = AppSettings(),
    ) : SettingsRepository {

        private val state = MutableStateFlow(initial)

        override val settings: Flow<AppSettings> = state

        var notifySet: Boolean? = null
        var systemColorSet: Boolean? = null
        var accentSet: AccentColor? = null

        override suspend fun setNotifyBlockedCalls(enabled: Boolean) {
            notifySet = enabled
            state.value = state.value.copy(notifyBlockedCalls = enabled)
        }

        override suspend fun setUseSystemColor(enabled: Boolean) {
            systemColorSet = enabled
            state.value = state.value.copy(useSystemColor = enabled)
        }

        override suspend fun setAccentColor(color: AccentColor) {
            accentSet = color
            state.value = state.value.copy(accentColor = color)
        }
    }

    private class FakeDocumentIO(
        private val content: DocumentContent = DocumentContent.Unreadable,
        private val canWrite: Boolean = true,
    ) : DocumentIO {
        var written: String? = null

        override suspend fun read(uri: Uri): DocumentContent = content

        override suspend fun write(uri: Uri, content: String): Boolean {
            if (!canWrite) return false
            written = content
            return true
        }
    }

    private class FakeScreeningRole(
        var available: Boolean = true,
        var held: Boolean = false,
    ) : ScreeningRoleChecker {

        var requested = false

        override fun isAvailable(): Boolean = available

        override fun isHeld(): Boolean = held

        override fun requestRoleIntent(): Intent? {
            requested = true
            return null
        }
    }

    private class FakeBlockLog(
        initial: List<BlockLogEntry> = emptyList(),
        initialTotal: Long = initial.size.toLong(),
    ) : BlockLog {

        private val flow = MutableStateFlow(
            BlockLogState(
                entries = initial,
                totalBlocked = maxOf(initialTotal, initial.size.toLong()),
            ),
        )

        override val state: Flow<BlockLogState> = flow

        var cleared = false
        var replaced: List<BlockLogEntry>? = null
        var failure: Throwable? = null
        var removeGate: CompletableDeferred<Unit>? = null
        var clearGate: CompletableDeferred<Unit>? = null
        var clearCalls = 0
        var total: Long = maxOf(initialTotal, initial.size.toLong())
            private set
        val current: List<BlockLogEntry> get() = flow.value.entries

        private fun publish(entries: List<BlockLogEntry>, total: Long) {
            this.total = total
            flow.value = BlockLogState(entries = entries, totalBlocked = total)
        }

        override suspend fun record(entry: BlockLogEntry) {
            val entries = (current + entry).takeLast(BlockLogCodec.MAX_ENTRIES)
            publish(entries, total + 1)
        }

        override suspend fun replace(entries: List<BlockLogEntry>) {
            replaced = entries
            publish(entries, maxOf(total, entries.size.toLong()))
        }

        override suspend fun remove(entry: BlockLogEntry) {
            removeGate?.await()
            val index = current.indexOfFirst { stored -> stored == entry }
            val entries = if (index < 0) current else current.filterIndexed { pos, _ -> pos != index }
            publish(entries, total)
        }

        override suspend fun insertIfMissing(entry: BlockLogEntry) {
            val exists = current.any { stored ->
                if (entry.id.isNotEmpty()) {
                    stored.id == entry.id
                } else {
                    stored.blockedAt == entry.blockedAt &&
                        stored.number == entry.number &&
                        stored.pattern == entry.pattern
                }
            }
            if (exists) return

            val next = (current + entry)
                .sortedBy { block -> block.blockedAt }
                .takeLast(BlockLogCodec.MAX_ENTRIES)
            publish(next, maxOf(total, next.size.toLong()))
        }

        override suspend fun clear() {
            clearCalls += 1
            clearGate?.await()
            failure?.let { throw it }
            cleared = true
            publish(emptyList(), 0)
        }
    }

    private fun viewModel(
        repository: RuleRepository = FakeRuleRepository(),
        documents: DocumentIO = FakeDocumentIO(),
        defaultRules: DefaultRules = DefaultRules(DEFAULT_DESCRIPTION),
        screeningRole: ScreeningRoleChecker = FakeScreeningRole(),
        blockLog: BlockLog = FakeBlockLog(),
        settingsRepository: SettingsRepository = FakeSettingsRepository(),
        dynamicColorAvailable: Boolean = true,
        nowProvider: () -> Long = { TEST_NOW },
    ): CallFilterViewModel = CallFilterViewModel(
        repository = repository,
        documents = documents,
        defaultRules = defaultRules,
        screeningRole = screeningRole,
        blockLog = blockLog,
        settingsRepository = settingsRepository,
        dynamicColorAvailable = dynamicColorAvailable,
        permitDescription = "Permitido pelo registro",
        notInContactsDescription = NOT_IN_CONTACTS_DESCRIPTION,
        nowProvider = nowProvider,
        scope = CoroutineScope(Dispatchers.Unconfined),
        backgroundDispatcher = Dispatchers.Unconfined,
    )

    private companion object {
        const val DEFAULT_DESCRIPTION = "Telemarketing (prefixo 0303)"
        const val NOT_IN_CONTACTS_DESCRIPTION = "Fora da agenda"
        const val TEST_NOW = 1_700_000_000_000L
    }

    private fun telemarketingRule() = FilterRule(
        id = "prefix",
        pattern = "550303*",
        action = FilterAction.BLOCK,
        kind = RuleKind.PREFIX,
        description = "Telemarketing (prefixo 0303)",
    )

    private fun notInContactsRule() = FilterRule(
        id = "not-in-contacts",
        pattern = "",
        action = FilterAction.BLOCK,
        kind = RuleKind.NOT_IN_CONTACTS,
        description = NOT_IN_CONTACTS_DESCRIPTION,
    )

    private fun internationalRule() = FilterRule(
        id = "international",
        pattern = "",
        action = FilterAction.BLOCK,
        kind = RuleKind.INTERNATIONAL,
    )

    private fun defaults(repository: FakeRuleRepository): List<FilterRule> =
        (repository.state as MutableStateFlow).value.rules

    @Test
    fun `screening role held is mapped to the ui state`() {
        val viewModel = viewModel(screeningRole = FakeScreeningRole(held = true))

        assertTrue(viewModel.uiState.value.screeningRoleHeld)
    }

    @Test
    fun `screening role absent is mapped to the ui state`() {
        val viewModel = viewModel(screeningRole = FakeScreeningRole(held = false))

        assertFalse(viewModel.uiState.value.screeningRoleHeld)
    }

    @Test
    fun `unavailable screening role is reported without a held state`() {
        val viewModel = viewModel(screeningRole = FakeScreeningRole(available = false, held = true))

        assertFalse(viewModel.uiState.value.screeningRoleAvailable)
        assertFalse(viewModel.uiState.value.screeningRoleHeld)
    }

    @Test
    fun `requesting the screening role delegates to the checker`() {
        val role = FakeScreeningRole()
        val viewModel = viewModel(screeningRole = role)

        assertEquals(null, viewModel.requestScreeningRoleIntent())
        assertTrue(role.requested)
    }

    @Test
    fun `refreshing the screening role updates the state`() {
        val role = FakeScreeningRole(held = false)
        val viewModel = viewModel(screeningRole = role)
        assertFalse(viewModel.uiState.value.screeningRoleHeld)

        role.held = true
        viewModel.refreshScreeningRole()

        assertTrue(viewModel.uiState.value.screeningRoleHeld)
    }

    @Test
    fun `recent blocks are exposed and can be cleared`() {
        val blockLog = FakeBlockLog(
            listOf(
                BlockLogEntry(
                    number = "5511983334444",
                    pattern = "553198333*",
                    blockedAt = TEST_NOW - 1L,
                ),
            ),
        )
        val viewModel = viewModel(blockLog = blockLog)

        assertEquals(1, viewModel.uiState.value.recentBlocks.size)

        viewModel.clearBlockLog()

        assertTrue(blockLog.cleared)
        assertTrue(viewModel.uiState.value.recentBlocks.isEmpty())
        assertEquals(0L, viewModel.uiState.value.totalBlocked)
    }

    @Test
    fun `total and the seven day list are exposed`() {
        val day = 24L * 60L * 60L * 1000L
        val blockLog = FakeBlockLog(
            listOf(
                blockEntry("recent").copy(blockedAt = TEST_NOW - 1_000L),
                blockEntry("old").copy(blockedAt = TEST_NOW - 8 * day),
            ),
            initialTotal = 42,
        )
        val viewModel = viewModel(blockLog = blockLog)

        assertEquals(42L, viewModel.uiState.value.totalBlocked)
        assertEquals(1, viewModel.uiState.value.recentBlocks.size)
        assertEquals("recent", viewModel.uiState.value.recentBlocks.single().entry.id)
    }

    @Test
    fun `old records keep the total while the seven day list is empty`() {
        val day = 24L * 60L * 60L * 1000L
        val blockLog = FakeBlockLog(
            listOf(blockEntry("old").copy(blockedAt = TEST_NOW - 8 * day)),
            initialTotal = 7,
        )
        val viewModel = viewModel(blockLog = blockLog)

        assertEquals(7L, viewModel.uiState.value.totalBlocked)
        assertTrue(viewModel.uiState.value.recentBlocks.isEmpty())
    }

    @Test
    fun `selecting blocks refreshes the seven day window`() {
        val day = 24L * 60L * 60L * 1000L
        var now = TEST_NOW
        val blockLog = FakeBlockLog(
            listOf(blockEntry("recent").copy(blockedAt = TEST_NOW - 6 * day)),
            initialTotal = 1,
        )
        val viewModel = viewModel(blockLog = blockLog, nowProvider = { now })

        assertEquals(1, viewModel.uiState.value.recentBlocks.size)

        now += 8 * day
        viewModel.onSelectScreen(Screen.BLOCKS)

        assertTrue(viewModel.uiState.value.recentBlocks.isEmpty())

        now = TEST_NOW
        viewModel.onScreenResumed()
        assertEquals(1, viewModel.uiState.value.recentBlocks.size)
    }

    @Test
    fun `fake log keeps at most fifty entries and counts all records`() = runBlocking {
        val blockLog = FakeBlockLog()

        repeat(51) { index ->
            blockLog.record(
                BlockLogEntry(
                    number = "5511988887777",
                    pattern = "",
                    blockedAt = index.toLong(),
                    id = "b$index",
                ),
            )
        }

        assertEquals(BlockLogCodec.MAX_ENTRIES, blockLog.current.size)
        assertEquals(51L, blockLog.total)
    }

    @Test
    @Config(qualifiers = "pt-rBR")
    fun `block log labels use the pt-BR zero and plurals`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertEquals("Total bloqueado", context.getString(R.string.block_log_total_label))
        assertEquals("Nenhum bloqueio", context.getString(R.string.block_log_empty_title))
        assertEquals(
            "Nenhum bloqueio neste período",
            context.getString(R.string.block_log_empty_period_title),
        )
        assertEquals(
            "Só os últimos 7 dias aparecem aqui.",
            context.getString(R.string.block_log_only_last_7_days),
        )
        assertEquals("0 registros", context.getString(R.string.block_log_records_zero))
        assertEquals(
            "1 registro",
            context.resources.getQuantityString(R.plurals.block_log_records, 1, 1),
        )
        assertEquals(
            "3 registros",
            context.resources.getQuantityString(R.plurals.block_log_records, 3, 3),
        )
    }

    @Test
    fun `blocking an allowed number removes only its allow rule and undo restores it`() {
        val allow = FilterRule(
            id = "allow-target",
            pattern = "5531983334444",
            action = FilterAction.ALLOW,
            kind = RuleKind.PATTERN,
            description = "Permitido pelo registro",
        )
        val otherAllow = FilterRule(
            id = "allow-other",
            pattern = "5511*",
            action = FilterAction.ALLOW,
            kind = RuleKind.DDD,
        )
        val repository = FakeRuleRepository(
            RuleStoreState(rules = listOf(allow, otherAllow), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        viewModel.onBlockNumberFromLog(blockEntry())

        assertEquals("allow-target", repository.removedId)
        val message = viewModel.uiState.value.message as UiMessage.AllowRuleRemoved
        assertEquals(R.string.snackbar_number_blocked_again, message.textResId)
        assertEquals(allow, message.rule)

        viewModel.onMessageAction(message)

        assertEquals(listOf(allow), repository.addedRules)
    }

    @Test
    fun `removing one block keeps the others and undo restores it`() {
        val first = blockEntry("block-1")
        val second = blockEntry("block-2").copy(blockedAt = 1_700_000_001_000)
        val blockLog = FakeBlockLog(listOf(first, second))
        val viewModel = viewModel(blockLog = blockLog)

        viewModel.onBlockLogEntryRemove(first)

        assertEquals(listOf(second), blockLog.current)
        val removedMessage = viewModel.uiState.value.message as UiMessage.BlockRemoved
        assertEquals(R.string.snackbar_block_removed, removedMessage.textResId)

        // Um bloqueio novo chega entre remover e desfazer.
        val newBlock = blockEntry("block-3").copy(blockedAt = 1_700_000_002_000)
        runBlocking { blockLog.record(newBlock) }

        viewModel.onMessageAction(removedMessage)

        assertEquals(listOf(first, second, newBlock), blockLog.current)
        assertEquals(
            R.string.snackbar_block_restored,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )

        // Desfazer duas vezes não duplica.
        viewModel.onMessageAction(removedMessage)
        assertEquals(listOf(first, second, newBlock), blockLog.current)
    }

    @Test
    fun `allowing a logged number creates an exact allow rule`() {
        val repository = FakeRuleRepository(
            RuleStoreState(rules = emptyList(), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        viewModel.onAllowNumberFromLog(
            BlockLogEntry(number = "5531983334444", pattern = "553198333*", blockedAt = 1L),
        )

        val rule = repository.addedRules?.single()
        assertEquals("5531983334444", rule?.pattern)
        assertEquals(FilterAction.ALLOW, rule?.action)
        assertEquals(RuleKind.PATTERN, rule?.kind)
        assertEquals("Permitido pelo registro", rule?.description)
        assertEquals(true, rule?.enabled)

        val message = viewModel.uiState.value.message as UiMessage.Text
        assertEquals(R.string.snackbar_number_allowed, message.textResId)
        assertEquals(R.string.action_undo, message.actionLabelResId)
    }

    @Test
    fun `international log entry does not create an allow rule`() {
        val repository = FakeRuleRepository(
            RuleStoreState(rules = emptyList(), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        viewModel.onAllowNumberFromLog(
            BlockLogEntry(number = "14155550100", pattern = "", blockedAt = 1L),
        )

        assertNull(repository.addedRules)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `allow created from the log lifts a blocking prefix`() {
        val blockPrefix = FilterRule(
            id = "block",
            pattern = "553198333*",
            action = FilterAction.BLOCK,
            kind = RuleKind.PREFIX,
        )
        val repository = FakeRuleRepository(
            RuleStoreState(rules = listOf(blockPrefix), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        viewModel.onAllowNumberFromLog(
            BlockLogEntry(number = "5531983334444", pattern = "553198333*", blockedAt = 1L),
        )

        val allow = repository.addedRules?.single()
        val decision = CallDecisionEngine.decide(
            PhoneNumberNormalizer.normalize("+55 31 98333-4444"),
            protectionEnabled = true,
            rules = listOf(blockPrefix, requireNotNull(allow)),
        )
        assertEquals(FilterAction.ALLOW, decision.action)
        assertEquals(allow, decision.matchedRule)
    }

    @Test
    fun `allow rule pattern is stored in the canonical form`() {
        val repository = FakeRuleRepository(
            RuleStoreState(rules = emptyList(), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        viewModel.onAllowNumberFromLog(
            BlockLogEntry(number = "5531983334444", pattern = "553198333*", blockedAt = 1L),
        )

        val rule = repository.addedRules?.single()
        assertEquals("5531983334444", rule?.pattern)
        assertFalse(rule?.pattern.orEmpty().contains("*"))
    }

    @Test
    fun `undo is bound to the message that created the rule`() {
        val repository = FakeRuleRepository(
            RuleStoreState(rules = emptyList(), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        viewModel.onAllowNumberFromLog(
            BlockLogEntry(number = "5531983334444", pattern = "553198333*", blockedAt = 1L),
        )
        val firstMessage = viewModel.uiState.value.message as UiMessage.Text
        val firstRuleId = firstMessage.actionPayload

        viewModel.onAllowNumberFromLog(
            BlockLogEntry(number = "5531983335555", pattern = "553198333*", blockedAt = 2L),
        )
        val secondMessage = viewModel.uiState.value.message as UiMessage.Text

        viewModel.onMessageAction(firstMessage)

        assertEquals(listOf(firstRuleId), repository.removedIds)

        viewModel.onMessageAction(secondMessage)

        assertEquals(
            listOf(firstRuleId, secondMessage.actionPayload),
            repository.removedIds,
        )
    }

    @Test
    fun `message without a payload does not remove anything`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.onMessageAction(UiMessage.Text(R.string.snackbar_export_done))

        assertTrue(repository.removedIds.isEmpty())
    }

    @Test
    fun `denied notification permission turns the setting off`() {
        val settings = FakeSettingsRepository()
        val viewModel = viewModel(settingsRepository = settings)

        viewModel.onNotificationPermissionResult(false)

        assertEquals(false, settings.notifySet)
        assertFalse(viewModel.uiState.value.notifyBlockedCalls)
        assertEquals(
            R.string.snackbar_notification_permission_denied,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `granted notification permission changes nothing`() {
        val settings = FakeSettingsRepository()
        val viewModel = viewModel(settingsRepository = settings)

        viewModel.onNotificationPermissionResult(true)

        assertNull(settings.notifySet)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `settings loaded is exposed for the theme`() {
        assertTrue(viewModel().uiState.value.settingsLoaded)
    }

    @Test
    fun `role request failure posts a message`() {
        val viewModel = viewModel()

        viewModel.onScreeningRoleRequestFailed()

        assertEquals(
            R.string.snackbar_screening_role_failed,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `navigation changes the current screen`() {
        val viewModel = viewModel()

        assertEquals(Screen.HOME, viewModel.uiState.value.currentScreen)

        viewModel.onSelectScreen(Screen.BLOCKS)
        assertEquals(Screen.BLOCKS, viewModel.uiState.value.currentScreen)

        viewModel.onSelectScreen(Screen.SETTINGS)
        assertEquals(Screen.SETTINGS, viewModel.uiState.value.currentScreen)

        viewModel.onSelectScreen(Screen.HOME)
        assertEquals(Screen.HOME, viewModel.uiState.value.currentScreen)
    }

    @Test
    fun `settings start with notifications and system color enabled`() {
        val viewModel = viewModel()

        assertTrue(viewModel.uiState.value.notifyBlockedCalls)
        assertTrue(viewModel.uiState.value.useSystemColor)
        assertTrue(viewModel.uiState.value.systemColorAvailable)
    }

    @Test
    fun `notification setting is persisted`() {
        val settings = FakeSettingsRepository()
        val viewModel = viewModel(settingsRepository = settings)

        viewModel.onNotifyBlockedCallsChange(false)

        assertEquals(false, settings.notifySet)
        assertFalse(viewModel.uiState.value.notifyBlockedCalls)
    }

    @Test
    fun `system color setting is persisted`() {
        val settings = FakeSettingsRepository()
        val viewModel = viewModel(settingsRepository = settings)

        viewModel.onUseSystemColorChange(false)

        assertEquals(false, settings.systemColorSet)
        assertFalse(viewModel.uiState.value.useSystemColor)
    }

    @Test
    fun `accent choice is persisted and exposed`() {
        val settings = FakeSettingsRepository()
        val viewModel = viewModel(settingsRepository = settings)

        assertEquals(AccentColor.GRAY, viewModel.uiState.value.accentColor)

        viewModel.onAccentColorChange(AccentColor.BLUE)

        assertEquals(AccentColor.BLUE, settings.accentSet)
        assertEquals(AccentColor.BLUE, viewModel.uiState.value.accentColor)
    }

    @Test
    fun `system color availability is exposed`() {
        val viewModel = viewModel(dynamicColorAvailable = false)

        assertFalse(viewModel.uiState.value.systemColorAvailable)
    }

    @Test
    fun `state stops loading after the first emission`() {
        val viewModel = viewModel()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `ddds from the create sheet become one canonical rule each`() {
        val repository = FakeRuleRepository()
        repository.addResult = RuleAddResult(added = 2, duplicates = 0)
        val viewModel = viewModel(repository)

        viewModel.openCreateSheet()
        viewModel.onDraftKindChange(RuleKind.DDD)
        viewModel.onDraftInputChange("11, 21")
        viewModel.submitDraft()

        val added = repository.addedRules.orEmpty()
        assertEquals(listOf("5511*", "5521*"), added.map { it.pattern })
        assertTrue(added.all { rule -> rule.kind == RuleKind.DDD && rule.action == FilterAction.BLOCK })
        assertFalse(viewModel.uiState.value.sheetVisible)
        assertEquals(1L, viewModel.uiState.value.scrollToEndSignal)

        val message = viewModel.uiState.value.message as UiMessage.Quantity
        assertEquals(R.plurals.added_filters, message.textResId)
        assertEquals(2, message.quantity)
    }

    @Test
    fun `create sheet normalizes the description`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.openCreateSheet()
        viewModel.onDraftInputChange("11")
        viewModel.onDraftDescriptionChange("  Trabalho  ")
        viewModel.submitDraft()

        assertEquals("Trabalho", repository.addedRules?.single()?.description)
    }

    @Test
    fun `blank description becomes null`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.openCreateSheet()
        viewModel.onDraftInputChange("11")
        viewModel.onDraftDescriptionChange("   ")
        viewModel.submitDraft()

        assertNull(repository.addedRules?.single()?.description)
    }

    @Test
    fun `international rule is created without a pattern`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.openCreateSheet()
        viewModel.onDraftKindChange(RuleKind.INTERNATIONAL)
        viewModel.onDraftActionChange(FilterAction.ALLOW)
        viewModel.submitDraft()

        val added = repository.addedRules.orEmpty()
        assertEquals(1, added.size)
        assertEquals("", added.single().pattern)
        assertEquals(RuleKind.INTERNATIONAL, added.single().kind)
        assertEquals(FilterAction.ALLOW, added.single().action)
    }

    @Test
    fun `duplicate creation keeps the sheet open`() {
        val repository = FakeRuleRepository()
        repository.addResult = RuleAddResult(added = 0, duplicates = 1)
        val viewModel = viewModel(repository)

        viewModel.openCreateSheet()
        viewModel.onDraftInputChange("11")
        viewModel.submitDraft()

        assertTrue(viewModel.uiState.value.sheetVisible)
        assertEquals(
            R.string.snackbar_duplicate_rule,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `models are unavailable while the default rules exist`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.openCreateSheet()

        assertFalse(viewModel.uiState.value.telemarketingModelAvailable)
        assertFalse(viewModel.uiState.value.internationalModelAvailable)
        assertTrue(viewModel.uiState.value.notInContactsModelAvailable)

        viewModel.addTelemarketingModel()
        viewModel.addInternationalModel()
        assertNull(repository.addedRules)
        assertTrue(viewModel.uiState.value.sheetVisible)
    }

    @Test
    fun `telemarketing model recreates the deleted filter`() {
        val repository = FakeRuleRepository(
            RuleStoreState(rules = listOf(internationalRule()), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        assertTrue(viewModel.uiState.value.telemarketingModelAvailable)
        viewModel.openCreateSheet()
        viewModel.addTelemarketingModel()

        val added = repository.addedRules.orEmpty().single()
        assertEquals("550303*", added.pattern)
        assertEquals(FilterAction.BLOCK, added.action)
        assertEquals(RuleKind.PREFIX, added.kind)
        assertEquals("Telemarketing (prefixo 0303)", added.description)
        assertFalse(viewModel.uiState.value.sheetVisible)
        assertEquals(1L, viewModel.uiState.value.scrollToEndSignal)
        assertEquals(1, (viewModel.uiState.value.message as UiMessage.Quantity).quantity)
    }

    @Test
    fun `international model recreates the deleted filter`() {
        val repository = FakeRuleRepository(
            RuleStoreState(rules = listOf(telemarketingRule()), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        assertTrue(viewModel.uiState.value.internationalModelAvailable)
        viewModel.openCreateSheet()
        viewModel.addInternationalModel()

        val added = repository.addedRules.orEmpty().single()
        assertEquals("", added.pattern)
        assertEquals(FilterAction.BLOCK, added.action)
        assertEquals(RuleKind.INTERNATIONAL, added.kind)
        assertNull(added.description)
        assertFalse(viewModel.uiState.value.sheetVisible)
    }

    @Test
    fun `not in contacts model creates the block filter with its description`() {
        val repository = FakeRuleRepository(
            RuleStoreState(rules = listOf(telemarketingRule(), internationalRule()), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        assertTrue(viewModel.uiState.value.notInContactsModelAvailable)
        viewModel.openCreateSheet()
        viewModel.addNotInContactsModel()

        val added = repository.addedRules.orEmpty().single()
        assertEquals("", added.pattern)
        assertEquals(FilterAction.BLOCK, added.action)
        assertEquals(RuleKind.NOT_IN_CONTACTS, added.kind)
        assertEquals(NOT_IN_CONTACTS_DESCRIPTION, added.description)
        assertFalse(viewModel.uiState.value.sheetVisible)
    }

    @Test
    fun `not in contacts model does not duplicate an existing rule`() {
        val repository = FakeRuleRepository(
            RuleStoreState(rules = listOf(notInContactsRule()), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        assertFalse(viewModel.uiState.value.notInContactsModelAvailable)
        assertTrue(viewModel.uiState.value.hasNotInContactsBlock)

        viewModel.openCreateSheet()
        viewModel.addNotInContactsModel()

        assertNull(repository.addedRules)
        assertTrue(viewModel.uiState.value.sheetVisible)
    }

    @Test
    fun `not in contacts highlight only follows the block rule`() {
        val allow = notInContactsRule().copy(id = "allow-not-in-contacts", action = FilterAction.ALLOW)
        val repository = FakeRuleRepository(
            RuleStoreState(rules = listOf(allow), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        assertFalse(viewModel.uiState.value.hasNotInContactsBlock)
        assertTrue(viewModel.uiState.value.notInContactsModelAvailable)
    }

    @Test
    fun `model ignores the builder parser`() {
        val repository = FakeRuleRepository(
            RuleStoreState(rules = listOf(internationalRule()), protectionEnabled = true),
        )
        val viewModel = viewModel(repository)

        viewModel.openCreateSheet()
        viewModel.onDraftInputChange("abc")
        viewModel.addTelemarketingModel()

        assertEquals("550303*", repository.addedRules?.single()?.pattern)
    }

    @Test
    fun `draft input is sanitized by the selected kind`() {
        val viewModel = viewModel()
        viewModel.openCreateSheet()

        viewModel.onDraftInputChange("11, 21x")
        assertEquals("11, 21", viewModel.uiState.value.draftInput)

        viewModel.onDraftKindChange(RuleKind.PREFIX)
        viewModel.onDraftInputChange("0303a")
        assertEquals("0303", viewModel.uiState.value.draftInput)

        viewModel.onDraftKindChange(RuleKind.PATTERN)
        viewModel.onDraftInputChange("3198*33 letras")
        assertEquals("3198*33", viewModel.uiState.value.draftInput)

        viewModel.onDraftInputChange("abc")
        assertEquals("", viewModel.uiState.value.draftInput)
    }

    @Test
    fun `editing a canonical pattern round trips without duplicating`() {
        val repository = FakeRuleRepository(
            RuleStoreState(
                rules = listOf(
                    FilterRule(
                        id = "custom",
                        pattern = "553198333*",
                        action = FilterAction.BLOCK,
                        kind = RuleKind.PATTERN,
                    ),
                ),
                protectionEnabled = true,
            ),
        )
        val viewModel = viewModel(repository)

        viewModel.openEditSheet("custom")
        assertEquals("3198333*", viewModel.uiState.value.draftInput)

        viewModel.submitDraft()

        assertEquals("553198333*", repository.updatedRule?.pattern)
        assertEquals("custom", repository.updatedRule?.id)
    }

    @Test
    fun `ddd fifty five typed in the sheet receives the country code`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.openCreateSheet()
        viewModel.onDraftKindChange(RuleKind.PATTERN)
        viewModel.onDraftInputChange("5591234*")
        viewModel.submitDraft()

        assertEquals("555591234*", repository.addedRules?.single()?.pattern)
    }

    @Test
    fun `deleting from the edit sheet removes the rule`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)
        val prefix = defaults(repository).single { rule -> rule.kind == RuleKind.PREFIX }

        viewModel.openEditSheet(prefix.id)
        viewModel.deleteEditingRule()

        assertEquals(prefix.id, repository.removedId)
        assertFalse(viewModel.uiState.value.sheetVisible)
        assertEquals(
            R.string.snackbar_rule_deleted,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `editing with several ddds is refused`() {
        val defaultRules = DefaultRules(DEFAULT_DESCRIPTION)
        val repository = FakeRuleRepository(
            RuleStoreState(
                rules = defaultRules.create() + FilterRule(
                    id = "ddd-11",
                    pattern = "5511*",
                    action = FilterAction.BLOCK,
                    kind = RuleKind.DDD,
                ),
                protectionEnabled = true,
            ),
        )
        val viewModel = viewModel(repository, defaultRules = defaultRules)

        viewModel.openEditSheet("ddd-11")
        viewModel.onDraftInputChange("11, 21")
        viewModel.submitDraft()

        assertNull(repository.updatedRule)
        assertTrue(viewModel.uiState.value.sheetVisible)
        assertEquals(
            R.string.snackbar_single_pattern_edit,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `telemarketing model and default share the same description`() {
        val defaultRules = DefaultRules(DEFAULT_DESCRIPTION)
        val repository = FakeRuleRepository(
            RuleStoreState(rules = listOf(defaultRules.international("international")), protectionEnabled = true),
        )
        val viewModel = viewModel(repository, defaultRules = defaultRules)

        viewModel.openCreateSheet()
        viewModel.addTelemarketingModel()

        assertEquals(
            defaultRules.telemarketing("any").description,
            repository.addedRules?.single()?.description,
        )
    }

    @Test
    fun `invalid draft does nothing`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.openCreateSheet()
        viewModel.onDraftInputChange("1")
        viewModel.submitDraft()

        assertNull(repository.addedRules)
        assertTrue(viewModel.uiState.value.sheetVisible)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `edit sheet fills the friendly input for a prefix rule`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)
        val prefix = defaults(repository).single { rule -> rule.kind == RuleKind.PREFIX }

        viewModel.openEditSheet(prefix.id)

        assertEquals(true, viewModel.uiState.value.sheetVisible)
        assertEquals(prefix.id, viewModel.uiState.value.editingId)
        assertEquals(RuleKind.PREFIX, viewModel.uiState.value.draftKind)
        assertEquals("0303", viewModel.uiState.value.draftInput)
        assertEquals("Telemarketing (prefixo 0303)", viewModel.uiState.value.draftDescription)
        assertEquals(FilterAction.BLOCK, viewModel.uiState.value.draftAction)
    }

    @Test
    fun `editing keeps the rule id and kind`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)
        val prefix = defaults(repository).single { rule -> rule.kind == RuleKind.PREFIX }

        viewModel.openEditSheet(prefix.id)
        viewModel.onDraftInputChange("0400")
        viewModel.onDraftActionChange(FilterAction.ALLOW)
        viewModel.submitDraft()

        val updated = repository.updatedRule
        assertNotNull(updated)
        assertEquals(prefix.id, updated?.id)
        assertEquals(RuleKind.PREFIX, updated?.kind)
        assertEquals("550400*", updated?.pattern)
        assertEquals(FilterAction.ALLOW, updated?.action)
        assertFalse(viewModel.uiState.value.sheetVisible)
        assertEquals(
            R.string.snackbar_rule_updated,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `kind cannot be changed while editing`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)
        val prefix = defaults(repository).single { rule -> rule.kind == RuleKind.PREFIX }

        viewModel.openEditSheet(prefix.id)
        viewModel.onDraftKindChange(RuleKind.PATTERN)

        assertEquals(RuleKind.PREFIX, viewModel.uiState.value.draftKind)
    }

    @Test
    fun `editing the international rule changes its action`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)
        val international = defaults(repository).single { rule -> rule.kind == RuleKind.INTERNATIONAL }

        viewModel.openEditSheet(international.id)
        viewModel.onDraftActionChange(FilterAction.ALLOW)
        viewModel.submitDraft()

        assertEquals(international.id, repository.updatedRule?.id)
        assertEquals(RuleKind.INTERNATIONAL, repository.updatedRule?.kind)
        assertEquals("", repository.updatedRule?.pattern)
        assertEquals(FilterAction.ALLOW, repository.updatedRule?.action)
    }

    @Test
    fun `editing into an existing pattern reports a duplicate`() {
        val repository = FakeRuleRepository()
        repository.updateResult = RuleUpdateResult.Duplicate
        val viewModel = viewModel(repository)
        val prefix = defaults(repository).single { rule -> rule.kind == RuleKind.PREFIX }

        viewModel.openEditSheet(prefix.id)
        viewModel.submitDraft()

        assertTrue(viewModel.uiState.value.sheetVisible)
        assertEquals(
            R.string.snackbar_duplicate_rule,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `unknown rule on edit reports a save failure`() {
        val repository = FakeRuleRepository()
        repository.updateResult = RuleUpdateResult.NotFound
        val viewModel = viewModel(repository)
        val prefix = defaults(repository).single { rule -> rule.kind == RuleKind.PREFIX }

        viewModel.openEditSheet(prefix.id)
        viewModel.submitDraft()

        assertEquals(
            R.string.snackbar_save_failed,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `switching the edited rule does not leak the previous input`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)
        val rules = defaults(repository)
        val prefix = rules.single { rule -> rule.kind == RuleKind.PREFIX }
        val international = rules.single { rule -> rule.kind == RuleKind.INTERNATIONAL }

        viewModel.openEditSheet(prefix.id)
        assertEquals("0303", viewModel.uiState.value.draftInput)

        viewModel.openEditSheet(international.id)

        assertEquals(international.id, viewModel.uiState.value.editingId)
        assertEquals("", viewModel.uiState.value.draftInput)
        assertEquals(RuleKind.INTERNATIONAL, viewModel.uiState.value.draftKind)
    }

    @Test
    fun `dismissing the sheet discards the draft`() {
        val viewModel = viewModel()

        viewModel.openCreateSheet()
        viewModel.onDraftInputChange("11")
        viewModel.dismissSheet()

        assertFalse(viewModel.uiState.value.sheetVisible)
    }

    @Test
    fun `settings document waits for confirmation before applying anything`() {
        val repository = FakeRuleRepository()
        val settings = FakeSettingsRepository(initial = AppSettings(useSystemColor = true, accentColor = AccentColor.GRAY))
        val blockLog = FakeBlockLog()
        val viewModel = viewModel(repository, blockLog = blockLog, settingsRepository = settings)

        viewModel.importContent(
            """
            {
              "version": 2,
              "kind": "SETTINGS",
              "settings": {
                "filters": [{"id":"a","pattern":"5511*","action":"BLOCK"}],
                "protectionEnabled": false,
                "notifyBlockedCalls": false,
                "useSystemColor": false,
                "accentColor": "TEAL"
              }
            }
            """.trimIndent(),
        )

        assertEquals(
            ImportPreview(hasSettings = true, hasLog = false),
            viewModel.uiState.value.pendingImport,
        )
        assertNull(repository.importedFilters)
        assertNull(repository.addedRules)
        assertNull(blockLog.replaced)

        viewModel.confirmImport()

        assertNull(viewModel.uiState.value.pendingImport)
        assertEquals(listOf("5511*"), repository.importedFilters?.map { rule -> rule.pattern })
        assertEquals(false, repository.importedProtection)
        assertEquals(false, settings.notifySet)
        assertEquals(false, settings.systemColorSet)
        assertEquals(AccentColor.TEAL, settings.accentSet)
        assertNull(blockLog.replaced)
        assertEquals(
            R.string.snackbar_import_done,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `log document applies only the block log`() {
        val repository = FakeRuleRepository()
        val settings = FakeSettingsRepository()
        val blockLog = FakeBlockLog()
        val viewModel = viewModel(repository, blockLog = blockLog, settingsRepository = settings)

        viewModel.importContent(
            """
            {
              "version": 2,
              "kind": "LOG",
              "blockLog": [
                {"number":"5531983334444","pattern":"553198333*","blockedAt":10,"id":"b1"},
                {"number":"5511983334444","pattern":"551198333*","blockedAt":20,"id":"b2"}
              ]
            }
            """.trimIndent(),
        )

        assertEquals(
            ImportPreview(hasSettings = false, hasLog = true),
            viewModel.uiState.value.pendingImport,
        )

        viewModel.confirmImport()

        assertEquals(listOf("b1", "b2"), blockLog.replaced?.map { entry -> entry.id })
        assertNull(repository.importedFilters)
        assertNull(settings.notifySet)
        assertNull(settings.accentSet)
    }

    @Test
    fun `imported log keeps the fifty most recent entries`() {
        val blockLog = FakeBlockLog()
        val viewModel = viewModel(blockLog = blockLog)
        // Vêm em ordem decrescente: o mais recente é o primeiro do arquivo.
        val entries = (60 downTo 1).joinToString(",") { index ->
            "{\"number\":\"55\",\"pattern\":\"55*\",\"blockedAt\":" + index + ",\"id\":\"b" + index + "\"}"
        }

        viewModel.importContent(
            "{\"version\":2,\"kind\":\"LOG\",\"blockLog\":[" + entries + "]}",
        )
        viewModel.confirmImport()

        val ids = blockLog.replaced?.map { entry -> entry.id }.orEmpty()
        assertEquals(BlockLogCodec.MAX_ENTRIES, ids.size)
        assertEquals("b11", ids.first())
        assertEquals("b60", ids.last())
    }

    @Test
    fun `export waits for the real state instead of the initial empty one`() = runBlocking {
        val repository = DeferredRuleRepository()
        val settingsFlow = MutableSharedFlow<AppSettings>(replay = 1)
        val settingsRepository = object : SettingsRepository {
            override val settings: Flow<AppSettings> = settingsFlow
            override suspend fun setNotifyBlockedCalls(enabled: Boolean) = Unit
            override suspend fun setUseSystemColor(enabled: Boolean) = Unit
            override suspend fun setAccentColor(color: AccentColor) = Unit
        }
        val viewModel = viewModel(repository = repository, settingsRepository = settingsRepository)

        var json: String? = null
        val job = launch { json = viewModel.exportDocument(BackupKind.SETTINGS) }

        repository.states.emit(
            RuleStoreState(
                rules = listOf(
                    FilterRule(
                        id = "r",
                        pattern = "5511*",
                        action = FilterAction.BLOCK,
                        kind = RuleKind.DDD,
                    ),
                ),
                protectionEnabled = false,
            ),
        )
        settingsFlow.emit(
            AppSettings(notifyBlockedCalls = false, useSystemColor = false, accentColor = AccentColor.TEAL),
        )
        job.join()

        val backup = (BackupCodec.decode(requireNotNull(json)) as BackupDecodeResult.Success).backup
        assertEquals(1, backup.settings?.filters?.size)
        assertEquals(false, backup.settings?.protectionEnabled)
        assertEquals(false, backup.settings?.notifyBlockedCalls)
        assertEquals("TEAL", backup.settings?.accentColor)
    }

    @Test
    fun `too large document reports the size limit`() {
        val viewModel = viewModel(documents = FakeDocumentIO(DocumentContent.TooLarge))

        viewModel.importFrom(Uri.EMPTY)

        assertEquals(
            R.string.snackbar_file_too_large,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `unreadable document reports the read error`() {
        val viewModel = viewModel(documents = FakeDocumentIO(DocumentContent.Unreadable))

        viewModel.importFrom(Uri.EMPTY)

        assertEquals(
            R.string.snackbar_import_unreadable,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `failed export write reports it`() {
        val viewModel = viewModel(documents = FakeDocumentIO(canWrite = false))

        viewModel.exportTo(Uri.EMPTY, BackupKind.ALL)

        assertEquals(
            R.string.snackbar_export_failed,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `exportTo writes the chosen document`() {
        val documents = FakeDocumentIO()
        val viewModel = viewModel(documents = documents)

        viewModel.exportTo(Uri.EMPTY, BackupKind.SETTINGS)

        val backup = (BackupCodec.decode(requireNotNull(documents.written)) as BackupDecodeResult.Success).backup
        assertEquals(BackupKind.SETTINGS, backup.kind)
        assertNotNull(backup.settings)
        assertNull(backup.blockLog)
    }

    @Test
    fun `cancel discards the pending import`() {
        val repository = FakeRuleRepository()
        val blockLog = FakeBlockLog()
        val viewModel = viewModel(repository, blockLog = blockLog)

        viewModel.importContent(
            """{"version":2,"kind":"LOG","blockLog":[{"number":"55","pattern":"55*","blockedAt":1}]}""",
        )
        viewModel.cancelImport()

        assertNull(viewModel.uiState.value.pendingImport)
        assertNull(blockLog.replaced)
        assertNull(repository.importedFilters)
    }

    @Test
    fun `v1 document is imported as settings without touching preferences`() {
        val repository = FakeRuleRepository()
        val settings = FakeSettingsRepository()
        val viewModel = viewModel(repository, settingsRepository = settings)

        viewModel.importContent(
            """{"version":1,"protectionEnabled":false,"filters":[{"id":"a","pattern":"5511*","action":"BLOCK"}]}""",
        )

        assertEquals(
            ImportPreview(hasSettings = true, hasLog = false),
            viewModel.uiState.value.pendingImport,
        )

        viewModel.confirmImport()

        assertEquals(listOf("5511*"), repository.importedFilters?.map { rule -> rule.pattern })
        assertEquals(false, repository.importedProtection)
        assertNull(settings.notifySet)
        assertNull(settings.systemColorSet)
        assertNull(settings.accentSet)
    }

    @Test
    fun `array document is imported as legacy settings`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.importContent("""[{"id":"a","pattern":"5511*","action":"BLOCK"}]""")

        assertEquals(
            ImportPreview(hasSettings = true, hasLog = false),
            viewModel.uiState.value.pendingImport,
        )
        viewModel.confirmImport()

        assertEquals(listOf("5511*"), repository.importedFilters?.map { rule -> rule.pattern })
        assertNull(repository.addedRules)
    }

    @Test
    fun `every section is applied for an all document`() {
        val repository = FakeRuleRepository()
        val settings = FakeSettingsRepository()
        val blockLog = FakeBlockLog()
        val viewModel = viewModel(repository, blockLog = blockLog, settingsRepository = settings)

        viewModel.importContent(
            """
            {
              "version": 2,
              "kind": "ALL",
              "settings": {
                "filters": [{"id":"a","pattern":"5511*","action":"BLOCK"}],
                "protectionEnabled": true,
                "notifyBlockedCalls": false,
                "useSystemColor": true,
                "accentColor": "BLUE"
              },
              "blockLog": [{"number":"55","pattern":"55*","blockedAt":1,"id":"b1"}]
            }
            """.trimIndent(),
        )

        viewModel.confirmImport()

        assertEquals(listOf("5511*"), repository.importedFilters?.map { rule -> rule.pattern })
        assertEquals(false, settings.notifySet)
        assertEquals(true, settings.systemColorSet)
        assertEquals(AccentColor.BLUE, settings.accentSet)
        assertEquals(listOf("b1"), blockLog.replaced?.map { entry -> entry.id })
    }

    @Test
    fun `plain text is routed to addAll and reports additions`() {
        val repository = FakeRuleRepository()
        repository.addResult = RuleAddResult(added = 2, duplicates = 1)
        val viewModel = viewModel(repository)

        viewModel.importContent("# lista\n0303*\n3199*\n31a\n")

        assertEquals(listOf("550303*", "553199*"), repository.addedRules?.map { it.pattern })
        assertNull(repository.importedFilters)
        val message = viewModel.uiState.value.message as UiMessage.Text
        assertEquals(R.string.snackbar_text_import, message.textResId)
        assertEquals(listOf<Any>(2, 1, 1), message.args)
    }

    @Test
    fun `invalid json reports an invalid file and keeps the rules`() {
        val repository = FakeRuleRepository()
        val blockLog = FakeBlockLog()
        val viewModel = viewModel(repository, blockLog = blockLog)

        viewModel.importContent("{ não é json }")

        assertEquals(R.string.snackbar_invalid_file, (viewModel.uiState.value.message as UiMessage.Text).textResId)
        assertNull(viewModel.uiState.value.pendingImport)
        assertNull(repository.importedFilters)
        assertNull(blockLog.replaced)
    }

    @Test
    fun `text without valid lines reports an invalid file and adds nothing`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.importContent("# só comentários\n")

        assertNull(repository.addedRules)
        assertEquals(R.string.snackbar_invalid_file, (viewModel.uiState.value.message as UiMessage.Text).textResId)
    }

    @Test
    fun `newer document version reports unsupported version`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.importContent("""{"version":3,"kind":"SETTINGS","settings":{"filters":[]}}""")

        assertEquals(
            R.string.snackbar_unsupported_version,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
        assertNull(viewModel.uiState.value.pendingImport)
        assertNull(repository.importedFilters)
    }

    @Test
    fun `too many imported rules report their own message`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)
        val filters = (1..5001).joinToString(",") {
            """{"id":"x","pattern":"5511*","action":"BLOCK"}"""
        }

        viewModel.importContent(
            "{\"version\":2,\"kind\":\"SETTINGS\",\"settings\":{\"filters\":[" + filters + "]}}",
        )

        assertEquals(
            R.string.snackbar_too_many_rules,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
        assertNull(viewModel.uiState.value.pendingImport)
        assertNull(repository.importedFilters)
    }

    private fun blockEntry(id: String = "block-1") = BlockLogEntry(
        number = "5531983334444",
        pattern = "553198333*",
        blockedAt = 1_700_000_000_000,
        description = "Telemarketing",
        kind = RuleKind.PREFIX,
        id = id,
    )

    private fun exportedBackup(viewModel: CallFilterViewModel, kind: BackupKind) =
        (BackupCodec.decode(runBlocking { viewModel.exportDocument(kind) }) as BackupDecodeResult.Success).backup

    @Test
    fun `export all writes settings and the block log`() {
        val settings = FakeSettingsRepository(
            AppSettings(notifyBlockedCalls = false, useSystemColor = false, accentColor = AccentColor.TEAL),
        )
        val viewModel = viewModel(
            blockLog = FakeBlockLog(listOf(blockEntry())),
            settingsRepository = settings,
        )

        val backup = exportedBackup(viewModel, BackupKind.ALL)
        assertEquals(BackupKind.ALL, backup.kind)
        assertEquals(2, backup.settings?.filters?.size)
        assertEquals(true, backup.settings?.protectionEnabled)
        assertEquals(false, backup.settings?.notifyBlockedCalls)
        assertEquals(false, backup.settings?.useSystemColor)
        assertEquals("TEAL", backup.settings?.accentColor)
        assertEquals(listOf("block-1"), backup.blockLog?.map { entry -> entry.id })
    }

    @Test
    fun `export settings leaves the block log out`() {
        val viewModel = viewModel(
            blockLog = FakeBlockLog(listOf(blockEntry())),
        )

        val backup = exportedBackup(viewModel, BackupKind.SETTINGS)
        assertEquals(BackupKind.SETTINGS, backup.kind)
        assertNotNull(backup.settings)
        assertNull(backup.blockLog)
    }

    @Test
    fun `export log leaves the settings out`() {
        val viewModel = viewModel(
            blockLog = FakeBlockLog(listOf(blockEntry(), blockEntry(id = "block-2"))),
        )

        val backup = exportedBackup(viewModel, BackupKind.LOG)
        assertEquals(BackupKind.LOG, backup.kind)
        assertNull(backup.settings)
        assertEquals(listOf("block-1", "block-2"), backup.blockLog?.map { entry -> entry.id })
    }

    @Test
    fun `export keeps at most fifty blocks`() {
        val entries = (1..60).map { index -> blockEntry(id = "block-" + index) }
        val viewModel = viewModel(blockLog = FakeBlockLog(entries))

        val ids = exportedBackup(viewModel, BackupKind.LOG).blockLog?.map { entry -> entry.id }.orEmpty()
        assertEquals(BlockLogCodec.MAX_ENTRIES, ids.size)
        assertEquals("block-60", ids.last())
    }

    @Test
    fun `export sheet visibility is exposed and can be dismissed`() {
        val viewModel = viewModel()

        viewModel.onOpenExportSheet()
        assertTrue(viewModel.uiState.value.exportSheetVisible)

        viewModel.onDismissExportSheet()
        assertFalse(viewModel.uiState.value.exportSheetVisible)
    }

    @Test
    fun `failed clear keeps the epoch and the published undo`() {
        val entry = blockEntry("b1")
        val blockLog = FakeBlockLog(listOf(entry))
        val viewModel = viewModel(blockLog = blockLog)

        viewModel.onBlockLogEntryRemove(entry)
        val removed = viewModel.uiState.value.message as UiMessage.BlockRemoved
        viewModel.onMessageShown()

        blockLog.failure = IOException("disco cheio")
        viewModel.clearBlockLog()
        viewModel.onMessageAction(removed)

        assertEquals(listOf(entry), blockLog.current)
        assertEquals(1L, blockLog.total)
    }

    @Test
    fun `concurrent clear only calls the repository once`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val blockLog = FakeBlockLog().apply { clearGate = gate }
        val viewModel = viewModel(blockLog = blockLog)

        viewModel.clearBlockLog()
        viewModel.clearBlockLog()

        assertEquals(1, blockLog.clearCalls)

        gate.complete(Unit)
        assertEquals(1, blockLog.clearCalls)
    }

    @Test
    fun `undo is rejected while clear is in flight and works after failure`() = runBlocking {
        val entry = blockEntry("b1")
        val gate = CompletableDeferred<Unit>()
        val blockLog = FakeBlockLog(listOf(entry)).apply { clearGate = gate }
        val viewModel = viewModel(blockLog = blockLog)

        viewModel.onBlockLogEntryRemove(entry)
        val removed = viewModel.uiState.value.message as UiMessage.BlockRemoved
        viewModel.onMessageShown()

        viewModel.clearBlockLog()
        viewModel.onMessageAction(removed)
        assertTrue(blockLog.current.isEmpty())

        blockLog.failure = IOException("disco cheio")
        gate.complete(Unit)
        viewModel.onMessageAction(removed)

        assertEquals(listOf(entry), blockLog.current)
        assertEquals(1L, blockLog.total)
    }

    @Test
    fun `clear signal only advances after the suspended clear succeeds`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val blockLog = FakeBlockLog().apply { clearGate = gate }
        val viewModel = viewModel(blockLog = blockLog)
        val before = viewModel.uiState.value.clearSignal

        viewModel.clearBlockLog()
        assertEquals(before, viewModel.uiState.value.clearSignal)

        gate.complete(Unit)
        assertEquals(before + 1, viewModel.uiState.value.clearSignal)
    }

    @Test
    fun `failed clear without an undo posts a save error`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val blockLog = FakeBlockLog().apply {
            clearGate = gate
            failure = IOException("disco cheio")
        }
        val viewModel = viewModel(blockLog = blockLog)

        viewModel.clearBlockLog()
        gate.complete(Unit)

        val message = viewModel.uiState.value.message as UiMessage.Text
        assertEquals(R.string.snackbar_save_failed, message.textResId)
    }

    @Test
    fun `failed clear after the undo was used posts the error`() {
        val entry = blockEntry("b1")
        val blockLog = FakeBlockLog(listOf(entry))
        val viewModel = viewModel(blockLog = blockLog)

        viewModel.onBlockLogEntryRemove(entry)
        val removed = viewModel.uiState.value.message as UiMessage.BlockRemoved
        viewModel.onMessageAction(removed)
        assertEquals(listOf(entry), blockLog.current)

        blockLog.failure = IOException("disco cheio")
        viewModel.clearBlockLog()

        // O Desfazer já foi consumido: não há como restaurar nada, então o erro precisa aparecer.
        val message = viewModel.uiState.value.message as UiMessage.Text
        assertEquals(R.string.snackbar_save_failed, message.textResId)
    }

    @Test
    fun `a dismissed undo no longer suppresses the clear error`() {
        val entry = blockEntry("b1")
        val blockLog = FakeBlockLog(listOf(entry))
        val viewModel = viewModel(blockLog = blockLog)

        viewModel.onBlockLogEntryRemove(entry)
        val removed = viewModel.uiState.value.message as UiMessage.BlockRemoved
        viewModel.onMessageShown()
        viewModel.onMessageDismissed(removed.id)

        blockLog.failure = IOException("disco cheio")
        viewModel.clearBlockLog()

        val message = viewModel.uiState.value.message as UiMessage.Text
        assertEquals(R.string.snackbar_save_failed, message.textResId)
    }

    @Test
    fun `importing a log invalidates the previous undo`() {
        val entry = blockEntry("b1")
        val blockLog = FakeBlockLog(listOf(entry))
        val viewModel = viewModel(blockLog = blockLog)

        viewModel.onBlockLogEntryRemove(entry)
        val removed = viewModel.uiState.value.message as UiMessage.BlockRemoved
        viewModel.onMessageShown()

        viewModel.importContent(
            """{"version":2,"kind":"LOG","blockLog":[{"number":"5511900000000","pattern":"","blockedAt":1699999999000,"id":"imported"}]}""",
        )
        viewModel.confirmImport()
        viewModel.onMessageAction(removed)

        assertEquals(listOf("imported"), blockLog.current.map { block -> block.id })
    }

    @Test
    fun `remove in flight plus clear ignores the old undo`() = runBlocking {
        val entry = blockEntry("b1")
        val gate = CompletableDeferred<Unit>()
        val blockLog = FakeBlockLog(listOf(entry)).apply { removeGate = gate }
        val viewModel = viewModel(blockLog = blockLog)

        viewModel.onBlockLogEntryRemove(entry)
        viewModel.clearBlockLog()
        gate.complete(Unit)

        assertNull(viewModel.uiState.value.message)
        assertTrue(blockLog.current.isEmpty())
        assertEquals(0L, blockLog.total)
    }

    @Test
    fun `clearing after the snackbar was shown invalidates the old undo`() {
        val entry = blockEntry("b1")
        val blockLog = FakeBlockLog(listOf(entry))
        val viewModel = viewModel(blockLog = blockLog)

        viewModel.onBlockLogEntryRemove(entry)
        val removed = viewModel.uiState.value.message as UiMessage.BlockRemoved
        viewModel.onMessageShown()
        assertNull(viewModel.uiState.value.message)

        viewModel.clearBlockLog()
        viewModel.onMessageAction(removed)

        assertTrue(blockLog.current.isEmpty())
        assertEquals(0L, blockLog.total)
    }

    @Test
    fun `clearing the log drops the pending undo message`() {
        val entry = blockEntry("b1")
        val blockLog = FakeBlockLog(listOf(entry))
        val viewModel = viewModel(blockLog = blockLog)

        viewModel.onBlockLogEntryRemove(entry)
        assertNotNull(viewModel.uiState.value.message)

        viewModel.clearBlockLog()

        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `dial failure publishes a clear message`() {
        val viewModel = viewModel()

        viewModel.onDialFailed()

        assertEquals(
            R.string.snackbar_dial_failed,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `browser failure publishes a clear message`() {
        val viewModel = viewModel()

        viewModel.onOpenBrowserFailed()

        assertEquals(
            R.string.snackbar_browser_failed,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `failed write publishes a save error`() {
        val repository = FakeRuleRepository()
        repository.failure = IOException("disco cheio")
        val viewModel = viewModel(repository)

        viewModel.onProtectionChange(false)

        assertEquals(R.string.snackbar_save_failed, (viewModel.uiState.value.message as UiMessage.Text).textResId)
    }

    @Test
    fun `corrupted storage raises a warning message`() {
        val repository = FakeRuleRepository(
            RuleStoreState(
                rules = DefaultRules(DEFAULT_DESCRIPTION).create(),
                protectionEnabled = true,
                storageCorrupted = true,
            ),
        )

        val viewModel = viewModel(repository)

        val message = viewModel.uiState.value.message
        assertNotNull(message)
        assertEquals(R.string.snackbar_storage_corrupted, (message as UiMessage.Text).textResId)
    }
}
