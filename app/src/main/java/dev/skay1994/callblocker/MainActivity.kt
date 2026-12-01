package dev.skay1994.callblocker

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.skay1994.callblocker.data.BlockLog
import dev.skay1994.callblocker.data.ContentResolverDocumentIO
import dev.skay1994.callblocker.data.DataStoreBlockLog
import dev.skay1994.callblocker.data.DataStoreRuleStorage
import dev.skay1994.callblocker.data.DataStoreSettingsRepository
import dev.skay1994.callblocker.data.DefaultRuleRepository
import dev.skay1994.callblocker.data.DefaultRules
import dev.skay1994.callblocker.data.DocumentIO
import dev.skay1994.callblocker.data.RuleRepository
import dev.skay1994.callblocker.data.SettingsRepository
import dev.skay1994.callblocker.screening.AndroidScreeningRole
import dev.skay1994.callblocker.screening.ScreeningRoleChecker
import dev.skay1994.callblocker.ui.CallFilterRoute
import dev.skay1994.callblocker.ui.CallFilterViewModel
import dev.skay1994.callblocker.ui.theme.BloqueioPessoalTheme

class MainActivity : ComponentActivity() {

    private val defaultRules: DefaultRules by lazy {
        DefaultRules(getString(R.string.default_rule_description))
    }
    private val repository: RuleRepository by lazy {
        DefaultRuleRepository(
            storage = DataStoreRuleStorage(applicationContext),
            defaultRules = defaultRules,
        )
    }
    private val documents: DocumentIO by lazy {
        ContentResolverDocumentIO(applicationContext)
    }
    private val screeningRole: ScreeningRoleChecker by lazy {
        AndroidScreeningRole(applicationContext)
    }
    private val blockLog: BlockLog by lazy {
        DataStoreBlockLog(applicationContext)
    }
    private val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: CallFilterViewModel = viewModel(
                factory = CallFilterViewModel.factory(
                    repository = repository,
                    documents = documents,
                    defaultRules = defaultRules,
                    screeningRole = screeningRole,
                    blockLog = blockLog,
                    settingsRepository = settingsRepository,
                    dynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    permitDescription = getString(R.string.permit_from_log_description),
                    notInContactsDescription = getString(R.string.model_not_in_contacts_title),
                ),
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            BloqueioPessoalTheme(
                dynamicColor = uiState.settingsLoaded && uiState.useSystemColor,
                accent = uiState.accentColor,
            ) {
                CallFilterRoute(viewModel = viewModel, uiState = uiState)
            }
        }
    }
}
