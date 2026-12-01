package dev.skay1994.callblocker.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleDraftParser
import dev.skay1994.callblocker.domain.RuleKind
import dev.skay1994.callblocker.ui.theme.BloqueioPessoalTheme
import kotlinx.coroutines.launch

private const val EXPORT_FILE_NAME = "filtros-bloqueio.json"
private val IMPORT_MIME_TYPES = arrayOf("application/json", "text/plain")
private val RULE_KIND_OPTIONS = listOf(
    RuleKind.DDD,
    RuleKind.PREFIX,
    RuleKind.INTERNATIONAL,
    RuleKind.PATTERN,
)

@Composable
fun CallFilterRoute(viewModel: CallFilterViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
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

    CallFilterContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onProtectionChange = viewModel::onProtectionChange,
        onDraftKindChange = viewModel::onDraftKindChange,
        onDraftInputChange = viewModel::onDraftInputChange,
        onDraftActionChange = viewModel::onDraftActionChange,
        onAddRules = viewModel::addDraftRules,
        onRuleEnabledChange = viewModel::onRuleEnabledChange,
        onRuleRemove = viewModel::onRuleRemove,
        onImport = { importLauncher.launch(IMPORT_MIME_TYPES) },
        onExport = { exportLauncher.launch(EXPORT_FILE_NAME) },
    )
}

@Composable
fun CallFilterContent(
    uiState: CallFilterUiState,
    snackbarHostState: SnackbarHostState,
    onProtectionChange: (Boolean) -> Unit,
    onDraftKindChange: (RuleKind) -> Unit,
    onDraftInputChange: (String) -> Unit,
    onDraftActionChange: (FilterAction) -> Unit,
    onAddRules: () -> Unit,
    onRuleEnabledChange: (String, Boolean) -> Unit,
    onRuleRemove: (String) -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit,
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "header") {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            item(key = "protection") {
                ProtectionCard(
                    protectionEnabled = uiState.protectionEnabled,
                    onProtectionChange = onProtectionChange,
                )
            }

            item(key = "support") {
                Text(
                    text = stringResource(R.string.protection_support),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "summary") {
                Text(
                    text = rulesSummary(uiState.rules),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (uiState.rules.isEmpty()) {
                item(key = "empty") { EmptyRulesCard() }
            } else {
                items(uiState.rules, key = { rule -> rule.id }) { rule ->
                    RuleCard(
                        rule = rule,
                        onEnabledChange = { enabled -> onRuleEnabledChange(rule.id, enabled) },
                        onRemove = { onRuleRemove(rule.id) },
                    )
                }
            }

            item(key = "builder") {
                RuleBuilder(
                    kind = uiState.draftKind,
                    input = uiState.draftInput,
                    action = uiState.draftAction,
                    onKindChange = onDraftKindChange,
                    onInputChange = onDraftInputChange,
                    onActionChange = onDraftActionChange,
                    onAdd = onAddRules,
                )
            }

            item(key = "transfer") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onImport) {
                        Text(stringResource(R.string.import_rules))
                    }
                    TextButton(onClick = onExport) {
                        Text(stringResource(R.string.export_rules))
                    }
                }
            }

            item(key = "help") {
                Text(
                    text = stringResource(R.string.help_wildcard),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (protectionEnabled) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    if (protectionEnabled) R.string.protection_active else R.string.protection_paused,
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (protectionEnabled) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = protectionEnabled,
                onCheckedChange = onProtectionChange,
                modifier = Modifier.scale(1.3f),
            )
        }
    }
}

@Composable
private fun RuleCard(
    rule: FilterRule,
    onEnabledChange: (Boolean) -> Unit,
    onRemove: () -> Unit,
) {
    val description = ruleDescription(rule)

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (rule.pattern.isEmpty()) {
                        stringResource(R.string.rule_kind_international)
                    } else {
                        rule.pattern
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = if (rule.pattern.isEmpty()) null else FontFamily.Monospace,
                )
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            ActionBadge(action = rule.action)
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = rule.enabled,
                onCheckedChange = onEnabledChange,
            )
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.remove_rule),
                )
            }
        }
    }
}

@Composable
private fun ruleDescription(rule: FilterRule): String? = when (rule.kind) {
    RuleKind.DDD -> stringResource(R.string.rule_kind_ddd, rule.pattern.removeSuffix("*"))
    RuleKind.PREFIX -> stringResource(R.string.rule_kind_prefix, rule.pattern.removeSuffix("*"))
    RuleKind.INTERNATIONAL -> null
    RuleKind.PATTERN -> rule.label ?: rule.sourceId?.let { source ->
        stringResource(R.string.rule_source_label, source)
    }
}

@Composable
private fun ActionBadge(action: FilterAction) {
    val isBlock = action == FilterAction.BLOCK
    Surface(
        color = if (isBlock) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        contentColor = if (isBlock) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
        shape = RoundedCornerShape(percent = 50),
    ) {
        Text(
            text = stringResource(
                if (isBlock) R.string.action_block_chip else R.string.action_allow_chip,
            ),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun EmptyRulesCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.empty_rules_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.empty_rules_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RuleBuilder(
    kind: RuleKind,
    input: String,
    action: FilterAction,
    onKindChange: (RuleKind) -> Unit,
    onInputChange: (String) -> Unit,
    onActionChange: (FilterAction) -> Unit,
    onAdd: () -> Unit,
) {
    val isValid = RuleDraftParser.isValid(kind, input)
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.new_rule_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { open -> expanded = open },
        ) {
            OutlinedTextField(
                value = kindLabel(kind),
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                label = { Text(stringResource(R.string.builder_kind_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                shape = RoundedCornerShape(12.dp),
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
                        text = { Text(kindLabel(option)) },
                        onClick = {
                            onKindChange(option)
                            expanded = false
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when (kind) {
            RuleKind.DDD -> BuilderTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = stringResource(R.string.builder_ddd_placeholder),
                keyboardType = KeyboardType.Ascii,
                onDone = onAdd,
            )
            RuleKind.PREFIX -> BuilderTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = stringResource(R.string.builder_prefix_placeholder),
                keyboardType = KeyboardType.Number,
                onDone = onAdd,
            )
            RuleKind.PATTERN -> BuilderTextField(
                value = input,
                onValueChange = onInputChange,
                placeholder = stringResource(R.string.builder_pattern_placeholder),
                keyboardType = KeyboardType.Ascii,
                onDone = onAdd,
            )
            RuleKind.INTERNATIONAL -> Text(
                text = stringResource(R.string.builder_international_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = action == FilterAction.BLOCK,
                onClick = { onActionChange(FilterAction.BLOCK) },
                label = { Text(stringResource(R.string.action_block)) },
            )
            Spacer(Modifier.width(8.dp))
            FilterChip(
                selected = action == FilterAction.ALLOW,
                onClick = { onActionChange(FilterAction.ALLOW) },
                label = { Text(stringResource(R.string.action_allow)) },
            )
            Spacer(Modifier.weight(1f))
            Button(onClick = onAdd, enabled = isValid) {
                Text(stringResource(R.string.add_rule))
            }
        }
    }
}

@Composable
private fun BuilderTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    onDone: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun kindLabel(kind: RuleKind): String = stringResource(
    when (kind) {
        RuleKind.DDD -> R.string.builder_kind_ddd
        RuleKind.PREFIX -> R.string.builder_kind_prefix
        RuleKind.INTERNATIONAL -> R.string.builder_kind_international
        RuleKind.PATTERN -> R.string.builder_kind_pattern
    },
)

@Preview(showBackground = true, heightDp = 1000)
@Composable
private fun CallFilterContentPreview() {
    BloqueioPessoalTheme {
        CallFilterContent(
            uiState = CallFilterUiState(
                protectionEnabled = true,
                rules = listOf(
                    FilterRule(
                        id = "1",
                        pattern = "0303*",
                        action = FilterAction.BLOCK,
                        kind = RuleKind.PREFIX,
                    ),
                    FilterRule(
                        id = "2",
                        pattern = "",
                        action = FilterAction.BLOCK,
                        kind = RuleKind.INTERNATIONAL,
                    ),
                    FilterRule(
                        id = "3",
                        pattern = "11*",
                        action = FilterAction.ALLOW,
                        kind = RuleKind.DDD,
                    ),
                ),
                draftKind = RuleKind.DDD,
                draftInput = "11, 21",
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onProtectionChange = {},
            onDraftKindChange = {},
            onDraftInputChange = {},
            onDraftActionChange = {},
            onAddRules = {},
            onRuleEnabledChange = { _, _ -> },
            onRuleRemove = {},
            onImport = {},
            onExport = {},
        )
    }
}
