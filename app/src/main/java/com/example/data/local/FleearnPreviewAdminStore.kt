package com.example.data.local

import com.example.core.crypto.TotpManager
import com.example.data.remote.*
import com.example.domain.logic.AdminFunction
import com.example.domain.logic.FleearnDomainEngine
import com.example.domain.model.*
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@JsonClass(generateAdapter = true)
data class PreviewCredentialRecord(
    val uid: String,
    val pinSalt: String,
    val pinHash: String,
    val totpSecret: String,
    val totpLinked: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PreviewStoreState(
    val users: List<UserProfile>,
    val credentials: List<PreviewCredentialRecord>,
    val jobs: List<MicroJob>,
    val ads: List<AdBannerItem>,
    val homeBanners: List<BannerItem>,
    val products: List<ResellProduct>,
    val notices: List<NoticeItem>,
    val driveOffers: List<DriveOffer>,
    val topUpPackages: List<TopUpPackage>,
    val smmPlatforms: List<SmmPlatform>,
    val withdrawals: List<WithdrawalRequest>,
    val rechargesAndTopUps: List<RechargeOrTopUpRequest>,
    val ticketsAndReports: List<SupportTicketItem>,
    val companyConfig: CompanyConfig,
    val ratesConfig: PlatformRatesConfig,
    val companyProfit: CompanyProfitSummary,
    val auditLogs: List<AuditLogEntry>,
    val smmSubmissions: List<SmmSubmission> = emptyList(),
    val typingSubmissions: List<TypingSubmission> = emptyList(),
    val transactions: List<TransactionRecord> = emptyList(),
    val resellOrders: List<ResellOrder> = emptyList(),
    val pendingDeposits: Map<String, Double> = emptyMap(),
    val promoCodes: List<PromoCodeItem> = emptyList(),
    val categories: List<MarketplaceCategory> = emptyList(),
    val feedbacks: List<FeedbackItem> = emptyList(),
    val discoverGroups: List<DiscoverGroup> = emptyList(),
    val jobSubmissions: List<MicroJobSubmission> = emptyList(),
    val teams: List<TeamInfo> = emptyList(),
    val feedPosts: List<FeedPost> = emptyList(),
    val audioTracks: List<AudioTrackItem> = emptyList(),
    val withdrawBanks: WithdrawBankSettings = WithdrawBankSettings(),
    val appUpdatePopup: AppUpdatePopupConfig = AppUpdatePopupConfig()
)

sealed interface PreviewLoginResult {
    data class Success(val session: AuthSessionResponse, val message: String) : PreviewLoginResult
    data class TotpSetupRequired(val setup: TotpSetupPayload) : PreviewLoginResult
    data class Error(val message: String) : PreviewLoginResult
}

class FleearnPreviewAdminStore(
    private val prefs: AppPreferencesRepository
) {
    private val mutex = Mutex()
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(PreviewStoreState::class.java)

    private var cachedState: PreviewStoreState? = null

    private fun nowIso(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

    private fun seedInitialState(): PreviewStoreState {
        val superAdmin = UserProfile(
            uid = FleearnDomainEngine.PRIMARY_ADMIN_UID,
            role = UserRole.SUPER_ADMIN,
            name = "Primary Super Admin",
            mobile = "01800000001",
            address = "Chittagong, Bangladesh",
            email = "hello.fleearn@yahoo.com",
            gender = "Male",
            age = 28,
            country = "Bangladesh",
            activePlan = PlanTier.PREMIUM,
            hasBlueVerifyBadge = true,
            accountStatus = AccountStatus.ACTIVE,
            balanceBdt = 0.0,
            createdAtIso = "2026-01-01",
            mfaEnabled = false,
            grantedPermissions = AdminFunction.entries
        )
        val previewUser = UserProfile(
            uid = "0000000000",
            role = UserRole.USER,
            name = "Fleearn Member",
            mobile = "0000000000",
            address = "Chittagong, Bangladesh",
            email = "hello.fleearn@yahoo.com",
            gender = "Other",
            age = 18,
            country = "Bangladesh",
            activePlan = PlanTier.NONE,
            balanceBdt = 0.0,
            totalWithdrawnBdt = 0.0,
            loginStreakDays = 1,
            accountAgeDays = 1,
            createdAtIso = "2026-11-16",
            mfaEnabled = false
        )
        val publisherSample = UserProfile(
            uid = "0002190102",
            role = UserRole.PUBLISHER,
            name = "Chittagong Digital Ads",
            mobile = "01900000002",
            address = "Agrabad, Chittagong, Bangladesh",
            email = "ads@fleearn.site",
            gender = "Other",
            age = 26,
            country = "Bangladesh",
            organizationName = "Chittagong Digital Ads",
            activePlan = PlanTier.STANDARD,
            hasBlueVerifyBadge = true,
            balanceBdt = 1500.0,
            createdAtIso = "2026-11-10"
        )

        val credentials = listOf(
            PreviewCredentialRecord(
                uid = FleearnDomainEngine.PRIMARY_ADMIN_UID,
                pinSalt = "flrn_adm_2506602591_s1",
                pinHash = "b70e66823a68f6c3e21f57e77810a9d52f931a4be6ec0d2099272d6c3c1210fa",
                totpSecret = TotpManager.generateBase32Secret(),
                totpLinked = false
            ),
            PreviewCredentialRecord(
                uid = "0000000000",
                pinSalt = "flrn_usr_0000000000_s1",
                pinHash = "d4ff1bd9ef7dec971a987fce2ee28a9dce303674ef605d4f422d060de90c0e24",
                totpSecret = TotpManager.generateBase32Secret(),
                totpLinked = false
            )
        )

        return PreviewStoreState(
            users = listOf(superAdmin, previewUser, publisherSample),
            credentials = credentials,
            jobs = listOf(
                MicroJob(
                    id = "job_seed_1",
                    publisherUid = "0002190102",
                    title = "Follow Official Social Page & Screenshot",
                    description = "Visit the official brand page, follow, and upload screenshot proof.",
                    categoryId = "social",
                    categoryName = "Social Tasks",
                    thumbnails = emptyList(),
                    pricePerSlotBdt = 12.0,
                    totalSlots = 50,
                    remainingSlots = 42,
                    status = "PENDING"
                ),
                MicroJob(
                    id = "job_seed_2",
                    publisherUid = "0002190102",
                    title = "App Review & Feedback Task",
                    description = "Share honest review feedback and submit verification screenshot.",
                    categoryId = "app",
                    categoryName = "App Testing",
                    thumbnails = emptyList(),
                    pricePerSlotBdt = 20.0,
                    totalSlots = 30,
                    remainingSlots = 27,
                    status = "APPROVED"
                )
            ),
            ads = listOf(
                AdBannerItem(
                    id = "ad_seed_1",
                    publisherUid = "0002190102",
                    mediaUrl = "https://www.fleearn.site/assets/banner1.jpg",
                    isVideo = false,
                    title = "Fleearn Chittagong Launch Promo",
                    durationDays = 30,
                    status = "PENDING"
                )
            ),
            homeBanners = listOf(
                BannerItem(
                    id = "banner_seed_1",
                    imageUrl = "https://www.fleearn.site/assets/hero.jpg",
                    title = "Welcome to Fleearn Bangladesh Ltd.",
                    targetUrl = "https://www.fleearn.site"
                )
            ),
            products = listOf(
                ResellProduct(
                    id = "prod_seed_1",
                    productCode = "FL-101",
                    publisherUid = "0002190102",
                    title = "Smart Wireless Earbuds Pro",
                    description = "Active noise cancellation, Type-C fast charge, 24h battery.",
                    category = "Electronics",
                    images = emptyList(),
                    adminPriceBdt = 950.0,
                    resellPriceBdt = 1250.0,
                    stockSlots = 25,
                    status = "PENDING"
                )
            ),
            notices = listOf(
                NoticeItem(
                    id = "notice_seed_1",
                    title = "Chittagong Operations Live",
                    bodyText = "Fleearn Bangladesh Ltd. headquarters in Chittagong, Bangladesh is active. Support: hello.fleearn@yahoo.com",
                    attachmentUrl = "https://www.fleearn.site",
                    attachmentType = "TEXT",
                    createdAtIso = "2026-11-20"
                )
            ),
            driveOffers = listOf(
                DriveOffer("drv_1", "Grameenphone", "GP 20GB + 300 Min", "20 GB", "300 Min", 30, 499.0, 25.0),
                DriveOffer("drv_2", "Robi", "Robi 15GB Super Pack", "15 GB", "200 Min", 30, 399.0, 20.0)
            ),
            topUpPackages = listOf(
                TopUpPackage("top_1", "Free Fire", "115 Diamonds", 95.0, 6.0),
                TopUpPackage("top_2", "PUBG Mobile", "325 UC", 460.0, 20.0)
            ),
            smmPlatforms = listOf(
                SmmPlatform("smm_1", "Facebook Page Like", "Provide page URL and verification note.", 8.0),
                SmmPlatform("smm_2", "YouTube Subscribe", "Provide channel name and screenshot.", 10.0)
            ),
            withdrawals = listOf(
                WithdrawalRequest(
                    id = "wd_seed_1",
                    uid = "0002190102",
                    method = "bKash",
                    walletNumber = "01900000002",
                    grossAmountBdt = 500.0,
                    chargeBdt = 20.0,
                    netPayableBdt = 480.0,
                    status = "PENDING",
                    createdAtIso = "2026-11-24"
                )
            ),
            rechargesAndTopUps = listOf(
                RechargeOrTopUpRequest(
                    id = "rc_seed_1",
                    uid = "0000000000",
                    requestType = "MOBILE_RECHARGE",
                    operatorOrGame = "Grameenphone",
                    targetNumberOrGameUid = "01711111111",
                    amountBdt = 100.0,
                    cashbackBdt = 5.0,
                    status = "PENDING"
                )
            ),
            ticketsAndReports = listOf(
                SupportTicketItem(
                    id = "tkt_seed_1",
                    uid = "0000000000",
                    type = "SUPPORT",
                    title = "Withdrawal Timing Inquiry",
                    description = "When are bKash payouts processed?",
                    telegramUsername = "@fleearn_member",
                    status = "OPEN"
                )
            ),
            companyConfig = CompanyConfig(),
            ratesConfig = PlatformRatesConfig(),
            companyProfit = CompanyProfitSummary(
                totalCompanyProfitBdt = 2450.0,
                withdrawChargesBdt = 640.0,
                sendMoneyFeesBdt = 210.0,
                jobPostFeesBdt = 850.0,
                teamCreationFeesBdt = 500.0,
                productPostFeesBdt = 250.0
            ),
            auditLogs = listOf(
                AuditLogEntry(
                    id = "audit_seed_1",
                    actorUid = FleearnDomainEngine.PRIMARY_ADMIN_UID,
                    actorRole = UserRole.SUPER_ADMIN,
                    action = "SYSTEM_INITIALIZED",
                    targetUid = FleearnDomainEngine.PRIMARY_ADMIN_UID,
                    reason = "Primary Super Admin console initialized for Fleearn Bangladesh Ltd.",
                    createdAtIso = "2026-11-26 00:00"
                )
            ),
            smmSubmissions = emptyList(),
            transactions = emptyList(),
            resellOrders = emptyList(),
            pendingDeposits = emptyMap()
        )
    }

    private fun addTx(
        state: PreviewStoreState,
        uid: String,
        type: String,
        title: String,
        amountBdt: Double,
        isCredit: Boolean,
        feeBdt: Double = 0.0
    ): List<TransactionRecord> {
        val tx = TransactionRecord(
            id = "tx_${UUID.randomUUID().toString().take(8)}",
            uid = uid,
            type = type,
            title = title,
            amountBdt = amountBdt,
            isCredit = isCredit,
            feeBdt = feeBdt,
            status = "COMPLETED",
            createdAtIso = nowIso()
        )
        return (listOf(tx) + state.transactions).take(300)
    }

    suspend fun getUserByUid(uid: String): UserProfile? = mutex.withLock {
        loadStateUnlocked().users.find { it.uid == uid }
    }

    private suspend fun loadStateUnlocked(): PreviewStoreState {
        cachedState?.let { return runAutoApproveExpiredSubmissionsUnlocked(it) }
        val json = prefs.preferencesFlow.first().previewStoreJson
        val parsed = if (!json.isNullOrBlank()) {
            runCatching { adapter.fromJson(json) }.getOrNull()
        } else null
        val rawState = parsed ?: seedInitialState().also { saveStateUnlocked(it) }
        val state = rawState.copy(
            users = rawState.users.map {
                if (it.uid == FleearnDomainEngine.PRIMARY_ADMIN_UID) it.copy(mfaEnabled = false) else it
            }
        )
        val finalized = runAutoApproveExpiredSubmissionsUnlocked(state)
        cachedState = finalized
        return finalized
    }

    private suspend fun saveStateUnlocked(state: PreviewStoreState) {
        cachedState = state
        adapter.toJson(state)?.let { prefs.savePreviewStoreJson(it) }
    }

    private fun appendAudit(
        state: PreviewStoreState,
        actor: UserProfile,
        action: String,
        targetUid: String?,
        reason: String
    ): List<AuditLogEntry> {
        val entry = AuditLogEntry(
            id = "aud_${UUID.randomUUID().toString().take(8)}",
            actorUid = actor.uid,
            actorRole = actor.role,
            action = action,
            targetUid = targetUid,
            reason = reason.ifBlank { action },
            createdAtIso = nowIso()
        )
        return (listOf(entry) + state.auditLogs).take(250)
    }

    private fun authorize(
        state: PreviewStoreState,
        actorUid: String,
        function: AdminFunction,
        mfaCode: String? = null,
        requireMfa: Boolean = false
    ): Result<UserProfile> {
        val actor = state.users.find { it.uid == actorUid }
            ?: return Result.failure(IllegalStateException("Staff session invalid."))
        if (actor.accountStatus != AccountStatus.ACTIVE) {
            return Result.failure(IllegalStateException("Staff account is not active."))
        }
        if (!FleearnDomainEngine.hasPermission(actor.role, function, actor.grantedPermissions)) {
            return Result.failure(IllegalStateException("Permission denied: requires ${function.name}"))
        }
        if (requireMfa && actor.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID && actor.role == UserRole.MODERATOR && actor.mfaEnabled) {
            val cred = state.credentials.find { it.uid == actor.uid }
            if (cred != null && cred.totpLinked) {
                val valid = !mfaCode.isNullOrBlank() && TotpManager.verifyTotp(cred.totpSecret, mfaCode)
                if (!valid) {
                    return Result.failure(IllegalStateException("Invalid 6-digit Google Authenticator code."))
                }
            }
        }
        return Result.success(actor)
    }

    private fun authorizeAny(
        state: PreviewStoreState,
        actorUid: String,
        functions: List<AdminFunction>,
        mfaCode: String? = null,
        requireMfa: Boolean = false
    ): Result<UserProfile> {
        val actor = state.users.find { it.uid == actorUid }
            ?: return Result.failure(IllegalStateException("Staff session invalid."))
        if (actor.accountStatus != AccountStatus.ACTIVE) {
            return Result.failure(IllegalStateException("Staff account is not active."))
        }
        if (functions.none { FleearnDomainEngine.hasPermission(actor.role, it, actor.grantedPermissions) }) {
            return Result.failure(IllegalStateException("Permission denied: requires ${functions.joinToString(" or ") { it.name }}"))
        }
        if (requireMfa && actor.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID && actor.role == UserRole.MODERATOR && actor.mfaEnabled) {
            val cred = state.credentials.find { it.uid == actor.uid }
            if (cred != null && cred.totpLinked) {
                val valid = !mfaCode.isNullOrBlank() && TotpManager.verifyTotp(cred.totpSecret, mfaCode)
                if (!valid) {
                    return Result.failure(IllegalStateException("Invalid 6-digit Google Authenticator code."))
                }
            }
        }
        return Result.success(actor)
    }

    suspend fun login(uid: String, pin: String, mfaCode: String?): PreviewLoginResult = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock PreviewLoginResult.Error("Invalid UID or PIN.")
        if (user.accountStatus == AccountStatus.BANNED || user.accountStatus == AccountStatus.SUSPENDED) {
            return@withLock PreviewLoginResult.Error("Account is ${user.accountStatus.name.lowercase()}.")
        }
        val cred = state.credentials.find { it.uid == uid }
            ?: return@withLock PreviewLoginResult.Error("Account credentials not found.")
        if (!TotpManager.verifySaltedSha256(cred.pinSalt, pin, cred.pinHash)) {
            return@withLock PreviewLoginResult.Error("Invalid UID or PIN.")
        }

        val isAdmin = user.role == UserRole.SUPER_ADMIN || user.role == UserRole.ADMIN
        if (user.role == UserRole.SUPER_ADMIN && user.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID) {
            return@withLock PreviewLoginResult.Error("Unauthorized admin UID.")
        }

        // Primary Admin & Admin log in directly with UID + PIN only (no Google Authenticator prompt).
        // Regular users, publishers, and moderators with 2FA turned ON verify their 6-digit TOTP code.
        if (!isAdmin && user.mfaEnabled && cred.totpLinked) {
            if (mfaCode.isNullOrBlank()) {
                return@withLock PreviewLoginResult.Error("2FA is enabled on this account. Enter your 6-digit Google Authenticator code.")
            }
            if (!TotpManager.verifyTotp(cred.totpSecret, mfaCode)) {
                return@withLock PreviewLoginResult.Error("Invalid 6-digit Google Authenticator code.")
            }
        }

        PreviewLoginResult.Success(
            AuthSessionResponse(token = "preview_session_${user.uid}", profile = user),
            "Welcome back, ${user.name}"
        )
    }

    suspend fun registerUser(req: RegisterUserRequest): Result<RegisterUidResponse> = mutex.withLock {
        val state = loadStateUnlocked()
        val serial = state.users.size + 1
        var generatedUid = FleearnDomainEngine.generateUid(serial, req.mobile)
        while (state.users.any { it.uid == generatedUid }) {
            generatedUid = FleearnDomainEngine.generateUid((100..9999).random(), req.mobile)
        }
        val salt = TotpManager.generateSalt()
        val pinHash = TotpManager.sha256WithSalt(salt, req.pin)
        val has2fa = req.mfaEnabled && !req.mfaSecretBase32.isNullOrBlank()
        val secret = req.mfaSecretBase32?.takeIf { it.isNotBlank() } ?: TotpManager.generateBase32Secret()
        val newUser = UserProfile(
            uid = generatedUid,
            role = UserRole.USER,
            name = req.name.trim(),
            fatherName = req.fatherName.trim(),
            profilePhotoUrl = req.profilePhotoUrl,
            mobile = req.mobile.trim(),
            address = req.address.trim(),
            email = req.email.trim(),
            gender = req.gender,
            age = req.age,
            country = req.country.trim(),
            nidOrBirthReg = req.nidOrBirthReg,
            referralCodeUsed = req.referralCode,
            teamName = req.teamName,
            activePlan = PlanTier.NONE,
            balanceBdt = 0.0,
            createdAtIso = nowIso().substringBefore(" "),
            mfaEnabled = has2fa
        )
        val newCred = PreviewCredentialRecord(
            uid = generatedUid,
            pinSalt = salt,
            pinHash = pinHash,
            totpSecret = secret,
            totpLinked = has2fa
        )
        saveStateUnlocked(state.copy(users = state.users + newUser, credentials = state.credentials + newCred))
        Result.success(RegisterUidResponse(uid = generatedUid, serialNumber = serial))
    }

    suspend fun registerPublisher(req: RegisterPublisherRequest): Result<RegisterUidResponse> = mutex.withLock {
        val state = loadStateUnlocked()
        val serial = state.users.size + 1
        var generatedUid = FleearnDomainEngine.generateUid(serial, req.mobile)
        while (state.users.any { it.uid == generatedUid }) {
            generatedUid = FleearnDomainEngine.generateUid((100..9999).random(), req.mobile)
        }
        val salt = TotpManager.generateSalt()
        val pinHash = TotpManager.sha256WithSalt(salt, req.pin)
        val has2fa = req.mfaEnabled && !req.mfaSecretBase32.isNullOrBlank()
        val secret = req.mfaSecretBase32?.takeIf { it.isNotBlank() } ?: TotpManager.generateBase32Secret()
        val newPublisher = UserProfile(
            uid = generatedUid,
            role = UserRole.PUBLISHER,
            name = req.name.trim(),
            profilePhotoUrl = req.profilePhotoUrl,
            mobile = req.mobile.trim(),
            address = req.address.trim(),
            email = req.email.trim(),
            gender = req.gender,
            age = req.age,
            country = req.country.trim(),
            nidOrBirthReg = req.nidOrBirthReg,
            organizationName = req.organizationName.trim(),
            activePlan = PlanTier.NONE,
            balanceBdt = 0.0,
            createdAtIso = nowIso().substringBefore(" "),
            mfaEnabled = has2fa
        )
        val newCred = PreviewCredentialRecord(
            uid = generatedUid,
            pinSalt = salt,
            pinHash = pinHash,
            totpSecret = secret,
            totpLinked = has2fa
        )
        saveStateUnlocked(state.copy(users = state.users + newPublisher, credentials = state.credentials + newCred))
        Result.success(RegisterUidResponse(uid = generatedUid, serialNumber = serial))
    }

    suspend fun toggleUserTotp(
        uid: String,
        secretBase32: String?,
        code: String?,
        enable: Boolean
    ): Result<UserProfile> = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val cred = state.credentials.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Credentials not found."))

        if (enable) {
            val sec = secretBase32?.takeIf { it.isNotBlank() } ?: cred.totpSecret
            if (code.isNullOrBlank() || !TotpManager.verifyTotp(sec, code)) {
                return@withLock Result.failure(IllegalArgumentException("Invalid 6-digit Google Authenticator code."))
            }
            val updatedUsers = state.users.map { if (it.uid == uid) it.copy(mfaEnabled = true) else it }
            val updatedCreds = state.credentials.map {
                if (it.uid == uid) it.copy(totpSecret = sec, totpLinked = true) else it
            }
            val updated = updatedUsers.first { it.uid == uid }
            saveStateUnlocked(state.copy(users = updatedUsers, credentials = updatedCreds))
            Result.success(updated)
        } else {
            val updatedUsers = state.users.map { if (it.uid == uid) it.copy(mfaEnabled = false) else it }
            val updatedCreds = state.credentials.map {
                if (it.uid == uid) it.copy(totpLinked = false) else it
            }
            val updated = updatedUsers.first { it.uid == uid }
            saveStateUnlocked(state.copy(users = updatedUsers, credentials = updatedCreds))
            Result.success(updated)
        }
    }

    suspend fun resetPin(req: ResetPinRequest): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        if (req.uid == FleearnDomainEngine.PRIMARY_ADMIN_UID) {
            return@withLock Result.failure(IllegalStateException("Primary Admin PIN cannot be reset from login recovery."))
        }
        val user = state.users.find { it.uid == req.uid }
            ?: return@withLock Result.failure(IllegalArgumentException("UID not found."))
        val cred = state.credentials.find { it.uid == req.uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Credentials not found."))
        val contact = req.contactVerification?.trim().orEmpty()
        val matchesContact = contact.isNotBlank() && (
            contact == user.mobile.trim() || contact.equals(user.email.trim(), ignoreCase = true)
        )
        if (!matchesContact) {
            return@withLock Result.failure(IllegalArgumentException("Registered mobile number or email did not match."))
        }
        if (user.mfaEnabled && cred.totpLinked) {
            val mfa = req.mfaCode?.trim().orEmpty()
            if (mfa.length != 6 || !TotpManager.verifyTotp(cred.totpSecret, mfa)) {
                return@withLock Result.failure(IllegalArgumentException("Valid 6-digit Google Authenticator code is required."))
            }
        }
        if (req.newPin.length != 6 || !req.newPin.all(Char::isDigit)) {
            return@withLock Result.failure(IllegalArgumentException("New PIN must be 6 digits."))
        }
        val newSalt = TotpManager.generateSalt()
        val newHash = TotpManager.sha256WithSalt(newSalt, req.newPin)
        val updatedCreds = state.credentials.map {
            if (it.uid == req.uid) it.copy(pinSalt = newSalt, pinHash = newHash) else it
        }
        saveStateUnlocked(state.copy(credentials = updatedCreds))
        Result.success(Unit)
    }

    suspend fun updateProfile(uid: String, req: UpdateProfileRequest): Result<UserProfile> = mutex.withLock {
        val state = loadStateUnlocked()
        val existing = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val updated = existing.copy(
            address = req.address,
            gender = req.gender,
            age = req.age,
            country = req.country,
            nidOrBirthReg = req.nidOrBirthReg,
            fatherName = req.fatherName ?: existing.fatherName,
            profilePhotoUrl = req.profilePhotoUrl ?: existing.profilePhotoUrl
        )
        saveStateUnlocked(state.copy(users = state.users.map { if (it.uid == uid) updated else it }))
        Result.success(updated)
    }

    suspend fun updatePin(uid: String, oldPin: String, newPin: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val cred = state.credentials.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Credentials not found."))
        if (!TotpManager.verifySaltedSha256(cred.pinSalt, oldPin, cred.pinHash)) {
            return@withLock Result.failure(IllegalArgumentException("Current PIN is incorrect."))
        }
        val newSalt = TotpManager.generateSalt()
        val newHash = TotpManager.sha256WithSalt(newSalt, newPin)
        saveStateUnlocked(state.copy(credentials = state.credentials.map {
            if (it.uid == uid) it.copy(pinSalt = newSalt, pinHash = newHash) else it
        }))
        Result.success(Unit)
    }

    suspend fun deleteAccount(uid: String, pin: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        if (uid == FleearnDomainEngine.PRIMARY_ADMIN_UID) {
            return@withLock Result.failure(IllegalStateException("Primary Admin account cannot be deleted."))
        }
        val cred = state.credentials.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Credentials not found."))
        if (!TotpManager.verifySaltedSha256(cred.pinSalt, pin, cred.pinHash)) {
            return@withLock Result.failure(IllegalArgumentException("Incorrect 6-digit PIN."))
        }
        saveStateUnlocked(
            state.copy(
                users = state.users.filterNot { it.uid == uid },
                credentials = state.credentials.filterNot { it.uid == uid }
            )
        )
        Result.success(Unit)
    }

    suspend fun verifyAndLinkTotp(uid: String, pin: String, code: String): Result<AuthSessionResponse> = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("UID not found."))
        val cred = state.credentials.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Credentials not found."))
        if (!TotpManager.verifySaltedSha256(cred.pinSalt, pin, cred.pinHash)) {
            return@withLock Result.failure(IllegalArgumentException("PIN verification failed."))
        }
        if (!TotpManager.verifyTotp(cred.totpSecret, code)) {
            return@withLock Result.failure(IllegalArgumentException("6-digit Authenticator code did not match. Check device clock & try again."))
        }
        val updatedCreds = state.credentials.map {
            if (it.uid == uid) it.copy(totpLinked = true) else it
        }
        val updatedUsers = state.users.map {
            if (it.uid == uid) it.copy(mfaEnabled = true) else it
        }
        val updatedUser = updatedUsers.first { it.uid == uid }
        val next = state.copy(
            credentials = updatedCreds,
            users = updatedUsers,
            auditLogs = appendAudit(state, updatedUser, "LINK_GOOGLE_AUTHENTICATOR", uid, "Google Authenticator TOTP linked and verified")
        )
        saveStateUnlocked(next)
        Result.success(AuthSessionResponse(token = "preview_session_${updatedUser.uid}", profile = updatedUser))
    }

    suspend fun getTotpSetupPayload(actorUid: String, targetUid: String): Result<TotpSetupPayload> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = state.users.find { it.uid == actorUid }
            ?: return@withLock Result.failure(IllegalStateException("Actor not found."))
        if (actorUid != targetUid && actor.role != UserRole.SUPER_ADMIN) {
            return@withLock Result.failure(IllegalStateException("Only Primary Admin can inspect staff 2FA setup."))
        }
        val target = state.users.find { it.uid == targetUid }
            ?: return@withLock Result.failure(IllegalArgumentException("Target account not found."))
        val cred = state.credentials.find { it.uid == targetUid }
            ?: return@withLock Result.failure(IllegalArgumentException("Credentials not found."))
        Result.success(
            TotpSetupPayload(
                uid = target.uid,
                roleLabel = target.role.name,
                secretBase32 = cred.totpSecret,
                otpAuthUri = TotpManager.buildOtpAuthUri(target.uid, cred.totpSecret),
                isAlreadyLinked = cred.totpLinked
            )
        )
    }

    suspend fun rotateTotpSecret(actorUid: String, targetUid: String, mfaCode: String): Result<TotpSetupPayload> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.MANAGE_SECURITY_SETTINGS, mfaCode, requireMfa = false)
            .getOrElse { return@withLock Result.failure(it) }
        val target = state.users.find { it.uid == targetUid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val newSecret = TotpManager.generateBase32Secret()
        val updatedCreds = state.credentials.map {
            if (it.uid == targetUid) it.copy(totpSecret = newSecret, totpLinked = false) else it
        }
        val next = state.copy(
            credentials = updatedCreds,
            auditLogs = appendAudit(state, actor, "ROTATE_TOTP_SECRET", targetUid, "Rotated Google Authenticator secret")
        )
        saveStateUnlocked(next)
        Result.success(
            TotpSetupPayload(
                uid = target.uid,
                roleLabel = target.role.name,
                secretBase32 = newSecret,
                otpAuthUri = TotpManager.buildOtpAuthUri(target.uid, newSecret),
                isAlreadyLinked = false
            )
        )
    }

    suspend fun getCompanyAndRates(): Pair<CompanyConfig, PlatformRatesConfig> = mutex.withLock {
        val state = loadStateUnlocked()
        state.companyConfig to state.ratesConfig
    }

    suspend fun buildHomeFeed(uid: String): HomeFeedResponse = mutex.withLock {
        val state = loadStateUnlocked()
        val profile = state.users.find { it.uid == uid } ?: state.users.last()
        HomeFeedResponse(
            profile = profile,
            homeBanners = state.homeBanners,
            targetProgress = TargetProgress(),
            companyConfig = state.companyConfig,
            ratesConfig = state.ratesConfig
        )
    }

    suspend fun buildJobMarketplace(): JobMarketplaceResponse = mutex.withLock {
        val state = loadStateUnlocked()
        JobMarketplaceResponse(
            categories = listOf(
                JobCategory("social", "Social Tasks"),
                JobCategory("app", "App Testing"),
                JobCategory("signup", "Sign Ups"),
                JobCategory("review", "Reviews")
            ),
            jobs = state.jobs.filter { it.status.equals("APPROVED", ignoreCase = true) },
            publisherAds = state.ads.filter { it.status in setOf("ACTIVE", "APPROVED") },
            driveOffers = state.driveOffers,
            topUpPackages = state.topUpPackages
        )
    }

    suspend fun buildResellingFeed(): ResellingFeedResponse = mutex.withLock {
        val state = loadStateUnlocked()
        ResellingFeedResponse(
            banners = state.homeBanners,
            ads = state.ads.filter { it.status in setOf("ACTIVE", "APPROVED") },
            categories = state.products.map { it.category }.distinct().ifEmpty { listOf("Electronics", "Fashion") },
            products = state.products.filter { it.status.equals("APPROVED", ignoreCase = true) }
        )
    }

    suspend fun buildNotices(): List<NoticeItem> = mutex.withLock { loadStateUnlocked().notices }
    suspend fun buildSmmPlatforms(): List<SmmPlatform> = mutex.withLock { loadStateUnlocked().smmPlatforms }

    suspend fun buildAdminDashboard(actorUid: String): Result<AdminDashboardResponse> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = state.users.find { it.uid == actorUid }
            ?: return@withLock Result.failure(IllegalStateException("Staff session invalid."))
        val actorCred = state.credentials.find { it.uid == actorUid }
        val isStaff = actor.role == UserRole.SUPER_ADMIN || actor.role == UserRole.ADMIN || actor.role == UserRole.MODERATOR
        if (!isStaff) return@withLock Result.failure(IllegalStateException("Access restricted to Admin console staff."))

        val canFullAudit = FleearnDomainEngine.hasPermission(actor.role, AdminFunction.VIEW_FULL_AUDIT_LOGS, actor.grantedPermissions)
        val canProfit = FleearnDomainEngine.hasPermission(actor.role, AdminFunction.MANAGE_COMPANY_PROFIT_SETTINGS, actor.grantedPermissions)
        val canWithdrawals = FleearnDomainEngine.hasPermission(actor.role, AdminFunction.MANAGE_WITHDRAWALS, actor.grantedPermissions)

        val isMod = actor.role == UserRole.MODERATOR
        val previewUsers = if (isMod) state.users.map { it.copy(balanceBdt = 0.0, totalWithdrawnBdt = 0.0) } else state.users
        val eco = if (isMod) EcosystemBalanceSummary(0.0, 0.0, 0.0, 0.0) else EcosystemBalanceSummary(
            totalUserBdt = state.users.filter { it.role == UserRole.USER }.sumOf { it.balanceBdt },
            totalPublisherBdt = state.users.filter { it.role == UserRole.PUBLISHER }.sumOf { it.balanceBdt },
            totalModeratorBdt = state.users.filter { it.role == UserRole.MODERATOR }.sumOf { it.balanceBdt },
            totalEcosystemBdt = state.users.filter { it.role in setOf(UserRole.USER, UserRole.PUBLISHER, UserRole.MODERATOR) }.sumOf { it.balanceBdt }
        )

        Result.success(
            AdminDashboardResponse(
                actorRole = actor.role,
                users = previewUsers,
                pendingJobs = state.jobs.filter { it.status.equals("PENDING", ignoreCase = true) },
                pendingAds = state.ads.filter { it.status.equals("PENDING", ignoreCase = true) },
                pendingProducts = state.products.filter { it.status.equals("PENDING", ignoreCase = true) },
                pendingWithdrawals = if (canWithdrawals) state.withdrawals.filter { it.status == "PENDING" } else emptyList(),
                pendingRechargesAndTopUps = state.rechargesAndTopUps.filter { it.status == "PENDING" },
                ticketsAndReports = state.ticketsAndReports,
                companyProfit = if (canProfit) state.companyProfit else null,
                auditLogs = if (canFullAudit) state.auditLogs else state.auditLogs.take(20),
                allJobs = state.jobs,
                allAds = state.ads,
                homeBanners = state.homeBanners,
                allProducts = state.products,
                notices = state.notices,
                driveOffers = state.driveOffers,
                topUpPackages = state.topUpPackages,
                smmPlatforms = state.smmPlatforms,
                smmSubmissions = if (actor.role == UserRole.MODERATOR) {
                    state.smmSubmissions.filter { it.creatorUid == actor.uid || it.creatorUid.isBlank() }
                } else {
                    state.smmSubmissions
                },
                typingSubmissions = state.typingSubmissions.filter { it.status == "PENDING" },
                companyConfig = state.companyConfig,
                ratesConfig = state.ratesConfig,
                adminTotpLinked = actorCred?.totpLinked ?: false,
                ecosystemBalance = eco,
                feedbacks = state.feedbacks,
                promoCodes = state.promoCodes,
                categories = state.categories,
                discoverGroups = state.discoverGroups,
                feedPosts = state.feedPosts,
                audioTracks = state.audioTracks,
                withdrawBanks = state.withdrawBanks,
                appUpdatePopup = state.appUpdatePopup
            )
        )
    }

    suspend fun reviewJob(actorUid: String, id: String, status: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val required = if (status == "REJECTED") AdminFunction.REJECT_MICRO_JOBS else AdminFunction.APPROVE_MICRO_JOBS
        val actor = authorize(state, actorUid, required).getOrElse { return@withLock Result.failure(it) }
        val next = state.copy(
            jobs = state.jobs.map { if (it.id == id) it.copy(status = status) else it },
            auditLogs = appendAudit(state, actor, "REVIEW_JOB_$status", id, "Micro job marked $status")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun reviewAd(actorUid: String, id: String, status: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.MANAGE_ADVERTISEMENTS).getOrElse { return@withLock Result.failure(it) }
        val mapped = if (status == "APPROVED") "ACTIVE" else status
        val next = state.copy(
            ads = state.ads.map { if (it.id == id) it.copy(status = mapped) else it },
            auditLogs = appendAudit(state, actor, "REVIEW_AD_$mapped", id, "Ad marked $mapped")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun reviewProduct(actorUid: String, id: String, status: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.APPROVE_PRODUCTS).getOrElse { return@withLock Result.failure(it) }
        val next = state.copy(
            products = state.products.map { if (it.id == id) it.copy(status = status) else it },
            auditLogs = appendAudit(state, actor, "REVIEW_PRODUCT_$status", id, "Product marked $status")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun processRecharge(actorUid: String, id: String, status: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.PROCESS_RECHARGE).getOrElse { return@withLock Result.failure(it) }
        val next = state.copy(
            rechargesAndTopUps = state.rechargesAndTopUps.map { if (it.id == id) it.copy(status = status) else it },
            auditLogs = appendAudit(state, actor, "PROCESS_RECHARGE_$status", id, "Recharge/TopUp marked $status")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun replyTicket(actorUid: String, id: String, status: String, reply: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.REPLY_SUPPORT_TICKETS).getOrElse { return@withLock Result.failure(it) }
        val next = state.copy(
            ticketsAndReports = state.ticketsAndReports.map {
                if (it.id == id) it.copy(status = status, reply = reply) else it
            },
            auditLogs = appendAudit(state, actor, "REPLY_TICKET_$status", id, reply.ifBlank { "Ticket resolved" })
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun reviewWithdrawal(actorUid: String, id: String, status: String, mfaCode: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.MANAGE_WITHDRAWALS, mfaCode, requireMfa = false)
            .getOrElse { return@withLock Result.failure(it) }
        val wd = state.withdrawals.find { it.id == id }
        val updatedProfit = if (status == "APPROVED" && wd != null) {
            state.companyProfit.copy(
                withdrawChargesBdt = state.companyProfit.withdrawChargesBdt + wd.chargeBdt,
                totalCompanyProfitBdt = state.companyProfit.totalCompanyProfitBdt + wd.chargeBdt
            )
        } else state.companyProfit
        val next = state.copy(
            withdrawals = state.withdrawals.map { if (it.id == id) it.copy(status = status) else it },
            companyProfit = updatedProfit,
            auditLogs = appendAudit(state, actor, "WITHDRAWAL_$status", wd?.uid ?: id, "Withdrawal $id $status")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun adjustBalance(actorUid: String, req: SuperAdminBalanceAdjustRequest): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.CHANGE_BALANCE, req.mfaCode, requireMfa = false)
            .getOrElse { return@withLock Result.failure(it) }
        if (req.reason.isBlank()) return@withLock Result.failure(IllegalArgumentException("Audit reason is required."))
        val target = state.users.find { it.uid == req.targetUid }
            ?: return@withLock Result.failure(IllegalArgumentException("User UID not found."))
        val newBalance = (target.balanceBdt + req.deltaBdt).coerceAtLeast(0.0)
        val next = state.copy(
            users = state.users.map { if (it.uid == req.targetUid) it.copy(balanceBdt = newBalance) else it },
            auditLogs = appendAudit(state, actor, "ADJUST_BALANCE (${req.deltaBdt})", req.targetUid, req.reason)
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun editUid(actorUid: String, req: SuperAdminUidEditRequest): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.CHANGE_UID, req.mfaCode, requireMfa = false)
            .getOrElse { return@withLock Result.failure(it) }
        if (req.currentUid == FleearnDomainEngine.PRIMARY_ADMIN_UID) {
            return@withLock Result.failure(IllegalStateException("Primary Super Admin UID cannot be modified."))
        }
        if (req.newUid.length != 10 || !req.newUid.all(Char::isDigit)) {
            return@withLock Result.failure(IllegalArgumentException("New UID must be exactly 10 digits."))
        }
        if (state.users.any { it.uid == req.newUid }) {
            return@withLock Result.failure(IllegalArgumentException("UID ${req.newUid} already exists."))
        }
        val next = state.copy(
            users = state.users.map { if (it.uid == req.currentUid) it.copy(uid = req.newUid) else it },
            credentials = state.credentials.map { if (it.uid == req.currentUid) it.copy(uid = req.newUid) else it },
            jobs = state.jobs.map { if (it.publisherUid == req.currentUid) it.copy(publisherUid = req.newUid) else it },
            products = state.products.map { if (it.publisherUid == req.currentUid) it.copy(publisherUid = req.newUid) else it },
            smmPlatforms = state.smmPlatforms.map { if (it.creatorUid == req.currentUid) it.copy(creatorUid = req.newUid) else it },
            smmSubmissions = state.smmSubmissions.map {
                it.copy(
                    userUid = if (it.userUid == req.currentUid) req.newUid else it.userUid,
                    creatorUid = if (it.creatorUid == req.currentUid) req.newUid else it.creatorUid
                )
            },
            transactions = state.transactions.map { if (it.uid == req.currentUid) it.copy(uid = req.newUid) else it },
            resellOrders = state.resellOrders.map { if (it.buyerUid == req.currentUid) it.copy(buyerUid = req.newUid) else it },
            auditLogs = appendAudit(state, actor, "CHANGE_UID -> ${req.newUid}", req.currentUid, req.reason)
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun accountAction(actorUid: String, req: SuperAdminAccountActionRequest): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val fn = when (req.action) {
            "BAN", "SUSPEND" -> AdminFunction.BAN_ACCOUNT
            "UNBAN", "ACTIVATE" -> AdminFunction.UNBAN_ACCOUNT
            "DELETE" -> AdminFunction.DELETE_ACCOUNT
            "SET_PLAN", "RENEW_PLAN" -> AdminFunction.CHANGE_MEMBERSHIP_PLAN
            else -> AdminFunction.EDIT_USER_PROFILE
        }
        val actor = authorize(state, actorUid, fn, req.mfaCode, requireMfa = false)
            .getOrElse { return@withLock Result.failure(it) }
        if (req.targetUid == FleearnDomainEngine.PRIMARY_ADMIN_UID && req.action in setOf("BAN", "SUSPEND", "DELETE")) {
            return@withLock Result.failure(IllegalStateException("Primary Super Admin cannot be banned or deleted."))
        }
        val nowMs = System.currentTimeMillis()
        val expMs = nowMs + 30L * 86_400_000L
        var updatedTxs = state.transactions
        val nextUsers = if (req.action == "DELETE") {
            state.users.filterNot { it.uid == req.targetUid }
        } else {
            state.users.map { user ->
                if (user.uid != req.targetUid) user else when (req.action) {
                    "BAN" -> user.copy(accountStatus = AccountStatus.BANNED)
                    "SUSPEND" -> user.copy(accountStatus = AccountStatus.SUSPENDED)
                    "UNBAN", "ACTIVATE" -> user.copy(accountStatus = AccountStatus.ACTIVE)
                    "ASSIGN_BADGE" -> user.copy(hasBlueVerifyBadge = true)
                    "REMOVE_BADGE" -> user.copy(hasBlueVerifyBadge = false)
                    "SET_PLAN" -> {
                        val tier = runCatching { PlanTier.valueOf(req.planTier ?: "NONE") }.getOrDefault(PlanTier.NONE)
                        if (tier == PlanTier.NONE) {
                            user.copy(activePlan = PlanTier.NONE, planDaysRemaining = 0, planPurchasedAtMs = 0L, planExpiresAtMs = 0L, planExpired = false)
                        } else {
                            user.copy(
                                activePlan = tier,
                                planDaysRemaining = 30,
                                planPurchasedAtMs = nowMs,
                                planExpiresAtMs = expMs,
                                planExpired = false,
                                hasBlueVerifyBadge = user.hasBlueVerifyBadge || tier.hasBlueVerifyBadge
                            )
                        }
                    }
                    "RENEW_PLAN" -> {
                        val tier = runCatching { PlanTier.valueOf(req.planTier ?: user.activePlan.name) }.getOrDefault(user.activePlan)
                        if (tier == PlanTier.NONE) {
                            return@withLock Result.failure(IllegalStateException("User has no plan selected to renew."))
                        }
                        updatedTxs = addTx(state, user.uid, "PLAN_RENEW", "Admin Renewed ${tier.displayName} Plan (30 Days)", 0.0, isCredit = true)
                        user.copy(
                            activePlan = tier,
                            planDaysRemaining = 30,
                            planPurchasedAtMs = nowMs,
                            planExpiresAtMs = expMs,
                            planExpired = false,
                            hasBlueVerifyBadge = user.hasBlueVerifyBadge || tier.hasBlueVerifyBadge
                        )
                    }
                    else -> user
                }
            }
        }
        val nextCreds = if (req.action == "DELETE") {
            state.credentials.filterNot { it.uid == req.targetUid }
        } else state.credentials

        val next = state.copy(
            users = nextUsers,
            credentials = nextCreds,
            transactions = updatedTxs,
            auditLogs = appendAudit(state, actor, "ACCOUNT_${req.action}", req.targetUid, req.reason)
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun editUserFull(actorUid: String, req: AdminEditUserFullRequest): Result<UserProfile> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.EDIT_USER_PROFILE, req.mfaCode, requireMfa = false)
            .getOrElse { return@withLock Result.failure(it) }
        val existing = state.users.find { it.uid == req.targetUid }
            ?: return@withLock Result.failure(IllegalArgumentException("User not found."))
        val tier = runCatching { PlanTier.valueOf(req.planTier) }.getOrDefault(existing.activePlan)
        val status = runCatching { AccountStatus.valueOf(req.accountStatus) }.getOrDefault(existing.accountStatus)
        val safeStatus = if (existing.uid == FleearnDomainEngine.PRIMARY_ADMIN_UID) AccountStatus.ACTIVE else status
        val nowMs = System.currentTimeMillis()
        val (daysLeft, purchasedMs, expiresMs, expiredFlag) = when {
            tier == PlanTier.NONE -> listOf(0, 0L, 0L, false)
            existing.activePlan != tier || existing.planExpired || existing.planExpiresAtMs <= 0L ->
                listOf(30, nowMs, nowMs + 30L * 86_400_000L, false)
            else -> listOf(existing.planDaysRemaining, existing.planPurchasedAtMs, existing.planExpiresAtMs, existing.planExpired)
        }
        val updated = existing.copy(
            name = req.name.trim(),
            mobile = req.mobile.trim(),
            email = req.email.trim(),
            address = req.address.trim(),
            country = req.country.trim(),
            activePlan = tier,
            planDaysRemaining = daysLeft as Int,
            planPurchasedAtMs = purchasedMs as Long,
            planExpiresAtMs = expiresMs as Long,
            planExpired = expiredFlag as Boolean,
            hasBlueVerifyBadge = req.hasBlueVerifyBadge,
            accountStatus = safeStatus
        )
        val next = state.copy(
            users = state.users.map { if (it.uid == req.targetUid) updated else it },
            auditLogs = appendAudit(state, actor, "EDIT_USER_PROFILE", req.targetUid, req.reason)
        )
        saveStateUnlocked(next)
        Result.success(updated)
    }

    suspend fun createStaff(actorUid: String, req: SuperAdminCreateStaffRequest): Result<UserProfile> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.MANAGE_STAFF_ACCOUNTS, req.mfaCode, requireMfa = false)
            .getOrElse { return@withLock Result.failure(it) }
        if (actor.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID) {
            return@withLock Result.failure(IllegalStateException("Only Primary Admin (${FleearnDomainEngine.PRIMARY_ADMIN_UID}) can create staff accounts."))
        }
        if (req.pin.length != 6 || !req.pin.all(Char::isDigit)) {
            return@withLock Result.failure(IllegalArgumentException("Staff PIN must be exactly 6 digits."))
        }
        val targetRole = when (req.role.uppercase()) {
            "ADMIN" -> UserRole.ADMIN
            else -> UserRole.MODERATOR
        }
        val perms = req.permissions.mapNotNull { name -> runCatching { AdminFunction.valueOf(name) }.getOrNull() }
        val serial = state.users.size + 10
        var generatedUid = FleearnDomainEngine.generateUid(serial, req.mobile)
        while (state.users.any { it.uid == generatedUid }) {
            generatedUid = FleearnDomainEngine.generateUid((100..9999).random(), req.mobile)
        }
        val salt = TotpManager.generateSalt()
        val pinHash = TotpManager.sha256WithSalt(salt, req.pin)
        val totpSecret = TotpManager.generateBase32Secret()
        val newStaff = UserProfile(
            uid = generatedUid,
            role = targetRole,
            name = req.name.trim(),
            mobile = req.mobile.trim(),
            address = state.companyConfig.address,
            email = req.email.trim(),
            gender = "Other",
            age = 24,
            country = "Bangladesh",
            activePlan = PlanTier.PREMIUM,
            hasBlueVerifyBadge = true,
            accountStatus = AccountStatus.ACTIVE,
            createdAtIso = nowIso().substringBefore(" "),
            mfaEnabled = req.requireTotp,
            grantedPermissions = perms
        )
        val newCred = PreviewCredentialRecord(
            uid = generatedUid,
            pinSalt = salt,
            pinHash = pinHash,
            totpSecret = totpSecret,
            totpLinked = false
        )
        val next = state.copy(
            users = state.users + newStaff,
            credentials = state.credentials + newCred,
            auditLogs = appendAudit(
                state,
                actor,
                "CREATE_${targetRole.name}",
                generatedUid,
                "Granted ${perms.size} permission(s); TOTP required=${req.requireTotp}"
            )
        )
        saveStateUnlocked(next)
        Result.success(newStaff)
    }

    suspend fun updateStaffPermissions(actorUid: String, req: AdminUpdateStaffPermissionsRequest): Result<UserProfile> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.MANAGE_STAFF_ACCOUNTS, req.mfaCode, requireMfa = false)
            .getOrElse { return@withLock Result.failure(it) }
        if (actor.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID) {
            return@withLock Result.failure(IllegalStateException("Only Primary Admin can modify moderator permissions."))
        }
        val existing = state.users.find { it.uid == req.targetUid }
            ?: return@withLock Result.failure(IllegalArgumentException("Staff account not found."))
        val perms = req.permissions.mapNotNull { name -> runCatching { AdminFunction.valueOf(name) }.getOrNull() }
        val updated = existing.copy(
            mfaEnabled = req.requireTotp,
            grantedPermissions = perms
        )
        val updatedCreds = state.credentials.map { cred ->
            if (cred.uid != req.targetUid) cred else {
                val resetPin = req.resetPin?.trim()
                if (!resetPin.isNullOrBlank() && resetPin.length == 6 && resetPin.all(Char::isDigit)) {
                    val newSalt = TotpManager.generateSalt()
                    cred.copy(pinSalt = newSalt, pinHash = TotpManager.sha256WithSalt(newSalt, resetPin))
                } else cred
            }
        }
        val next = state.copy(
            users = state.users.map { if (it.uid == req.targetUid) updated else it },
            credentials = updatedCreds,
            auditLogs = appendAudit(state, actor, "UPDATE_STAFF_PERMISSIONS", req.targetUid, "Updated permissions (${perms.size}) & 2FA=${req.requireTotp}")
        )
        saveStateUnlocked(next)
        Result.success(updated)
    }

    suspend fun revokeStaff(actorUid: String, targetUid: String, mfaCode: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.MANAGE_STAFF_ACCOUNTS, mfaCode, requireMfa = false)
            .getOrElse { return@withLock Result.failure(it) }
        if (targetUid == FleearnDomainEngine.PRIMARY_ADMIN_UID) {
            return@withLock Result.failure(IllegalStateException("Cannot revoke Primary Super Admin."))
        }
        val next = state.copy(
            users = state.users.map { if (it.uid == targetUid) it.copy(accountStatus = AccountStatus.SUSPENDED) else it },
            auditLogs = appendAudit(state, actor, "REVOKE_STAFF_SESSION", targetUid, "Suspended staff access")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    // --- Full Content & Marketplace CRUD ---
    suspend fun upsertJob(actorUid: String, req: AdminUpsertJobRequest): Result<MicroJob> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.EDIT_CONTENT_MARKETPLACE).getOrElse { return@withLock Result.failure(it) }
        val existing = req.id?.let { id -> state.jobs.find { it.id == id } }
        val item = MicroJob(
            id = existing?.id ?: "job_${UUID.randomUUID().toString().take(8)}",
            publisherUid = existing?.publisherUid ?: actor.uid,
            title = req.title.trim(),
            description = req.description.trim(),
            categoryId = req.categoryId.trim(),
            categoryName = req.categoryName.trim(),
            thumbnails = existing?.thumbnails ?: emptyList(),
            proofFields = req.proofFields,
            pricePerSlotBdt = req.pricePerSlotBdt.coerceAtLeast(0.5),
            totalSlots = req.totalSlots.coerceAtLeast(1),
            remainingSlots = req.remainingSlots.coerceIn(0, req.totalSlots.coerceAtLeast(1)),
            status = req.status,
            regionType = req.regionType
        )
        val updatedList = if (existing != null) state.jobs.map { if (it.id == item.id) item else it } else listOf(item) + state.jobs
        saveStateUnlocked(state.copy(jobs = updatedList, auditLogs = appendAudit(state, actor, "UPSERT_JOB", item.id, item.title)))
        Result.success(item)
    }

    suspend fun deleteJob(actorUid: String, id: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.EDIT_CONTENT_MARKETPLACE).getOrElse { return@withLock Result.failure(it) }
        saveStateUnlocked(state.copy(jobs = state.jobs.filterNot { it.id == id }, auditLogs = appendAudit(state, actor, "DELETE_JOB", id, "Deleted micro job")))
        Result.success(Unit)
    }

    suspend fun upsertAd(actorUid: String, req: AdminUpsertAdRequest): Result<AdBannerItem> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.MANAGE_ADVERTISEMENTS).getOrElse { return@withLock Result.failure(it) }
        val existing = req.id?.let { id -> state.ads.find { it.id == id } }
        val item = AdBannerItem(
            id = existing?.id ?: "ad_${UUID.randomUUID().toString().take(8)}",
            publisherUid = existing?.publisherUid ?: actor.uid,
            mediaUrl = req.mediaUrl.trim(),
            isVideo = req.isVideo,
            title = req.title.trim(),
            durationDays = req.durationDays.coerceAtLeast(0),
            durationHours = req.durationHours.coerceAtLeast(1),
            status = req.status
        )
        val updatedList = if (existing != null) state.ads.map { if (it.id == item.id) item else it } else listOf(item) + state.ads
        saveStateUnlocked(state.copy(ads = updatedList, auditLogs = appendAudit(state, actor, "UPSERT_AD", item.id, item.title)))
        Result.success(item)
    }

    suspend fun deleteAd(actorUid: String, id: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.MANAGE_ADVERTISEMENTS).getOrElse { return@withLock Result.failure(it) }
        saveStateUnlocked(state.copy(ads = state.ads.filterNot { it.id == id }, auditLogs = appendAudit(state, actor, "DELETE_AD", id, "Deleted advertisement")))
        Result.success(Unit)
    }

    suspend fun upsertBanner(actorUid: String, req: AdminUpsertBannerRequest): Result<BannerItem> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.EDIT_CONTENT_MARKETPLACE).getOrElse { return@withLock Result.failure(it) }
        val existing = req.id?.let { id -> state.homeBanners.find { it.id == id } }
        val item = BannerItem(
            id = existing?.id ?: "bn_${UUID.randomUUID().toString().take(8)}",
            imageUrl = req.imageUrl.trim(),
            title = req.title.trim(),
            targetUrl = req.targetUrl?.trim()?.takeIf { it.isNotEmpty() }
        )
        val updatedList = if (existing != null) state.homeBanners.map { if (it.id == item.id) item else it } else listOf(item) + state.homeBanners
        saveStateUnlocked(state.copy(homeBanners = updatedList, auditLogs = appendAudit(state, actor, "UPSERT_BANNER", item.id, item.title)))
        Result.success(item)
    }

    suspend fun deleteBanner(actorUid: String, id: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.EDIT_CONTENT_MARKETPLACE).getOrElse { return@withLock Result.failure(it) }
        saveStateUnlocked(state.copy(homeBanners = state.homeBanners.filterNot { it.id == id }, auditLogs = appendAudit(state, actor, "DELETE_BANNER", id, "Deleted home banner")))
        Result.success(Unit)
    }

    suspend fun upsertProduct(actorUid: String, req: AdminUpsertProductRequest): Result<ResellProduct> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.EDIT_CONTENT_MARKETPLACE).getOrElse { return@withLock Result.failure(it) }
        val existing = req.id?.let { id -> state.products.find { it.id == id } }
        val item = ResellProduct(
            id = existing?.id ?: "prod_${UUID.randomUUID().toString().take(8)}",
            productCode = req.productCode.trim(),
            publisherUid = existing?.publisherUid ?: actor.uid,
            title = req.title.trim(),
            description = req.description.trim(),
            category = req.category.trim(),
            images = existing?.images ?: emptyList(),
            variants = req.variants,
            adminPriceBdt = req.adminPriceBdt.coerceAtLeast(1.0),
            resellPriceBdt = req.resellPriceBdt.coerceAtLeast(req.adminPriceBdt),
            stockSlots = req.stockSlots.coerceAtLeast(0),
            regionType = req.regionType,
            status = req.status
        )
        val updatedList = if (existing != null) state.products.map { if (it.id == item.id) item else it } else listOf(item) + state.products
        saveStateUnlocked(state.copy(products = updatedList, auditLogs = appendAudit(state, actor, "UPSERT_PRODUCT", item.id, item.title)))
        Result.success(item)
    }

    suspend fun deleteProduct(actorUid: String, id: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.EDIT_CONTENT_MARKETPLACE).getOrElse { return@withLock Result.failure(it) }
        saveStateUnlocked(state.copy(products = state.products.filterNot { it.id == id }, auditLogs = appendAudit(state, actor, "DELETE_PRODUCT", id, "Deleted resell product")))
        Result.success(Unit)
    }

    suspend fun upsertNotice(actorUid: String, req: AdminUpsertNoticeRequest): Result<NoticeItem> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.MANAGE_NOTICES).getOrElse { return@withLock Result.failure(it) }
        val existing = req.id?.let { id -> state.notices.find { it.id == id } }
        val item = NoticeItem(
            id = existing?.id ?: "ntc_${UUID.randomUUID().toString().take(8)}",
            title = req.title.trim(),
            bodyText = req.bodyText.trim(),
            attachmentUrl = req.attachmentUrl?.trim()?.takeIf { it.isNotEmpty() },
            attachmentType = req.attachmentType,
            createdAtIso = existing?.createdAtIso ?: nowIso()
        )
        val updatedList = if (existing != null) state.notices.map { if (it.id == item.id) item else it } else listOf(item) + state.notices
        saveStateUnlocked(state.copy(notices = updatedList, auditLogs = appendAudit(state, actor, "UPSERT_NOTICE", item.id, item.title)))
        Result.success(item)
    }

    suspend fun deleteNotice(actorUid: String, id: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.MANAGE_NOTICES).getOrElse { return@withLock Result.failure(it) }
        saveStateUnlocked(state.copy(notices = state.notices.filterNot { it.id == id }, auditLogs = appendAudit(state, actor, "DELETE_NOTICE", id, "Deleted notice")))
        Result.success(Unit)
    }

    // --- Services, Rates & Company Settings CRUD ---
    suspend fun upsertDriveOffer(actorUid: String, req: AdminUpsertDriveOfferRequest): Result<DriveOffer> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.EDIT_SERVICES_AND_RATES).getOrElse { return@withLock Result.failure(it) }
        val existing = req.id?.let { id -> state.driveOffers.find { it.id == id } }
        val item = DriveOffer(
            id = existing?.id ?: "drv_${UUID.randomUUID().toString().take(8)}",
            operatorName = req.operatorName.trim(),
            title = req.title.trim(),
            dataGb = req.dataGb.trim(),
            voiceMinutes = req.voiceMinutes.trim(),
            validityDays = req.validityDays.coerceAtLeast(1),
            priceBdt = req.priceBdt.coerceAtLeast(1.0),
            commissionProfitBdt = req.commissionProfitBdt.coerceAtLeast(0.0)
        )
        val updatedList = if (existing != null) state.driveOffers.map { if (it.id == item.id) item else it } else listOf(item) + state.driveOffers
        saveStateUnlocked(state.copy(driveOffers = updatedList, auditLogs = appendAudit(state, actor, "UPSERT_DRIVE_OFFER", item.id, item.title)))
        Result.success(item)
    }

    suspend fun deleteDriveOffer(actorUid: String, id: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.EDIT_SERVICES_AND_RATES).getOrElse { return@withLock Result.failure(it) }
        saveStateUnlocked(state.copy(driveOffers = state.driveOffers.filterNot { it.id == id }, auditLogs = appendAudit(state, actor, "DELETE_DRIVE_OFFER", id, "Deleted drive offer")))
        Result.success(Unit)
    }

    suspend fun upsertTopUpPackage(actorUid: String, req: AdminUpsertTopUpPackageRequest): Result<TopUpPackage> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.EDIT_SERVICES_AND_RATES).getOrElse { return@withLock Result.failure(it) }
        val existing = req.id?.let { id -> state.topUpPackages.find { it.id == id } }
        val item = TopUpPackage(
            id = existing?.id ?: "top_${UUID.randomUUID().toString().take(8)}",
            gameName = req.gameName.trim(),
            diamondsLabel = req.diamondsLabel.trim(),
            priceBdt = req.priceBdt.coerceAtLeast(1.0),
            cashbackBdt = req.cashbackBdt.coerceAtLeast(0.0)
        )
        val updatedList = if (existing != null) state.topUpPackages.map { if (it.id == item.id) item else it } else listOf(item) + state.topUpPackages
        saveStateUnlocked(state.copy(topUpPackages = updatedList, auditLogs = appendAudit(state, actor, "UPSERT_TOPUP_PKG", item.id, "${item.gameName} ${item.diamondsLabel}")))
        Result.success(item)
    }

    suspend fun deleteTopUpPackage(actorUid: String, id: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.EDIT_SERVICES_AND_RATES).getOrElse { return@withLock Result.failure(it) }
        saveStateUnlocked(state.copy(topUpPackages = state.topUpPackages.filterNot { it.id == id }, auditLogs = appendAudit(state, actor, "DELETE_TOPUP_PKG", id, "Deleted top-up package")))
        Result.success(Unit)
    }

    suspend fun upsertSmmPlatform(actorUid: String, req: AdminUpsertSmmPlatformRequest): Result<SmmPlatform> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorizeAny(state, actorUid, listOf(AdminFunction.EDIT_SERVICES_AND_RATES, AdminFunction.CREATE_SMM))
            .getOrElse { return@withLock Result.failure(it) }
        val existing = req.id?.let { id -> state.smmPlatforms.find { it.id == id } }
        if (existing != null && existing.creatorUid.isNotBlank() && existing.creatorUid != actor.uid && actor.role != UserRole.SUPER_ADMIN) {
            return@withLock Result.failure(IllegalStateException("Only the SMM creator can edit this task."))
        }
        val cleanedFields = req.credentialFields.map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty {
            listOf("Credential", "Password")
        }
        val reward = req.rewardPriceBdt.coerceAtLeast(0.1)
        val totalSlots = req.totalSlots.coerceAtLeast(1)
        var nextRemaining = existing?.remainingSlots ?: totalSlots
        var updatedUsers = state.users
        var updatedTxs = state.transactions
        var updatedProfit = state.companyProfit

        if (existing == null) {
            val escrow = totalSlots * reward
            val fee = FleearnDomainEngine.SMM_PLACEMENT_FEE_BDT
            val totalRequired = escrow + fee
            if (actor.balanceBdt < totalRequired) {
                return@withLock Result.failure(
                    IllegalStateException("Insufficient balance (${String.format("%.2f", totalRequired)} BDT/FSD needed including 20.00 placement fee). Deposit first.")
                )
            }
            updatedUsers = updatedUsers.map { u ->
                if (u.uid == actor.uid) u.copy(balanceBdt = u.balanceBdt - totalRequired) else u
            }
            updatedTxs = addTx(state, actor.uid, "SMM_ESCROW", "SMM Slot Escrow (${req.name}: $totalSlots slots + 20 fee)", escrow, isCredit = false, feeBdt = fee)
            updatedProfit = updatedProfit.copy(
                jobPostFeesBdt = updatedProfit.jobPostFeesBdt + fee,
                totalCompanyProfitBdt = updatedProfit.totalCompanyProfitBdt + fee
            )
            nextRemaining = totalSlots
        } else if (totalSlots > existing.totalSlots) {
            val delta = totalSlots - existing.totalSlots
            val deltaEscrow = delta * reward
            if (actor.balanceBdt < deltaEscrow) {
                return@withLock Result.failure(IllegalStateException("Insufficient balance ($deltaEscrow BDT/FSD needed for +$delta slots). Deposit first."))
            }
            updatedUsers = updatedUsers.map { u ->
                if (u.uid == actor.uid) u.copy(balanceBdt = u.balanceBdt - deltaEscrow) else u
            }
            updatedTxs = addTx(state, actor.uid, "SMM_ESCROW", "Added $delta SMM Slots (${req.name})", deltaEscrow, isCredit = false)
            nextRemaining = existing.remainingSlots + delta
        }

        val item = SmmPlatform(
            id = existing?.id ?: "smm_${UUID.randomUUID().toString().take(8)}",
            name = req.name.trim(),
            instructions = req.instructions.trim(),
            rewardPriceBdt = reward,
            tutorialVideoUrl = req.tutorialVideoUrl?.trim()?.takeIf { it.isNotEmpty() },
            credentialFields = cleanedFields,
            creatorUid = existing?.creatorUid?.takeIf { it.isNotBlank() } ?: actor.uid,
            totalSlots = totalSlots,
            remainingSlots = nextRemaining,
            availableEmailCount = 0
        )
        val updatedList = if (existing != null) state.smmPlatforms.map { if (it.id == item.id) item else it } else listOf(item) + state.smmPlatforms
        saveStateUnlocked(
            state.copy(
                users = updatedUsers,
                transactions = updatedTxs,
                companyProfit = updatedProfit,
                smmPlatforms = updatedList,
                auditLogs = appendAudit(state, actor, "UPSERT_SMM_PLATFORM", item.id, item.name)
            )
        )
        Result.success(item)
    }

    suspend fun deleteSmmPlatform(actorUid: String, id: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorizeAny(state, actorUid, listOf(AdminFunction.EDIT_SERVICES_AND_RATES, AdminFunction.CREATE_SMM))
            .getOrElse { return@withLock Result.failure(it) }
        val existing = state.smmPlatforms.find { it.id == id }
        if (existing != null && existing.creatorUid.isNotBlank() && existing.creatorUid != actor.uid && actor.role != UserRole.SUPER_ADMIN) {
            return@withLock Result.failure(IllegalStateException("You can only delete your own SMM tasks."))
        }
        var updatedUsers = state.users
        var updatedTxs = state.transactions
        if (existing != null && existing.remainingSlots > 0 && existing.creatorUid.isNotBlank()) {
            val refund = existing.remainingSlots * existing.rewardPriceBdt
            if (refund > 0.0) {
                updatedUsers = updatedUsers.map { u ->
                    if (u.uid == existing.creatorUid) u.copy(balanceBdt = u.balanceBdt + refund) else u
                }
                updatedTxs = addTx(state, existing.creatorUid, "SMM_REFUND", "SMM Deleted Escrow Refund (${existing.name})", refund, isCredit = true)
            }
        }
        saveStateUnlocked(
            state.copy(
                users = updatedUsers,
                transactions = updatedTxs,
                smmPlatforms = state.smmPlatforms.filterNot { it.id == id },
                auditLogs = appendAudit(state, actor, "DELETE_SMM_PLATFORM", id, "Deleted SMM platform")
            )
        )
        Result.success(Unit)
    }

    suspend fun updateCompanyAndRates(actorUid: String, req: AdminCompanyAndRatesUpdateRequest): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.MANAGE_APP_SETTINGS, req.mfaCode, requireMfa = false)
            .getOrElse { return@withLock Result.failure(it) }
        val next = state.copy(
            companyConfig = CompanyConfig(
                companyName = req.companyConfig.companyName.trim().ifBlank { "Fleearn Bangladesh Ltd." },
                email = req.companyConfig.email.trim().ifBlank { "hello.fleearn@yahoo.com" },
                address = req.companyConfig.address.trim().ifBlank { "Chittagong, Bangladesh" },
                website = req.companyConfig.website.trim().ifBlank { "www.fleearn.site" }
            ),
            ratesConfig = req.ratesConfig,
            auditLogs = appendAudit(state, actor, "UPDATE_COMPANY_AND_RATES", null, "Updated company info & platform fees")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    // --- User / Moderator Wallet, Quiz, SMM Submissions, Jobs & Reselling ---
    suspend fun createPendingDeposit(uid: String, amountBdt: Double, transactionRef: String): Result<Unit> = mutex.withLock {
        if (amountBdt <= 0.0) return@withLock Result.failure(IllegalArgumentException("Enter a valid deposit amount."))
        val state = loadStateUnlocked()
        state.users.find { it.uid == uid } ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        saveStateUnlocked(state.copy(pendingDeposits = state.pendingDeposits + (transactionRef to amountBdt)))
        Result.success(Unit)
    }

    suspend fun completePendingDeposit(uid: String, transactionRef: String): Result<UserProfile> = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val amountBdt = state.pendingDeposits[transactionRef]
            ?: return@withLock Result.failure(IllegalStateException("Pending deposit reference not found or already verified."))
        val updatedUser = user.copy(balanceBdt = user.balanceBdt + amountBdt)
        val next = state.copy(
            users = state.users.map { if (it.uid == uid) updatedUser else it },
            pendingDeposits = state.pendingDeposits - transactionRef,
            transactions = addTx(state, uid, "DEPOSIT", "Nagorik Pay Deposit ($transactionRef)", amountBdt, isCredit = true),
            auditLogs = appendAudit(state, updatedUser, "NAGORIK_DEPOSIT", uid, "Auto-credited $amountBdt BDT ($transactionRef)")
        )
        saveStateUnlocked(next)
        Result.success(updatedUser)
    }

    suspend fun purchasePlan(uid: String, tier: PlanTier, promoCode: String? = null): Result<PlanPurchaseResponse> = mutex.withLock {
        if (tier == PlanTier.NONE) return@withLock Result.failure(IllegalArgumentException("Select a valid membership plan."))
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val promo = promoCode?.trim()?.takeIf { it.isNotBlank() }?.let { code ->
            state.promoCodes.firstOrNull { it.active && it.code.equals(code, ignoreCase = true) }
        }
        val discount = promo?.discountBdt ?: 0.0
        val netPrice = FleearnDomainEngine.applyPromoDiscount(tier.lifetimePriceBdt, discount)
        if (user.balanceBdt < netPrice) {
            return@withLock Result.failure(IllegalStateException("Insufficient balance (${user.balanceBdt} BDT). Deposit $netPrice BDT first."))
        }
        val nowMs = System.currentTimeMillis()
        val expiresMs = nowMs + 30L * 86_400_000L
        val updatedUser = user.copy(
            balanceBdt = user.balanceBdt - netPrice,
            activePlan = tier,
            planDaysRemaining = 30,
            planPurchasedAtMs = nowMs,
            planExpiresAtMs = expiresMs,
            planExpired = false,
            hasBlueVerifyBadge = user.hasBlueVerifyBadge || tier.hasBlueVerifyBadge
        )
        val next = state.copy(
            users = state.users.map { if (it.uid == uid) updatedUser else it },
            transactions = addTx(state, uid, "PLAN_UPGRADE", "Activated ${tier.displayName} Plan", netPrice, isCredit = false),
            auditLogs = appendAudit(state, updatedUser, "PLAN_ACTIVATE_${tier.name}", uid, "Purchased ${tier.displayName} plan")
        )
        saveStateUnlocked(next)
        Result.success(
            PlanPurchaseResponse(
                profile = updatedUser,
                originalPriceBdt = tier.lifetimePriceBdt,
                discountBdt = discount,
                netPaidBdt = netPrice,
                promoApplied = promo?.code,
                purchasedAtMs = nowMs,
                expiresAtMs = expiresMs
            )
        )
    }

    suspend fun renewPlan(uid: String): Result<UserProfile> = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        if (user.activePlan == PlanTier.NONE) {
            return@withLock Result.failure(IllegalStateException("No active plan to renew."))
        }
        val fee = user.activePlan.monthlyRenewFeeBdt
        if (user.balanceBdt < fee) {
            return@withLock Result.failure(IllegalStateException("Insufficient balance to renew (${fee} BDT required)."))
        }
        val updatedUser = user.copy(
            balanceBdt = user.balanceBdt - fee,
            planDaysRemaining = user.planDaysRemaining + 30
        )
        val next = state.copy(
            users = state.users.map { if (it.uid == uid) updatedUser else it },
            transactions = addTx(state, uid, "PLAN_RENEW", "Renewed ${user.activePlan.displayName} Plan", fee, isCredit = false)
        )
        saveStateUnlocked(next)
        Result.success(updatedUser)
    }

    suspend fun fetchTransactions(uid: String): List<TransactionRecord> = mutex.withLock {
        loadStateUnlocked().transactions.filter { it.uid == uid }
    }

    suspend fun submitWithdraw(uid: String, req: WithdrawSubmitRequest): Result<UserProfile> = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val cred = state.credentials.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Credentials not found."))
        if (!TotpManager.verifySaltedSha256(cred.pinSalt, req.pin, cred.pinHash)) {
            return@withLock Result.failure(IllegalArgumentException("Incorrect 6-digit PIN."))
        }
        val err = FleearnDomainEngine.validateWithdrawal(req.amountBdt, user.activePlan, user.monthlyWithdrawalsUsed, user.balanceBdt)
        if (err != null) return@withLock Result.failure(IllegalArgumentException(err))

        val charge = FleearnDomainEngine.calculateWithdrawalCharge(req.amountBdt)
        val net = (req.amountBdt - charge).coerceAtLeast(0.0)
        val updatedUser = user.copy(
            balanceBdt = (user.balanceBdt - req.amountBdt).coerceAtLeast(0.0),
            monthlyWithdrawalsUsed = user.monthlyWithdrawalsUsed + 1
        )
        val wd = WithdrawalRequest(
            id = "wd_${UUID.randomUUID().toString().take(8)}",
            uid = uid,
            method = req.method,
            walletNumber = req.walletNumber,
            bankDetails = req.bankDetails,
            grossAmountBdt = req.amountBdt,
            chargeBdt = charge,
            netPayableBdt = net,
            status = "PENDING",
            createdAtIso = nowIso().substringBefore(" ")
        )
        val next = state.copy(
            users = state.users.map { if (it.uid == uid) updatedUser else it },
            withdrawals = listOf(wd) + state.withdrawals,
            transactions = addTx(state, uid, "WITHDRAW", "${req.method} Withdrawal (${req.walletNumber})", req.amountBdt, isCredit = false, feeBdt = charge)
        )
        saveStateUnlocked(next)
        Result.success(updatedUser)
    }

    suspend fun sendMoney(uid: String, req: SendMoneyRequest): Result<UserProfile> = mutex.withLock {
        val state = loadStateUnlocked()
        val sender = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val receiver = state.users.find { it.uid == req.receiverUid }
            ?: return@withLock Result.failure(IllegalArgumentException("Receiver UID not found."))
        if (receiver.uid == sender.uid) {
            return@withLock Result.failure(IllegalArgumentException("Cannot send money to your own UID."))
        }
        val cred = state.credentials.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Credentials not found."))
        if (!TotpManager.verifySaltedSha256(cred.pinSalt, req.pin, cred.pinHash)) {
            return@withLock Result.failure(IllegalArgumentException("Incorrect 6-digit PIN."))
        }
        val fee = state.ratesConfig.sendMoneyFeeBdt
        val total = req.amountBdt + fee
        if (req.amountBdt <= 0 || sender.balanceBdt < total) {
            return@withLock Result.failure(IllegalStateException("Insufficient balance (need $total BDT including $fee BDT fee)."))
        }
        val updatedSender = sender.copy(balanceBdt = sender.balanceBdt - total)
        val updatedReceiver = receiver.copy(balanceBdt = receiver.balanceBdt + req.amountBdt)
        var txs = addTx(state, sender.uid, "SEND_MONEY", "Sent to ${receiver.uid}", req.amountBdt, isCredit = false, feeBdt = fee)
        txs = listOf(
            TransactionRecord(
                id = "tx_${UUID.randomUUID().toString().take(8)}",
                uid = receiver.uid,
                type = "RECEIVE_MONEY",
                title = "Received from ${sender.uid}",
                amountBdt = req.amountBdt,
                isCredit = true,
                status = "COMPLETED",
                createdAtIso = nowIso()
            )
        ) + txs
        val next = state.copy(
            users = state.users.map {
                when (it.uid) {
                    sender.uid -> updatedSender
                    receiver.uid -> updatedReceiver
                    else -> it
                }
            },
            transactions = txs.take(300)
        )
        saveStateUnlocked(next)
        Result.success(updatedSender)
    }

    suspend fun creditQuizReward(uid: String, dateKey: String, rewardBdt: Double): Result<UserProfile> = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val updatedUser = user.copy(balanceBdt = user.balanceBdt + rewardBdt)
        val next = state.copy(
            users = state.users.map { if (it.uid == uid) updatedUser else it },
            transactions = addTx(state, uid, "QUIZ_REWARD", "Daily Quiz Job ($dateKey)", rewardBdt, isCredit = true),
            auditLogs = appendAudit(state, updatedUser, "QUIZ_REWARD", uid, "Credited $rewardBdt BDT for Daily Quiz ($dateKey)")
        )
        saveStateUnlocked(next)
        Result.success(updatedUser)
    }

    suspend fun submitSmmOrder(uid: String, req: SmmOrderSubmitRequest): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val platform = state.smmPlatforms.find { it.id == req.platformId }
            ?: return@withLock Result.failure(IllegalArgumentException("SMM platform not found."))
        if (platform.totalSlots > 0 && platform.remainingSlots <= 0) {
            return@withLock Result.failure(IllegalStateException("All slots for this SMM task are filled."))
        }
        val entries = req.entries.ifEmpty {
            listOfNotNull(
                req.credential.takeIf { it.isNotBlank() }?.let { SmmFieldEntry("Credential", it) },
                req.password.takeIf { it.isNotBlank() }?.let { SmmFieldEntry("Password", it) }
            )
        }.filter { it.value.isNotBlank() }
        if (entries.isEmpty()) {
            return@withLock Result.failure(IllegalArgumentException("Please fill in the required SMM boxes."))
        }
        val submission = SmmSubmission(
            id = "smsub_${UUID.randomUUID().toString().take(8)}",
            platformId = platform.id,
            platformName = platform.name,
            creatorUid = platform.creatorUid,
            userUid = user.uid,
            userName = user.name,
            entries = entries,
            rewardPriceBdt = platform.rewardPriceBdt,
            status = "PENDING",
            createdAtIso = nowIso()
        )
        val updatedPlatforms = if (platform.totalSlots > 0) {
            state.smmPlatforms.map {
                if (it.id == platform.id) it.copy(remainingSlots = (it.remainingSlots - 1).coerceAtLeast(0)) else it
            }
        } else state.smmPlatforms
        val next = state.copy(
            smmPlatforms = updatedPlatforms,
            smmSubmissions = listOf(submission) + state.smmSubmissions,
            auditLogs = appendAudit(state, user, "SUBMIT_SMM", platform.id, "Submitted ${platform.name}")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun reviewSmmSubmission(actorUid: String, submissionId: String, status: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorizeAny(state, actorUid, listOf(AdminFunction.EDIT_SERVICES_AND_RATES, AdminFunction.CREATE_SMM))
            .getOrElse { return@withLock Result.failure(it) }
        val sub = state.smmSubmissions.find { it.id == submissionId }
            ?: return@withLock Result.failure(IllegalArgumentException("Submission not found."))
        if (sub.status != "PENDING") {
            return@withLock Result.failure(IllegalStateException("Submission already ${sub.status}."))
        }
        if (sub.creatorUid.isNotBlank() && sub.creatorUid != actor.uid) {
            return@withLock Result.failure(IllegalStateException("Only the SMM task creator can approve or reject this submission."))
        }
        val platform = state.smmPlatforms.find { it.id == sub.platformId }
        val isEscrowed = platform != null && platform.totalSlots > 0
        var updatedUsers = state.users
        var updatedPlatforms = state.smmPlatforms
        var txs = state.transactions
        if (status == "APPROVED") {
            val worker = state.users.find { it.uid == sub.userUid }
                ?: return@withLock Result.failure(IllegalArgumentException("Submitting user no longer exists."))
            if (!isEscrowed) {
                if (actor.balanceBdt < sub.rewardPriceBdt) {
                    return@withLock Result.failure(
                        IllegalStateException(
                            "Insufficient balance (${actor.balanceBdt} BDT/FSD). Deposit at least ${sub.rewardPriceBdt} BDT/FSD to approve."
                        )
                    )
                }
                updatedUsers = updatedUsers.map { u ->
                    when (u.uid) {
                        actor.uid -> u.copy(balanceBdt = (u.balanceBdt - sub.rewardPriceBdt).coerceAtLeast(0.0))
                        worker.uid -> u.copy(balanceBdt = u.balanceBdt + sub.rewardPriceBdt)
                        else -> u
                    }
                }
                txs = listOf(
                    TransactionRecord(
                        id = "tx_${UUID.randomUUID().toString().take(8)}",
                        uid = actor.uid,
                        type = "SMM_PAYOUT",
                        title = "SMM Approved Payout (${sub.platformName} -> ${worker.uid})",
                        amountBdt = sub.rewardPriceBdt,
                        isCredit = false,
                        status = "COMPLETED",
                        createdAtIso = nowIso()
                    )
                ) + txs
            } else {
                updatedUsers = updatedUsers.map { u ->
                    if (u.uid == worker.uid) u.copy(balanceBdt = u.balanceBdt + sub.rewardPriceBdt) else u
                }
            }
            txs = listOf(
                TransactionRecord(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    uid = worker.uid,
                    type = "SMM_REWARD",
                    title = "SMM Approved: ${sub.platformName}",
                    amountBdt = sub.rewardPriceBdt,
                    isCredit = true,
                    status = "COMPLETED",
                    createdAtIso = nowIso()
                )
            ) + txs
        } else if (platform != null && platform.totalSlots > 0) {
            updatedPlatforms = state.smmPlatforms.map {
                if (it.id == platform.id) it.copy(remainingSlots = (it.remainingSlots + 1).coerceAtMost(it.totalSlots)) else it
            }
        }
        val next = state.copy(
            users = updatedUsers,
            smmPlatforms = updatedPlatforms,
            smmSubmissions = state.smmSubmissions.map { if (it.id == submissionId) it.copy(status = status) else it },
            transactions = txs.take(300),
            auditLogs = appendAudit(state, actor, "SMM_SUBMISSION_$status", sub.userUid, "${sub.platformName} (${sub.rewardPriceBdt} BDT/FSD)")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun submitTypingJob(uid: String, articleText: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalStateException("Account not found."))
        val sub = TypingSubmission(
            id = "typ_${UUID.randomUUID().toString().take(8)}",
            uid = user.uid,
            userName = user.name,
            articleText = articleText,
            status = "PENDING",
            createdAtIso = nowIso()
        )
        val next = state.copy(
            typingSubmissions = listOf(sub) + state.typingSubmissions,
            auditLogs = appendAudit(state, user, "SUBMIT_TYPING", sub.id, "Submitted typing article")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun reviewTypingSubmission(actorUid: String, submissionId: String, status: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val actor = authorize(state, actorUid, AdminFunction.APPROVE_MICRO_JOBS)
            .getOrElse { return@withLock Result.failure(it) }
        val sub = state.typingSubmissions.find { it.id == submissionId }
            ?: return@withLock Result.failure(IllegalArgumentException("Typing submission not found."))
        if (sub.status != "PENDING") {
            return@withLock Result.failure(IllegalStateException("Submission already ${sub.status}."))
        }
        val nextStatus = if (status == "APPROVED") "APPROVED" else "REJECTED"
        var updatedUsers = state.users
        var txs = state.transactions
        if (nextStatus == "APPROVED") {
            val reward = FleearnDomainEngine.TYPING_JOB_REWARD_BDT
            updatedUsers = updatedUsers.map { u ->
                if (u.uid == sub.uid) u.copy(balanceBdt = u.balanceBdt + reward) else u
            }
            txs = listOf(
                TransactionRecord(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    uid = sub.uid,
                    type = "TYPING_JOB",
                    title = "Typing Job Approved (50 Poisha)",
                    amountBdt = reward,
                    isCredit = true,
                    status = "COMPLETED",
                    createdAtIso = nowIso()
                )
            ) + txs
        }
        val next = state.copy(
            users = updatedUsers,
            typingSubmissions = state.typingSubmissions.map {
                if (it.id == submissionId) it.copy(status = nextStatus) else it
            },
            transactions = txs,
            auditLogs = appendAudit(state, actor, "REVIEW_TYPING_$nextStatus", submissionId, "Typing submission $nextStatus")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    private fun runAutoApproveExpiredSubmissionsUnlocked(st: PreviewStoreState): PreviewStoreState {
        val cutoff = System.currentTimeMillis() - FleearnDomainEngine.AUTO_APPROVE_SUBMISSION_MS
        var updatedUsers = st.users
        var updatedTxs = st.transactions
        var changed = false

        val newJobSubs = st.jobSubmissions.map { sub ->
            if (sub.status.equals("PENDING", true) && sub.createdAtMs > 0L && sub.createdAtMs <= cutoff) {
                changed = true
                val job = st.jobs.find { it.id == sub.jobId }
                val reward = job?.pricePerSlotBdt ?: 0.0
                updatedUsers = updatedUsers.map { u ->
                    if (u.uid == sub.workerUid) u.copy(balanceBdt = u.balanceBdt + reward) else u
                }
                val tx = TransactionRecord(
                    id = "tx_${UUID.randomUUID().toString().take(8)}",
                    uid = sub.workerUid,
                    type = "MICRO_JOB_REWARD",
                    title = "Auto-Approved (30h): ${sub.jobTitle}",
                    amountBdt = reward,
                    isCredit = true,
                    status = "COMPLETED",
                    createdAtIso = nowIso()
                )
                updatedTxs = listOf(tx) + updatedTxs
                sub.copy(status = "APPROVED")
            } else sub
        }

        val newSmmSubs = st.smmSubmissions.map { sub ->
            if (sub.status.equals("PENDING", true)) {
                val dtMs = if (sub.createdAtMs > 0L) sub.createdAtMs else (runCatching { Date.parse((sub.createdAtIso).replace(" ", "T") + "Z") }.getOrNull() ?: 0L)
                if (dtMs > 0L && dtMs <= cutoff) {
                    changed = true
                    val platform = st.smmPlatforms.find { it.id == sub.platformId }
                    val isEscrowed = platform != null && platform.totalSlots > 0
                    val reward = sub.rewardPriceBdt
                    if (!isEscrowed && sub.creatorUid.isNotBlank()) {
                        updatedUsers = updatedUsers.map { u ->
                            if (u.uid == sub.creatorUid) u.copy(balanceBdt = (u.balanceBdt - reward).coerceAtLeast(0.0)) else u
                        }
                    }
                    updatedUsers = updatedUsers.map { u ->
                        if (u.uid == sub.userUid) u.copy(balanceBdt = u.balanceBdt + reward) else u
                    }
                    val tx = TransactionRecord(
                        id = "tx_${UUID.randomUUID().toString().take(8)}",
                        uid = sub.userUid,
                        type = "SMM_REWARD",
                        title = "Auto-Approved SMM (30h): ${sub.platformName}",
                        amountBdt = reward,
                        isCredit = true,
                        status = "COMPLETED",
                        createdAtIso = nowIso()
                    )
                    updatedTxs = listOf(tx) + updatedTxs
                    sub.copy(status = "APPROVED")
                } else sub
            } else sub
        }

        if (!changed) return st
        return st.copy(
            jobSubmissions = newJobSubs,
            smmSubmissions = newSmmSubs,
            users = updatedUsers,
            transactions = updatedTxs.take(300)
        )
    }

    suspend fun submitMicroJob(uid: String, req: JobSubmissionRequest): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val job = state.jobs.find { it.id == req.jobId }
            ?: return@withLock Result.failure(IllegalArgumentException("Job not found."))
        if (job.remainingSlots <= 0) {
            return@withLock Result.failure(IllegalStateException("No remaining slots on this job."))
        }
        val submission = MicroJobSubmission(
            id = "jsub_${UUID.randomUUID().toString().take(8)}",
            jobId = job.id,
            jobTitle = job.title,
            publisherUid = job.publisherUid,
            workerUid = user.uid,
            workerName = user.name,
            proofText = req.proofText,
            proofMediaUrl = req.proofMediaUrl,
            rewardBdt = job.pricePerSlotBdt,
            status = "PENDING",
            createdAtIso = nowIso(),
            createdAtMs = System.currentTimeMillis()
        )
        val next = state.copy(
            jobs = state.jobs.map {
                if (it.id == req.jobId) it.copy(remainingSlots = (it.remainingSlots - 1).coerceAtLeast(0)) else it
            },
            jobSubmissions = listOf(submission) + state.jobSubmissions,
            auditLogs = appendAudit(state, user, "SUBMIT_MICRO_JOB", job.id, "Proof submitted: ${req.proofText.take(60)}")
        )
        saveStateUnlocked(next)
        Result.success(Unit)
    }

    suspend fun buildUserPostedJobs(uid: String): UserPostedJobsResponse = mutex.withLock {
        val state = loadStateUnlocked()
        val myJobs = state.jobs.filter { it.publisherUid == uid }
        val myJobIds = myJobs.map { it.id }.toSet()
        val submissions = state.jobSubmissions.filter { it.jobId in myJobIds }
        UserPostedJobsResponse(myJobs = myJobs, submissions = submissions)
    }

    suspend fun reviewPostedJobSubmission(actorUid: String, submissionId: String, status: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val sub = state.jobSubmissions.find { it.id == submissionId }
            ?: return@withLock Result.failure(IllegalArgumentException("Submission not found."))
        val job = state.jobs.find { it.id == sub.jobId }
            ?: return@withLock Result.failure(IllegalArgumentException("Job not found."))
        if (job.publisherUid != actorUid && actorUid != FleearnDomainEngine.PRIMARY_ADMIN_UID) {
            return@withLock Result.failure(IllegalStateException("Unauthorized to review submissions for this job."))
        }
        var updatedUsers = state.users
        var updatedJobs = state.jobs
        var updatedTxs = state.transactions
        if (status == "APPROVED" && sub.status == "PENDING") {
            val reward = job.pricePerSlotBdt
            updatedUsers = updatedUsers.map { u ->
                if (u.uid == sub.workerUid) u.copy(balanceBdt = u.balanceBdt + reward) else u
            }
            updatedTxs = addTx(state, sub.workerUid, "MICRO_JOB_REWARD", "Micro Job Approved: ${job.title}", reward, isCredit = true)
        } else if (status == "REJECTED" && sub.status == "PENDING") {
            updatedJobs = updatedJobs.map { j ->
                if (j.id == job.id) j.copy(remainingSlots = (j.remainingSlots + 1).coerceAtMost(j.totalSlots)) else j
            }
        }
        val nextSubs = state.jobSubmissions.map { if (it.id == submissionId) it.copy(status = status) else it }
        saveStateUnlocked(state.copy(jobSubmissions = nextSubs, users = updatedUsers, jobs = updatedJobs, transactions = updatedTxs))
        Result.success(Unit)
    }

    suspend fun updateSmmSubmissionCode(actorUid: String, submissionId: String, code: String): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val sub = state.smmSubmissions.find { it.id == submissionId }
            ?: return@withLock Result.failure(IllegalArgumentException("SMM submission not found."))
        if (sub.creatorUid.isNotBlank() && sub.creatorUid != actorUid && actorUid != FleearnDomainEngine.PRIMARY_ADMIN_UID) {
            return@withLock Result.failure(IllegalStateException("Only task creator can update submission code."))
        }
        val nextSubs = state.smmSubmissions.map { if (it.id == submissionId) it.copy(moderatorCode = code.trim()) else it }
        saveStateUnlocked(state.copy(smmSubmissions = nextSubs))
        Result.success(Unit)
    }

    suspend fun placeResellOrder(uid: String, req: ResellOrderRequest): Result<ResellOrder> = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val product = state.products.find { it.id == req.productId }
            ?: return@withLock Result.failure(IllegalArgumentException("Product not found."))
        if (product.stockSlots <= 0) {
            return@withLock Result.failure(IllegalStateException("Product is out of stock."))
        }
        if (user.balanceBdt < product.adminPriceBdt) {
            return@withLock Result.failure(IllegalStateException("Insufficient balance (${product.adminPriceBdt} BDT required)."))
        }
        val commission = (product.resellPriceBdt - product.adminPriceBdt).coerceAtLeast(0.0)
        val updatedUser = user.copy(balanceBdt = user.balanceBdt - product.adminPriceBdt)
        val order = ResellOrder(
            id = "ord_${UUID.randomUUID().toString().take(8)}",
            productCode = product.productCode,
            productTitle = product.title,
            buyerUid = uid,
            customerName = req.customerName,
            customerMobile = req.customerMobile,
            customerAddress = req.customerAddress,
            customerEmail = req.customerEmail,
            customerVillage = req.customerVillage,
            customerUpazila = req.customerUpazila,
            customerDistrict = req.customerDistrict,
            customerDivision = req.customerDivision,
            customerCountry = req.customerCountry,
            customerGender = req.customerGender,
            selectedVariants = req.selectedVariants,
            paidBdt = product.resellPriceBdt,
            cashbackCreditedBdt = 0.0,
            status = "PENDING",
            createdAtIso = nowIso(),
            publisherUid = product.publisherUid,
            adminPriceBdt = product.adminPriceBdt
        )
        val txs = addTx(state, uid, "RESELL_ORDER", "Ordered ${product.title} (Escrow)", product.resellPriceBdt, isCredit = false)
        val next = state.copy(
            users = state.users.map { if (it.uid == uid) updatedUser else it },
            products = state.products.map {
                if (it.id == product.id) it.copy(stockSlots = (it.stockSlots - 1).coerceAtLeast(0)) else it
            },
            resellOrders = listOf(order) + state.resellOrders,
            transactions = txs.take(300)
        )
        saveStateUnlocked(next)
        Result.success(order)
    }

    suspend fun fetchMyResellOrders(uid: String): List<ResellOrder> = mutex.withLock {
        loadStateUnlocked().resellOrders.filter { it.buyerUid == uid }
    }

    suspend fun submitSupportOrReport(uid: String, req: SupportOrReportRequest): Result<Unit> = mutex.withLock {
        val state = loadStateUnlocked()
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val item = SupportTicketItem(
            id = "tkt_${UUID.randomUUID().toString().take(8)}",
            uid = uid,
            type = req.type,
            title = req.title.trim(),
            description = req.description.trim(),
            telegramUsername = req.telegramUsername.trim(),
            status = "OPEN"
        )
        saveStateUnlocked(
            state.copy(
                ticketsAndReports = listOf(item) + state.ticketsAndReports,
                auditLogs = appendAudit(state, user, "SUBMIT_${req.type}", item.id, req.title)
            )
        )
        Result.success(Unit)
    }

    suspend fun fetchPublicTeams(): List<TeamInfo> = mutex.withLock {
        val state = loadStateUnlocked()
        state.teams.map { t ->
            t.copy(memberCount = state.users.count { it.teamName == t.name })
        }
    }

    suspend fun createTeam(uid: String, req: CreateTeamRequest): Result<TeamInfo> = mutex.withLock {
        val state = loadStateUnlocked()
        val cleanName = req.teamName.trim()
        if (cleanName.isBlank()) return@withLock Result.failure(IllegalArgumentException("Team name required."))
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val fee = FleearnDomainEngine.TEAM_CREATE_FEE_BDT
        if (user.balanceBdt < fee) {
            return@withLock Result.failure(IllegalStateException("Insufficient balance (${fee.toInt()} BDT required)."))
        }
        if (state.teams.any { it.name.equals(cleanName, ignoreCase = true) }) {
            return@withLock Result.failure(IllegalArgumentException("Team '$cleanName' already exists."))
        }
        val team = TeamInfo(
            id = "team_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            leaderUid = user.uid,
            description = req.description.trim(),
            teamLink = req.teamLink.trim(),
            leaderTelegram = req.leaderTelegram.trim(),
            admin1Telegram = req.admin1Telegram.trim(),
            admin2Telegram = req.admin2Telegram.trim(),
            memberCount = 1
        )
        val updatedUser = user.copy(balanceBdt = user.balanceBdt - fee, teamName = cleanName)
        val next = state.copy(
            users = state.users.map { if (it.uid == uid) updatedUser else it },
            teams = state.teams + team,
            transactions = addTx(state, uid, "TEAM_CREATE", "Created Team $cleanName", fee, isCredit = false)
        )
        saveStateUnlocked(next)
        Result.success(team)
    }

    suspend fun joinOrSwitchTeam(uid: String, teamName: String): Result<UserProfile> = mutex.withLock {
        val state = loadStateUnlocked()
        val cleanName = teamName.trim()
        val team = state.teams.find { it.name == cleanName }
            ?: return@withLock Result.failure(IllegalArgumentException("Team not found."))
        val user = state.users.find { it.uid == uid }
            ?: return@withLock Result.failure(IllegalArgumentException("Account not found."))
        val updatedUser = user.copy(teamName = team.name)
        saveStateUnlocked(state.copy(users = state.users.map { if (it.uid == uid) updatedUser else it }))
        Result.success(updatedUser)
    }
}
