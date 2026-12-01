package dev.skay1994.callblocker.ui

import android.net.Uri
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.data.DefaultFilters
import dev.skay1994.callblocker.data.DocumentContent
import dev.skay1994.callblocker.data.DocumentIO
import dev.skay1994.callblocker.data.JsonImportResult
import dev.skay1994.callblocker.data.RuleAddResult
import dev.skay1994.callblocker.data.RuleRepository
import dev.skay1994.callblocker.data.RuleStoreState
import dev.skay1994.callblocker.domain.FilterAction
import dev.skay1994.callblocker.domain.FilterRule
import dev.skay1994.callblocker.domain.RuleKind
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallFilterViewModelTest {

    private class FakeRuleRepository(
        initialState: RuleStoreState = RuleStoreState(
            rules = DefaultFilters.create(),
            protectionEnabled = true,
        ),
    ) : RuleRepository {

        private val stateFlow = MutableStateFlow(initialState)

        override val state: Flow<RuleStoreState> = stateFlow

        var importedJson: String? = null
        var addedRules: List<FilterRule>? = null
        var importResult: JsonImportResult = JsonImportResult.Imported(1, 0, 0)
        var addResult: RuleAddResult = RuleAddResult(added = 1, duplicates = 0)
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

        override suspend fun remove(ruleId: String) {
            failure?.let { throw it }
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

        override suspend fun exportJson(): String = "{}"

        override suspend fun importJson(json: String): JsonImportResult {
            failure?.let { throw it }
            importedJson = json
            return importResult
        }
    }

    private class FakeDocumentIO(
        private val content: DocumentContent = DocumentContent.Unreadable,
    ) : DocumentIO {
        override suspend fun read(uri: Uri): DocumentContent = content
        override suspend fun write(uri: Uri, content: String): Boolean = true
    }

    private fun viewModel(
        repository: RuleRepository = FakeRuleRepository(),
        documents: DocumentIO = FakeDocumentIO(),
    ): CallFilterViewModel = CallFilterViewModel(
        repository = repository,
        documents = documents,
        scope = CoroutineScope(Dispatchers.Unconfined),
    )

    @Test
    fun `ddds from the builder become one rule each`() {
        val repository = FakeRuleRepository()
        repository.addResult = RuleAddResult(added = 2, duplicates = 0)
        val viewModel = viewModel(repository)

        viewModel.onDraftKindChange(RuleKind.DDD)
        viewModel.onDraftInputChange("11, 21")
        viewModel.addDraftRules()

        val added = repository.addedRules.orEmpty()
        assertEquals(listOf("11*", "21*"), added.map { it.pattern })
        assertTrue(added.all { rule -> rule.kind == RuleKind.DDD && rule.action == FilterAction.BLOCK })
        assertEquals("", viewModel.uiState.value.draftInput)

        val message = viewModel.uiState.value.message as UiMessage.Quantity
        assertEquals(R.plurals.added_filters, message.textResId)
        assertEquals(2, message.quantity)
    }

    @Test
    fun `international builder adds a rule without pattern`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.onDraftKindChange(RuleKind.INTERNATIONAL)
        viewModel.addDraftRules()

        val added = repository.addedRules.orEmpty()
        assertEquals(1, added.size)
        assertEquals("", added.single().pattern)
        assertEquals(RuleKind.INTERNATIONAL, added.single().kind)
    }

    @Test
    fun `builder uses the selected action`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.onDraftInputChange("0303")
        viewModel.onDraftKindChange(RuleKind.PREFIX)
        viewModel.onDraftActionChange(FilterAction.ALLOW)
        viewModel.addDraftRules()

        assertEquals(FilterAction.ALLOW, repository.addedRules?.single()?.action)
        assertEquals(RuleKind.PREFIX, repository.addedRules?.single()?.kind)
    }

    @Test
    fun `invalid builder input adds nothing`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.onDraftInputChange("1")
        viewModel.addDraftRules()

        assertNull(repository.addedRules)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `duplicate builder input keeps the draft and reports it`() {
        val repository = FakeRuleRepository()
        repository.addResult = RuleAddResult(added = 0, duplicates = 1)
        val viewModel = viewModel(repository)

        viewModel.onDraftInputChange("11")
        viewModel.addDraftRules()

        assertEquals("11", viewModel.uiState.value.draftInput)
        assertEquals(
            R.string.snackbar_duplicate_rule,
            (viewModel.uiState.value.message as UiMessage.Text).textResId,
        )
    }

    @Test
    fun `accepted builder input is cleared after success`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.onDraftInputChange("11")
        viewModel.addDraftRules()

        assertEquals("", viewModel.uiState.value.draftInput)
        val message = viewModel.uiState.value.message as UiMessage.Quantity
        assertEquals(1, message.quantity)
    }

    @Test
    fun `json document is routed to importJson`() {
        val repository = FakeRuleRepository()
        repository.importResult = JsonImportResult.Imported(ruleCount = 3, discardedRules = 0, duplicateRules = 0)
        val viewModel = viewModel(repository)

        viewModel.importContent("""{"version":1,"protectionEnabled":true,"filters":[]}""")

        assertNotNull(repository.importedJson)
        assertNull(repository.addedRules)
        val message = viewModel.uiState.value.message
        assertEquals(3, (message as UiMessage.Quantity).quantity)
        assertEquals(R.plurals.imported_filters, message.textResId)
    }

    @Test
    fun `array document is routed to importJson`() {
        val repository = FakeRuleRepository()
        val viewModel = viewModel(repository)

        viewModel.importContent("""[{"id":"a","pattern":"11*","action":"BLOCK"}]""")

        assertNotNull(repository.importedJson)
        assertNull(repository.addedRules)
    }

    @Test
    fun `plain text is routed to addAll and reports additions`() {
        val repository = FakeRuleRepository()
        repository.addResult = RuleAddResult(added = 2, duplicates = 1)
        val viewModel = viewModel(repository)

        viewModel.importContent("# lista\n0303*\n3199*\n31a\n")

        assertEquals(listOf("0303*", "3199*"), repository.addedRules?.map { it.pattern })
        assertNull(repository.importedJson)
        val message = viewModel.uiState.value.message as UiMessage.Text
        assertEquals(R.string.snackbar_text_import, message.textResId)
        assertEquals(listOf<Any>(2, 1, 1), message.args)
    }

    @Test
    fun `invalid json reports an invalid file and keeps the rules`() {
        val repository = FakeRuleRepository()
        repository.importResult = JsonImportResult.Invalid
        val viewModel = viewModel(repository)

        viewModel.importContent("{ não é json }")

        assertEquals(R.string.snackbar_invalid_file, (viewModel.uiState.value.message as UiMessage.Text).textResId)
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
        repository.importResult = JsonImportResult.UnsupportedVersion
        val viewModel = viewModel(repository)

        viewModel.importContent("""{"version":99,"filters":[]}""")

        assertEquals(
            R.string.snackbar_unsupported_version,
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
            RuleStoreState(rules = DefaultFilters.create(), protectionEnabled = true, storageCorrupted = true),
        )

        val viewModel = viewModel(repository)

        val message = viewModel.uiState.value.message
        assertNotNull(message)
        assertEquals(R.string.snackbar_storage_corrupted, (message as UiMessage.Text).textResId)
    }
}
