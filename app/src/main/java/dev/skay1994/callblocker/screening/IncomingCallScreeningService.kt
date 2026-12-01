package dev.skay1994.callblocker.screening

import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallScreeningService
import dev.skay1994.callblocker.R
import dev.skay1994.callblocker.data.BlockLog
import dev.skay1994.callblocker.data.BlockLogEntry
import dev.skay1994.callblocker.data.DataStoreBlockLog
import dev.skay1994.callblocker.data.DataStoreRuleStorage
import dev.skay1994.callblocker.data.DefaultRuleRepository
import dev.skay1994.callblocker.data.DefaultRules
import dev.skay1994.callblocker.data.RuleRepository
import dev.skay1994.callblocker.domain.PhoneNumberNormalizer
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * Triagem de chamadas recebidas. Nunca acessa rede, nunca lança para o framework e sempre
 * responde em fail-open (permitir) em caso de exceção, timeout ou estado indisponível.
 */
class IncomingCallScreeningService : CallScreeningService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val repository: RuleRepository by lazy {
        DefaultRuleRepository(
            storage = DataStoreRuleStorage(applicationContext),
            defaultRules = DefaultRules(getString(R.string.default_rule_description)),
        )
    }

    private val blockLog: BlockLog by lazy { DataStoreBlockLog(applicationContext) }

    override fun onScreenCall(callDetails: Call.Details) {
        val responded = AtomicBoolean(false)
        val respond: (ScreeningOutcome) -> Unit = { outcome ->
            if (responded.compareAndSet(false, true)) {
                runCatching { respondToCall(callDetails, responseFor(outcome)) }
            }
        }

        val watchdog = Runnable { respond(ScreeningOutcome.Allow) }
        mainHandler.postDelayed(watchdog, RESPONSE_DEADLINE_MS)

        val rawNumber = runCatching {
            NumberExtractor.fromHandle(
                schemeSpecificPart = callDetails.handle?.schemeSpecificPart,
                lastPathSegment = callDetails.handle?.lastPathSegment,
            )
        }.getOrNull()

        serviceScope.launch {
            val outcome = runCatching {
                withTimeout(STATE_TIMEOUT_MS) {
                    planCall(callDetails.callDirection, rawNumber)
                }
            }.getOrDefault(ScreeningOutcome.Allow)

            respond(outcome)
            mainHandler.removeCallbacks(watchdog)

            if (outcome is ScreeningOutcome.Block) {
                logBlock(rawNumber, outcome)
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private suspend fun planCall(direction: Int, rawNumber: String?): ScreeningOutcome {
        val snapshot = repository.state.first()
        return ScreeningRequest.plan(direction, rawNumber, snapshot)
    }

    private fun logBlock(rawNumber: String?, outcome: ScreeningOutcome.Block) {
        val number = PhoneNumberNormalizer.normalize(rawNumber.orEmpty()).e164Digits ?: return

        serviceScope.launch {
            runCatching {
                blockLog.record(
                    BlockLogEntry(
                        number = number,
                        pattern = outcome.rule.pattern,
                        blockedAt = System.currentTimeMillis(),
                    ),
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
        const val STATE_TIMEOUT_MS = 2_000L
        const val RESPONSE_DEADLINE_MS = 4_000L
    }
}
