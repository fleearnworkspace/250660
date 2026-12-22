package com.example.core.payments

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.core.payments.autopay.AutoPaySecretStore
import com.example.core.payments.autopay.AutoPaySmsParser
import com.example.data.local.AppPreferencesRepository
import com.example.data.remote.NetworkModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class ParsedPaymentSms(
    val provider: String,
    val sender: String,
    val trxId: String,
    val amountBdt: Double,
    val timestampMs: Long,
    val senderMobile: String = "",
    val rawBody: String = ""
)

data class SmsSyncStatus(
    val lastSyncTimeMs: Long = 0L,
    val lastResultMessage: String = "Not synced yet",
    val lastError: String? = null,
    val pendingRetryCount: Int = 0,
    val totalSyncedCount: Int = 0,
    val lastParsedSummary: String? = null
)

data class SmsSyncRunResult(
    val scannedCount: Int,
    val matchedCount: Int,
    val uploadedCount: Int,
    val duplicateSkippedCount: Int,
    val failedQueuedCount: Int,
    val status: SmsSyncStatus
)

object PaymentSmsParser {

    private val BANGLA_DIGIT_MAP = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    // Stage 1: Explicit transaction IDs (high priority — avoids Nagad/Rocket Ref: collisions!)
    private val PRIMARY_TRX_REGEX = Regex(
        """(?:Trx\s*ID|Txn\s*ID|Tx\s*ID|Transaction\s*(?:ID|No|Number)|Trx\s*No|Txn\s*No|RRN|লেনদেন\s*আইডি|ট্রানজেকশন\s*আইডি)\s*(?:is|[:=#.\-])?\s*([A-Z0-9][A-Z0-9\-]{5,21})""",
        RegexOption.IGNORE_CASE
    )

    // Stage 2: Fallback only if no primary TrxID/TxnID exists
    private val FALLBACK_REF_REGEX = Regex(
        """(?:Ref(?:erence)?(?:\s*(?:ID|No|Number))?)\s*(?:is|[:=#.\-])?\s*([A-Z0-9]{6,20})""",
        RegexOption.IGNORE_CASE
    )

    // Strip fee / balance / charge / vat segments before matching the deposit amount
    private val NON_DEPOSIT_AMOUNT_SEGMENT_REGEX = Regex(
        """(?:new\s+bal(?:ance)?|avl\.?\s*bal(?:ance)?|current\s+bal(?:ance)?|closing\s+bal(?:ance)?|balance|fee|comm(?:ission)?|charge|vat|ব্যালেন্স|স্থিতি|ফি|চার্জ|ভ্যাট)\s*[:=\-]?\s*(?:Tk|BDT|Taka|৳|টাকা)?\.?\s*[0-9][0-9,]*(?:\.[0-9]{1,2})?\s*(?:Tk|BDT|Taka|৳|টাকা)?""",
        RegexOption.IGNORE_CASE
    )

    // Prefix currency: Tk 505.00, Tk.505, BDT 505.00, ৳505.00, Taka 505, টাকা 505
    private val AMOUNT_PREFIX_REGEX = Regex(
        """(?:Tk|BDT|Taka|৳|টাকা)\.?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    // Suffix currency: 505.00 Tk, 505 BDT, 505 টাকা (avoid \b after Unicode টাকা/৳)
    private val AMOUNT_SUFFIX_REGEX = Regex(
        """([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(?:(?:Tk\.?|BDT|Taka)\b|৳|টাকা)""",
        RegexOption.IGNORE_CASE
    )

    // Context fallback when currency token is omitted: "received 505.00 from..."
    private val AMOUNT_CONTEXT_REGEX = Regex(
        """(?:received|credited|cash\s*[-]?\s*in|deposited|deposit|money\s*in|add\s*money|amount)\s*[:=\-]?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val INVALID_TRX_TOKENS = setOf(
        "NA", "NONE", "NULL", "NUMBER", "UNKNOWN", "SUCCESS", "SUCCESSFUL", "FAILED", "BALANCE", "RECEIVED"
    )

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(BANGLA_DIGIT_MAP[ch] ?: ch)
        }
        return sb.toString()
    }

    fun sanitizeTrxId(raw: String): String {
        return normalizeDigits(raw)
            .trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9]"), "")
    }

    fun detectProvider(senderRaw: String, bodyLower: String, providerHint: String? = null): String? {
        val hint = providerHint?.trim()?.uppercase()?.takeIf {
            it in setOf("BKASH", "NAGAD", "ROCKET", "UPAY", "CELLFIN")
        }
        val lowerSender = senderRaw.trim().lowercase()
        val fromSender = when {
            lowerSender.contains("bkash") || lowerSender.contains("16247") -> "BKASH"
            lowerSender.contains("nagad") || lowerSender.contains("16167") -> "NAGAD"
            lowerSender.contains("rocket") || lowerSender.contains("dbbl") || lowerSender.contains("16216") -> "ROCKET"
            lowerSender.contains("upay") || lowerSender.contains("16268") -> "UPAY"
            lowerSender.contains("cellfin") || lowerSender.contains("ibbl") ||
                lowerSender.contains("islami") || lowerSender.contains("16259") -> "CELLFIN"
            else -> null
        }
        if (fromSender != null) return fromSender

        val fromBody = when {
            bodyLower.contains("bkash") || bodyLower.contains("বিকাশ") -> "BKASH"
            bodyLower.contains("nagad") || bodyLower.contains("নগদ") -> "NAGAD"
            bodyLower.contains("rocket") || bodyLower.contains("dbbl") || bodyLower.contains("রকেট") -> "ROCKET"
            bodyLower.contains("upay") || bodyLower.contains("উপায়") || bodyLower.contains("উপায়") -> "UPAY"
            bodyLower.contains("cellfin") || bodyLower.contains("islami bank") || bodyLower.contains("ibbl") -> "CELLFIN"
            else -> null
        }
        return fromBody ?: hint
    }

    fun parse(
        senderRaw: String,
        bodyRaw: String,
        timestampMs: Long,
        providerHint: String? = null,
        allowLooseManual: Boolean = false
    ): ParsedPaymentSms? {
        val sender = senderRaw.trim()
        val normalizedBody = normalizeDigits(bodyRaw).replace('\u00A0', ' ').trim()
        if (normalizedBody.isBlank()) return null
        val lowerBody = normalizedBody.lowercase()

        val provider = detectProvider(sender, lowerBody, providerHint) ?: return null

        val hasStrongIncoming = lowerBody.contains("you have received") ||
            lowerBody.contains("have received") ||
            lowerBody.contains("money received") ||
            lowerBody.contains("payment received") ||
            lowerBody.contains("received tk") ||
            lowerBody.contains("received bdt") ||
            lowerBody.contains("received from") ||
            lowerBody.contains("cash in") ||
            lowerBody.contains("cash-in") ||
            lowerBody.contains("cashin") ||
            lowerBody.contains("credited") ||
            lowerBody.contains("deposited") ||
            lowerBody.contains("add money") ||
            lowerBody.contains("money in") ||
            lowerBody.contains("fund transfer from") ||
            lowerBody.contains("you got") ||
            lowerBody.contains("প্রাপ্ত") ||
            lowerBody.contains("পেয়েছেন") ||
            lowerBody.contains("পেয়েছেন") ||
            lowerBody.contains("ক্যাশ ইন") ||
            lowerBody.contains("জমা হয়েছে") ||
            lowerBody.contains("জমা হয়েছে") ||
            lowerBody.contains("ক্রেডিট")

        val hasAnyIncoming = hasStrongIncoming ||
            lowerBody.contains("received") ||
            lowerBody.contains("deposit") ||
            lowerBody.contains("জমা")

        val looksClearlyOutgoing = (lowerBody.contains("you have sent") ||
            lowerBody.contains("sent tk") ||
            lowerBody.contains("sent bdt") ||
            lowerBody.contains("cash out") ||
            lowerBody.contains("cash-out") ||
            lowerBody.contains("payment successful to") ||
            lowerBody.contains("paid tk") ||
            lowerBody.contains("recharge of") ||
            lowerBody.contains("mobile recharge") ||
            lowerBody.contains("bill pay") ||
            lowerBody.contains("আপনি পাঠিয়েছেন") ||
            lowerBody.contains("আপনি পাঠিয়েছেন") ||
            lowerBody.contains("ক্যাশ আউট")) && !hasStrongIncoming

        if (looksClearlyOutgoing) return null
        if (!hasAnyIncoming && !allowLooseManual) return null

        val trxRaw = PRIMARY_TRX_REGEX.find(normalizedBody)?.groupValues?.getOrNull(1)
            ?: FALLBACK_REF_REGEX.find(normalizedBody)?.groupValues?.getOrNull(1)
            ?: return null
        val trxId = sanitizeTrxId(trxRaw)
        if (trxId.length < 6 || trxId in INVALID_TRX_TOKENS) return null

        val scrubbedForAmount = NON_DEPOSIT_AMOUNT_SEGMENT_REGEX.replace(normalizedBody, " ")
        val amountCandidate = AMOUNT_PREFIX_REGEX.find(scrubbedForAmount)?.groupValues?.getOrNull(1)
            ?: AMOUNT_SUFFIX_REGEX.find(scrubbedForAmount)?.groupValues?.getOrNull(1)
            ?: AMOUNT_CONTEXT_REGEX.find(scrubbedForAmount)?.groupValues?.getOrNull(1)
            ?: AMOUNT_PREFIX_REGEX.find(normalizedBody)?.groupValues?.getOrNull(1)
            ?: return null

        val amount = amountCandidate.replace(",", "").toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null

        return ParsedPaymentSms(
            provider = provider,
            sender = sender.ifBlank { provider },
            trxId = trxId,
            amountBdt = amount,
            timestampMs = if (timestampMs > 0L) timestampMs else System.currentTimeMillis()
        )
    }
}

object SmsPaymentSyncEngine {
    private const val PREFS_NAME = "fleearn_sms_sync_state"
    private const val KEY_PENDING_QUEUE = "pending_sms_queue_json"
    private const val KEY_SYNCED_IDS = "synced_trx_ids_json"
    private const val KEY_LAST_SYNC_MS = "last_sync_ms"
    private const val KEY_LAST_MSG = "last_result_msg"
    private const val KEY_LAST_ERR = "last_error_msg"
    private const val KEY_TOTAL_SYNCED = "total_synced_count"
    private const val KEY_LAST_PARSED = "last_parsed_summary"

    private const val MAX_SYNCED_CACHE = 400
    private const val INBOX_LOOKBACK_MS = 14L * 24L * 3600L * 1000L

    private val syncLock = Any()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readStatus(context: Context): SmsSyncStatus {
        val sp = prefs(context)
        val queueSize = runCatching {
            JSONArray(sp.getString(KEY_PENDING_QUEUE, "[]") ?: "[]").length()
        }.getOrDefault(0)
        return SmsSyncStatus(
            lastSyncTimeMs = sp.getLong(KEY_LAST_SYNC_MS, 0L),
            lastResultMessage = sp.getString(KEY_LAST_MSG, "Not synced yet") ?: "Not synced yet",
            lastError = sp.getString(KEY_LAST_ERR, null)?.takeIf { it.isNotBlank() },
            pendingRetryCount = queueSize,
            totalSyncedCount = sp.getInt(KEY_TOTAL_SYNCED, 0),
            lastParsedSummary = sp.getString(KEY_LAST_PARSED, null)?.takeIf { it.isNotBlank() }
        )
    }

    fun hasReadSmsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    fun hasReceiveSmsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED

    private fun readSyncedSet(context: Context): LinkedHashSet<String> {
        val sp = prefs(context)
        val set = LinkedHashSet<String>()
        runCatching {
            val arr = JSONArray(sp.getString(KEY_SYNCED_IDS, "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim().uppercase()
                if (id.isNotBlank()) set.add(id)
            }
        }
        return set
    }

    private fun saveSyncedSet(context: Context, set: LinkedHashSet<String>) {
        val trimmed = if (set.size > MAX_SYNCED_CACHE) {
            set.toList().takeLast(MAX_SYNCED_CACHE)
        } else {
            set.toList()
        }
        val arr = JSONArray()
        trimmed.forEach { arr.put(it) }
        prefs(context).edit().putString(KEY_SYNCED_IDS, arr.toString()).apply()
    }

    private fun readPendingQueue(context: Context): LinkedHashMap<String, ParsedPaymentSms> {
        val sp = prefs(context)
        val map = LinkedHashMap<String, ParsedPaymentSms>()
        runCatching {
            val arr = JSONArray(sp.getString(KEY_PENDING_QUEUE, "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val trxId = obj.optString("trxId").trim().uppercase()
                val amount = obj.optDouble("amountBdt", 0.0)
                if (trxId.isBlank() || amount <= 0.0) continue
                map[trxId] = ParsedPaymentSms(
                    provider = obj.optString("provider", "UNKNOWN"),
                    sender = obj.optString("sender", ""),
                    trxId = trxId,
                    amountBdt = amount,
                    timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
                    senderMobile = obj.optString("senderMobile", ""),
                    rawBody = obj.optString("rawBody", "")
                )
            }
        }
        return map
    }

    private fun savePendingQueue(context: Context, map: Map<String, ParsedPaymentSms>) {
        val arr = JSONArray()
        map.values.take(150).forEach { sms ->
            arr.put(
                JSONObject().apply {
                    put("provider", sms.provider)
                    put("sender", sms.sender)
                    put("trxId", sms.trxId)
                    put("amountBdt", sms.amountBdt)
                    put("timestampMs", sms.timestampMs)
                    put("senderMobile", sms.senderMobile)
                    put("rawBody", sms.rawBody)
                }
            )
        }
        prefs(context).edit().putString(KEY_PENDING_QUEUE, arr.toString()).apply()
    }

    private fun writeStatus(
        context: Context,
        message: String,
        error: String?,
        pendingRetryCount: Int,
        incrementSyncedBy: Int = 0,
        lastParsed: String? = null
    ): SmsSyncStatus {
        val sp = prefs(context)
        val now = System.currentTimeMillis()
        val newTotal = sp.getInt(KEY_TOTAL_SYNCED, 0) + incrementSyncedBy
        val editor = sp.edit()
            .putLong(KEY_LAST_SYNC_MS, now)
            .putString(KEY_LAST_MSG, message)
            .putInt(KEY_TOTAL_SYNCED, newTotal)
        if (error.isNullOrBlank()) {
            editor.remove(KEY_LAST_ERR)
        } else {
            editor.putString(KEY_LAST_ERR, error)
        }
        if (!lastParsed.isNullOrBlank()) {
            editor.putString(KEY_LAST_PARSED, lastParsed)
        }
        editor.apply()
        return SmsSyncStatus(
            lastSyncTimeMs = now,
            lastResultMessage = message,
            lastError = error?.takeIf { it.isNotBlank() },
            pendingRetryCount = pendingRetryCount,
            totalSyncedCount = newTotal,
            lastParsedSummary = lastParsed ?: sp.getString(KEY_LAST_PARSED, null)
        )
    }

    private fun isAdminRole(role: String?): Boolean {
        val clean = role?.trim()?.uppercase().orEmpty()
        return clean == "ADMIN" || clean == "SUPER_ADMIN"
    }

    private data class SyncAuth(
        val token: String?,
        val smsSecret: String?,
        val error: String? = null
    )

    private suspend fun resolveAuthCredentials(
        context: Context,
        tokenOverride: String? = null,
        roleOverride: String? = null,
        requireOptIn: Boolean = true
    ): SyncAuth {
        val appPrefs = AppPreferencesRepository(context.applicationContext).preferencesFlow.first()
        val smsSecret = runCatching { AutoPaySecretStore.getSecret(context) }.getOrNull()?.takeIf { it.isNotBlank() }
        if (requireOptIn && !appPrefs.adminSmsSyncEnabled) {
            return SyncAuth(null, null, "Admin SMS auto-reader switch is OFF")
        }
        val rawToken = tokenOverride?.takeIf { it.isNotBlank() }
            ?: appPrefs.authToken?.takeIf { it.isNotBlank() }
            ?: NetworkModule.currentBearerToken?.takeIf { it.isNotBlank() }
        val role = roleOverride?.takeIf { it.isNotBlank() }
            ?: appPrefs.savedRole?.takeIf { it.isNotBlank() }
            ?: ""
        val validAdminToken = if (rawToken != null && isAdminRole(role)) rawToken else null
        if (validAdminToken == null && smsSecret == null) {
            val msg = if (rawToken == null) {
                "No active Admin login token or SMS secret key configured"
            } else {
                "Logged-in role (${role.ifBlank { "UNKNOWN" }}) is not Admin/Super Admin"
            }
            return SyncAuth(null, null, msg)
        }
        return SyncAuth(validAdminToken, smsSecret, null)
    }

    private fun buildEndpoint(relativePath: String): String {
        val baseUrl = NetworkModule.normalizedBaseUrl()
        val cleanPath = relativePath.trimStart('/')
        return if (baseUrl.endsWith("/")) "$baseUrl$cleanPath" else "$baseUrl/$cleanPath"
    }

    private fun executeSmsPost(
        endpoint: String,
        token: String?,
        smsSecret: String?,
        parsed: ParsedPaymentSms
    ): Triple<Int, Boolean, String> {
        val clientKey = BuildConfig.FLEEARN_APP_CLIENT_KEY.trim().takeIf {
            it.isNotBlank() &&
                it != "FLEEARN_APP_CLIENT_KEY_PLACEHOLDER" &&
                it != "your_fleearn_app_client_key_here" &&
                it != "dummy"
        }.orEmpty()

        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                if (!token.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
                if (!smsSecret.isNullOrBlank()) {
                    setRequestProperty("X-SMS-Secret", smsSecret)
                }
                if (clientKey.isNotBlank()) {
                    setRequestProperty("X-Fleearn-Client-Key", clientKey)
                }
            }
            val payload = JSONObject().apply {
                put("provider", parsed.provider)
                put("method", parsed.provider)
                put("sender", parsed.sender)
                put("senderMobile", parsed.senderMobile)
                put("trxId", parsed.trxId)
                put("amountBdt", parsed.amountBdt)
                put("rawBody", parsed.rawBody.take(800))
                put("rawTimestampMs", parsed.timestampMs)
            }
            conn.outputStream.use { out ->
                out.write(payload.toString().toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyText = stream?.let { BufferedReader(InputStreamReader(it)).use(BufferedReader::readText) }.orEmpty()
            if (code in 200..299) {
                val jsonObj = runCatching { if (bodyText.isBlank()) null else JSONObject(bodyText) }.getOrNull()
                val success = jsonObj?.optBoolean("success", true) ?: true
                if (success) {
                    val matched = jsonObj?.optJSONObject("data")?.optBoolean("matched", false) == true
                    val detail = if (matched) "HTTP $code Verified & Matched!" else "HTTP $code OK"
                    Triple(code, true, detail)
                } else {
                    val msg = jsonObj?.optString("message").orEmpty()
                    Triple(code, false, "Server rejected: ${msg.ifBlank { "HTTP $code" }}")
                }
            } else {
                val msg = runCatching { JSONObject(bodyText).optString("message") }.getOrDefault("")
                Triple(code, false, "HTTP $code ${msg.ifBlank { bodyText.take(120) }}".trim())
            }
        } catch (t: Throwable) {
            Triple(0, false, t.message ?: t.javaClass.simpleName)
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    private fun postSingleToWorker(auth: SyncAuth, parsed: ParsedPaymentSms): Pair<Boolean, String> {
        val useAutoPayEndpoint = parsed.provider in setOf("BKASH", "NAGAD", "UPAY", "ROCKET")
        if (useAutoPayEndpoint) {
            val (code, ok, detail) = executeSmsPost(
                endpoint = buildEndpoint("api/v1/autopay/sms-ingest"),
                token = auth.token,
                smsSecret = auth.smsSecret,
                parsed = parsed
            )
            if (ok || code != 404 || auth.token.isNullOrBlank()) {
                return ok to detail
            }
        }
        if (auth.token.isNullOrBlank()) {
            return false to "Admin login token required for ${parsed.provider}"
        }
        val (_, ok, detail) = executeSmsPost(
            endpoint = buildEndpoint("api/v1/admin/sms-payment/ingest"),
            token = auth.token,
            smsSecret = null,
            parsed = parsed
        )
        return ok to detail
    }

    internal fun parseIncomingSms(
        sender: String,
        body: String,
        timestampMs: Long,
        providerHint: String? = null,
        allowLooseManual: Boolean = false
    ): ParsedPaymentSms? {
        AutoPaySmsParser.parse(sender, body, timestampMs)?.let { auto ->
            return ParsedPaymentSms(
                provider = auto.method.name,
                sender = auto.senderId.ifBlank { auto.method.name },
                trxId = auto.trxId,
                amountBdt = auto.amountBdt,
                timestampMs = auto.timestampMs,
                senderMobile = auto.senderMobile,
                rawBody = auto.rawBody
            )
        }
        return PaymentSmsParser.parse(
            senderRaw = sender,
            bodyRaw = body,
            timestampMs = timestampMs,
            providerHint = providerHint,
            allowLooseManual = allowLooseManual
        )?.let { legacy ->
            legacy.copy(rawBody = body.trim().take(600))
        }
    }

    suspend fun handleIncomingBroadcast(context: Context, parsedItems: List<ParsedPaymentSms>) {
        if (parsedItems.isEmpty()) return
        withContext(Dispatchers.IO) {
            val appPrefs = AppPreferencesRepository(context.applicationContext).preferencesFlow.first()
            if (!appPrefs.adminSmsSyncEnabled) return@withContext
            val auth = resolveAuthCredentials(context, requireOptIn = true)

            var uploaded = 0
            var failed = 0
            var lastErr: String? = auth.error
            var lastSummary: String? = null

            synchronized(syncLock) {
                val synced = readSyncedSet(context)
                val queue = readPendingQueue(context)
                for (item in parsedItems) {
                    val senderTag = item.senderMobile.takeIf { it.isNotBlank() }?.let { " | $it" }.orEmpty()
                    lastSummary = "${item.provider} | ${item.trxId} | ৳${"%.2f".format(item.amountBdt)}$senderTag"
                    if (item.trxId in synced) continue
                    if (auth.error != null) {
                        queue[item.trxId] = item
                        failed++
                        continue
                    }
                    val (ok, detail) = postSingleToWorker(auth, item)
                    if (ok) {
                        synced.add(item.trxId)
                        queue.remove(item.trxId)
                        uploaded++
                    } else {
                        queue[item.trxId] = item
                        failed++
                        lastErr = detail
                    }
                }
                saveSyncedSet(context, synced)
                savePendingQueue(context, queue)
                val msg = when {
                    uploaded > 0 && failed == 0 -> "Auto-synced $uploaded new payment SMS"
                    uploaded > 0 && failed > 0 -> "Synced $uploaded, queued $failed for retry"
                    failed > 0 -> "Queued $failed payment SMS for retry"
                    else -> "SMS already synced"
                }
                writeStatus(
                    context = context,
                    message = msg,
                    error = if (failed > 0) lastErr else null,
                    pendingRetryCount = queue.size,
                    incrementSyncedBy = uploaded,
                    lastParsed = lastSummary
                )
            }
        }
    }

    suspend fun syncInboxAndQueue(
        context: Context,
        tokenOverride: String? = null,
        roleOverride: String? = null,
        maxMessages: Int = 150,
        requireOptIn: Boolean = true
    ): SmsSyncRunResult = withContext(Dispatchers.IO) {
        val auth = resolveAuthCredentials(
            context = context,
            tokenOverride = tokenOverride,
            roleOverride = roleOverride,
            requireOptIn = requireOptIn
        )
        if (auth.error != null) {
            val st = synchronized(syncLock) {
                writeStatus(
                    context = context,
                    message = "Sync skipped",
                    error = auth.error,
                    pendingRetryCount = readPendingQueue(context).size
                )
            }
            return@withContext SmsSyncRunResult(0, 0, 0, 0, st.pendingRetryCount, st)
        }

        var scanned = 0
        var matched = 0
        var duplicateSkipped = 0
        val discovered = mutableListOf<ParsedPaymentSms>()

        if (hasReadSmsPermission(context)) {
            val minTime = System.currentTimeMillis() - INBOX_LOOKBACK_MS
            val projection = arrayOf(
                Telephony.Sms.Inbox.ADDRESS,
                Telephony.Sms.Inbox.BODY,
                Telephony.Sms.Inbox.DATE
            )
            runCatching {
                context.contentResolver.query(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    projection,
                    "${Telephony.Sms.Inbox.DATE} >= ?",
                    arrayOf(minTime.toString()),
                    "${Telephony.Sms.Inbox.DATE} DESC"
                )?.use { cursor ->
                    val addrIdx = cursor.getColumnIndex(Telephony.Sms.Inbox.ADDRESS)
                    val bodyIdx = cursor.getColumnIndex(Telephony.Sms.Inbox.BODY)
                    val dateIdx = cursor.getColumnIndex(Telephony.Sms.Inbox.DATE)
                    while (cursor.moveToNext() && scanned < maxMessages) {
                        scanned++
                        val sender = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty() else ""
                        val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                        val dateMs = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                        val parsed = parseIncomingSms(sender, body, dateMs) ?: continue
                        matched++
                        discovered.add(parsed)
                    }
                }
            }
        }

        var uploaded = 0
        var failed = 0
        var lastErr: String? = null
        var lastSummary: String? = null

        val finalStatus = synchronized(syncLock) {
            val synced = readSyncedSet(context)
            val queue = readPendingQueue(context)

            for (item in discovered) {
                if (item.trxId in synced) {
                    duplicateSkipped++
                } else {
                    queue.putIfAbsent(item.trxId, item)
                }
            }

            val toUpload = queue.values.sortedBy { it.timestampMs }
            for (item in toUpload) {
                val senderTag = item.senderMobile.takeIf { it.isNotBlank() }?.let { " | $it" }.orEmpty()
                lastSummary = "${item.provider} | ${item.trxId} | ৳${"%.2f".format(item.amountBdt)}$senderTag"
                val (ok, detail) = postSingleToWorker(auth, item)
                if (ok) {
                    synced.add(item.trxId)
                    queue.remove(item.trxId)
                    uploaded++
                } else {
                    failed++
                    lastErr = detail
                    // Stop hammering on auth failures
                    if (detail.startsWith("HTTP 401") || detail.startsWith("HTTP 403")) break
                }
            }

            saveSyncedSet(context, synced)
            savePendingQueue(context, queue)

            val msg = when {
                !hasReadSmsPermission(context) && uploaded == 0 && failed == 0 ->
                    "Grant READ_SMS to scan inbox"
                uploaded > 0 && failed == 0 ->
                    "Synced $uploaded payment SMS ($scanned scanned)"
                uploaded > 0 && failed > 0 ->
                    "Synced $uploaded, $failed pending retry"
                failed > 0 ->
                    "$failed payment SMS waiting for retry"
                matched > 0 ->
                    "All $matched payment SMS are already synced"
                else ->
                    "Scanned $scanned SMS (no new payment SMS)"
            }
            writeStatus(
                context = context,
                message = msg,
                error = if (failed > 0) lastErr else if (!hasReadSmsPermission(context)) "READ_SMS permission missing" else null,
                pendingRetryCount = queue.size,
                incrementSyncedBy = uploaded,
                lastParsed = lastSummary
            )
        }

        SmsSyncRunResult(
            scannedCount = scanned,
            matchedCount = matched,
            uploadedCount = uploaded,
            duplicateSkippedCount = duplicateSkipped,
            failedQueuedCount = failed,
            status = finalStatus
        )
    }

    suspend fun ingestManualSmsText(
        context: Context,
        rawText: String,
        providerHint: String? = null,
        tokenOverride: String? = null,
        roleOverride: String? = null
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val parsed = parseIncomingSms(
            sender = providerHint.orEmpty(),
            body = rawText,
            timestampMs = System.currentTimeMillis(),
            providerHint = providerHint,
            allowLooseManual = true
        ) ?: return@withContext false to "Could not detect Provider, Amount, or TrxID in that SMS text."

        val auth = resolveAuthCredentials(
            context = context,
            tokenOverride = tokenOverride,
            roleOverride = roleOverride,
            requireOptIn = false
        )
        if (auth.error != null) {
            return@withContext false to auth.error
        }
        val (ok, detail) = postSingleToWorker(auth, parsed)
        val summary = "${parsed.provider} | ${parsed.trxId} | ৳${"%.2f".format(parsed.amountBdt)}"
        synchronized(syncLock) {
            val synced = readSyncedSet(context)
            val queue = readPendingQueue(context)
            if (ok) {
                synced.add(parsed.trxId)
                queue.remove(parsed.trxId)
                saveSyncedSet(context, synced)
                savePendingQueue(context, queue)
                writeStatus(
                    context = context,
                    message = "Synced manual SMS: $summary",
                    error = null,
                    pendingRetryCount = queue.size,
                    incrementSyncedBy = 1,
                    lastParsed = summary
                )
            } else {
                queue[parsed.trxId] = parsed
                savePendingQueue(context, queue)
                writeStatus(
                    context = context,
                    message = "Manual SMS queued for retry",
                    error = detail,
                    pendingRetryCount = queue.size,
                    lastParsed = summary
                )
            }
        }
        if (ok) true to "Uploaded: $summary" else false to "Upload failed ($detail) — queued for retry."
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
                val parsedItems = mutableListOf<ParsedPaymentSms>()
                grouped.forEach { (sender, parts) ->
                    val body = parts.joinToString(separator = "") { it.messageBody.orEmpty() }
                    val ts = parts.maxOfOrNull { it.timestampMillis } ?: System.currentTimeMillis()
                    SmsPaymentSyncEngine.parseIncomingSms(sender, body, ts)?.let(parsedItems::add)
                }
                if (parsedItems.isNotEmpty()) {
                    SmsPaymentSyncEngine.handleIncomingBroadcast(context.applicationContext, parsedItems)
                }
            } catch (_: Throwable) {
                // Silent fail so broadcast receiver never crashes
            } finally {
                pendingResult.finish()
            }
        }
    }
}
