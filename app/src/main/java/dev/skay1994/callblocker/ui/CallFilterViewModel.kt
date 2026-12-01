package dev.skay1994.callblocker.ui

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.data.JsonImportResult
import dev.skay1994.callblocker.data.PlainTextRuleParser
import dev.skay1994.callblocker.data.RuleRepository
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.WildcardPattern
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CallFilterViewModel(private val repository: RuleRepository) : ViewModel() {

    private val draftPattern = MutableStateFlow("")
    private val draftAction = MutableStateFlow(FilterAction.BLOCK)
    private val message = MutableStateFlow<UiMessage?>(null)
    private var lastMessageId = 0L

    val uiState: StateFlow<CallFilterUiState> = combine(
        repository.rules,
        repository.protectionEnabled,
        draftPattern,
        draftAction,
        message,
    ) { rules, protectionEnabled, pattern, action, currentMessage ->
        CallFilterUiState(
            protectionEnabled = protectionEnabled,
            rules = rules,
            draftPattern = pattern,
            draftAction = action,
            message = currentMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = CallFilterUiState(),
    )

    fun onDraftPatternChange(pattern: String) {
        draftPattern.value = pattern
    }

    fun onDraftActionChange(action: FilterAction) {
        draftAction.value = action
    }

    fun addDraftRule() {
        val pattern = draftPattern.value.trim()
        if (!WildcardPattern.isValid(pattern)) return

        draftPattern.value = ""
        val rule = FilterRule(
            id = UUID.randomUUID().toString(),
            pattern = pattern,
            action = draftAction.value,
        )
        viewModelScope.launch { repository.add(rule) }
    }

    fun onRuleEnabledChange(ruleId: String, enabled: Boolean) {
        viewModelScope.launch { repository.setEnabled(ruleId, enabled) }
    }

    fun onRuleRemove(ruleId: String) {
        viewModelScope.launch { repository.remove(ruleId) }
    }

    fun onProtectionChange(enabled: Boolean) {
        viewModelScope.launch { repository.setProtectionEnabled(enabled) }
    }

    suspend fun buildExportJson(): String? = runCatching { repository.exportJson() }.getOrNull()

    fun onExportFinished(success: Boolean) {
        postText(if (success) R.string.snackbar_export_done else R.string.snackbar_export_failed)
    }

    fun onImportUnreadable() {
        postText(R.string.snackbar_import_unreadable)
    }

    fun importContent(content: String) {
        viewModelScope.launch {
            if (content.trimStart().startsWith(JSON_OBJECT_PREFIX)) {
                importJson(content)
            } else {
                importPlainText(content)
            }
        }
    }

    fun onMessageShown() {
        message.value = null
    }

    private suspend fun importJson(content: String) {
        when (val result = repository.importJson(content)) {
            is JsonImportResult.Imported -> postQuantity(
                resId = R.plurals.imported_filters,
                quantity = result.ruleCount,
                result.ruleCount,
            )
            JsonImportResult.Invalid -> postText(R.string.snackbar_invalid_file)
        }
    }

    private suspend fun importPlainText(content: String) {
        val parsed = PlainTextRuleParser.parse(content)
        if (parsed.rules.isEmpty() && parsed.ignoredLines == 0) {
            postText(R.string.snackbar_invalid_file)
            return
        }

        repository.addAll(parsed.rules)
        postText(R.string.snackbar_text_import, parsed.rules.size, parsed.ignoredLines)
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

        private const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
        private const val JSON_OBJECT_PREFIX = "{"

        fun factory(repository: RuleRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { CallFilterViewModel(repository) }
        }
    }
}
