package com.example.domain.model

import com.example.domain.logic.AdminFunction
import com.squareup.moshi.JsonClass

enum class UserRole {
    USER,
    PUBLISHER,
    MODERATOR,
    ADMIN,
    SUPER_ADMIN
}

enum class PlanTier(
    val displayName: String,
    val badgeTag: String?,
    val lifetimePriceBdt: Double,
    val monthlyRenewFeeBdt: Double,
    val minWithdrawBdt: Double,
    val maxWithdrawBdt: Double,
    val monthlyWithdrawLimit: Int?, // null = unlimited
    val hasBlueVerifyBadge: Boolean,
    val canCreateTeam: Boolean,
    val dailyInboxMessageLimit: Int?, // null = unlimited, 0 = locked
    val canVoiceNote: Boolean,
    val canAudioCall: Boolean,
    val canVideoCall: Boolean,
    val canCustomGraphics: Boolean,
    val canCustomAppIcon: Boolean,
    val quizCooldownHours: Int,
    val adViewRewardBdt: Double,
    val canBackgroundMusic: Boolean,
    val canCallerTune: Boolean,
    val facilities: List<String>
) {
    NONE(
        displayName = "Inactive",
        badgeTag = null,
        lifetimePriceBdt = 0.0,
        monthlyRenewFeeBdt = 0.0,
        minWithdrawBdt = 0.0,
        maxWithdrawBdt = 0.0,
        monthlyWithdrawLimit = 0,
        hasBlueVerifyBadge = false,
        canCreateTeam = false,
        dailyInboxMessageLimit = 0,
        canVoiceNote = false,
        canAudioCall = false,
        canVideoCall = false,
        canCustomGraphics = false,
        canCustomAppIcon = false,
        quizCooldownHours = 24,
        adViewRewardBdt = 0.0,
        canBackgroundMusic = false,
        canCallerTune = false,
        facilities = listOf("Activate a plan to unlock all earning work, tasks, and withdrawals")
    ),
    BASIC(
        displayName = "Basic",
        badgeTag = "Starter",
        lifetimePriceBdt = 300.0,
        monthlyRenewFeeBdt = 50.0,
        minWithdrawBdt = 400.0,
        maxWithdrawBdt = 3000.0,
        monthlyWithdrawLimit = 4,
        hasBlueVerifyBadge = false,
        canCreateTeam = false,
        dailyInboxMessageLimit = 0,
        canVoiceNote = false,
        canAudioCall = false,
        canVideoCall = false,
        canCustomGraphics = false,
        canCustomAppIcon = false,
        quizCooldownHours = 24,
        adViewRewardBdt = 0.10,
        canBackgroundMusic = false,
        canCallerTune = false,
        facilities = listOf(
            "1. Account Active (All Earning Work Unlocked)",
            "2. Minimum withdraw: 400 BDT · Maximum: 3,000 BDT",
            "3. Monthly withdraw limit: 4 times",
            "4. Quiz Job cooldown: Every 24 hours",
            "5. Ads View reward: 10 Poisha (0.10 BDT) per link"
        )
    ),
    STANDARD(
        displayName = "Standard",
        badgeTag = "Most Value",
        lifetimePriceBdt = 500.0,
        monthlyRenewFeeBdt = 100.0,
        minWithdrawBdt = 300.0,
        maxWithdrawBdt = 5000.0,
        monthlyWithdrawLimit = 8,
        hasBlueVerifyBadge = true,
        canCreateTeam = true,
        dailyInboxMessageLimit = 0,
        canVoiceNote = false,
        canAudioCall = false,
        canVideoCall = false,
        canCustomGraphics = false,
        canCustomAppIcon = false,
        quizCooldownHours = 12,
        adViewRewardBdt = 0.15,
        canBackgroundMusic = false,
        canCallerTune = false,
        facilities = listOf(
            "1. Account Unlock & Activate",
            "2. Minimum withdraw: 300 BDT · Maximum: 5,000 BDT",
            "3. Monthly withdraw limit: 8 times",
            "4. Quiz Job cooldown: Every 12 hours",
            "5. Ads View reward: 15 Poisha (0.15 BDT) per link",
            "6. Profile Blue Verify Badge & Team Creation",
            "7. Reselling Publisher Chat Unlocked"
        )
    ),
    PREMIUM(
        displayName = "Premium",
        badgeTag = "Recommended",
        lifetimePriceBdt = 1000.0,
        monthlyRenewFeeBdt = 200.0,
        minWithdrawBdt = 200.0,
        maxWithdrawBdt = 10000.0,
        monthlyWithdrawLimit = null,
        hasBlueVerifyBadge = true,
        canCreateTeam = true,
        dailyInboxMessageLimit = null,
        canVoiceNote = true,
        canAudioCall = true,
        canVideoCall = true,
        canCustomGraphics = true,
        canCustomAppIcon = true,
        quizCooldownHours = 8,
        adViewRewardBdt = 0.20,
        canBackgroundMusic = true,
        canCallerTune = true,
        facilities = listOf(
            "1. Account Unlock & Activated",
            "2. Minimum withdraw: 200 BDT · Maximum: 10,000 BDT",
            "3. Monthly withdrawal limit: Unlimited",
            "4. Quiz Job cooldown: Every 8 hours",
            "5. Ads View reward: 20 Poisha (0.20 BDT) per link",
            "6. Background Music & Caller Tune Unlocked",
            "7. Unlimited Discover Groups, Voice Notes & Calls",
            "8. Custom Graphics & App Icon",
            "9. 24/7 Priority Support & Exclusive Perks"
        )
    )
}

enum class AccountStatus {
    ACTIVE,
    DEACTIVATED,
    SUSPENDED,
    BANNED
}

enum class TelecomOperator(val displayName: String) {
    GRAMEENPHONE("Grameenphone"),
    ROBI("Robi"),
    AIRTEL_CIRCLE("Circle / Airtel"),
    BANGLALINK("Banglalink"),
    RIZE("Rize"),
    SKITTO("Skitto"),
    TELETALK("Teletalk")
}

enum class AdPackageOption(val label: String, val days: Int, val priceBdt: Double, val durationHours: Int = days * 24) {
    FREE("Free Placement", 30, 0.0, 720),
    HOURS_12("12 Hours", 1, 100.0, 12),
    DAY_1("1 Day", 1, 200.0, 24),
    WEEK_1("1 Week", 7, 500.0, 168),
    DAYS_15("15 Days", 15, 1000.0, 360),
    MONTH_1("1 Month", 30, 2000.0, 720),
    MONTHS_2("2 Months", 60, 3000.0, 1440),
    MONTHS_3("3 Months", 90, 4000.0, 2160)
}

data class AdPackagePlan(
    val code: String,
    val label: String,
    val durationHours: Int,
    val priceBdt: Double
)

fun resolveAdPackages(): List<AdPackagePlan> = buildList {
    add(AdPackagePlan("FREE", "Free (0 BDT)", 720, 0.0))
    add(AdPackagePlan("HOURS_12", "12 Hours", 12, 100.0))
    add(AdPackagePlan("DAY_1", "1 Day", 24, 200.0))
    add(AdPackagePlan("WEEK_1", "1 Week", 168, 500.0))
    add(AdPackagePlan("DAYS_15", "15 Days", 360, 1000.0))
    add(AdPackagePlan("MONTH_1", "1 Month", 720, 2000.0))
    for (m in 2..36) {
        add(AdPackagePlan("MONTHS_$m", "$m Months", m * 720, 2000.0 + (m - 1) * 1000.0))
    }
}

@JsonClass(generateAdapter = true)
data class SecurityQuestionPair(
    val questionId: Int,
    val answer: String
)

@JsonClass(generateAdapter = true)
data class UserProfile(
    val uid: String,
    val role: UserRole,
    val name: String,
    val fatherName: String = "",
    val profilePhotoUrl: String? = null,
    val mobile: String,
    val address: String,
    val email: String,
    val gender: String,
    val age: Int,
    val country: String,
    val nidOrBirthReg: String? = null,
    val organizationName: String? = null,
    val organizationEmailOrWeb: String? = null,
    val organizationPhotoUrl: String? = null,
    val referralCodeUsed: String? = null,
    val teamName: String? = null,
    val activePlan: PlanTier = PlanTier.NONE,
    val planDaysRemaining: Int = 0,
    val hasBlueVerifyBadge: Boolean = false,
    val accountStatus: AccountStatus = AccountStatus.ACTIVE,
    val balanceBdt: Double = 0.0,
    val pendingBalanceBdt: Double = 0.0,
    val totalWithdrawnBdt: Double = 0.0,
    val loginStreakDays: Int = 0,
    val accountAgeDays: Int = 0,
    val createdAtIso: String = "",
    val monthlyWithdrawalsUsed: Int = 0,
    val dailyActivityPercent: Int = 0,
    val mfaEnabled: Boolean = false,
    val grantedPermissions: List<AdminFunction> = emptyList(),
    val planPurchasedAtMs: Long = 0L,
    val planExpiresAtMs: Long = 0L,
    val planExpired: Boolean = false,
    val callerTuneUrl: String? = null,
    val adminVisiblePin: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationAddress: String? = null,
    val locationUpdatedAtIso: String? = null
)

@JsonClass(generateAdapter = true)
data class UserLocationHistoryItem(
    val id: String = "",
    val uid: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val locationAddress: String = "",
    val eventType: String = "LIVE",
    val createdAtIso: String = "",
    val createdAtMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class CompanyConfig(
    val companyName: String = "Fleearn Bangladesh Ltd.",
    val email: String = "hello.fleearn@yahoo.com",
    val address: String = "Chittagong, Bangladesh",
    val website: String = "www.fleearn.site"
)

@JsonClass(generateAdapter = true)
data class PlatformRatesConfig(
    val sendMoneyFeeBdt: Double = 10.0,
    val jobPostFeeRate: Double = 0.10,
    val teamCreateFeeBdt: Double = 1500.0,
    val productPostFeeBdt: Double = 25.0,
    val typingJobRewardBdt: Double = 0.50,
    val typingJobTitle: String = "",
    val adViewRewardBdt: Double = 0.10,
    val referralGen1Bdt: Double = 100.0,
    val referralGen2Bdt: Double = 30.0,
    val referralGen3Bdt: Double = 20.0,
    val courseEnabled: Boolean = true,
    val p2pEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val maintenanceTitle: String = "",
    val adViewLinks: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TypingSubmission(
    val id: String,
    val uid: String,
    val userName: String = "",
    val articleText: String,
    val status: String = "PENDING",
    val createdAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class DailyAdViewState(
    val uid: String = "",
    val dateKey: String = "",
    val slotStatuses: List<String> = List(5) { "PENDING" },
    val cycleStartedAtMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class TotpSetupPayload(
    val uid: String,
    val roleLabel: String,
    val secretBase32: String,
    val otpAuthUri: String,
    val isAlreadyLinked: Boolean
)

@JsonClass(generateAdapter = true)
data class TransactionRecord(
    val id: String,
    val uid: String,
    val type: String, // DEPOSIT, WITHDRAW, SEND_MONEY, PLAN_UPGRADE, JOB_POST, REFERRAL_GEN1, CASHBACK, etc.
    val title: String,
    val amountBdt: Double,
    val isCredit: Boolean,
    val feeBdt: Double = 0.0,
    val status: String = "COMPLETED",
    val createdAtIso: String
)

@JsonClass(generateAdapter = true)
data class BannerItem(
    val id: String,
    val imageUrl: String,
    val title: String,
    val targetUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class AdBannerItem(
    val id: String,
    val publisherUid: String,
    val mediaUrl: String,
    val isVideo: Boolean = false,
    val title: String,
    val durationDays: Int = 1,
    val durationHours: Int = 24,
    val status: String = "ACTIVE",
    val targetUrl: String? = null,
    val viewCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class JobCategory(
    val id: String,
    val name: String
)

@JsonClass(generateAdapter = true)
data class MicroJobProofField(
    val label: String,
    val type: String = "TEXT" // TEXT or SCREENSHOT
)

@JsonClass(generateAdapter = true)
data class MicroJobProofEntry(
    val label: String,
    val value: String,
    val isMedia: Boolean = false
)

@JsonClass(generateAdapter = true)
data class MicroJob(
    val id: String,
    val publisherUid: String,
    val title: String,
    val description: String,
    val categoryId: String,
    val categoryName: String,
    val thumbnails: List<String>,
    val proofFields: List<MicroJobProofField> = emptyList(),
    val pricePerSlotBdt: Double,
    val totalSlots: Int,
    val remainingSlots: Int,
    val status: String = "APPROVED",
    val regionType: String = "LOCAL"
)

@JsonClass(generateAdapter = true)
data class DriveOffer(
    val id: String,
    val operatorName: String,
    val title: String,
    val dataGb: String,
    val voiceMinutes: String,
    val validityDays: Int,
    val priceBdt: Double,
    val commissionProfitBdt: Double
)

@JsonClass(generateAdapter = true)
data class TopUpPackage(
    val id: String,
    val gameName: String,
    val diamondsLabel: String,
    val priceBdt: Double,
    val cashbackBdt: Double
)

@JsonClass(generateAdapter = true)
data class ProductVariantBox(
    val name: String,
    val options: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ResellProduct(
    val id: String,
    val productCode: String,
    val publisherUid: String,
    val title: String,
    val description: String,
    val category: String,
    val images: List<String>,
    val variants: List<ProductVariantBox> = emptyList(),
    val adminPriceBdt: Double,
    val resellPriceBdt: Double,
    val stockSlots: Int,
    val regionType: String = "LOCAL",
    val status: String = "APPROVED",
    val publisherOrgName: String? = null,
    val publisherOrgPhotoUrl: String? = null
) {
    val cashbackProfitBdt: Double get() = (resellPriceBdt - adminPriceBdt).coerceAtLeast(0.0)
}

@JsonClass(generateAdapter = true)
data class ResellOrder(
    val id: String,
    val productCode: String,
    val productTitle: String,
    val buyerUid: String,
    val customerName: String,
    val customerMobile: String,
    val customerAddress: String,
    val customerEmail: String?,
    val customerVillage: String = "",
    val customerUpazila: String = "",
    val customerDistrict: String = "",
    val customerDivision: String = "",
    val customerCountry: String = "",
    val customerGender: String = "",
    val selectedVariants: List<SmmFieldEntry> = emptyList(),
    val paidBdt: Double,
    val cashbackCreditedBdt: Double,
    val status: String,
    val createdAtIso: String,
    val publisherUid: String = "",
    val adminPriceBdt: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class ReferralMember(
    val uid: String,
    val name: String,
    val photoUrl: String?,
    val isPlanActive: Boolean,
    val generation: Int
)

@JsonClass(generateAdapter = true)
data class TeamInfo(
    val id: String,
    val name: String,
    val leaderUid: String,
    val description: String = "",
    val teamLink: String = "",
    val leaderTelegram: String = "",
    val admin1Telegram: String = "",
    val admin2Telegram: String = "",
    val memberCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class TeamMemberSafeView(
    val uid: String,
    val name: String,
    val photoUrl: String?,
    val gender: String,
    val age: Int,
    val country: String,
    val activePlan: String,
    val balanceBdt: Double = 0.0
    // Strictly omits PIN, Mobile, Email, Father's Name, and Security Questions
)

@JsonClass(generateAdapter = true)
data class LeaderboardEntry(
    val rank: Int,
    val uid: String,
    val name: String,
    val photoUrl: String?,
    val teamName: String? = null,
    val balanceBdt: Double = 0.0,
    val activePlan: String = "NONE"
)

@JsonClass(generateAdapter = true)
data class NoticeItem(
    val id: String,
    val title: String,
    val bodyText: String,
    val attachmentUrl: String? = null,
    val attachmentType: String = "TEXT", // TEXT, IMAGE, PDF
    val createdAtIso: String
)

@JsonClass(generateAdapter = true)
data class SmmPlatform(
    val id: String,
    val name: String,
    val instructions: String,
    val rewardPriceBdt: Double,
    val tutorialVideoUrl: String? = null,
    val credentialFields: List<String> = listOf("Credential", "Password"),
    val creatorUid: String = "",
    val totalSlots: Int = 0,
    val remainingSlots: Int = 0,
    val availableEmailCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class SmmClaimedEmail(
    val platformId: String,
    val email: String,
    val claimedAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class SmmFieldEntry(
    val label: String,
    val value: String
)

@JsonClass(generateAdapter = true)
data class SmmSubmission(
    val id: String,
    val platformId: String,
    val platformName: String,
    val creatorUid: String = "",
    val userUid: String,
    val userName: String,
    val entries: List<SmmFieldEntry> = emptyList(),
    val rewardPriceBdt: Double,
    val status: String = "PENDING",
    val createdAtIso: String,
    val moderatorCode: String = "",
    val createdAtMs: Long = 0L
)

data class VerifiedWelcomeInfo(
    val userName: String,
    val uid: String,
    val planName: String,
    val purchasedAtFormatted: String,
    val planPriceBdt: Double = 0.0,
    val discountBdt: Double = 0.0,
    val netPaidBdt: Double = 0.0,
    val expiresAtFormatted: String = ""
)

@JsonClass(generateAdapter = true)
data class TargetProgress(
    val dailyRefs: Int = 0,
    val dailyTarget: Int = 5,
    val dailyClaimed: Boolean = false,
    val weeklyRefs: Int = 0,
    val weeklyTarget: Int = 20,
    val weeklyClaimed: Boolean = false,
    val monthlyRefs: Int = 0,
    val monthlyTarget: Int = 50,
    val monthlyClaimed: Boolean = false,
    val yearlyRefs: Int = 0,
    val yearlyTarget: Int = 500,
    val yearlyClaimed: Boolean = false,
    val streakDays: Int = 0,
    val streakTarget: Int = 500,
    val streakClaimed: Boolean = false
)

@JsonClass(generateAdapter = true)
data class BankDetailsPayload(
    val bankName: String = "",
    val accountHolderName: String = "",
    val accountNumber: String = "",
    val swiftCode: String = ""
)

@JsonClass(generateAdapter = true)
data class WithdrawalRequest(
    val id: String,
    val uid: String,
    val method: String, // bKash / Nagad / Redotpay / Swift
    val walletNumber: String,
    val bankDetails: BankDetailsPayload? = null,
    val grossAmountBdt: Double,
    val chargeBdt: Double,
    val netPayableBdt: Double,
    val status: String, // PENDING, APPROVED, REJECTED
    val createdAtIso: String
)

@JsonClass(generateAdapter = true)
data class SupportTicketItem(
    val id: String,
    val uid: String,
    val type: String, // SUPPORT or REPORT
    val title: String,
    val description: String,
    val telegramUsername: String,
    val status: String,
    val reply: String? = null
)

@JsonClass(generateAdapter = true)
data class RechargeOrTopUpRequest(
    val id: String,
    val uid: String,
    val requestType: String, // MOBILE_RECHARGE, DRIVE_OFFER, GAME_TOPUP
    val operatorOrGame: String,
    val targetNumberOrGameUid: String,
    val amountBdt: Double,
    val cashbackBdt: Double,
    val status: String // PENDING, SUCCESS, FAILED
)

@JsonClass(generateAdapter = true)
data class CompanyProfitSummary(
    val totalCompanyProfitBdt: Double = 0.0,
    val withdrawChargesBdt: Double = 0.0,
    val sendMoneyFeesBdt: Double = 0.0,
    val jobPostFeesBdt: Double = 0.0,
    val teamCreationFeesBdt: Double = 0.0,
    val productPostFeesBdt: Double = 0.0,
    val adRevenueBdt: Double = 0.0,
    val expiredTargetProfitBdt: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class AuditLogEntry(
    val id: String,
    val actorUid: String,
    val actorRole: UserRole,
    val action: String,
    val targetUid: String?,
    val reason: String,
    val createdAtIso: String
)

@JsonClass(generateAdapter = true)
data class StoryItem(
    val id: String,
    val uid: String,
    val authorName: String,
    val authorPhotoUrl: String?,
    val mediaUrl: String,
    val caption: String,
    val createdAtIso: String
)

@JsonClass(generateAdapter = true)
data class PromoCodeItem(
    val id: String,
    val code: String,
    val discountBdt: Double,
    val active: Boolean = true,
    val createdAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class MarketplaceCategory(
    val id: String,
    val targetType: String, // JOB or PRODUCT
    val name: String
)

@JsonClass(generateAdapter = true)
data class EcosystemBalanceSummary(
    val totalUserBdt: Double = 0.0,
    val totalPublisherBdt: Double = 0.0,
    val totalModeratorBdt: Double = 0.0,
    val totalEcosystemBdt: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class FeedbackItem(
    val id: String,
    val uid: String,
    val userName: String = "",
    val stars: Int = 5,
    val comment: String = "",
    val createdAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class MicroJobSubmission(
    val id: String,
    val jobId: String,
    val jobTitle: String = "",
    val publisherUid: String = "",
    val workerUid: String,
    val workerName: String = "",
    val proofText: String = "",
    val proofMediaUrl: String? = null,
    val proofEntries: List<MicroJobProofEntry> = emptyList(),
    val rewardBdt: Double = 0.0,
    val status: String = "PENDING",
    val createdAtIso: String = "",
    val createdAtMs: Long = 0L
)

@JsonClass(generateAdapter = true)
data class PublisherChatMessage(
    val id: String,
    val contextId: String = "",
    val buyerUid: String,
    val publisherUid: String,
    val senderUid: String,
    val senderName: String = "",
    val messageType: String = "TEXT", // TEXT or VOICE
    val content: String = "",
    val voiceDurationSec: Int = 0,
    val createdAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class DiscoverGroup(
    val id: String,
    val code5: String,
    val name: String,
    val description: String = "",
    val avatarUrl: String? = null,
    val allowedPlans: List<String> = listOf("PREMIUM"),
    val allowMemberMessages: Boolean = true,
    val creatorUid: String = "",
    val activeCallRoomId: String? = null,
    val activeCallIsVideo: Boolean = false,
    val memberCount: Int = 0,
    val createdAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class DiscoverGroupMemberInfo(
    val uidLast4: String,
    val name: String = "Member",
    val joinedAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class DiscoverGroupInfoResponse(
    val groupId: String,
    val name: String,
    val code5: String,
    val description: String = "",
    val avatarUrl: String? = null,
    val memberCount: Int = 0,
    val isJoined: Boolean = false,
    val members: List<DiscoverGroupMemberInfo> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DiscoverGroupMessage(
    val id: String,
    val groupId: String,
    val senderUid: String,
    val senderName: String = "",
    val senderPhotoUrl: String? = null,
    val senderPlan: String = "NONE",
    val messageType: String = "TEXT", // TEXT, IMAGE, VIDEO, FILE, VOICE
    val content: String = "",
    val voiceDurationSec: Int = 0,
    val createdAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class FeedPost(
    val id: String,
    val authorUid: String = "",
    val authorName: String = "",
    val title: String,
    val body: String = "",
    val mediaType: String = "TEXT", // TEXT, PHOTO, VIDEO
    val mediaUrl: String? = null,
    val createdAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class AudioTrackItem(
    val id: String,
    val title: String,
    val category: String = "BOTH", // BGM, CALLER_TUNE, BOTH
    val audioUrl: String,
    val uploadedBy: String = "",
    val createdAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class UserNotificationItem(
    val id: String,
    val uid: String = "",
    val title: String,
    val body: String,
    val kind: String = "GENERAL",
    val refId: String? = null,
    val isRead: Boolean = false,
    val createdAtIso: String = ""
)

@JsonClass(generateAdapter = true)
data class WithdrawBankSettings(
    val bkashEnabled: Boolean = true,
    val nagadEnabled: Boolean = true,
    val redotpayEnabled: Boolean = true,
    val swiftEnabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class AppUpdatePopupConfig(
    val title: String = "",
    val linkUrl: String = "",
    val latestVersionCode: Int = 0
)

@JsonClass(generateAdapter = true)
data class SavedAccountEntry(
    val uid: String,
    val name: String,
    val role: UserRole = UserRole.USER,
    val photoUrl: String? = null,
    val token: String
)

@JsonClass(generateAdapter = true)
data class PublisherChatThreadSummary(
    val buyerUid: String,
    val buyerName: String = "",
    val buyerPhotoUrl: String? = null,
    val lastMessage: String = "",
    val lastAtIso: String = ""
)
