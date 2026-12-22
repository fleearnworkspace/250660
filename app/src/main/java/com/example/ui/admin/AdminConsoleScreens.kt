package com.example.ui.admin

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.core.localization.LocalAppCurrency
import com.example.core.localization.formatMoney
import com.example.data.remote.*
import com.example.domain.logic.AdminFunction
import com.example.domain.logic.FleearnDomainEngine
import com.example.domain.model.*
import com.example.ui.components.FleearnLuxuryCard
import com.example.ui.components.FleearnPrimaryButton
import com.example.ui.theme.FleearnMagentaBright
import com.example.ui.theme.LocalFleearnColors
import com.example.ui.theme.LocalFleearnFontFamily
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConsoleScreen(
    actor: UserProfile,
    dashboard: AdminDashboardResponse?,
    activeTotpInspector: TotpSetupPayload?,
    isLoading: Boolean,
    isAdminRefreshing: Boolean = false,
    adminBusySection: String? = null,
    errorBanner: String?,
    onRefresh: () -> Unit,
    onReviewJob: (String, String) -> Unit,
    onReviewAd: (String, String) -> Unit,
    onReviewProduct: (String, String) -> Unit,
    onProcessRechargeOrTopUp: (String, String) -> Unit,
    onReplyTicket: (String, String, String) -> Unit,
    onSuperAdminWithdrawReview: (id: String, status: String, mfa: String) -> Unit,
    onSuperAdminAdjustBalance: (uid: String, delta: Double, reason: String, mfa: String) -> Unit,
    onSuperAdminEditUid: (currentUid: String, newUid: String, reason: String, mfa: String) -> Unit,
    onSuperAdminAccountAction: (uid: String, action: String, planTier: String?, reason: String, mfa: String) -> Unit,
    onEditUserFull: (AdminEditUserFullRequest) -> Unit,
    onCreateModerator: (name: String, mobile: String, email: String, pin: String, permissions: List<AdminFunction>, requireTotp: Boolean, mfa: String) -> Unit,
    onUpdateStaffPermissions: (targetUid: String, permissions: List<AdminFunction>, requireTotp: Boolean, resetPin: String?, mfaCode: String) -> Unit,
    onSuperAdminRevokeAdmin: (adminUid: String, mfa: String) -> Unit,
    onUpsertJob: (AdminUpsertJobRequest) -> Unit,
    onDeleteJob: (String) -> Unit,
    onUpsertBanner: (AdminUpsertBannerRequest) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onUpsertAd: (AdminUpsertAdRequest) -> Unit,
    onDeleteAd: (String) -> Unit,
    onUpsertProduct: (AdminUpsertProductRequest) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpsertNotice: (AdminUpsertNoticeRequest) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onUpsertDriveOffer: (AdminUpsertDriveOfferRequest) -> Unit,
    onDeleteDriveOffer: (String) -> Unit,
    onUpsertTopUp: (AdminUpsertTopUpPackageRequest) -> Unit,
    onDeleteTopUp: (String) -> Unit,
    onUpsertSmmWithVideo: (
        id: String?,
        name: String,
        instructions: String,
        rewardPriceBdt: Double,
        videoUri: Uri?,
        existingVideoUrl: String?,
        credentialFields: List<String>,
        totalSlots: Int,
        emails: List<String>
    ) -> Unit,
    onDeleteSmm: (String) -> Unit,
    onReviewSmmSubmission: (id: String, status: String) -> Unit,
    onUpdateSmmSubmissionCode: (submissionId: String, code: String) -> Unit = { _, _ -> },
    onReviewTypingSubmission: (id: String, status: String) -> Unit = { _, _ -> },
    onUpsertPromoCode: (AdminUpsertPromoRequest) -> Unit = {},
    onDeletePromoCode: (String) -> Unit = {},
    onUpsertCategory: (String, String) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    onUpsertDiscoverGroup: (String?, String, String, Uri?, String?, List<String>, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteDiscoverGroup: (String) -> Unit = {},
    onUpsertFeedPostWithUpload: (id: String?, title: String, body: String, mediaType: String, mediaUri: Uri?, existingMediaUrl: String?) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteFeedPost: (String) -> Unit = {},
    onUpsertAudioTrackWithUpload: (id: String?, title: String, category: String, audioUri: Uri?, existingAudioUrl: String?) -> Unit = { _, _, _, _, _ -> },
    onDeleteAudioTrack: (String) -> Unit = {},
    onUpdateWithdrawBanks: (WithdrawBankSettings) -> Unit = {},
    onSaveAppUpdatePopup: (title: String, linkUrl: String, latestVersionCode: Int) -> Unit = { _, _, _ -> },
    onDeleteAppUpdatePopup: () -> Unit = {},
    onDepositClick: () -> Unit,
    onSaveCompanyAndRates: (CompanyConfig, PlatformRatesConfig, String) -> Unit,
    onInspectTotpSetup: (String) -> Unit,
    onRotateTotpSecret: (String, String) -> Unit,
    onDismissTotpInspector: () -> Unit,
    userLocationHistory: List<UserLocationHistoryItem> = emptyList(),
    locationHistoryUid: String? = null,
    isLoadingLocationHistory: Boolean = false,
    onLoadUserLocationHistory: (String) -> Unit = {},
    onClearUserLocationHistory: () -> Unit = {},
    adminSmsSyncEnabled: Boolean = false,
    onToggleAdminSmsSync: (Boolean) -> Unit = {},
    smsSyncStatus: com.example.core.payments.SmsSyncStatus = com.example.core.payments.SmsSyncStatus(),
    isSmsSyncRunning: Boolean = false,
    onSyncSmsInboxNow: () -> Unit = {},
    onIngestManualSms: (rawText: String, providerHint: String) -> Unit = { _, _ -> },
    autoPayRequests: List<com.example.core.payments.autopay.AutoPayRequestItem> = emptyList(),
    autoPaySecretStatus: com.example.core.payments.autopay.AutoPaySecretStatus = com.example.core.payments.autopay.AutoPaySecretStatus(),
    autoPayDeviceSecretSaved: Boolean = false,
    isAutoPayBusy: Boolean = false,
    onRefreshAutoPay: () -> Unit = {},
    onReviewAutoPayRequest: (requestId: String, action: String) -> Unit = { _, _ -> },
    onRotateAndSaveAutoPaySecret: () -> Unit = {},
    onSaveLocalAutoPaySecret: (String) -> Unit = {},
    onReviewKyc: (requestId: String, action: String, otpCode: String?, reason: String?) -> Unit = { _, _, _, _ -> },
    onUpsertLocalBank: (UpsertLocalBankRequest) -> Unit = {},
    onDeleteLocalBank: (String) -> Unit = {},
    onSaveDailyQuiz: (AdminUpsertDailyQuizRequest) -> Unit = {},
    onUpsertDriveOperator: (AdminUpsertDriveOperatorRequest) -> Unit = {},
    onDeleteDriveOperator: (String) -> Unit = {},
    onUpsertTopUpGame: (AdminUpsertTopUpGameRequest) -> Unit = {},
    onDeleteTopUpGame: (String) -> Unit = {},
    onDeleteTeam: (String) -> Unit = {},
    onSetCompanyProfit: (Double) -> Unit = {},
    onSaveRoastingConfig: (
        campaignId: String,
        title: String,
        promptText: String,
        imageUri: Uri?,
        existingImageUrl: String,
        active: Boolean,
        rewardBdt: Double
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onReviewRoasting: (id: String, status: String) -> Unit = { _, _ -> },
    onCopyToast: (String) -> Unit = {},
    onLogout: () -> Unit
) {
    val role = actor.role
    val perms = actor.grantedPermissions
    val isSuperAdmin = role == UserRole.SUPER_ADMIN
    val isMod = role == UserRole.MODERATOR || dashboard?.actorRole == UserRole.MODERATOR
    val ext = LocalFleearnColors.current
    val currency = LocalAppCurrency.current
    val context = LocalContext.current

    fun can(fn: AdminFunction): Boolean {
        if (isMod && fn in setOf(
                AdminFunction.CHANGE_BALANCE,
                AdminFunction.MANAGE_WITHDRAWALS,
                AdminFunction.MANAGE_COMPANY_PROFIT_SETTINGS,
                AdminFunction.APPROVE_DEPOSITS_MANUALLY
            )
        ) {
            return false
        }
        return FleearnDomainEngine.hasPermission(role, fn, perms)
    }

    val tabs = remember(role, perms, isMod) {
        buildList {
            add("Overview")
            if (can(AdminFunction.APPROVE_MICRO_JOBS) || can(AdminFunction.MANAGE_ADVERTISEMENTS) ||
                can(AdminFunction.APPROVE_PRODUCTS) || can(AdminFunction.PROCESS_RECHARGE) ||
                (!isMod && can(AdminFunction.MANAGE_WITHDRAWALS))
            ) add("Operations")
            if (can(AdminFunction.VIEW_USERS)) add("Users")
            if (can(AdminFunction.EDIT_CONTENT_MARKETPLACE) || can(AdminFunction.MANAGE_ADVERTISEMENTS) ||
                can(AdminFunction.MANAGE_NOTICES) || can(AdminFunction.MANAGE_FEED) ||
                can(AdminFunction.MANAGE_AUDIO) || can(AdminFunction.MANAGE_APP_SETTINGS)
            ) {
                add("Content")
            }
            if (can(AdminFunction.EDIT_SERVICES_AND_RATES) || can(AdminFunction.CREATE_SMM) ||
                can(AdminFunction.MANAGE_APP_SETTINGS) || can(AdminFunction.MANAGE_WITHDRAW_BANKS) ||
                can(AdminFunction.MANAGE_APP_UPDATES)
            ) {
                add("Services")
            }
            if (can(AdminFunction.VIEW_SUPPORT_TICKETS) || can(AdminFunction.VIEW_REPORTS)) {
                add("Tickets")
            }
            if (can(AdminFunction.MANAGE_STAFF_ACCOUNTS) || can(AdminFunction.MANAGE_SECURITY_SETTINGS)) {
                add("Staff")
            }
            if (can(AdminFunction.VIEW_FULL_AUDIT_LOGS) || can(AdminFunction.VIEW_LIMITED_AUDIT_LOGS)) {
                add("Audit")
            }
        }
    }

    var selectedTab by remember(tabs) { mutableIntStateOf(0) }
    var showAdjustBalanceDialog by remember { mutableStateOf<String?>(null) }
    var showEditUidDialog by remember { mutableStateOf<String?>(null) }
    var editingUserFull by remember { mutableStateOf<UserProfile?>(null) }
    var locationHistoryTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var editingStaffPerms by remember { mutableStateOf<UserProfile?>(null) }
    var showCreateModeratorDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Column {
                        Text(
                            when (role) {
                                UserRole.SUPER_ADMIN -> "SUPER ADMIN CONSOLE"
                                UserRole.MODERATOR -> "MODERATOR CONSOLE"
                                else -> "ADMIN CONSOLE"
                            },
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "UID: ${actor.uid} • ${role.name}" +
                                if (role == UserRole.MODERATOR) " (${perms.size} perms)" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.goldAccent
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout")
                    }
                }
            )
        }
    ) { inner ->
        Column(modifier = Modifier.fillMaxSize().padding(inner).imePadding()) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)),
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) },
                        modifier = Modifier.testTag("admin_tab_${label.lowercase().replace(" ", "_")}")
                    )
                }
            }

            if (isAdminRefreshing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = FleearnMagentaBright
                )
            }

            when (tabs.getOrElse(selectedTab) { "Overview" }) {
                "Overview" -> {
                    val profit = dashboard?.companyProfit
                    val eco = dashboard?.ecosystemBalance ?: EcosystemBalanceSummary()
                    val feedbacks = dashboard?.feedbacks.orEmpty()
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (dashboard == null && isAdminRefreshing) {
                            item { AdminSectionLoadingCard("Overview") }
                        }
                        if (!isMod) {
                            item {
                                FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Platform Command Overview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Total Accounts: ${dashboard?.users?.size ?: 0}")
                                    Text("Pending Jobs: ${dashboard?.pendingJobs?.size ?: 0} • Pending Ads: ${dashboard?.pendingAds?.size ?: 0} • Pending Products: ${dashboard?.pendingProducts?.size ?: 0}")
                                    Text("Pending Recharges: ${dashboard?.pendingRechargesAndTopUps?.size ?: 0} • Open Tickets: ${dashboard?.ticketsAndReports?.size ?: 0}")
                                    if (can(AdminFunction.MANAGE_WITHDRAWALS)) {
                                        Text("Pending Withdrawals: ${dashboard?.pendingWithdrawals?.size ?: 0}")
                                    }
                                }
                            }

                            item {
                                FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Total Ecosystem Balances", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ext.goldAccent)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Users Total: ${formatMoney(eco.totalUserBdt, currency)}")
                                    Text("Publishers Total: ${formatMoney(eco.totalPublisherBdt, currency)}")
                                    Text("Moderators Total: ${formatMoney(eco.totalModeratorBdt, currency)}")
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                    Text(
                                        "Grand Total Ecosystem Balance: ${formatMoney(eco.totalEcosystemBdt, currency)}",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ext.profitGreen
                                    )
                                }
                            }
                        } else {
                            item {
                                FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Moderator Task Queue", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Pending Jobs: ${dashboard?.pendingJobs?.size ?: 0} • Pending Ads: ${dashboard?.pendingAds?.size ?: 0}")
                                    Text("Pending Recharges: ${dashboard?.pendingRechargesAndTopUps?.size ?: 0} • Open Tickets: ${dashboard?.ticketsAndReports?.size ?: 0}")
                                }
                            }
                        }

                        if (!isMod && profit != null && can(AdminFunction.MANAGE_COMPANY_PROFIT_SETTINGS)) {
                            item {
                                FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Company Profit Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ext.goldAccent)
                                    Spacer(Modifier.height(6.dp))
                                    Text("Total Profit: ${formatMoney(profit.totalCompanyProfitBdt, currency)}", fontWeight = FontWeight.Bold, color = ext.profitGreen)
                                    Text("Withdraw Charges: ${formatMoney(profit.withdrawChargesBdt, currency)}")
                                    Text("Send Money Fees: ${formatMoney(profit.sendMoneyFeesBdt, currency)}")
                                    Text("Job Post Fees: ${formatMoney(profit.jobPostFeesBdt, currency)}")
                                    Text("Team Creation Fees: ${formatMoney(profit.teamCreationFeesBdt, currency)}")
                                    Text("Product Placement Fees: ${formatMoney(profit.productPostFeesBdt, currency)}")
                                }
                            }
                        }

                        if (feedbacks.isNotEmpty() && (can(AdminFunction.VIEW_FEEDBACK) || isSuperAdmin)) {
                            item {
                                FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("User & Publisher Feedbacks (${feedbacks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                                    Spacer(Modifier.height(6.dp))
                                    feedbacks.take(15).forEach { fb ->
                                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                            Text(
                                                "${"★".repeat(fb.stars.coerceIn(1, 5))} • ${fb.userName.ifBlank { fb.uid }} (UID: ${fb.uid})",
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(fb.comment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                                    }
                                }
                            }
                        }

                        if (!isMod && dashboard != null) {
                            item {
                                WinterlandsAdminControlsCard(
                                    dashboard = dashboard,
                                    adminSmsSyncEnabled = adminSmsSyncEnabled,
                                    onToggleAdminSmsSync = onToggleAdminSmsSync,
                                    smsSyncStatus = smsSyncStatus,
                                    isSmsSyncRunning = isSmsSyncRunning,
                                    onSyncSmsInboxNow = onSyncSmsInboxNow,
                                    onIngestManualSms = onIngestManualSms,
                                    autoPayRequests = autoPayRequests,
                                    autoPaySecretStatus = autoPaySecretStatus,
                                    autoPayDeviceSecretSaved = autoPayDeviceSecretSaved,
                                    isAutoPayBusy = isAutoPayBusy,
                                    onRefreshAutoPay = onRefreshAutoPay,
                                    onReviewAutoPayRequest = onReviewAutoPayRequest,
                                    onRotateAndSaveAutoPaySecret = onRotateAndSaveAutoPaySecret,
                                    onSaveLocalAutoPaySecret = onSaveLocalAutoPaySecret,
                                    onReviewKyc = onReviewKyc,
                                    onUpsertLocalBank = onUpsertLocalBank,
                                    onDeleteLocalBank = onDeleteLocalBank,
                                    onSaveDailyQuiz = onSaveDailyQuiz,
                                    onUpsertDriveOperator = onUpsertDriveOperator,
                                    onDeleteDriveOperator = onDeleteDriveOperator,
                                    onUpsertTopUpGame = onUpsertTopUpGame,
                                    onDeleteTopUpGame = onDeleteTopUpGame,
                                    onDeleteTeam = onDeleteTeam,
                                    onSetCompanyProfit = onSetCompanyProfit,
                                    onUpdateWithdrawBanks = onUpdateWithdrawBanks,
                                    onSaveRoastingConfig = onSaveRoastingConfig,
                                    onReviewRoasting = onReviewRoasting,
                                    onCopyToast = onCopyToast
                                )
                            }
                        }
                    }
                }

                "Operations" -> {
                    var activeOpQueue by remember { mutableStateOf<String?>(null) }
                    val pendingTyping = remember(dashboard?.typingSubmissions) {
                        dashboard?.typingSubmissions.orEmpty().filter { it.status.equals("PENDING", ignoreCase = true) }
                    }
                    if (activeOpQueue != null) {
                        BackHandler { activeOpQueue = null }
                    }

                    val opCategories = remember(dashboard, pendingTyping, role, perms, isMod) {
                        buildList {
                            if (!isMod && can(AdminFunction.MANAGE_WITHDRAWALS)) {
                                add(Triple("withdrawals", "Pending Withdrawals", dashboard?.pendingWithdrawals?.size ?: 0))
                            }
                            if (can(AdminFunction.APPROVE_MICRO_JOBS)) {
                                add(Triple("jobs", "Pending Micro Jobs", dashboard?.pendingJobs?.size ?: 0))
                                add(Triple("typing", "Pending Typing Jobs", pendingTyping.size))
                            }
                            if (can(AdminFunction.MANAGE_ADVERTISEMENTS)) {
                                add(Triple("ads", "Pending Advertisements", dashboard?.pendingAds?.size ?: 0))
                            }
                            if (can(AdminFunction.APPROVE_PRODUCTS)) {
                                add(Triple("products", "Pending Resell Products", dashboard?.pendingProducts?.size ?: 0))
                            }
                            if (can(AdminFunction.PROCESS_RECHARGE)) {
                                add(Triple("recharges", "Recharges & Game TopUps", dashboard?.pendingRechargesAndTopUps?.size ?: 0))
                            }
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (adminBusySection == "OPERATIONS" || (dashboard == null && isAdminRefreshing)) {
                            item { AdminSectionLoadingCard("Operations") }
                        }
                        if (activeOpQueue == null) {
                            item {
                                Text("Operations Queues", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                            }
                            items(opCategories, key = { it.first }) { (key, title, count) ->
                                FleearnLuxuryCard(
                                    onClick = { activeOpQueue = key },
                                    modifier = Modifier.fillMaxWidth().testTag("admin_op_cat_$key")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(title, fontWeight = FontWeight.Bold)
                                            Text(
                                                if (count > 0) "$count pending item(s)" else "All caught up",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (count > 0) FleearnMagentaBright else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                                    }
                                }
                            }
                        } else {
                            item {
                                TextButton(onClick = { activeOpQueue = null }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Queues")
                                    Spacer(Modifier.width(6.dp))
                                    Text("Back to Operation Categories", fontWeight = FontWeight.Bold)
                                }
                            }
                            when (activeOpQueue) {
                                "withdrawals" -> {
                                    val list = dashboard?.pendingWithdrawals.orEmpty()
                                    if (list.isEmpty()) item { Text("No pending withdrawals.") }
                                    items(list, key = { it.id }) { w ->
                                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                            Text("${w.method} • ${w.walletNumber} (UID: ${w.uid})", fontWeight = FontWeight.Bold)
                                            Text("Gross: ${w.grossAmountBdt} • Charge: ${w.chargeBdt} • Net: ${w.netPayableBdt} BDT")
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                FleearnPrimaryButton("Approve", onClick = {
                                                    onSuperAdminWithdrawReview(w.id, "APPROVED", "")
                                                })
                                                OutlinedButton(onClick = {
                                                    onSuperAdminWithdrawReview(w.id, "REJECTED", "")
                                                }) { Text("Reject") }
                                            }
                                        }
                                    }
                                }

                                "jobs" -> {
                                    val list = dashboard?.pendingJobs.orEmpty()
                                    if (list.isEmpty()) item { Text("No pending micro jobs.") }
                                    items(list, key = { it.id }) { job ->
                                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                            Text(job.title, fontWeight = FontWeight.Bold)
                                            Text("Publisher: ${job.publisherUid} • ${job.pricePerSlotBdt} BDT x ${job.totalSlots}")
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                FleearnPrimaryButton("Approve", onClick = { onReviewJob(job.id, "APPROVED") })
                                                if (can(AdminFunction.REJECT_MICRO_JOBS)) {
                                                    OutlinedButton(onClick = { onReviewJob(job.id, "REJECTED") }) { Text("Reject") }
                                                }
                                            }
                                        }
                                    }
                                }

                                "typing" -> {
                                    if (pendingTyping.isEmpty()) item { Text("No pending typing submissions.") }
                                    items(pendingTyping, key = { it.id }) { sub ->
                                        val words = FleearnDomainEngine.countWords(sub.articleText)
                                        val planLabel = sub.planTier.ifBlank { "STANDARD" }
                                        val rewardAmt = when {
                                            sub.rewardBdt > 0.0 -> sub.rewardBdt
                                            planLabel.equals("BASIC", ignoreCase = true) -> 1.00
                                            planLabel.equals("PREMIUM", ignoreCase = true) -> 3.00
                                            else -> 1.50
                                        }
                                        val rewardText = String.format(Locale.US, "৳%.2f", rewardAmt)
                                        val isLong = sub.articleText.length > 220
                                        var expanded by remember(sub.id) { mutableStateOf(false) }
                                        val clipboard = LocalClipboardManager.current
                                        val ctx = LocalContext.current

                                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                            Text("${sub.userName.ifBlank { "Member" }} (UID: ${sub.uid})", fontWeight = FontWeight.Bold)
                                            Text(
                                                "Words: $words • Plan: $planLabel • Reward: $rewardText",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FleearnMagentaBright
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = if (expanded || !isLong) sub.articleText else sub.articleText.take(220) + "...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                if (isLong) {
                                                    TextButton(
                                                        onClick = { expanded = !expanded },
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("admin_typing_expand_${sub.id}")
                                                    ) {
                                                        Text(if (expanded) "Show less" else "Show more", fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        clipboard.setText(AnnotatedString(sub.articleText))
                                                        Toast.makeText(ctx, "Full typing text copied!", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("admin_typing_copy_${sub.id}")
                                                ) {
                                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy text", modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Copy Text")
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                FleearnPrimaryButton("Approve ($rewardText)", onClick = { onReviewTypingSubmission(sub.id, "APPROVED") })
                                                OutlinedButton(
                                                    onClick = { onReviewTypingSubmission(sub.id, "REJECTED") },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) { Text("Reject") }
                                            }
                                        }
                                    }
                                }

                                "ads" -> {
                                    val list = dashboard?.pendingAds.orEmpty()
                                    if (list.isEmpty()) item { Text("No pending ads.") }
                                    items(list, key = { it.id }) { ad ->
                                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                            Text(ad.title, fontWeight = FontWeight.Bold)
                                            Text("Publisher: ${ad.publisherUid} • ${ad.durationDays}d")
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                FleearnPrimaryButton("Approve", onClick = { onReviewAd(ad.id, "APPROVED") })
                                                OutlinedButton(onClick = { onReviewAd(ad.id, "REJECTED") }) { Text("Reject") }
                                            }
                                        }
                                    }
                                }

                                "products" -> {
                                    val list = dashboard?.pendingProducts.orEmpty()
                                    if (list.isEmpty()) item { Text("No pending resell products.") }
                                    items(list, key = { it.id }) { prod ->
                                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                            Text("${prod.title} (#${prod.productCode})", fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                FleearnPrimaryButton("Approve", onClick = { onReviewProduct(prod.id, "APPROVED") })
                                                OutlinedButton(onClick = { onReviewProduct(prod.id, "REJECTED") }) { Text("Reject") }
                                            }
                                        }
                                    }
                                }

                                "recharges" -> {
                                    val list = dashboard?.pendingRechargesAndTopUps.orEmpty()
                                    if (list.isEmpty()) item { Text("No pending recharges or top-ups.") }
                                    items(list, key = { it.id }) { req ->
                                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                            Text("${req.requestType}: ${req.operatorOrGame}", fontWeight = FontWeight.Bold)
                                            Text("Target: ${req.targetNumberOrGameUid} • Amount: ${req.amountBdt} BDT")
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                FleearnPrimaryButton("Mark Success", onClick = { onProcessRechargeOrTopUp(req.id, "SUCCESS") })
                                                OutlinedButton(onClick = { onProcessRechargeOrTopUp(req.id, "FAILED") }) { Text("Fail") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "Users" -> {
                    var uidFilter by remember { mutableStateOf("") }
                    val users = dashboard?.users.orEmpty().filter {
                        uidFilter.isBlank() || it.uid.contains(uidFilter) || it.name.contains(uidFilter, true) || it.role.name.contains(uidFilter, true)
                    }
                    Column(modifier = Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = uidFilter,
                            onValueChange = { uidFilter = it },
                            label = { Text("Search UID, Name, or Role") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_user_search_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        if (adminBusySection == "USERS" || (dashboard == null && isAdminRefreshing)) {
                            AdminSectionLoadingCard("Users")
                            Spacer(Modifier.height(8.dp))
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(users, key = { it.uid }) { user ->
                                FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                    val planSuffix = when {
                                        user.activePlan == PlanTier.NONE -> ""
                                        user.planExpired -> " (Expired)"
                                        else -> " (${user.planDaysRemaining}d)"
                                    }
                                    Text("${user.name} (${user.role.name})", fontWeight = FontWeight.Bold)
                                    Text(
                                        "UID: ${user.uid} • Plan: ${user.activePlan.displayName}$planSuffix • ${user.accountStatus}",
                                        fontFamily = LocalFleearnFontFamily.current
                                    )
                                    Text(
                                        if (isMod) "Verify: ${if (user.hasBlueVerifyBadge) "Verified" else "No"}"
                                        else "Balance: ${formatMoney(user.balanceBdt, currency)} • Verify: ${if (user.hasBlueVerifyBadge) "Verified" else "No"}"
                                    )
                                    if (user.latitude != null && user.longitude != null) {
                                        val latLngText = String.format(Locale.US, "%.5f, %.5f", user.latitude, user.longitude)
                                        val locLabel = user.locationAddress?.takeIf { it.isNotBlank() } ?: latLngText
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.LocationOn,
                                                    contentDescription = "User Location",
                                                    tint = FleearnMagentaBright,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Live: $locLabel ($latLngText)" +
                                                        (user.locationUpdatedAtIso?.takeIf { it.isNotBlank() }?.let { " • ${it.take(16).replace("T", " ")}" } ?: ""),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                TextButton(
                                                    onClick = {
                                                        runCatching {
                                                            val uri = "geo:${user.latitude},${user.longitude}?q=${user.latitude},${user.longitude}(${Uri.encode(user.name)})".toUri()
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                                        }
                                                    }
                                                ) {
                                                    Text("Map")
                                                }
                                                TextButton(
                                                    onClick = {
                                                        locationHistoryTargetUser = user
                                                        onLoadUserLocationHistory(user.uid)
                                                    },
                                                    modifier = Modifier.testTag("admin_user_loc_history_${user.uid}")
                                                ) {
                                                    Text("History")
                                                }
                                            }
                                        }
                                    } else if (user.role == UserRole.USER || user.role == UserRole.PUBLISHER) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Location: Not shared yet",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            TextButton(
                                                onClick = {
                                                    locationHistoryTargetUser = user
                                                    onLoadUserLocationHistory(user.uid)
                                                },
                                                modifier = Modifier.testTag("admin_user_loc_history_${user.uid}")
                                            ) {
                                                Text("History")
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        if (can(AdminFunction.EDIT_USER_PROFILE)) {
                                            FleearnPrimaryButton("Full Edit", onClick = { editingUserFull = user })
                                        }
                                        if (can(AdminFunction.CHANGE_MEMBERSHIP_PLAN) || can(AdminFunction.EDIT_USER_PROFILE) || can(AdminFunction.MANAGE_MEMBERSHIP_PLANS)) {
                                            if (user.activePlan != PlanTier.NONE) {
                                                OutlinedButton(
                                                    onClick = {
                                                        onSuperAdminAccountAction(
                                                            user.uid,
                                                            "RENEW_PLAN",
                                                            user.activePlan.name,
                                                            "Admin renewed ${user.activePlan.displayName} plan (+30 days)",
                                                            ""
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("admin_renew_plan_btn_${user.uid}")
                                                ) {
                                                    Text("Renew Plan", color = FleearnMagentaBright)
                                                }
                                            }
                                        }
                                        if (!isMod && can(AdminFunction.CHANGE_BALANCE)) {
                                            OutlinedButton(onClick = { showAdjustBalanceDialog = user.uid }) { Text("Balance") }
                                        }
                                    }
                                    if (can(AdminFunction.CHANGE_UID) && user.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID ||
                                        ((can(AdminFunction.BAN_ACCOUNT) || can(AdminFunction.DELETE_ACCOUNT)) && user.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID)
                                    ) {
                                        Spacer(Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (can(AdminFunction.CHANGE_UID) && user.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID) {
                                                OutlinedButton(onClick = { showEditUidDialog = user.uid }) { Text("UID") }
                                            }
                                            if (can(AdminFunction.BAN_ACCOUNT) && user.accountStatus != AccountStatus.BANNED && user.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID) {
                                                OutlinedButton(onClick = {
                                                    onSuperAdminAccountAction(user.uid, "BAN", null, "Admin moderation action", "")
                                                }) { Text("Ban") }
                                            }
                                            if (can(AdminFunction.UNBAN_ACCOUNT) && user.accountStatus != AccountStatus.ACTIVE && user.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID) {
                                                OutlinedButton(onClick = {
                                                    onSuperAdminAccountAction(user.uid, "UNBAN", null, "Admin restored account", "")
                                                }) { Text("Unban") }
                                            }
                                            if (can(AdminFunction.DELETE_ACCOUNT) && user.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID) {
                                                OutlinedButton(onClick = {
                                                    onSuperAdminAccountAction(user.uid, "DELETE", null, "Admin deleted account", "")
                                                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "Content" -> AdminContentMarketplaceTab(
                    actor = actor,
                    dashboard = dashboard,
                    adminBusySection = adminBusySection,
                    onUpsertJob = onUpsertJob,
                    onDeleteJob = onDeleteJob,
                    onUpsertBanner = onUpsertBanner,
                    onDeleteBanner = onDeleteBanner,
                    onUpsertAd = onUpsertAd,
                    onDeleteAd = onDeleteAd,
                    onUpsertProduct = onUpsertProduct,
                    onDeleteProduct = onDeleteProduct,
                    onUpsertNotice = onUpsertNotice,
                    onDeleteNotice = onDeleteNotice,
                    onUpsertCategory = onUpsertCategory,
                    onDeleteCategory = onDeleteCategory,
                    onUpsertDiscoverGroup = onUpsertDiscoverGroup,
                    onDeleteDiscoverGroup = onDeleteDiscoverGroup,
                    onUpsertFeedPostWithUpload = onUpsertFeedPostWithUpload,
                    onDeleteFeedPost = onDeleteFeedPost,
                    onUpsertAudioTrackWithUpload = onUpsertAudioTrackWithUpload,
                    onDeleteAudioTrack = onDeleteAudioTrack
                )

                "Services" -> AdminServicesAndSettingsTab(
                    actor = actor,
                    dashboard = dashboard,
                    adminBusySection = adminBusySection,
                    onDepositClick = onDepositClick,
                    onUpsertDriveOffer = onUpsertDriveOffer,
                    onDeleteDriveOffer = onDeleteDriveOffer,
                    onUpsertTopUp = onUpsertTopUp,
                    onDeleteTopUp = onDeleteTopUp,
                    onUpsertSmmWithVideo = onUpsertSmmWithVideo,
                    onDeleteSmm = onDeleteSmm,
                    onReviewSmmSubmission = onReviewSmmSubmission,
                    onUpdateSmmSubmissionCode = onUpdateSmmSubmissionCode,
                    onUpsertPromoCode = onUpsertPromoCode,
                    onDeletePromoCode = onDeletePromoCode,
                    onSaveCompanyAndRates = onSaveCompanyAndRates,
                    onUpdateWithdrawBanks = onUpdateWithdrawBanks,
                    onSaveAppUpdatePopup = onSaveAppUpdatePopup,
                    onDeleteAppUpdatePopup = onDeleteAppUpdatePopup
                )

                "Tickets" -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (adminBusySection == "TICKETS" || (dashboard == null && isAdminRefreshing)) {
                            item { AdminSectionLoadingCard("Tickets") }
                        }
                        items(dashboard?.ticketsAndReports.orEmpty(), key = { it.id }) { ticket ->
                            var replyText by remember { mutableStateOf(ticket.reply.orEmpty()) }
                            FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Text("[${ticket.type}] ${ticket.title} • ${ticket.status}", fontWeight = FontWeight.Bold)
                                Text("UID: ${ticket.uid} • Telegram: ${ticket.telegramUsername}")
                                Text(ticket.description)
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Reply / Resolution Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (can(AdminFunction.REPLY_SUPPORT_TICKETS)) {
                                        FleearnPrimaryButton("Reply & Resolve", onClick = { onReplyTicket(ticket.id, "RESOLVED", replyText) })
                                    }
                                    if (can(AdminFunction.PERMANENTLY_BAN_REPORTED_USERS) && ticket.type == "REPORT") {
                                        OutlinedButton(onClick = {
                                            onSuperAdminAccountAction(ticket.uid, "BAN", null, "Reported violation: ${ticket.title}", "")
                                        }) { Text("Perm Ban") }
                                    }
                                }
                            }
                        }
                    }
                }

                "Staff" -> {
                    val staffMembers = dashboard?.users.orEmpty().filter {
                        it.role == UserRole.MODERATOR || it.role == UserRole.ADMIN || it.role == UserRole.SUPER_ADMIN
                    }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (adminBusySection == "STAFF" || (dashboard == null && isAdminRefreshing)) {
                            item { AdminSectionLoadingCard("Staff") }
                        }
                        if (isSuperAdmin || can(AdminFunction.MANAGE_STAFF_ACCOUNTS)) {
                            item {
                                FleearnPrimaryButton(
                                    text = "Create Moderator Account",
                                    icon = Icons.Filled.AdminPanelSettings,
                                    onClick = { showCreateModeratorDialog = true },
                                    modifier = Modifier.fillMaxWidth().testTag("superadmin_create_moderator_btn")
                                )
                            }
                        }
                        items(staffMembers, key = { it.uid }) { staff ->
                            FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Text("${staff.name} • ${staff.role.name}", fontWeight = FontWeight.Bold)
                                Text("UID: ${staff.uid} • Status: ${staff.accountStatus}", fontFamily = LocalFleearnFontFamily.current)
                                if (staff.role == UserRole.MODERATOR) {
                                    Text("Granted Permissions: ${staff.grantedPermissions.size} enabled", color = FleearnMagentaBright, style = MaterialTheme.typography.bodySmall)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (staff.uid != FleearnDomainEngine.PRIMARY_ADMIN_UID && isSuperAdmin) {
                                        FleearnPrimaryButton("Permissions", onClick = { editingStaffPerms = staff })
                                        OutlinedButton(onClick = {
                                            onSuperAdminRevokeAdmin(staff.uid, "")
                                        }) { Text("Suspend", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                    }
                }

                "Audit" -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (dashboard == null && isAdminRefreshing) {
                            item { AdminSectionLoadingCard("Audit Logs") }
                        }
                        item { Text("Immutable Audit Logs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(dashboard?.auditLogs.orEmpty(), key = { it.id }) { log ->
                            FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                                Text("${log.action} (${log.actorRole.name})", fontWeight = FontWeight.Bold)
                                Text("Actor: ${log.actorUid} -> Target: ${log.targetUid ?: "-"}")
                                Text("Reason: ${log.reason}")
                                Text(log.createdAtIso, style = MaterialTheme.typography.labelSmall, color = ext.goldAccent)
                            }
                        }
                    }
                }
            }
        }
    }

    showAdjustBalanceDialog?.let { targetUid ->
        var delta by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdjustBalanceDialog = null },
            title = { Text("Balance Adjustment ($targetUid)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = delta, onValueChange = { delta = it }, label = { Text("Delta Amount (+/- BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Audit Reason") })
                }
            },
            confirmButton = {
                FleearnPrimaryButton(
                    "Apply Adjustment",
                    enabled = (delta.toDoubleOrNull() ?: 0.0) != 0.0 && reason.isNotBlank(),
                    onClick = {
                        showAdjustBalanceDialog = null
                        onSuperAdminAdjustBalance(targetUid, delta.toDouble(), reason.trim(), "")
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showAdjustBalanceDialog = null }) { Text("Cancel") } }
        )
    }

    showEditUidDialog?.let { currentUid ->
        var newUid by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        val existingUids = remember(dashboard?.users) { dashboard?.users.orEmpty().map { it.uid }.toSet() }
        AlertDialog(
            onDismissRequest = { showEditUidDialog = null },
            title = { Text("Change UID ($currentUid)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newUid,
                        onValueChange = { if (it.length <= 10) newUid = it.filter(Char::isDigit) },
                        label = { Text("New 10-Digit UID") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            var candidate: String
                            do {
                                candidate = FleearnDomainEngine.generateUid(
                                    serialNumber = (10..9999).random(),
                                    mobileNumber = "01" + (100000000..999999999).random().toString()
                                )
                            } while (candidate in existingUids || candidate == currentUid)
                            newUid = candidate
                            if (reason.isBlank()) reason = "Admin unique UID assignment"
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_generate_unique_uid_btn")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate Unique 10-Digit UID")
                    }
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Audit Reason") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                FleearnPrimaryButton(
                    "Update UID",
                    enabled = newUid.length == 10 && newUid !in existingUids && reason.isNotBlank(),
                    onClick = {
                        showEditUidDialog = null
                        onSuperAdminEditUid(currentUid, newUid, reason.trim(), "")
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showEditUidDialog = null }) { Text("Cancel") } }
        )
    }

    editingUserFull?.let { targetUser ->
        LaunchedEffect(targetUser.uid) {
            onLoadUserLocationHistory(targetUser.uid)
        }
        UserFullEditDialog(
            user = targetUser,
            actorRole = actor.role,
            locationHistory = if (locationHistoryUid == targetUser.uid) userLocationHistory else emptyList(),
            isLoadingLocationHistory = isLoadingLocationHistory && locationHistoryUid == targetUser.uid,
            onRefreshLocationHistory = { onLoadUserLocationHistory(targetUser.uid) },
            onDismiss = { editingUserFull = null },
            onRenewPlan = { planTierName ->
                editingUserFull = null
                onSuperAdminAccountAction(
                    targetUser.uid,
                    "RENEW_PLAN",
                    planTierName,
                    "Admin renewed $planTierName plan (+30 days)",
                    ""
                )
            },
            onSave = { req ->
                editingUserFull = null
                onEditUserFull(req)
            }
        )
    }

    locationHistoryTargetUser?.let { targetUser ->
        val freshTarget = dashboard?.users?.firstOrNull { it.uid == targetUser.uid } ?: targetUser
        UserLocationHistoryDialog(
            user = freshTarget,
            history = if (locationHistoryUid == freshTarget.uid) userLocationHistory else emptyList(),
            isLoading = isLoadingLocationHistory && locationHistoryUid == freshTarget.uid,
            onRefresh = {
                onRefresh()
                onLoadUserLocationHistory(freshTarget.uid)
            },
            onDismiss = {
                locationHistoryTargetUser = null
                onClearUserLocationHistory()
            }
        )
    }

    if (showCreateModeratorDialog || editingStaffPerms != null) {
        ModeratorEditorDialog(
            existingStaff = editingStaffPerms,
            onDismiss = {
                showCreateModeratorDialog = false
                editingStaffPerms = null
            },
            onCreateStaff = { name, mobile, email, pin, permissions, requireTotp, mfa ->
                showCreateModeratorDialog = false
                onCreateModerator(name, mobile, email, pin, permissions, requireTotp, mfa)
            },
            onUpdatePermissions = { targetUid, permissions, requireTotp, resetPin, mfa ->
                editingStaffPerms = null
                onUpdateStaffPermissions(targetUid, permissions, requireTotp, resetPin, mfa)
            }
        )
    }

    activeTotpInspector?.let { setup ->
        GoogleAuthenticatorSetupDialog(
            setup = setup,
            isLoading = isLoading,
            isInitialLinkMode = false,
            errorBanner = errorBanner,
            onRotateSecret = { code -> onRotateTotpSecret(setup.uid, code) },
            onDismiss = onDismissTotpInspector
        )
    }
}

@Composable
internal fun AdminSectionLoadingCard(sectionLabel: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, LocalFleearnColors.current.glassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = FleearnMagentaBright
            )
            Text(
                text = "Updating $sectionLabel...",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
