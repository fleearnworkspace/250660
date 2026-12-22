package com.example.core.payments.autopay

/**
 * Dedicated, strict SMS parser for official Bangladeshi mobile-financial-service
 * "money received" SMS messages from bKash, Nagad, Upay, and Rocket (DBBL).
 *
 * Strictly matches official sender IDs case-insensitively and ignores OTPs,
 * promotional messages, outgoing Send Money/Cash Out/Recharge/Payment SMS,
 * and all unrelated senders.
 */
object AutoPaySmsParser {

    private val BANGLA_DIGIT_MAP = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    // --- Sender ID matching (case-insensitive) ---
    fun matchMethodFromSender(senderRaw: String?): AutoPayMethod? {
        val sender = senderRaw?.trim()?.lowercase().orEmpty()
        if (sender.isBlank()) return null
        return when {
            sender == "bkash" || sender.contains("bkash") || sender.endsWith("16247") -> AutoPayMethod.BKASH
            sender == "nagad" || sender.contains("nagad") || sender.endsWith("16167") -> AutoPayMethod.NAGAD
            sender == "upay" || sender.contains("upay") || sender.endsWith("16268") -> AutoPayMethod.UPAY
            sender == "dbbl" || sender.contains("dbbl") || sender.contains("rocket") || sender.endsWith("16216") -> AutoPayMethod.ROCKET
            else -> null
        }
    }

    // --- Exact provider regexes ---
    private val BKASH_RECEIVED_AMOUNT = Regex(
        """received\s+(?:Tk|BDT|৳)\.?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )
    private val BKASH_CASH_IN_AMOUNT = Regex(
        """cash\s*[-]?\s*in\s+(?:Tk|BDT|৳)\.?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )
    private val BKASH_SENDER = Regex(
        """\bfrom\s+(\+?88)?(01[3-9][0-9]{8})\b""",
        RegexOption.IGNORE_CASE
    )
    private val BKASH_TRX = Regex(
        """\bTrxID\s*[:=\-]?\s*([A-Z0-9]{8,12})\b""",
        RegexOption.IGNORE_CASE
    )

    // Nagad vertical format:
    // Money Received.
    // Amount: Tk 263.00
    // Sender: 01889935205
    // Ref: 1
    // TxnID: 76C2ZQ0M
    // Balance: Tk 266.43
    // Also supports Cash In with "Uddokta:" instead of "Sender:"
    private val NAGAD_AMOUNT = Regex(
        """(?:^|\n)\s*Amount\s*[:=\-]?\s*(?:Tk|BDT|৳)\.?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )
    private val NAGAD_INLINE_AMOUNT = Regex(
        """(?:received|cash\s*[-]?\s*in)\s+(?:Tk|BDT|৳)\.?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )
    private val NAGAD_SENDER = Regex(
        """(?:^|\n)\s*(?:Sender|Uddokta|From)\s*[:=\-]?\s*(\+?88)?(01[3-9][0-9]{8})\b""",
        RegexOption.IGNORE_CASE
    )
    private val NAGAD_TXN_ID = Regex(
        """(?:^|[\s\n])Txn\s*ID\s*[:=\-]?\s*([A-Z0-9]{6,14})\b""",
        RegexOption.IGNORE_CASE
    )
    private val NAGAD_TRX_FALLBACK = Regex(
        """(?:^|[\s\n])(?:TrxID|Transaction\s*ID)\s*[:=\-]?\s*([A-Z0-9]{6,14})\b""",
        RegexOption.IGNORE_CASE
    )

    // Upay format
    private val UPAY_AMOUNT_PREFIX = Regex(
        """(?:Tk|BDT|৳)\.?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )
    private val UPAY_AMOUNT_SUFFIX = Regex(
        """([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(?:Tk|BDT|৳)\b""",
        RegexOption.IGNORE_CASE
    )
    private val UPAY_TRX = Regex(
        """(?:Trx\s*ID|Transaction\s*ID|Txn\s*ID)\s*[:=\-]?\s*([A-Z0-9]{6,18})\b""",
        RegexOption.IGNORE_CASE
    )

    // Rocket / DBBL format
    private val ROCKET_AMOUNT_PREFIX = Regex(
        """(?:Tk|BDT|৳)\.?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )
    private val ROCKET_SENDER_ACCOUNT = Regex(
        """\bfrom\s+(?:A/C\s*)?(\+?88)?(01[3-9][0-9]{8,9})\b""",
        RegexOption.IGNORE_CASE
    )
    private val ROCKET_TRX = Regex(
        """(?:Txn\s*Id|Trx\s*ID|Transaction\s*ID|TxID)\s*[:=\-]?\s*([A-Z0-9]{6,18})\b""",
        RegexOption.IGNORE_CASE
    )

    private val GENERIC_BD_MOBILE = Regex("""(\+?88)?(01[3-9][0-9]{8})\b""")

    // Remove Fee / Balance / Commission segments before generic amount extraction
    private val NON_DEPOSIT_SEGMENTS = Regex(
        """(?:fee|comm(?:ission)?|charge|vat|new\s+bal(?:ance)?|avl\.?\s*bal(?:ance)?|balance)\s*[:=\-]?\s*(?:Tk|BDT|৳)\.?\s*[0-9][0-9,]*(?:\.[0-9]{1,2})?""",
        RegexOption.IGNORE_CASE
    )

    private val IGNORE_KEYWORDS = listOf(
        "otp",
        "verification code",
        "security code",
        "one time password",
        "do not share",
        "never share",
        "your pin",
        "pin reset",
        "promo",
        "discount",
        "win tk",
        "congratulations",
        "recharge of",
        "mobile recharge",
        "bill payment",
        "bill pay",
        "cash out",
        "cash-out",
        "you have sent",
        "sent tk",
        "sent bdt",
        "payment successful to",
        "you paid",
        "paid tk",
        "paid bdt",
        "merchant pay",
        "ভেরিফিকেশন কোড",
        "ওটিপি",
        "ক্যাশ আউট",
        "আপনি পাঠিয়েছেন",
        "আপনি পাঠিয়েছেন"
    )

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(BANGLA_DIGIT_MAP[ch] ?: ch)
        }
        return sb.toString()
    }

    fun normalizeBdMobile(raw: String?): String {
        val digits = normalizeDigits(raw.orEmpty()).filter(Char::isDigit)
        return when {
            digits.length == 13 && digits.startsWith("8801") -> digits.drop(2)
            digits.length == 12 && digits.startsWith("01") -> digits // Rocket 12-digit A/C
            digits.length == 11 && digits.startsWith("01") -> digits
            digits.length == 10 && digits.startsWith("1") -> "0$digits"
            else -> digits
        }
    }

    fun sanitizeTrxId(raw: String?): String {
        return normalizeDigits(raw.orEmpty())
            .trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9]"), "")
    }

    private fun shouldIgnore(lowerBody: String, hasStrongIncoming: Boolean): Boolean {
        val containsOtpOrPromo = lowerBody.contains("otp") ||
            lowerBody.contains("verification code") ||
            lowerBody.contains("security code") ||
            lowerBody.contains("one time password") ||
            lowerBody.contains("do not share") ||
            lowerBody.contains("never share") ||
            lowerBody.contains("ওটিপি") ||
            lowerBody.contains("ভেরিফিকেশন কোড")
        if (containsOtpOrPromo) return true
        if (hasStrongIncoming) return false
        return IGNORE_KEYWORDS.any { lowerBody.contains(it) }
    }

    private fun parseAmount(raw: String?): Double? =
        raw?.replace(",", "")?.toDoubleOrNull()?.takeIf { it > 0.0 }

    fun parse(
        senderIdRaw: String,
        bodyRaw: String,
        timestampMs: Long = System.currentTimeMillis()
    ): ParsedAutoPaySms? {
        val method = matchMethodFromSender(senderIdRaw) ?: return null
        val body = normalizeDigits(bodyRaw)
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace('\u00A0', ' ')
            .trim()
        if (body.isBlank()) return null

        val lower = body.lowercase()
        val hasStrongIncoming = lower.contains("you have received") ||
            lower.contains("money received") ||
            lower.contains("cash in") ||
            lower.contains("cash-in") ||
            lower.contains("received tk") ||
            lower.contains("received bdt") ||
            lower.contains("received from") ||
            lower.contains("credited") ||
            lower.contains("deposited")

        if (shouldIgnore(lower, hasStrongIncoming)) return null

        val parsed = when (method) {
            AutoPayMethod.BKASH -> parseBkash(body, lower)
            AutoPayMethod.NAGAD -> parseNagad(body, lower)
            AutoPayMethod.UPAY -> parseUpay(body, lower)
            AutoPayMethod.ROCKET -> parseRocket(body, lower)
        } ?: return null

        val (amount, senderMobile, trxId) = parsed
        if (amount <= 0.0 || trxId.length < 6) return null

        return ParsedAutoPaySms(
            method = method,
            senderId = senderIdRaw.trim(),
            amountBdt = amount,
            senderMobile = normalizeBdMobile(senderMobile),
            trxId = sanitizeTrxId(trxId),
            rawBody = bodyRaw.trim().take(600),
            timestampMs = if (timestampMs > 0L) timestampMs else System.currentTimeMillis()
        )
    }

    private fun parseBkash(body: String, lower: String): Triple<Double, String, String>? {
        val incoming = lower.contains("you have received") ||
            lower.contains("received tk") ||
            lower.contains("cash in") ||
            lower.contains("cash-in")
        if (!incoming) return null

        val amount = parseAmount(
            BKASH_RECEIVED_AMOUNT.find(body)?.groupValues?.getOrNull(1)
                ?: BKASH_CASH_IN_AMOUNT.find(body)?.groupValues?.getOrNull(1)
        ) ?: return null
        val trxId = sanitizeTrxId(BKASH_TRX.find(body)?.groupValues?.getOrNull(1))
        if (trxId.length < 8) return null
        val sender = BKASH_SENDER.find(body)?.groupValues?.getOrNull(2)
            ?: GENERIC_BD_MOBILE.find(body)?.groupValues?.getOrNull(2)
            ?: ""
        return Triple(amount, sender, trxId)
    }

    private fun parseNagad(body: String, lower: String): Triple<Double, String, String>? {
        val incoming = lower.contains("money received") ||
            lower.contains("cash in") ||
            lower.contains("cash-in") ||
            lower.contains("you have received") ||
            lower.contains("received tk")
        if (!incoming) return null

        val amount = parseAmount(
            NAGAD_AMOUNT.find(body)?.groupValues?.getOrNull(1)
                ?: NAGAD_INLINE_AMOUNT.find(body)?.groupValues?.getOrNull(1)
                ?: run {
                    val scrubbed = NON_DEPOSIT_SEGMENTS.replace(body, " ")
                    UPAY_AMOUNT_PREFIX.find(scrubbed)?.groupValues?.getOrNull(1)
                }
        ) ?: return null
        val trxId = sanitizeTrxId(
            NAGAD_TXN_ID.find(body)?.groupValues?.getOrNull(1)
                ?: NAGAD_TRX_FALLBACK.find(body)?.groupValues?.getOrNull(1)
        )
        if (trxId.length < 6) return null
        val sender = NAGAD_SENDER.find(body)?.groupValues?.getOrNull(2)
            ?: BKASH_SENDER.find(body)?.groupValues?.getOrNull(2)
            ?: GENERIC_BD_MOBILE.find(body)?.groupValues?.getOrNull(2)
            ?: ""
        return Triple(amount, sender, trxId)
    }

    private fun parseUpay(body: String, lower: String): Triple<Double, String, String>? {
        val incoming = lower.contains("received") ||
            lower.contains("cash in") ||
            lower.contains("cash-in") ||
            lower.contains("credited") ||
            lower.contains("deposit")
        if (!incoming) return null

        val scrubbed = NON_DEPOSIT_SEGMENTS.replace(body, " ")
        val amount = parseAmount(
            UPAY_AMOUNT_PREFIX.find(scrubbed)?.groupValues?.getOrNull(1)
                ?: UPAY_AMOUNT_SUFFIX.find(scrubbed)?.groupValues?.getOrNull(1)
                ?: UPAY_AMOUNT_PREFIX.find(body)?.groupValues?.getOrNull(1)
        ) ?: return null
        val trxId = sanitizeTrxId(UPAY_TRX.find(body)?.groupValues?.getOrNull(1))
        if (trxId.length < 6) return null
        val sender = BKASH_SENDER.find(body)?.groupValues?.getOrNull(2)
            ?: GENERIC_BD_MOBILE.find(body)?.groupValues?.getOrNull(2)
            ?: ""
        return Triple(amount, sender, trxId)
    }

    private fun parseRocket(body: String, lower: String): Triple<Double, String, String>? {
        val incoming = lower.contains("received") ||
            lower.contains("cash in") ||
            lower.contains("cash-in") ||
            lower.contains("credited") ||
            lower.contains("deposit")
        if (!incoming) return null

        val scrubbed = NON_DEPOSIT_SEGMENTS.replace(body, " ")
        val amount = parseAmount(
            ROCKET_AMOUNT_PREFIX.find(scrubbed)?.groupValues?.getOrNull(1)
                ?: UPAY_AMOUNT_SUFFIX.find(scrubbed)?.groupValues?.getOrNull(1)
                ?: ROCKET_AMOUNT_PREFIX.find(body)?.groupValues?.getOrNull(1)
        ) ?: return null
        val trxId = sanitizeTrxId(ROCKET_TRX.find(body)?.groupValues?.getOrNull(1))
        if (trxId.length < 6) return null
        val sender = ROCKET_SENDER_ACCOUNT.find(body)?.groupValues?.getOrNull(2)
            ?: GENERIC_BD_MOBILE.find(body)?.groupValues?.getOrNull(2)
            ?: ""
        return Triple(amount, sender, trxId)
    }
}
