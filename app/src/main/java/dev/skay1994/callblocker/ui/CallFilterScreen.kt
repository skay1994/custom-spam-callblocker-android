package dev.skay1994.callblocker.ui

import android.content.Context
import android.net.Uri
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import dev.skay1994.callblocker.domain.WildcardPattern
import dev.skay1994.callblocker.ui.theme.BloqueioPessoalTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val EXPORT_FILE_NAME = "filtros-bloqueio.json"
private val IMPORT_MIME_TYPES = arrayOf("application/json", "text/plain")

@Composable
fun CallFilterRoute(viewModel: CallFilterViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val json = viewModel.buildExportJson()
            val written = json != null && writeText(context, uri, json)
            viewModel.onExportFinished(written)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val content = readText(context, uri)
            if (content == null) viewModel.onImportUnreadable() else viewModel.importContent(content)
        }
    }

    val message = uiState.message
    LaunchedEffect(message?.id) {
        val current = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(current.resolve(context))
        viewModel.onMessageShown()
    }

    CallFilterContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onProtectionChange = viewModel::onProtectionChange,
        onDraftPatternChange = viewModel::onDraftPatternChange,
        onDraftActionChange = viewModel::onDraftActionChange,
        onAddRule = viewModel::addDraftRule,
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
    onDraftPatternChange: (String) -> Unit,
    onDraftActionChange: (FilterAction) -> Unit,
    onAddRule: () -> Unit,
    onRuleEnabledChange: (String, Boolean) -> Unit,
    onRuleRemove: (String) -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit,
) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .padding(horizontal = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 20.dp, bottom = 16.dp),
            )

            ProtectionCard(
                protectionEnabled = uiState.protectionEnabled,
                onProtectionChange = onProtectionChange,
            )

            Text(
                text = stringResource(R.string.protection_support),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp, bottom = 14.dp),
            )

            Text(
                text = rulesSummary(uiState.rules),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 10.dp),
            ) {
                if (uiState.rules.isEmpty()) {
                    item { EmptyRulesCard() }
                } else {
                    items(uiState.rules, key = { rule -> rule.id }) { rule ->
                        RuleCard(
                            rule = rule,
                            onEnabledChange = { enabled -> onRuleEnabledChange(rule.id, enabled) },
                            onRemove = { onRuleRemove(rule.id) },
                        )
                    }
                }
            }

            NewRuleEditor(
                pattern = uiState.draftPattern,
                action = uiState.draftAction,
                onPatternChange = onDraftPatternChange,
                onActionChange = onDraftActionChange,
                onAdd = onAddRule,
            )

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

            Text(
                text = stringResource(R.string.help_wildcard),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp),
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
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.pattern,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                )
                if (rule.label != null) {
                    Text(
                        text = rule.label,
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

@Composable
private fun NewRuleEditor(
    pattern: String,
    action: FilterAction,
    onPatternChange: (String) -> Unit,
    onActionChange: (FilterAction) -> Unit,
    onAdd: () -> Unit,
) {
    val isValid = WildcardPattern.isValid(pattern.trim())

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.new_rule_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = pattern,
            onValueChange = onPatternChange,
            placeholder = { Text(stringResource(R.string.new_rule_placeholder)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { if (isValid) onAdd() }),
            modifier = Modifier.fillMaxWidth(),
        )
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

private suspend fun writeText(context: Context, uri: Uri, content: String): Boolean =
    withContext(Dispatchers.IO) {
        val stream = runCatching { context.contentResolver.openOutputStream(uri) }.getOrNull()
            ?: return@withContext false
        runCatching { stream.use { output -> output.write(content.toByteArray()) } }.isSuccess
    }

private suspend fun readText(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        val stream = runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()
            ?: return@withContext null
        runCatching { stream.use { input -> input.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
    }

@Preview(showBackground = true, heightDp = 900)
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
                        label = "Telemarketing (prefixo 0303)",
                    ),
                    FilterRule(
                        id = "2",
                        pattern = "3198333*",
                        action = FilterAction.ALLOW,
                    ),
                ),
                draftPattern = "3199",
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onProtectionChange = {},
            onDraftPatternChange = {},
            onDraftActionChange = {},
            onAddRule = {},
            onRuleEnabledChange = { _, _ -> },
            onRuleRemove = {},
            onImport = {},
            onExport = {},
        )
    }
}
