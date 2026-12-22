package com.example.core.payments

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.data.local.AppPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ParsedPaymentSms(
    val provider: String,
    val sender: String,
    val trxId: String,
    val amountBdt: Double,
    val timestampMs: Long
)

object PaymentSmsParser {
    private val TRX_REGEX = Regex(
        """(?:TrxID|TxnID|TxID|Transaction\s*ID|Ref|Trx\s*No)[:\s#-]*([A-Z0-9]{6,18})""",
        RegexOption.IGNORE_CASE
    )
    private val AMOUNT_REGEX = Regex(
        """(?:Tk|BDT|৳)\.?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    fun parse(senderRaw: String, bodyRaw: String, timestampMs: Long): ParsedPaymentSms? {
        val sender = senderRaw.trim()
        val body = bodyRaw.trim()
        val lowerSender = sender.lowercase()
        val lowerBody = body.lowercase()

        val provider = when {
            lowerSender.contains("bkash") || sender.contains("16247") -> "BKASH"
            lowerSender.contains("nagad") || sender.contains("16167") -> "NAGAD"
            lowerSender.contains("rocket") || lowerSender.contains("dbbl") || sender.contains("16216") -> "ROCKET"
            lowerSender.contains("upay") || sender.contains("16268") -> "UPAY"
            lowerSender.contains("cellfin") || lowerSender.contains("islami") || lowerBody.contains("cellfin") -> "CELLFIN"
            else -> return null
        }

        val looksReceived = lowerBody.contains("received") ||
            lowerBody.contains("credited") ||
            lowerBody.contains("cash in") ||
            lowerBody.contains("deposit") ||
            lowerBody.contains("send money") ||
            lowerBody.contains("transfer") ||
            lowerBody.contains("প্রাপ্ত")
        if (!looksReceived) return null

        val trxId = TRX_REGEX.find(body)?.groupValues?.getOrNull(1)?.uppercase() ?: return null
        val amountStr = AMOUNT_REGEX.find(body)?.groupValues?.getOrNull(1)?.replace(",", "") ?: return null
        val amount = amountStr.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null

        return ParsedPaymentSms(
            provider = provider,
            sender = sender,
            trxId = trxId,
            amountBdt = amount,
            timestampMs = timestampMs
        )
    }
}

/**
 * Admin-device-only payment SMS collector.
 * Strictly checks that the logged-in user opted in via Admin Panel AND has a valid Admin/SuperAdmin bearer token.
 * Regular user devices never enable or request SMS permissions.
 */
class SmsPaymentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val grouped = messages.groupBy { it.displayOriginatingAddress.orEmpty() }
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val prefs = AppPreferencesRepository(context.applicationContext).preferencesFlow.first()
                if (!prefs.adminSmsSyncEnabled) return@launch
                val token = prefs.authToken.orEmpty()
                val role = prefs.savedRole.orEmpty().uppercase()
                if (token.isBlank() || (role != "ADMIN" && role != "SUPER_ADMIN")) return@launch

                grouped.forEach { (sender, parts) ->
                    val body = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
                    val ts = parts.maxOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
                    val parsed = PaymentSmsParser.parse(sender, body, ts) ?: return@forEach
                    postToWorker(token, parsed)
                }
            } catch (_: Throwable) {
                // Silent fail so broadcast receiver never crashes
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postToWorker(token: String, parsed: ParsedPaymentSms) {
        val url = URL("https://250660.fleearnworkspace.workers.dev/api/v1/admin/sms-payment/ingest")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 10_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $token")
        }
        val payload = JSONObject().apply {
            put("provider", parsed.provider)
            put("sender", parsed.sender)
            put("trxId", parsed.trxId)
            put("amountBdt", parsed.amountBdt)
            put("rawTimestampMs", parsed.timestampMs)
        }
        conn.outputStream.use { out ->
            out.write(payload.toString().toByteArray(Charsets.UTF_8))
        }
        conn.responseCode
        conn.disconnect()
    }
}
