package dev.skay1994.callblocker.ui

import android.net.Uri
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.data.DocumentContent
import dev.skay1994.callblocker.data.DocumentIO
import dev.skay1994.callblocker.data.JsonImportResult
import dev.skay1994.callblocker.data.PlainTextRuleParser
import dev.skay1994.callblocker.data.RuleRepository
import dev.skay1994.callblocker.data.RuleStoreState
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleDraftParser
import dev.skay1994.callblocker.domain.RuleKind
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CallFilterViewModel(
    private val repository: RuleRepository,
    private val documents: DocumentIO,
    scope: CoroutineScope? = null,
) : ViewModel() {

    private val coroutineScope: CoroutineScope = scope ?: viewModelScope

    private val draftKind = MutableStateFlow(RuleKind.DDD)
    private val draftInput = MutableStateFlow("")
    private val draftAction = MutableStateFlow(FilterAction.BLOCK)
    private val message = MutableStateFlow<UiMessage?>(null)
    private var lastMessageId = 0L

    private val ruleState: StateFlow<RuleStoreState> = repository.state.stateIn(
        scope = coroutineScope,
        started = SharingStarted.Eagerly,
        initialValue = RuleStoreState(),
    )

    val uiState: StateFlow<CallFilterUiState> = combine(
        ruleState,
        draftKind,
        draftInput,
        draftAction,
        message,
    ) { state, kind, input, action, currentMessage ->
        CallFilterUiState(
            protectionEnabled = state.protectionEnabled,
            rules = state.rules,
            draftKind = kind,
            draftInput = input,
            draftAction = action,
            message = currentMessage,
        )
    }.stateIn(
        scope = coroutineScope,
        started = SharingStarted.Eagerly,
        initialValue = CallFilterUiState(),
    )

    init {
        coroutineScope.launch {
            ruleState.map { state -> state.storageCorrupted }
                .distinctUntilChanged()
                .collect { corrupted ->
                    if (corrupted) postText(R.string.snackbar_storage_corrupted)
                }
        }
    }

    fun onDraftKindChange(kind: RuleKind) {
        draftKind.value = kind
    }

    fun onDraftInputChange(input: String) {
        draftInput.value = input
    }

    fun onDraftActionChange(action: FilterAction) {
        draftAction.value = action
    }

    fun addDraftRules() {
        val kind = draftKind.value
        val patterns = RuleDraftParser.parse(kind, draftInput.value) ?: return
        val action = draftAction.value

        coroutineScope.launch {
            runCatching {
                repository.addAll(
                    patterns.map { pattern ->
                        FilterRule(
                            id = UUID.randomUUID().toString(),
                            pattern = pattern,
                            action = action,
                            kind = kind,
                        )
                    },
                )
            }.onSuccess { result ->
                if (result.added > 0) {
                    draftInput.value = ""
                    postQuantity(R.plurals.added_filters, result.added, result.added)
                } else {
                    postText(R.string.snackbar_duplicate_rule)
                }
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

    private suspend fun handleImport(content: String) {
        if (looksLikeJson(content)) {
            importJsonDocument(content)
        } else {
            importPlainText(content)
        }
    }

    private fun looksLikeJson(content: String): Boolean {
        val trimmed = content.removePrefix(BYTE_ORDER_MARK).trimStart()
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
        }
    }

    private suspend fun importPlainText(content: String) {
        val parsed = PlainTextRuleParser.parse(content)
        if (parsed.rules.isEmpty()) {
            postText(R.string.snackbar_invalid_file)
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
        private const val BYTE_ORDER_MARK = "\uFEFF"

        fun factory(repository: RuleRepository, documents: DocumentIO): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { CallFilterViewModel(repository, documents) }
            }
    }
}
