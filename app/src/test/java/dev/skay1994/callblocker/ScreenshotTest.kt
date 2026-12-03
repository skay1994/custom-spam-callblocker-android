package dev.skay1994.callblocker

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dev.skay1994.callblocker.data.AppSettings
import dev.skay1994.callblocker.data.BlockLog
import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.data.BlockLogState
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
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
import dev.skay1994.callblocker.screening.ScreeningRoleChecker
import dev.skay1994.callblocker.ui.CallFilterRoute
import dev.skay1994.callblocker.ui.CallFilterViewModel
import dev.skay1994.callblocker.ui.Screen
import dev.skay1994.callblocker.ui.theme.BloqueioPessoalTheme
import java.io.File
import java.time.Instant
import java.util.TimeZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33])
class ScreenshotTest {

    private companion object {
        const val LIGHT_QUALIFIERS = "pt-rBR-w411dp-h891dp-xxhdpi"
        // Robolectric exige "night" antes da densidade.
        const val DARK_QUALIFIERS = "pt-rBR-w411dp-h891dp-night-xxhdpi"
        val REFERENCE_NOW: Long = Instant.parse("2026-12-01T19:00:00Z").toEpochMilli()
    }

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun pinTimeZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
    }

    private val screenshotsDir: File by lazy {
        val currentDir = requireNotNull(System.getProperty("user.dir"))
        val repoRoot = generateSequence(File(currentDir)) { dir -> dir.parentFile }
            .first { dir -> File(dir, "settings.gradle.kts").isFile }
        File(repoRoot, "docs/screenshots").apply { mkdirs() }
    }

    @Test
    @Config(qualifiers = LIGHT_QUALIFIERS)
    fun `captures the home screen`() = captureHome(dark = false)

    @Test
    @Config(qualifiers = DARK_QUALIFIERS)
    fun `captures the home screen in dark mode`() = captureHome(dark = true)

    @Test
    @Config(qualifiers = LIGHT_QUALIFIERS)
    fun `captures the new rule sheet`() = captureNewRuleSheet(dark = false)

    @Test
    @Config(qualifiers = DARK_QUALIFIERS)
    fun `captures the new rule sheet in dark mode`() = captureNewRuleSheet(dark = true)

    @Test
    @Config(qualifiers = LIGHT_QUALIFIERS)
    fun `captures the edit rule sheet`() = captureEditRuleSheet(dark = false)

    @Test
    @Config(qualifiers = DARK_QUALIFIERS)
    fun `captures the edit rule sheet in dark mode`() = captureEditRuleSheet(dark = true)

    @Test
    @Config(qualifiers = LIGHT_QUALIFIERS)
    fun `captures the block log`() = captureBlockLog(dark = false)

    @Test
    @Config(qualifiers = DARK_QUALIFIERS)
    fun `captures the block log in dark mode`() = captureBlockLog(dark = true)

    @Test
    @Config(qualifiers = LIGHT_QUALIFIERS)
    fun `captures the block log with only old records`() {
        val day = 24L * 60 * 60 * 1000
        val old = demoBlocks().first().copy(blockedAt = REFERENCE_NOW - 8 * day)
        val viewModel = viewModel(
            rules = blockRules(),
            blocks = listOf(old),
            totalBlocked = 128,
        )
        setContent(viewModel)
        viewModel.onSelectScreen(Screen.BLOCKS)
        composeRule.waitForIdle()

        capture("04-bloqueios-antigos", dark = false)
    }

    @Test
    @Config(qualifiers = LIGHT_QUALIFIERS)
    fun `dismisses the pending undo after a successful clear`() {
        val entry = demoBlocks().first()
        val viewModel = viewModel(rules = blockRules(), blocks = listOf(entry), totalBlocked = 128)
        setContent(viewModel)
        viewModel.onSelectScreen(Screen.BLOCKS)
        composeRule.waitForIdle()

        viewModel.onBlockLogEntryRemove(entry)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Desfazer").assertIsDisplayed()

        // O sinal de limpeza é consumido uma vez e dispensa o snackbar que ficou na tela.
        viewModel.clearBlockLog()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Desfazer").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = LIGHT_QUALIFIERS)
    fun `captures the block log menu`() = captureBlockLogMenu(dark = false)

    @Test
    @Config(qualifiers = DARK_QUALIFIERS)
    fun `captures the block log menu in dark mode`() = captureBlockLogMenu(dark = true)

    @Test
    @Config(qualifiers = LIGHT_QUALIFIERS)
    fun `captures the settings screen`() = captureSettings(dark = false)

    @Test
    @Config(qualifiers = DARK_QUALIFIERS)
    fun `captures the settings screen in dark mode`() = captureSettings(dark = true)

    @Test
    @Config(qualifiers = LIGHT_QUALIFIERS)
    fun `captures the about section`() = captureAbout(dark = false)

    @Test
    @Config(qualifiers = DARK_QUALIFIERS)
    fun `captures the about section in dark mode`() = captureAbout(dark = true)

    private fun captureHome(dark: Boolean) {
        val viewModel = viewModel(rules = demoRules())
        setContent(viewModel)

        capture("01-inicio", dark)
    }

    private fun captureNewRuleSheet(dark: Boolean) {
        // Com um filtro só, os três modelos ainda aparecem no modal de criação.
        val viewModel = viewModel(rules = listOf(allowRule()))
        setContent(viewModel)
        viewModel.openCreateSheet()
        composeRule.waitForIdle()

        capture("02-novo-filtro", dark)
    }

    private fun captureEditRuleSheet(dark: Boolean) {
        val rule = FilterRule(
            id = "edit-me",
            pattern = "553198333*",
            action = FilterAction.BLOCK,
            kind = RuleKind.PATTERN,
            description = "Trabalho",
        )
        val viewModel = viewModel(rules = listOf(rule))
        setContent(viewModel)
        viewModel.openEditSheet("edit-me")
        composeRule.waitForIdle()

        capture("03-editar-filtro", dark)
    }

    private fun blockRules() = listOf(
        // O segundo registro já está coberto por um ALLOW exato: a ação "permitir" fica desabilitada.
        FilterRule(
            id = "allow-blocked-number",
            pattern = "5511977776666",
            action = FilterAction.ALLOW,
            kind = RuleKind.PATTERN,
            description = "Trabalho",
        ),
    )

    private fun captureBlockLog(dark: Boolean) {
        val viewModel = viewModel(
            rules = blockRules(),
            blocks = demoBlocks(),
            totalBlocked = 128,
        )
        setContent(viewModel)
        viewModel.onSelectScreen(Screen.BLOCKS)
        composeRule.waitForIdle()

        capture("04-bloqueios", dark)
    }

    private fun captureBlockLogMenu(dark: Boolean) {
        val viewModel = viewModel(
            rules = blockRules(),
            blocks = demoBlocks(),
            totalBlocked = 128,
        )
        setContent(viewModel)
        viewModel.onSelectScreen(Screen.BLOCKS)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("+55 11 97777-6666", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bloquear número").assertExists()
        composeRule.onNodeWithText("Ligar").assertExists()

        capture("04-bloqueios-menu", dark)
    }

    private fun captureSettings(dark: Boolean) {
        val settings = AppSettings(
            notifyBlockedCalls = true,
            useSystemColor = false,
            accentColor = AccentColor.BLUE,
        )
        val viewModel = viewModel(settings = settings)
        setContent(viewModel, accent = settings.accentColor)
        viewModel.onSelectScreen(Screen.SETTINGS)
        composeRule.waitForIdle()

        capture("05-configuracoes", dark)
    }

    private fun setContent(viewModel: CallFilterViewModel, accent: AccentColor = AccentColor.GRAY) {
        composeRule.setContent {
            BloqueioPessoalTheme(dynamicColor = false, accent = accent) {
                val uiState by viewModel.uiState.collectAsState()
                CallFilterRoute(viewModel = viewModel, uiState = uiState)
            }
        }
        composeRule.waitForIdle()
    }

    private fun captureAbout(dark: Boolean) {
        val settings = AppSettings(
            notifyBlockedCalls = true,
            useSystemColor = false,
            accentColor = AccentColor.BLUE,
        )
        val viewModel = viewModel(settings = settings)
        setContent(viewModel, accent = settings.accentColor)
        viewModel.onSelectScreen(Screen.SETTINGS)
        composeRule.waitForIdle()

        // O bloco do Sobre fica no fim da lista: rola até ele antes de capturar.
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Sobre"))
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Baixar o APK"))
        composeRule.waitForIdle()

        capture("05-configuracoes-sobre", dark)
    }

    private fun capture(name: String, dark: Boolean) {
        val file = File(screenshotsDir, name + if (dark) "-escuro.png" else ".png")
        composeRule.onRoot().captureRoboImage(file.absolutePath)
    }

    private fun viewModel(
        rules: List<FilterRule> = emptyList(),
        blocks: List<BlockLogEntry> = emptyList(),
        totalBlocked: Long = blocks.size.toLong(),
        settings: AppSettings = AppSettings(useSystemColor = false),
    ): CallFilterViewModel = CallFilterViewModel(
        repository = FakeRuleRepository(rules),
        documents = FakeDocumentIO,
        defaultRules = DefaultRules("Telemarketing (prefixo 0303)"),
        screeningRole = FakeScreeningRole,
        blockLog = FakeBlockLog(blocks, totalBlocked),
        settingsRepository = FakeSettingsRepository(settings),
        dynamicColorAvailable = true,
        permitDescription = "Permitido pelo registro",
        notInContactsDescription = "Fora da agenda",
        nowProvider = { REFERENCE_NOW },
        scope = CoroutineScope(Dispatchers.Unconfined),
        backgroundDispatcher = Dispatchers.Unconfined,
    )

    private fun allowRule() = FilterRule(
        id = "allow-work",
        pattern = "5531983334444",
        action = FilterAction.ALLOW,
        kind = RuleKind.PATTERN,
        description = "Trabalho",
    )

    private fun demoRules() = listOf(
        FilterRule(
            id = "block-telemarketing",
            pattern = "550303*",
            action = FilterAction.BLOCK,
            kind = RuleKind.PREFIX,
            description = "Telemarketing (prefixo 0303)",
        ),
        allowRule(),
        FilterRule(
            id = "block-international",
            pattern = "",
            action = FilterAction.BLOCK,
            kind = RuleKind.INTERNATIONAL,
        ),
    )

    private fun demoBlocks(): List<BlockLogEntry> {
        // Relativos ao now injetado: o texto mostra "há 3 dias/1 dia/2 horas".
        val day = 24L * 60 * 60 * 1000
        return listOf(
            BlockLogEntry(
                number = "14155550100",
                pattern = "",
                blockedAt = REFERENCE_NOW - 3 * day,
                description = "Chamadas de fora do Brasil",
                kind = RuleKind.INTERNATIONAL,
                id = "block-1",
            ),
            BlockLogEntry(
                number = "5511977776666",
                pattern = "",
                blockedAt = REFERENCE_NOW - day,
                description = "Fora da agenda",
                kind = RuleKind.NOT_IN_CONTACTS,
                id = "block-2",
            ),
            BlockLogEntry(
                number = "5511988887777",
                pattern = "550303*",
                blockedAt = REFERENCE_NOW - 2 * 60 * 60 * 1000,
                description = "Telemarketing (prefixo 0303)",
                kind = RuleKind.PREFIX,
                id = "block-3",
            ),
        )
    }

    private class FakeRuleRepository(initial: List<FilterRule>) : RuleRepository {
        private val stateFlow = MutableStateFlow(RuleStoreState(rules = initial, protectionEnabled = true))

        override val state: Flow<RuleStoreState> = stateFlow

        override suspend fun add(rule: FilterRule) = RuleAddResult(0, 0)
        override suspend fun addAll(rules: List<FilterRule>) = RuleAddResult(0, 0)
        override suspend fun update(rule: FilterRule) = RuleUpdateResult.NotFound
        override suspend fun remove(ruleId: String) = Unit
        override suspend fun setEnabled(ruleId: String, enabled: Boolean) = Unit
        override suspend fun setProtectionEnabled(enabled: Boolean) = Unit
        override suspend fun replaceAll(rules: List<FilterRule>, protectionEnabled: Boolean) = Unit
        override suspend fun importFilters(
            filters: List<FilterRule>,
            protectionEnabled: Boolean?,
        ): FilterImportResult = FilterImportResult.Invalid
    }

    private class FakeBlockLog(initial: List<BlockLogEntry>, total: Long) : BlockLog {
        private val flow = MutableStateFlow(
            BlockLogState(
                entries = initial,
                totalBlocked = maxOf(total, initial.size.toLong()),
            ),
        )

        override val state: Flow<BlockLogState> = flow

        override suspend fun record(entry: BlockLogEntry) = Unit
        override suspend fun replace(entries: List<BlockLogEntry>) = Unit
        override suspend fun remove(entry: BlockLogEntry) = Unit
        override suspend fun insertIfMissing(entry: BlockLogEntry) = Unit
        override suspend fun clear() {
            flow.value = BlockLogState()
        }
    }

    private class FakeSettingsRepository(initial: AppSettings) : SettingsRepository {
        private val state = MutableStateFlow(initial)

        override val settings: Flow<AppSettings> = state

        override suspend fun setNotifyBlockedCalls(enabled: Boolean) {
            state.value = state.value.copy(notifyBlockedCalls = enabled)
        }

        override suspend fun setUseSystemColor(enabled: Boolean) {
            state.value = state.value.copy(useSystemColor = enabled)
        }

        override suspend fun setAccentColor(color: AccentColor) {
            state.value = state.value.copy(accentColor = color)
        }
    }

    private object FakeDocumentIO : DocumentIO {
        override suspend fun read(uri: Uri): DocumentContent = DocumentContent.Unreadable
        override suspend fun write(uri: Uri, content: String): Boolean = false
    }

    private object FakeScreeningRole : ScreeningRoleChecker {
        override fun isAvailable(): Boolean = true
        override fun isHeld(): Boolean = true
        override fun requestRoleIntent(): Intent? = null
    }
}
