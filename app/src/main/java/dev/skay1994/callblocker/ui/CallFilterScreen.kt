package dev.skay1994.callblocker.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.skay1994.callblocker.BuildConfig
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.data.BackupKind
import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.data.fileName
import dev.skay1994.callblocker.domain.AccentColor
import dev.skay1994.callblocker.domain.BlockFilterLabel
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.PhoneNumberFormatter
import dev.skay1994.callblocker.domain.RuleDraftParser
import dev.skay1994.callblocker.domain.RuleKind
import dev.skay1994.callblocker.domain.isNumberAllowed
import dev.skay1994.callblocker.screening.BlockNotifier
import dev.skay1994.callblocker.ui.theme.destructiveColors
import dev.skay1994.callblocker.ui.theme.roles
import dev.skay1994.callblocker.ui.theme.successColors
import java.text.NumberFormat
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch

private const val CONTENT_BOTTOM_PADDING = 96
private val IMPORT_MIME_TYPES = arrayOf("application/json", "text/plain")
@Composable
private fun flatListItemColors(): ListItemColors =
    ListItemDefaults.colors(containerColor = Color.Transparent)

@Composable
private fun menuOutline(): Color = if (isSystemInDarkTheme()) {
    MaterialTheme.colorScheme.outline
} else {
    MaterialTheme.colorScheme.outlineVariant
}

@Composable
private fun baseSwitchColors(): SwitchColors = SwitchDefaults.colors(
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
)

@Composable
private fun pausedRuleSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
    checkedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
)

private val RULE_KIND_OPTIONS = listOf(
    RuleKind.DDD,
    RuleKind.PREFIX,
    RuleKind.INTERNATIONAL,
    RuleKind.NOT_IN_CONTACTS,
    RuleKind.PATTERN,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallFilterRoute(viewModel: CallFilterViewModel, uiState: CallFilterUiState) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    var actionFilter by rememberSaveable { mutableStateOf(RuleActionFilter.ALL) }
    var pendingExportKind by remember { mutableStateOf<BackupKind?>(null) }
    var confirmClearBlocks by remember { mutableStateOf(false) }

    val roleRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshScreeningRole()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val kind = pendingExportKind
        pendingExportKind = null
        if (uri != null && kind != null) viewModel.exportTo(uri, kind)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importFrom(uri)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshScreeningRole()
        viewModel.onScreenResumed()
    }

    LaunchedEffect(uiState.currentScreen) {
        if (uiState.currentScreen != Screen.BLOCKS) {
            confirmClearBlocks = false
        }
    }

    val message = uiState.message
    val actionLabel = message?.actionLabelResId?.let { label -> stringResource(label) }

    var shownMessageId by remember { mutableLongStateOf(-1L) }
    LaunchedEffect(message?.id) {
        val current = message ?: return@LaunchedEffect
        viewModel.onMessageShown()

        // O id é gravado de forma síncrona, antes de lançar a corrotina: com duas mensagens
        // seguidas, a segunda já enxerga a primeira registrada e a substitui em vez de as duas
        // entrarem na fila do snackbar.
        val previousShownId = shownMessageId
        shownMessageId = current.id
        if (previousShownId != -1L && previousShownId != current.id) {
            snackbarHostState.currentSnackbarData?.dismiss()
        }

        snackbarScope.launch {
            val result = snackbarHostState.showSnackbar(
                message = current.resolve(context),
                actionLabel = actionLabel,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.onMessageAction(current)
            } else {
                // Dispensada ou expirada: o Desfazer não pode mais suprimir avisos.
                viewModel.onMessageDismissed(current.id)
            }
        }
    }

    var handledClearSignal by remember { mutableLongStateOf(uiState.clearSignal) }
    LaunchedEffect(uiState.clearSignal) {
        if (uiState.clearSignal > handledClearSignal) {
            handledClearSignal = uiState.clearSignal
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    LaunchedEffect(uiState.scrollToEndSignal) {
        if (uiState.scrollToEndSignal <= 0) return@LaunchedEffect

        // Um filtro novo pode ter a ação escondida pelo chip ativo: volta para "Todos".
        actionFilter = RuleActionFilter.ALL
        if (uiState.rules.isEmpty()) return@LaunchedEffect

        // Índice calculado do estado real: proteção + cabeçalho + chips, mais o cartão
        // do papel quando ele falta.
        var itemsBeforeRules = 3
        if (!uiState.screeningRoleHeld) itemsBeforeRules += 1

        val total = listState.layoutInfo.totalItemsCount
        val target = itemsBeforeRules + uiState.rules.size - 1
        if (total > 0) {
            listState.animateScrollToItem(target.coerceIn(0, total - 1))
        }
    }

    BackHandler(enabled = uiState.currentScreen != Screen.HOME) {
        viewModel.onSelectScreen(Screen.HOME)
    }

    val onSelectScreen: (Screen) -> Unit = remember(viewModel, drawerState, snackbarScope) {
        { target ->
            viewModel.onSelectScreen(target)
            snackbarScope.launch { drawerState.close() }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            NavigationDrawerContent(
                currentScreen = uiState.currentScreen,
                onSelectScreen = onSelectScreen,
            )
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(screenTitle(uiState.currentScreen))) },
                    navigationIcon = {
                        IconButton(onClick = { snackbarScope.launch { drawerState.open() } }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = stringResource(R.string.open_menu),
                            )
                        }
                    },
                    actions = {
                        if (uiState.currentScreen == Screen.BLOCKS && uiState.totalBlocked > 0) {
                            IconButton(
                                onClick = { confirmClearBlocks = true },
                                // 56dp da borda: o mesmo eixo dos \u22ee dos registros.
                                modifier = Modifier.padding(end = 28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.block_log_clear_content_description),
                                )
                            }
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (uiState.currentScreen == Screen.HOME) {
                    FloatingActionButton(onClick = viewModel::openCreateSheet) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.new_rule_title),
                        )
                    }
                }
            },
        ) { innerPadding ->
            when (uiState.currentScreen) {
                Screen.HOME -> HomeScreen(
                    uiState = uiState,
                    listState = listState,
                    innerPadding = innerPadding,
                    onProtectionChange = viewModel::onProtectionChange,
                    onActivateRole = {
                        try {
                            viewModel.requestScreeningRoleIntent()?.let(roleRequestLauncher::launch)
                        } catch (exception: ActivityNotFoundException) {
                            viewModel.onScreeningRoleRequestFailed()
                        } catch (exception: IllegalStateException) {
                            viewModel.onScreeningRoleRequestFailed()
                        }
                    },
                    onRuleEnabledChange = viewModel::onRuleEnabledChange,
                    onEditRule = viewModel::openEditSheet,
                    actionFilter = actionFilter,
                    onActionFilterChange = { filter -> actionFilter = filter },
                )
                Screen.BLOCKS -> BlockLogScreen(
                    blocks = uiState.recentBlocks,
                    totalBlocked = uiState.totalBlocked,
                    rules = uiState.rules,
                    protectionEnabled = uiState.protectionEnabled,
                    innerPadding = innerPadding,
                    confirmClear = confirmClearBlocks,
                    onConfirmClearChange = { confirmClear -> confirmClearBlocks = confirmClear },
                    onClear = viewModel::clearBlockLog,
                    onAllowNumber = viewModel::onAllowNumberFromLog,
                    onBlockNumber = viewModel::onBlockNumberFromLog,
                    onRemoveBlock = viewModel::onBlockLogEntryRemove,
                    onDialFailed = viewModel::onDialFailed,
                )
                Screen.SETTINGS -> SettingsScreen(
                    uiState = uiState,
                    innerPadding = innerPadding,
                    onNotifyBlockedCallsChange = viewModel::onNotifyBlockedCallsChange,
                    onUseSystemColorChange = viewModel::onUseSystemColorChange,
                    onNotificationPermissionResult = viewModel::onNotificationPermissionResult,
                    onTestNotificationResult = viewModel::onTestNotificationResult,
                    onAccentColorChange = viewModel::onAccentColorChange,
                    onImport = { importLauncher.launch(IMPORT_MIME_TYPES) },
                    onExport = viewModel::onOpenExportSheet,
                    onOpenDialer = { openDialer(context) },
                    onOpenBrowserFailed = viewModel::onOpenBrowserFailed,
                )
            }
        }
    }

    if (uiState.exportSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = viewModel::onDismissExportSheet,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            ExportSheet(
                onSelect = { kind ->
                    pendingExportKind = kind
                    exportLauncher.launch(kind.fileName())
                    viewModel.onDismissExportSheet()
                },
            )
        }
    }

    uiState.pendingImport?.let { preview ->
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text(stringResource(R.string.import_dialog_title)) },
            text = { Text(stringResource(importDialogMessage(preview))) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmImport) {
                    Text(stringResource(R.string.import_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelImport) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (uiState.sheetVisible) {
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissSheet,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            RuleSheet(
                isEditing = uiState.editingId != null,
                kind = uiState.draftKind,
                input = uiState.draftInput,
                description = uiState.draftDescription,
                action = uiState.draftAction,
                telemarketingModelAvailable = uiState.telemarketingModelAvailable,
                internationalModelAvailable = uiState.internationalModelAvailable,
                notInContactsModelAvailable = uiState.notInContactsModelAvailable,
                onKindChange = viewModel::onDraftKindChange,
                onInputChange = viewModel::onDraftInputChange,
                onDescriptionChange = viewModel::onDraftDescriptionChange,
                onActionChange = viewModel::onDraftActionChange,
                onSubmit = viewModel::submitDraft,
                onCancel = viewModel::dismissSheet,
                onDelete = viewModel::deleteEditingRule,
                onTelemarketingModel = viewModel::addTelemarketingModel,
                onInternationalModel = viewModel::addInternationalModel,
                onNotInContactsModel = viewModel::addNotInContactsModel,
            )
        }
    }
}

@Composable
private fun NavigationDrawerContent(
    currentScreen: Screen,
    onSelectScreen: (Screen) -> Unit,
) {
    ModalDrawerSheet {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(16.dp),
        )
        Screen.entries.forEach { screen ->
            NavigationDrawerItem(
                label = { Text(stringResource(screenTitle(screen))) },
                icon = { Icon(imageVector = screenIcon(screen), contentDescription = null) },
                selected = currentScreen == screen,
                onClick = { onSelectScreen(screen) },
                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
            )
        }
    }
}

@Composable
private fun HomeScreen(
    uiState: CallFilterUiState,
    listState: LazyListState,
    innerPadding: PaddingValues,
    onProtectionChange: (Boolean) -> Unit,
    onActivateRole: () -> Unit,
    onRuleEnabledChange: (String, Boolean) -> Unit,
    onEditRule: (String) -> Unit,
    actionFilter: RuleActionFilter,
    onActionFilterChange: (RuleActionFilter) -> Unit,
) {
    val header = rulesHeader(uiState.rules)
    val displayedRules = rulesForFilter(uiState.rules, actionFilter)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .imePadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = CONTENT_BOTTOM_PADDING.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (uiState.isLoading) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            if (!uiState.screeningRoleHeld) {
                item(key = "screening-role") {
                    ScreeningRoleCard(
                        roleAvailable = uiState.screeningRoleAvailable,
                        onActivate = onActivateRole,
                    )
                }
            }

            item(key = "protection") {
                ProtectionCard(
                    protectionEnabled = uiState.protectionEnabled,
                    onProtectionChange = onProtectionChange,
                )
            }

            item(key = "home-divider") { HorizontalDivider() }

            item(key = "summary") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = header,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.rules_priority),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (uiState.hasNotInContactsBlock) {
                        Text(
                            text = stringResource(R.string.rules_priority_not_in_contacts),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "filters") {
                RuleFilterChips(
                    selected = actionFilter,
                    onSelectedChange = onActionFilterChange,
                )
            }

            when {
                uiState.rules.isEmpty() -> item(key = "empty") { EmptyRulesItem() }
                displayedRules.isEmpty() -> item(key = "empty-filtered") {
                    ListItem(
                        colors = flatListItemColors(),
                        headlineContent = { Text(stringResource(R.string.empty_filtered_rules)) },
                    )
                }
                else -> items(displayedRules, key = { rule -> rule.id }) { rule ->
                    RuleCard(
                        rule = rule,
                        protectionEnabled = uiState.protectionEnabled,
                        onEnabledChange = { enabled -> onRuleEnabledChange(rule.id, enabled) },
                        onEdit = { onEditRule(rule.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockLogScreen(
    blocks: ImmutableList<BlockLogItem>,
    totalBlocked: Long,
    rules: ImmutableList<FilterRule>,
    protectionEnabled: Boolean,
    innerPadding: PaddingValues,
    confirmClear: Boolean,
    onConfirmClearChange: (Boolean) -> Unit,
    onClear: () -> Unit,
    onAllowNumber: (BlockLogEntry) -> Unit,
    onBlockNumber: (BlockLogEntry) -> Unit,
    onRemoveBlock: (BlockLogEntry) -> Unit,
    onDialFailed: () -> Unit,
) {
    val latest = blocks.asReversed()
    var expandedEntryKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(blocks) {
        expandedEntryKey = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
    ) {
        BlockLogTotal(totalBlocked = totalBlocked)

        if (totalBlocked > 0) {
            BlockLogSection(count = blocks.size)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (latest.isEmpty()) {
                EmptyBlockLog(
                    totalBlocked = totalBlocked,
                    protectionEnabled = protectionEnabled,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    latest.forEachIndexed { index, item ->
                        val entry = item.entry
                        val key = blockLogKey(entry, index)
                        item(key = key) {
                            BlockLogRow(
                                item = item,
                                alreadyAllowed = isNumberAllowed(entry.number, rules),
                                expanded = expandedEntryKey == key,
                                onExpandedChange = { expanded ->
                                    expandedEntryKey = if (expanded) key else null
                                },
                                onAllow = { onAllowNumber(entry) },
                                onBlock = { onBlockNumber(entry) },
                                onRemove = { onRemoveBlock(entry) },
                                onDialFailed = onDialFailed,
                            )
                        }
                        if (index != latest.lastIndex) {
                            item(key = "block-divider-$index") {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 16.dp),
                                    color = menuOutline(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { onConfirmClearChange(false) },
            title = { Text(stringResource(R.string.block_log_clear_title)) },
            text = { Text(stringResource(R.string.block_log_clear_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onConfirmClearChange(false)
                        onClear()
                    },
                ) {
                    Text(stringResource(R.string.block_log_clear_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { onConfirmClearChange(false) }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun BlockLogTotal(totalBlocked: Long) {
    val formattedTotal = remember(totalBlocked) {
        NumberFormat.getIntegerInstance().format(totalBlocked)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) { },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formattedTotal,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.block_log_total_label),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun BlockLogSection(count: Int) {
    val countLabel = if (count == 0) {
        stringResource(R.string.block_log_records_zero)
    } else {
        pluralStringResource(R.plurals.block_log_records, count, count)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 32.dp, end = 56.dp, top = 8.dp, bottom = 8.dp)
            .semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.block_log_last_7_days_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics {
                contentDescription = countLabel
            },
        )
    }
}

@Composable
private fun EmptyBlockLog(
    totalBlocked: Long,
    protectionEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val filteredByPeriod = totalBlocked > 0
    BoxWithConstraints(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
        Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(
                if (filteredByPeriod) {
                    R.string.block_log_empty_period_title
                } else {
                    R.string.block_log_empty_title
                },
            ),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(
                when {
                    filteredByPeriod -> R.string.block_log_only_last_7_days
                    protectionEnabled -> R.string.block_log_empty
                    else -> R.string.block_log_empty_paused
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        }
    }
}

private fun blockLogKey(entry: BlockLogEntry, index: Int): String =
    entry.id.ifEmpty {
        "block-${entry.blockedAt}-${entry.number}-${entry.pattern}-$index"
    }

@Composable
private fun BlockLogRow(
    item: BlockLogItem,
    alreadyAllowed: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onAllow: () -> Unit,
    onBlock: () -> Unit,
    onRemove: () -> Unit,
    onDialFailed: () -> Unit,
) {
    val entry = item.entry
    val context = LocalContext.current
    val filterLabel = BlockFilterLabel.of(
        description = entry.description,
        pattern = entry.pattern,
        emptyPatternLabel = when (entry.kind) {
            RuleKind.NOT_IN_CONTACTS -> stringResource(R.string.rule_not_in_contacts_title)
            else -> stringResource(R.string.rule_international_title)
        },
    )
    val actions = blockLogActions(entry.number, alreadyAllowed)
    val menuItemColors = MenuDefaults.itemColors(
        disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
    )

    ListItem(
        modifier = Modifier.clickable(
            role = Role.Button,
            onClickLabel = stringResource(R.string.block_log_more_actions),
            onClick = { onExpandedChange(true) },
        ),
        colors = flatListItemColors(),
        headlineContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = PhoneNumberFormatter.forDisplay(entry.number),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (alreadyAllowed) {
                    Spacer(Modifier.width(8.dp))
                    AssistChip(
                        onClick = {},
                        label = { Text(stringResource(R.string.block_log_allowed_chip)) },
                        colors = AssistChipDefaults.assistChipColors(
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        border = AssistChipDefaults.assistChipBorder(
                            enabled = true,
                            borderColor = menuOutline(),
                        ),
                    )
                }
            }
        },
        supportingContent = {
            Text(
                text = stringResource(
                    R.string.block_log_filter_and_time,
                    filterLabel,
                    item.relativeTime,
                ),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Box {
                IconButton(
                    onClick = { onExpandedChange(true) },
                    modifier = Modifier.clearAndSetSemantics { },
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) },
                    offset = DpOffset(x = (-16).dp, y = 0.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    shape = MaterialTheme.shapes.extraSmall,
                    border = BorderStroke(1.dp, menuOutline()),
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(allowActionLabel(actions.allow))) },
                        enabled = actions.allow != AllowActionState.UNAVAILABLE,
                        colors = menuItemColors,
                        onClick = {
                            onExpandedChange(false)
                            if (actions.allow == AllowActionState.ALREADY_ALLOWED) {
                                onBlock()
                            } else {
                                onAllow()
                            }
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.block_log_call)) },
                        enabled = actions.canCall,
                        colors = menuItemColors,
                        onClick = {
                            onExpandedChange(false)
                            dialIntent(entry.number)?.let { intent ->
                                runCatching { context.startActivity(intent) }
                                    .onFailure { onDialFailed() }
                            }
                        },
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = menuOutline(),
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.block_log_remove),
                                color = MaterialTheme.destructiveColors.color,
                            )
                        },
                        colors = MenuDefaults.itemColors(
                            textColor = MaterialTheme.destructiveColors.color,
                        ),
                        onClick = {
                            onExpandedChange(false)
                            onRemove()
                        },
                    )
                }
            }
        },
    )
}

@Composable
private fun SettingsScreen(
    uiState: CallFilterUiState,
    innerPadding: PaddingValues,
    onNotifyBlockedCallsChange: (Boolean) -> Unit,
    onUseSystemColorChange: (Boolean) -> Unit,
    onNotificationPermissionResult: (Boolean) -> Unit,
    onTestNotificationResult: (Boolean) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onOpenDialer: () -> Unit,
    onOpenBrowserFailed: () -> Unit,
) {
    val context = LocalContext.current
    // Os links do Sobre só abrem o navegador do sistema: nenhuma requisição sai do app.
    val onOpenLink: (String) -> Unit = { url ->
        if (!openBrowser(context, url)) onOpenBrowserFailed()
    }
    var accentsExpanded by rememberSaveable { mutableStateOf(false) }
    var permissionGranted by remember { mutableStateOf(context.hasNotificationPermission()) }
    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    var testPermissionRequest by rememberSaveable { mutableStateOf(false) }
    var notificationsEnabled by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    val testNotificationLabel = stringResource(R.string.settings_test_notification_label)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionRequested = true
        permissionGranted = granted
        notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (testPermissionRequest) {
            testPermissionRequest = false
            onTestNotificationResult(
                BlockNotifier.publishTest(
                    context = context,
                    filterLabel = testNotificationLabel,
                    enabled = uiState.notifyBlockedCalls,
                ),
            )
        } else {
            onNotificationPermissionResult(granted)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permissionGranted = context.hasNotificationPermission()
        notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "settings-notifications-title") {
            SettingsSectionTitle(R.string.settings_section_notifications)
        }
        item(key = "settings-notifications") {
            val systemBlocked = !permissionGranted && permissionRequested ||
                (permissionGranted && !notificationsEnabled)
            val denied: (@Composable () -> Unit)? = if (uiState.notifyBlockedCalls && systemBlocked) {
                { Text(stringResource(R.string.settings_notify_blocked)) }
            } else {
                null
            }
            ListItem(
                colors = flatListItemColors(),
                headlineContent = { Text(stringResource(R.string.settings_notify_title)) },
                supportingContent = denied,
                trailingContent = {
                    Switch(
                        checked = uiState.notifyBlockedCalls,
                        colors = baseSwitchColors(),
                        onCheckedChange = { enabled ->
                            onNotifyBlockedCallsChange(enabled)
                            if (enabled &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !permissionGranted
                            ) {
                                permissionRequested = true
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )
                },
            )
        }

        item(key = "settings-test-notification") {
            val enabled = uiState.notifyBlockedCalls
            val contentAlpha = if (enabled) 1f else 0.38f
            ListItem(
                modifier = Modifier.clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !context.hasNotificationPermission()
                        ) {
                            testPermissionRequest = true
                            permissionRequested = true
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onTestNotificationResult(
                                BlockNotifier.publishTest(
                                    context = context,
                                    filterLabel = testNotificationLabel,
                                    enabled = true,
                                ),
                            )
                        }
                    },
                ),
                colors = flatListItemColors(),
                leadingContent = {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                    )
                },
                headlineContent = {
                    Text(
                        text = stringResource(R.string.settings_test_notification),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    )
                },
                supportingContent = if (enabled) {
                    null
                } else {
                    { Text(stringResource(R.string.settings_test_notification_disabled)) }
                },
            )
        }

        item(key = "settings-divider-appearance") { HorizontalDivider() }

        item(key = "settings-appearance-title") {
            SettingsSectionTitle(R.string.settings_section_appearance)
        }
        item(key = "settings-appearance") {
            val support: (@Composable () -> Unit)? = if (!uiState.systemColorAvailable) {
                { Text(stringResource(R.string.settings_system_color_unavailable)) }
            } else {
                { Text(stringResource(R.string.settings_system_color_support)) }
            }
            ListItem(
                colors = flatListItemColors(),
                headlineContent = { Text(stringResource(R.string.settings_system_color_title)) },
                supportingContent = support,
                trailingContent = {
                    Switch(
                        checked = uiState.useSystemColor,
                        onCheckedChange = onUseSystemColorChange,
                        enabled = uiState.systemColorAvailable,
                        colors = baseSwitchColors(),
                    )
                },
            )
        }

        if (!(uiState.useSystemColor && uiState.systemColorAvailable)) {
            item(key = "settings-accents") {
                AccentPaletteItem(
                    current = uiState.accentColor,
                    expanded = accentsExpanded,
                    onToggle = { accentsExpanded = !accentsExpanded },
                    onSelect = onAccentColorChange,
                )
            }
        }

        item(key = "settings-divider-data") { HorizontalDivider() }

        item(key = "settings-data-title") {
            SettingsSectionTitle(R.string.settings_section_data)
        }
        item(key = "settings-transfer") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.import_rules))
                }
                OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.export_rules))
                }
            }
        }
        item(key = "settings-dialer") {
            AboutRow(
                headline = stringResource(R.string.open_dialer),
                onClickLabel = stringResource(R.string.settings_dialer_action),
                onClick = onOpenDialer,
            )
        }

        item(key = "settings-divider-about") { HorizontalDivider() }

        item(key = "settings-about-title") {
            SettingsSectionTitle(R.string.settings_section_about)
        }
        item(key = "settings-about-app") {
            Column {
                AboutRow(
                    headline = stringResource(R.string.app_name),
                    support = stringResource(
                        R.string.settings_about_version,
                        BuildConfig.VERSION_NAME,
                    ),
                    onClickLabel = stringResource(R.string.settings_about_link_action),
                    onClick = { onOpenLink(releaseTagUrl(BuildConfig.VERSION_NAME)) },
                )
                // Nota de rodapé colada na linha do app: informa sem parecer item clicável.
                Text(
                    text = stringResource(R.string.settings_about_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp),
                )
            }
        }

        item(key = "settings-about-divider-links") { HorizontalDivider() }

        item(key = "settings-about-repository") {
            AboutRow(
                headline = stringResource(R.string.settings_about_repository),
                onClickLabel = stringResource(R.string.settings_about_link_action),
                onClick = { onOpenLink(repositoryUrl) },
            )
        }

        item(key = "settings-about-latest") {
            AboutRow(
                headline = stringResource(R.string.settings_about_latest_apk),
                onClickLabel = stringResource(R.string.settings_about_link_action),
                onClick = { onOpenLink(latestReleaseUrl) },
            )
        }
    }
}

@Composable
private fun AboutRow(
    headline: String,
    onClick: () -> Unit,
    onClickLabel: String,
    support: String? = null,
) {
    // Todas as linhas do Sobre têm a mesma altura, com ou sem a linha secundária da versão.
    val supporting: (@Composable () -> Unit)? = if (support == null) {
        null
    } else {
        {
            Text(
                text = support,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    ListItem(
        modifier = Modifier
            .heightIn(min = 72.dp)
            .clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick),
        colors = flatListItemColors(),
        headlineContent = { Text(headline) },
        supportingContent = supporting,
        trailingContent = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
            )
        },
    )
}

@StringRes
private fun importDialogMessage(preview: ImportPreview): Int = when {
    preview.hasSettings && preview.hasLog -> R.string.import_dialog_all
    preview.hasSettings -> R.string.import_dialog_settings
    else -> R.string.import_dialog_log
}

@Composable
private fun ExportSheet(onSelect: (BackupKind) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.export_sheet_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        ExportOption(
            title = R.string.export_option_all,
            support = R.string.export_option_all_support,
            onClick = { onSelect(BackupKind.ALL) },
        )
        ExportOption(
            title = R.string.export_option_settings,
            support = R.string.export_option_settings_support,
            onClick = { onSelect(BackupKind.SETTINGS) },
        )
        ExportOption(
            title = R.string.export_option_log,
            support = R.string.export_option_log_support,
            onClick = { onSelect(BackupKind.LOG) },
        )
    }
}

@Composable
private fun ExportOption(@StringRes title: Int, @StringRes support: Int, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
        colors = flatListItemColors(),
        headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(stringResource(support)) },
    )
}

@Composable
private fun AccentPaletteItem(
    current: AccentColor,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelect: (AccentColor) -> Unit,
) {
    val currentRoles = current.roles(isSystemInDarkTheme())
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "accent-chevron",
    )
    val stateText = stringResource(
        if (expanded) R.string.accent_state_expanded else R.string.accent_state_collapsed,
    )
    val rowTitle = stringResource(
        R.string.settings_accent_row,
        stringResource(accentLabel(current)),
    )

    Column {
        ListItem(
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics { stateDescription = stateText },
            colors = flatListItemColors(),
            leadingContent = {
                Surface(
                    modifier = Modifier.size(24.dp),
                    shape = CircleShape,
                    color = currentRoles.primary,
                ) {}
            },
            headlineContent = { Text(rowTitle) },
            trailingContent = {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.rotate(chevronRotation),
                )
            },
        )

        AnimatedVisibility(visible = expanded) {
            Column {
                AccentColor.entries.forEach { color ->
                    AccentListItem(
                        color = color,
                        selected = current == color,
                        onClick = { onSelect(color) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AccentListItem(
    color: AccentColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val roles = color.roles(isSystemInDarkTheme())

    ListItem(
        modifier = Modifier.selectable(
            selected = selected,
            onClick = onClick,
            role = Role.RadioButton,
        ),
        colors = flatListItemColors(),
        leadingContent = {
            Surface(
                modifier = Modifier.size(24.dp),
                shape = CircleShape,
                color = roles.primary,
            ) {}
        },
        headlineContent = { Text(stringResource(accentLabel(color))) },
        trailingContent = {
            RadioButton(
                selected = selected,
                onClick = null,
            )
        },
    )
}

@StringRes
private fun accentLabel(color: AccentColor): Int = when (color) {
    AccentColor.BLUE -> R.string.accent_blue
    AccentColor.TEAL -> R.string.accent_teal
    AccentColor.GREEN -> R.string.accent_green
    AccentColor.YELLOW -> R.string.accent_yellow
    AccentColor.ORANGE -> R.string.accent_orange
    AccentColor.RED -> R.string.accent_red
    AccentColor.PINK -> R.string.accent_pink
    AccentColor.PURPLE -> R.string.accent_purple
    AccentColor.INDIGO -> R.string.accent_indigo
    AccentColor.BROWN -> R.string.accent_brown
    AccentColor.GRAY -> R.string.accent_gray
}

@Composable
private fun SettingsSectionTitle(@StringRes titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

private fun Context.hasNotificationPermission(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
}

@StringRes
private fun screenTitle(screen: Screen): Int = when (screen) {
    Screen.HOME -> R.string.screen_home
    Screen.BLOCKS -> R.string.screen_blocks
    Screen.SETTINGS -> R.string.screen_settings
}

private fun screenIcon(screen: Screen): ImageVector = when (screen) {
    Screen.HOME -> Icons.Default.Home
    Screen.BLOCKS -> Icons.Default.Lock
    Screen.SETTINGS -> Icons.Default.Settings
}

@Composable
private fun RuleFilterChips(
    selected: RuleActionFilter,
    onSelectedChange: (RuleActionFilter) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = selected == RuleActionFilter.ALL,
            onClick = { onSelectedChange(RuleActionFilter.ALL) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
            colors = segmentedColors(),
            label = { Text(stringResource(R.string.rules_filter_all)) },
        )
        SegmentedButton(
            selected = selected == RuleActionFilter.BLOCK,
            onClick = { onSelectedChange(RuleActionFilter.BLOCK) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
            colors = segmentedColors(),
            label = { Text(stringResource(R.string.rules_filter_block)) },
        )
        SegmentedButton(
            selected = selected == RuleActionFilter.ALLOW,
            onClick = { onSelectedChange(RuleActionFilter.ALLOW) },
            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
            colors = segmentedColors(),
            label = { Text(stringResource(R.string.rules_filter_allow)) },
        )
    }
}

@Composable
private fun segmentedColors() = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primary,
    activeContentColor = MaterialTheme.colorScheme.onPrimary,
)

@Composable
private fun rulesHeader(rules: List<FilterRule>): String {
    val disabledCount = rules.count { rule -> !rule.enabled }
    val label = stringResource(R.string.rules_header)
    if (disabledCount == 0) return label

    return stringResource(
        R.string.rules_header_with_disabled,
        label,
        pluralStringResource(R.plurals.disabled_rules, disabledCount, disabledCount),
    )
}

@Composable
private fun ScreeningRoleCard(
    roleAvailable: Boolean,
    onActivate: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        ListItem(
            colors = flatListItemColors(),
            headlineContent = {
                Text(
                    stringResource(
                        if (roleAvailable) {
                            R.string.screening_role_inactive
                        } else {
                            R.string.screening_role_unavailable
                        },
                    ),
                )
            },
        )
        if (roleAvailable) {
            Button(
                onClick = onActivate,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(stringResource(R.string.screening_role_activate))
            }
        }
    }
}

@Composable
private fun ProtectionCard(
    protectionEnabled: Boolean,
    onProtectionChange: (Boolean) -> Unit,
) {
    ListItem(
        colors = flatListItemColors(),
        headlineContent = { Text(stringResource(R.string.protection_title)) },
        supportingContent = {
            Column {
                Text(
                    stringResource(
                        if (protectionEnabled) R.string.protection_active else R.string.protection_paused,
                    ),
                )
                if (!protectionEnabled) {
                    Text(stringResource(R.string.protection_paused_support))
                }
            }
        },
        trailingContent = {
            Switch(
                checked = protectionEnabled,
                onCheckedChange = onProtectionChange,
                colors = baseSwitchColors(),
            )
        },
    )
}

@Composable
private fun RuleCard(
    rule: FilterRule,
    protectionEnabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
) {
    val actionLabel = stringResource(
        if (rule.action == FilterAction.BLOCK) R.string.action_block_chip else R.string.action_allow_chip,
    )
    val supportingTemplate = stringResource(R.string.rule_action_and_description)
    val origin = RulePresentation.origin(rule.sourceId)
    val labelColor = if (protectionEnabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    }
    val supportColor = if (protectionEnabled) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    }
    val tint = filterRowTint(
        action = rule.action,
        errorContainer = MaterialTheme.colorScheme.errorContainer,
        successContainer = MaterialTheme.successColors.container,
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = tint.applied(),
    ) {
        ListItem(
            modifier = Modifier.clickable(role = Role.Button, onClick = onEdit),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            overlineContent = {
                Text(
                    text = stringResource(ruleTypeLabel(rule.kind)),
                    color = supportColor,
                )
            },
            headlineContent = {
                Text(
                    text = when (rule.kind) {
                        RuleKind.INTERNATIONAL -> stringResource(R.string.rule_international_title)
                        RuleKind.NOT_IN_CONTACTS -> stringResource(R.string.rule_not_in_contacts_title)
                        else -> rule.pattern
                    },
                    color = labelColor,
                )
            },
            supportingContent = {
                Column {
                    Text(
                        text = RulePresentation.supporting(actionLabel, rule.description, supportingTemplate),
                        style = MaterialTheme.typography.bodySmall,
                        color = supportColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (origin != null) {
                        Text(
                            text = stringResource(R.string.rule_source_label, origin),
                            style = MaterialTheme.typography.bodySmall,
                            color = supportColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            trailingContent = {
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = onEnabledChange,
                    colors = if (protectionEnabled) baseSwitchColors() else pausedRuleSwitchColors(),
                )
            },
        )
    }
}

@Composable
private fun EmptyRulesItem() {
    ListItem(
        colors = flatListItemColors(),
        headlineContent = { Text(stringResource(R.string.empty_rules_title)) },
        supportingContent = { Text(stringResource(R.string.empty_rules_body)) },
    )
}

private fun openDialer(context: Context) {
    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL)) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RuleSheet(
    isEditing: Boolean,
    kind: RuleKind,
    input: String,
    description: String,
    action: FilterAction,
    telemarketingModelAvailable: Boolean,
    internationalModelAvailable: Boolean,
    notInContactsModelAvailable: Boolean,
    onKindChange: (RuleKind) -> Unit,
    onInputChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onActionChange: (FilterAction) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onTelemarketingModel: () -> Unit,
    onInternationalModel: () -> Unit,
    onNotInContactsModel: () -> Unit,
) {
    val isValid = if (isEditing) {
        RuleDraftParser.isValidSingle(kind, input)
    } else {
        RuleDraftParser.isValid(kind, input)
    }
    var expanded by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(
                if (isEditing) R.string.edit_rule_title else R.string.new_rule_title,
            ),
            style = MaterialTheme.typography.titleLarge,
        )

        val showModels = !isEditing &&
            (telemarketingModelAvailable || internationalModelAvailable || notInContactsModelAvailable)
        if (showModels) {
            Text(
                text = stringResource(R.string.models_title),
                style = MaterialTheme.typography.titleSmall,
            )
            if (telemarketingModelAvailable) {
                RuleModelItem(
                    title = stringResource(R.string.default_rule_description),
                    onClick = onTelemarketingModel,
                )
            }
            if (internationalModelAvailable) {
                RuleModelItem(
                    title = stringResource(R.string.model_international_title),
                    onClick = onInternationalModel,
                )
            }
            if (notInContactsModelAvailable) {
                RuleModelItem(
                    title = stringResource(R.string.model_not_in_contacts_title),
                    support = stringResource(R.string.model_not_in_contacts_support),
                    onClick = onNotInContactsModel,
                )
            }
            HorizontalDivider()
            Text(
                text = stringResource(R.string.section_create_from_scratch),
                style = MaterialTheme.typography.titleSmall,
            )
        }

        if (isEditing) {
            Text(
                text = stringResource(R.string.builder_kind_edit_line, kindOptionLabel(kind)),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { open -> expanded = open },
            ) {
                OutlinedTextField(
                    value = kindOptionLabel(kind),
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text(stringResource(R.string.builder_kind_label)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    RULE_KIND_OPTIONS.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(kindOptionLabel(option)) },
                            onClick = {
                                onKindChange(option)
                                expanded = false
                            },
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(kindHelp(kind)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        when (kind) {
            RuleKind.DDD -> BuilderTextField(
                value = input,
                onValueChange = onInputChange,
                label = stringResource(R.string.field_ddd),
                placeholder = stringResource(R.string.builder_ddd_placeholder),
                keyboardType = KeyboardType.Phone,
                isValid = isValid,
                onSubmit = onSubmit,
            )
            RuleKind.PREFIX -> BuilderTextField(
                value = input,
                onValueChange = onInputChange,
                label = stringResource(R.string.field_prefix),
                placeholder = stringResource(R.string.builder_prefix_placeholder),
                keyboardType = KeyboardType.Number,
                isValid = isValid,
                onSubmit = onSubmit,
            )
            RuleKind.PATTERN -> BuilderTextField(
                value = input,
                onValueChange = onInputChange,
                label = stringResource(R.string.field_number),
                placeholder = stringResource(R.string.builder_pattern_placeholder),
                keyboardType = KeyboardType.Phone,
                supportingText = stringResource(R.string.builder_pattern_support),
                isValid = isValid,
                onSubmit = onSubmit,
            )
            RuleKind.INTERNATIONAL, RuleKind.NOT_IN_CONTACTS -> Unit
        }

        OutlinedTextField(
            value = description,
            onValueChange = { value -> onDescriptionChange(value.take(FilterRule.MAX_DESCRIPTION_LENGTH)) },
            label = { Text(stringResource(R.string.draft_description_label)) },
            placeholder = { Text(stringResource(R.string.draft_description_placeholder)) },
            supportingText = {
                Text(
                    stringResource(
                        R.string.draft_description_counter,
                        description.length,
                        FilterRule.MAX_DESCRIPTION_LENGTH,
                    ),
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = action == FilterAction.BLOCK,
                onClick = { onActionChange(FilterAction.BLOCK) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                label = { Text(stringResource(R.string.action_block)) },
            )
            SegmentedButton(
                selected = action == FilterAction.ALLOW,
                onClick = { onActionChange(FilterAction.ALLOW) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                label = { Text(stringResource(R.string.action_allow)) },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isEditing) {
                TextButton(
                    onClick = { confirmDelete = true },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.destructiveColors.color,
                    ),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.action_cancel))
            }
            Spacer(Modifier.width(8.dp))
            Button(onClick = onSubmit, enabled = isValid) {
                Text(stringResource(if (isEditing) R.string.action_save else R.string.add_rule))
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_rule_title)) },
            text = { Text(stringResource(R.string.delete_rule_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun RuleModelItem(
    title: String,
    support: String = stringResource(R.string.model_create_support),
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
        colors = flatListItemColors(),
        headlineContent = { Text(title) },
        supportingContent = { Text(support) },
        trailingContent = {
            Text(
                text = stringResource(R.string.model_restore),
                style = MaterialTheme.typography.labelLarge,
            )
        },
    )
}

@Composable
private fun BuilderTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType,
    supportingText: String? = null,
    isValid: Boolean,
    onSubmit: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        supportingText = supportingText?.let { text -> { Text(text) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { if (isValid) onSubmit() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun kindOptionLabel(kind: RuleKind): String = stringResource(
    when (kind) {
        RuleKind.DDD -> R.string.builder_kind_ddd
        RuleKind.PREFIX -> R.string.builder_kind_prefix
        RuleKind.INTERNATIONAL -> R.string.builder_kind_international
        RuleKind.NOT_IN_CONTACTS -> R.string.builder_kind_not_in_contacts
        RuleKind.PATTERN -> R.string.builder_kind_pattern
    },
)

@StringRes
private fun kindHelp(kind: RuleKind): Int = when (kind) {
    RuleKind.DDD -> R.string.builder_help_ddd
    RuleKind.PREFIX -> R.string.builder_help_prefix
    RuleKind.INTERNATIONAL -> R.string.builder_help_international
    RuleKind.NOT_IN_CONTACTS -> R.string.builder_help_not_in_contacts
    RuleKind.PATTERN -> R.string.builder_help_pattern
}

@StringRes
private fun ruleTypeLabel(kind: RuleKind): Int = when (kind) {
    RuleKind.DDD -> R.string.rule_type_ddd
    RuleKind.PREFIX -> R.string.rule_type_prefix
    RuleKind.INTERNATIONAL -> R.string.rule_type_international
    RuleKind.NOT_IN_CONTACTS -> R.string.rule_type_not_in_contacts
    RuleKind.PATTERN -> R.string.rule_type_pattern
}
