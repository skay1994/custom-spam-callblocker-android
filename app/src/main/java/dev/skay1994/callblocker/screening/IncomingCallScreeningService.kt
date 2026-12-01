package dev.skay1994.callblocker.screening

import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallScreeningService
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.data.AppSettings
import dev.skay1994.callblocker.data.BlockLog
import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.data.DataStoreBlockLog
import dev.skay1994.callblocker.data.DataStoreRuleStorage
import dev.skay1994.callblocker.data.DataStoreSettingsRepository
import dev.skay1994.callblocker.data.DefaultRuleRepository
import dev.skay1994.callblocker.data.DefaultRules
import dev.skay1994.callblocker.data.RuleRepository
import dev.skay1994.callblocker.data.SettingsRepository
import dev.skay1994.callblocker.domain.BlockFilterLabel
import dev.skay1994.callblocker.domain.PhoneNumberNormalizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Triagem de chamadas recebidas. Nunca acessa rede, nunca lança para o framework e sempre
 * responde em fail-open (permitir) em caso de exceção, timeout ou estado indisponível.
 */
class IncomingCallScreeningService : CallScreeningService() {

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(serviceJob + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val watchdogs = mutableSetOf<Runnable>()
    private val pendingResponses = mutableSetOf<SingleDelivery>()

    private val repository: RuleRepository by lazy {
        DefaultRuleRepository(
            storage = DataStoreRuleStorage(applicationContext),
            defaultRules = DefaultRules(getString(R.string.default_rule_description)),
        )
    }

    private val coordinator: ScreeningCoordinator by lazy {
        ScreeningCoordinator(snapshot = { repository.state.first() })
    }

    private val blockLog: BlockLog by lazy { DataStoreBlockLog(applicationContext) }

    private val settingsRepository: SettingsRepository by lazy {
        DataStoreSettingsRepository(applicationContext)
    }

    override fun onScreenCall(callDetails: Call.Details) {
        lateinit var watchdog: Runnable

        val delivery = SingleDelivery { outcome ->
            mainHandler.removeCallbacks(watchdog)
            synchronized(watchdogs) { watchdogs -= watchdog }
            runCatching { respondToCall(callDetails, responseFor(outcome)) }
        }

        watchdog = Runnable {
            synchronized(watchdogs) { watchdogs -= watchdog }
            respondTo(delivery, ScreeningOutcome.Allow)
        }

        // Saída/desconhecida respondem na hora, sem carregar regras nem tocar no DataStore.
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondTo(delivery, ScreeningOutcome.Allow)
            return
        }

        synchronized(watchdogs) { watchdogs += watchdog }
        mainHandler.postDelayed(watchdog, RESPONSE_DEADLINE_MS)
        synchronized(pendingResponses) { pendingResponses += delivery }

        val rawNumber = runCatching {
            NumberExtractor.fromHandle(
                schemeSpecificPart = callDetails.handle?.schemeSpecificPart,
                lastPathSegment = callDetails.handle?.lastPathSegment,
            )
        }.getOrNull()

        serviceScope.launch {
            val outcome = coordinator.decide(callDetails.callDirection, rawNumber)
            val delivered = respondTo(delivery, outcome)

            // Só registra/loga quando a resposta realmente venceu (watchdog pode ter vencido).
            if (delivered && outcome is ScreeningOutcome.Block) {
                handleBlock(rawNumber, outcome)
            }
        }
    }

    override fun onDestroy() {
        // Encerra a decisão em andamento e garante resposta a qualquer triagem pendente.
        serviceScope.cancel()
        runBlocking { withTimeoutOrNull(DESTROY_JOIN_MS) { serviceJob.join() } }

        val pending = synchronized(pendingResponses) {
            pendingResponses.toList().also { pendingResponses.clear() }
        }
        pending.forEach { delivery -> delivery.tryDeliver(ScreeningOutcome.Allow) }

        synchronized(watchdogs) {
            watchdogs.forEach { watchdog -> mainHandler.removeCallbacks(watchdog) }
            watchdogs.clear()
        }
        super.onDestroy()
    }

    private fun respondTo(delivery: SingleDelivery, outcome: ScreeningOutcome): Boolean {
        val delivered = delivery.tryDeliver(outcome)
        if (delivered) {
            synchronized(pendingResponses) { pendingResponses -= delivery }
        }
        return delivered
    }

    private fun handleBlock(rawNumber: String?, outcome: ScreeningOutcome.Block) {
        val number = PhoneNumberNormalizer.normalize(rawNumber.orEmpty()).e164Digits ?: return
        val entry = BlockLogEntry(
            number = number,
            pattern = outcome.rule.pattern,
            blockedAt = System.currentTimeMillis(),
            description = outcome.rule.description,
            kind = outcome.rule.kind,
        )
        val filterLabel = BlockFilterLabel.of(
            description = outcome.rule.description,
            pattern = outcome.rule.pattern,
            internationalLabel = getString(R.string.rule_international_title),
        )

        // Escopo de vida do processo: log/notificação sobrevivem ao onDestroy. A gravação é
        // best-effort (com timeout), fora do caminho crítico da resposta.
        logScope.launch {
            val settings = runCatching { settingsRepository.settings.first() }
                .getOrDefault(AppSettings())

            runCatching {
                withTimeout(LOG_TIMEOUT_MS) { blockLog.record(entry) }
            }

            runCatching {
                BlockNotifier.publish(
                    context = applicationContext,
                    entry = entry,
                    filterLabel = filterLabel,
                    enabled = settings.notifyBlockedCalls,
                )
            }
        }
    }

    private fun responseFor(outcome: ScreeningOutcome): CallResponse {
        val settings = ScreeningResponseSettings.forOutcome(outcome)
        return CallResponse.Builder()
            .setDisallowCall(settings.disallowCall)
            .setRejectCall(settings.rejectCall)
            .setSkipCallLog(settings.skipCallLog)
            .setSkipNotification(settings.skipNotification)
            .build()
    }

    private companion object {
        const val RESPONSE_DEADLINE_MS = 4_000L
        const val LOG_TIMEOUT_MS = 2_000L
        const val DESTROY_JOIN_MS = 1_000L

        val logScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
