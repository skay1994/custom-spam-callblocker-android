package dev.skay1994.callblocker.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleDraftParser
import dev.skay1994.callblocker.domain.RuleKind
import dev.skay1994.callblocker.domain.RulePatternCodec
import kotlinx.coroutines.launch

private const val EXPORT_FILE_NAME = "filtros-bloqueio.json"
private const val CONTENT_BOTTOM_PADDING = 96
private const val ITEMS_BEFORE_RULES = 2
private val IMPORT_MIME_TYPES = arrayOf("application/json", "text/plain")
private val RULE_KIND_OPTIONS = listOf(
    RuleKind.DDD,
    RuleKind.PREFIX,
    RuleKind.INTERNATIONAL,
    RuleKind.PATTERN,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallFilterRoute(viewModel: CallFilterViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportTo(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importFrom(uri)
    }

    val message = uiState.message
    LaunchedEffect(message?.id) {
        val current = message ?: return@LaunchedEffect
        viewModel.onMessageShown()
        snackbarScope.launch { snackbarHostState.showSnackbar(current.resolve(context)) }
    }

    LaunchedEffect(uiState.scrollToEndSignal) {
        if (uiState.scrollToEndSignal > 0 && uiState.rules.isNotEmpty()) {
            listState.animateScrollToItem(ITEMS_BEFORE_RULES + uiState.rules.size - 1)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text(stringResource(R.string.app_name)) })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = viewModel::openCreateSheet) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.new_rule_title),
                )
            }
        },
    ) { innerPadding ->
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
                item(key = "protection") {
                    ProtectionCard(
                        protectionEnabled = uiState.protectionEnabled,
                        onProtectionChange = viewModel::onProtectionChange,
                    )
                }

                item(key = "summary") {
                    Text(
                        text = rulesSummary(uiState.rules),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                if (uiState.rules.isEmpty()) {
                    item(key = "empty") { EmptyRulesItem() }
                } else {
                    items(uiState.rules, key = { rule -> rule.id }) { rule ->
                        RuleCard(
                            rule = rule,
                            onEnabledChange = { enabled -> viewModel.onRuleEnabledChange(rule.id, enabled) },
                            onRemove = { viewModel.onRuleRemove(rule.id) },
                            onEdit = { viewModel.openEditSheet(rule.id) },
                        )
                    }
                }

                item(key = "transfer") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { importLauncher.launch(IMPORT_MIME_TYPES) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.import_rules))
                        }
                        OutlinedButton(
                            onClick = { exportLauncher.launch(EXPORT_FILE_NAME) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(stringResource(R.string.export_rules))
                        }
                    }
                }

                item(key = "help") {
                    Text(
                        text = stringResource(R.string.help_wildcard),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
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
                onKindChange = viewModel::onDraftKindChange,
                onInputChange = viewModel::onDraftInputChange,
                onDescriptionChange = viewModel::onDraftDescriptionChange,
                onActionChange = viewModel::onDraftActionChange,
                onSubmit = viewModel::submitDraft,
                telemarketingModelAvailable = uiState.telemarketingModelAvailable,
                internationalModelAvailable = uiState.internationalModelAvailable,
                onTelemarketingModel = viewModel::addTelemarketingModel,
                onInternationalModel = viewModel::addInternationalModel,
            )
        }
    }
}

@Composable
private fun rulesSummary(rules: List<FilterRule>): String {
    val activeCount = rules.count { rule -> rule.enabled }
    return stringResource(
        R.string.rules_summary,
        pluralStringResource(R.plurals.rule_count, rules.size, rules.size),
        pluralStringResource(R.plurals.active_rule_count, activeCount, activeCount),
    )
}

@Composable
private fun ProtectionCard(
    protectionEnabled: Boolean,
    onProtectionChange: (Boolean) -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        ListItem(
            headlineContent = {
                Text(
                    stringResource(
                        if (protectionEnabled) R.string.protection_active else R.string.protection_paused,
                    ),
                )
            },
            supportingContent = { Text(stringResource(R.string.protection_support)) },
            trailingContent = {
                Switch(checked = protectionEnabled, onCheckedChange = onProtectionChange)
            },
        )
    }
}

@Composable
private fun RuleCard(
    rule: FilterRule,
    onEnabledChange: (Boolean) -> Unit,
    onRemove: () -> Unit,
    onEdit: () -> Unit,
) {
    val actionLabel = stringResource(
        if (rule.action == FilterAction.BLOCK) R.string.action_block_chip else R.string.action_allow_chip,
    )
    val supportingTemplate = stringResource(R.string.rule_action_and_description)
    val origin = RulePresentation.origin(rule.sourceId)

    val overline = when (rule.kind) {
        RuleKind.DDD -> stringResource(
            R.string.rule_kind_ddd,
            RulePatternCodec.toInput(rule.pattern, RuleKind.DDD),
        )
        RuleKind.PREFIX -> stringResource(
            R.string.rule_kind_prefix,
            RulePatternCodec.toInput(rule.pattern, RuleKind.PREFIX),
        )
        RuleKind.INTERNATIONAL, RuleKind.PATTERN -> null
    }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        ListItem(
            modifier = Modifier.clickable(onClick = onEdit),
            overlineContent = overline?.let { text -> { Text(text) } },
            headlineContent = {
                Text(
                    if (rule.kind == RuleKind.INTERNATIONAL) {
                        stringResource(R.string.rule_kind_international)
                    } else {
                        rule.pattern
                    },
                )
            },
            supportingContent = {
                Column {
                    Text(
                        text = RulePresentation.supporting(actionLabel, rule.description, supportingTemplate),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (origin != null) {
                        Text(
                            text = stringResource(R.string.rule_source_label, origin),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = rule.enabled, onCheckedChange = onEnabledChange)
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.remove_rule),
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun EmptyRulesItem() {
    ListItem(
        headlineContent = { Text(stringResource(R.string.empty_rules_title)) },
        supportingContent = { Text(stringResource(R.string.empty_rules_body)) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RuleSheet(
    isEditing: Boolean,
    kind: RuleKind,
    input: String,
    description: String,
    action: FilterAction,
    onKindChange: (RuleKind) -> Unit,
    onInputChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onActionChange: (FilterAction) -> Unit,
    onSubmit: () -> Unit,
    telemarketingModelAvailable: Boolean,
    internationalModelAvailable: Boolean,
    onTelemarketingModel: () -> Unit,
    onInternationalModel: () -> Unit,
) {
    val isValid = RuleDraftParser.isValid(kind, input)
    var expanded by remember { mutableStateOf(false) }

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

        if (!isEditing) {
            Text(
                text = stringResource(R.string.models_title),
                style = MaterialTheme.typography.titleSmall,
            )
            RuleModelItem(
                title = stringResource(R.string.default_rule_description),
                available = telemarketingModelAvailable,
                onClick = onTelemarketingModel,
            )
            RuleModelItem(
                title = stringResource(R.string.model_international_title),
                available = internationalModelAvailable,
                onClick = onInternationalModel,
            )
            HorizontalDivider()
            Text(
                text = stringResource(R.string.section_create_from_scratch),
                style = MaterialTheme.typography.titleSmall,
            )
        }

        if (isEditing) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.builder_kind_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = typeLabel(kind, input),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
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
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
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

        when (kind) {
            RuleKind.DDD -> BuilderTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = stringResource(R.string.builder_ddd_placeholder),
                keyboardType = KeyboardType.Ascii,
                isValid = isValid,
                onSubmit = onSubmit,
            )
            RuleKind.PREFIX -> BuilderTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = stringResource(R.string.builder_prefix_placeholder),
                keyboardType = KeyboardType.Number,
                isValid = isValid,
                onSubmit = onSubmit,
            )
            RuleKind.PATTERN -> BuilderTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = stringResource(R.string.builder_pattern_placeholder),
                keyboardType = KeyboardType.Ascii,
                isValid = isValid,
                onSubmit = onSubmit,
            )
            RuleKind.INTERNATIONAL -> Text(
                text = stringResource(R.string.builder_international_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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

        Button(
            onClick = onSubmit,
            enabled = isValid,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(if (isEditing) R.string.action_save else R.string.add_rule))
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun RuleModelItem(
    title: String,
    available: Boolean,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(enabled = available, role = Role.Button, onClick = onClick),
        colors = if (available) {
            ListItemDefaults.colors()
        } else {
            ListItemDefaults.colors(
                headlineColor = MaterialTheme.colorScheme.onSurfaceVariant,
                supportingColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        headlineContent = { Text(title) },
        supportingContent = { Text(stringResource(R.string.model_create_support)) },
        trailingContent = {
            Text(
                text = stringResource(
                    if (available) R.string.model_restore else R.string.model_exists,
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        },
    )
}

@Composable
private fun BuilderTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    isValid: Boolean,
    onSubmit: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder) },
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
        RuleKind.PATTERN -> R.string.builder_kind_pattern
    },
)

@Composable
private fun typeLabel(kind: RuleKind, input: String): String = when (kind) {
    RuleKind.DDD -> stringResource(R.string.rule_kind_ddd, input)
    RuleKind.PREFIX -> stringResource(R.string.rule_kind_prefix, input)
    RuleKind.INTERNATIONAL -> stringResource(R.string.rule_kind_international)
    RuleKind.PATTERN -> stringResource(R.string.builder_kind_pattern)
}
