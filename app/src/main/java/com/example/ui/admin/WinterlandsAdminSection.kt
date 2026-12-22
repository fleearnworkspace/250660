package com.example.ui.admin

import android.Manifest
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.localization.formatMoney
import com.example.data.remote.*
import com.example.domain.logic.QuizBank
import com.example.domain.model.*
import com.example.ui.theme.FleearnMagentaBright
import com.example.ui.theme.LocalFleearnColors
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WinterlandsAdminControlsCard(
    dashboard: AdminDashboardResponse,
    adminSmsSyncEnabled: Boolean,
    onToggleAdminSmsSync: (Boolean) -> Unit,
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
    onReviewKyc: (requestId: String, action: String, otpCode: String?, reason: String?) -> Unit,
    onUpsertLocalBank: (UpsertLocalBankRequest) -> Unit,
    onDeleteLocalBank: (String) -> Unit,
    onSaveDailyQuiz: (AdminUpsertDailyQuizRequest) -> Unit,
    onUpsertDriveOperator: (AdminUpsertDriveOperatorRequest) -> Unit,
    onDeleteDriveOperator: (String) -> Unit,
    onUpsertTopUpGame: (AdminUpsertTopUpGameRequest) -> Unit,
    onDeleteTopUpGame: (String) -> Unit,
    onDeleteTeam: (String) -> Unit,
    onSetCompanyProfit: (Double) -> Unit,
    onUpdateWithdrawBanks: (WithdrawBankSettings) -> Unit,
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
    onCopyToast: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ext = LocalFleearnColors.current

    val smsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val hasReceive = grants[Manifest.permission.RECEIVE_SMS] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        val hasRead = grants[Manifest.permission.READ_SMS] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        onToggleAdminSmsSync(hasReceive || hasRead)
    }

    var showManualSmsBox by remember { mutableStateOf(false) }
    var manualSmsText by remember { mutableStateOf("") }
    var manualSmsProvider by remember { mutableStateOf("BKASH") }

    var profitInput by remember(dashboard.companyProfit?.totalCompanyProfitBdt) {
        mutableStateOf(String.format(Locale.US, "%.2f", dashboard.companyProfit?.totalCompanyProfitBdt ?: 1500.0))
    }

    var bankName by remember { mutableStateOf("") }
    var bankProvider by remember { mutableStateOf("BKASH") }
    var bankAcc by remember { mutableStateOf("") }
    var bankInstructions by remember { mutableStateOf("Send Money & enter TrxID") }
    var bankLogo by remember { mutableStateOf("") }
    var bankCardHex by remember { mutableStateOf("#E2136E") }
    var bankBtnHex by remember { mutableStateOf("#E2136E") }

    var opName by remember { mutableStateOf("") }
    var gameName by remember { mutableStateOf("") }
    var gameUnit by remember { mutableStateOf("Diamonds") }

    var quizBasicReward by remember { mutableStateOf(dashboard.ratesConfig.quizRewardBasicBdt.toString()) }
    var quizStandardReward by remember { mutableStateOf(dashboard.ratesConfig.quizRewardStandardBdt.toString()) }
    var quizPremiumReward by remember { mutableStateOf(dashboard.ratesConfig.quizRewardPremiumBdt.toString()) }
    var selectedQuizIdx by remember { mutableIntStateOf(0) }
    var qInputs by remember { mutableStateOf(List(12) { "" }) }
    var qOpts by remember { mutableStateOf(List(12) { listOf("", "", "", "") }) }
    var qCorrect by remember { mutableStateOf(List(12) { 0 }) }

    val rConf = dashboard.roastingConfig
    var roastTitle by remember(rConf) { mutableStateOf(rConf.title) }
    var roastPrompt by remember(rConf) { mutableStateOf(rConf.promptText) }
    var roastImageUrl by remember(rConf) { mutableStateOf(rConf.imageUrl) }
    var roastImageUri by remember { mutableStateOf<Uri?>(null) }
    var roastReward by remember(rConf) { mutableStateOf(rConf.rewardBdt.toString()) }
    var roastActive by remember(rConf) { mutableStateOf(rConf.active) }
    val expandedRoastIds = remember { mutableStateMapOf<String, Boolean>() }

    val roastImagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) roastImageUri = uri
    }

    val otpDrafts = remember { mutableStateMapOf<String, String>() }
    val rejectReasonDrafts = remember { mutableStateMapOf<String, String>() }
    val coroutineScope = rememberCoroutineScope()
    var previewPhoto by remember { mutableStateOf<Triple<String, String, String>?>(null) } // label, url, fileName
    var downloadingPhotoUrl by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {

        // 1. Admin-Device-Only Automatic Payment SMS Sync
        AdminBox("Admin-Only Auto Payment SMS Reader") {
            val hasReceivePerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
            val hasReadPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
            val lastSyncLabel = remember(smsSyncStatus.lastSyncTimeMs) {
                if (smsSyncStatus.lastSyncTimeMs <= 0L) "Never"
                else java.text.SimpleDateFormat("dd MMM, hh:mm:ss a", Locale.ENGLISH).format(java.util.Date(smsSyncStatus.lastSyncTimeMs))
            }

            Text(
                "Reads bKash (16247), Nagad (16167), Rocket/DBBL (16216), Upay (16268), and Cellfin/IBBL (16259) SMS automatically from both live broadcasts and inbox scans with an offline retry queue.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Sms, contentDescription = "SMS Auto Reader", tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Collect Payment SMS on This Device", fontWeight = FontWeight.SemiBold)
                }
                Switch(
                    checked = adminSmsSyncEnabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            if (hasReceivePerm && hasReadPerm) {
                                onToggleAdminSmsSync(true)
                            } else {
                                smsPermLauncher.launch(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS))
                            }
                        } else {
                            onToggleAdminSmsSync(false)
                        }
                    },
                    modifier = Modifier.testTag("admin_sms_sync_switch")
                )
            }

            // Live Diagnostic Box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, ext.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "RECEIVE_SMS: ${if (hasReceivePerm) "OK" else "OFF"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (hasReceivePerm) ext.profitGreen else MaterialTheme.colorScheme.error
                        )
                        Text(
                            "• READ_SMS: ${if (hasReadPerm) "OK" else "OFF"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (hasReadPerm) ext.profitGreen else MaterialTheme.colorScheme.error
                        )
                        if (smsSyncStatus.pendingRetryCount > 0) {
                            Text(
                                "• Retry: ${smsSyncStatus.pendingRetryCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Text(
                        "Last Sync: $lastSyncLabel • ${smsSyncStatus.lastResultMessage}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    smsSyncStatus.lastParsedSummary?.let { summary ->
                        Text(
                            "Last Parsed: $summary",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    smsSyncStatus.lastError?.let { err ->
                        Text(
                            "Issue: $err",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Action Buttons: Scan Inbox Now / Permissions / Battery
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !isSmsSyncRunning,
                    onClick = {
                        if (!hasReadPerm) {
                            smsPermLauncher.launch(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS))
                        } else {
                            onSyncSmsInboxNow()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_sms_sync_now_btn")
                ) {
                    if (isSmsSyncRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text("Syncing...")
                    } else {
                        Text(if (hasReadPerm) "Sync SMS Inbox Now" else "Grant SMS Permissions")
                    }
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }.onFailure {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_sms_battery_btn")
                ) {
                    Text("Battery")
                }
            }

            // Optional Manual Paste SMS fallback
            TextButton(
                onClick = { showManualSmsBox = !showManualSmsBox },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_sms_paste_toggle_btn")
            ) {
                Text(if (showManualSmsBox) "Hide Manual SMS Paste" else "Paste Payment SMS Manually")
            }

            if (showManualSmsBox) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("BKASH", "NAGAD", "ROCKET", "UPAY", "CELLFIN").forEach { p ->
                            FilterChip(
                                selected = manualSmsProvider == p,
                                onClick = { manualSmsProvider = p },
                                label = { Text(p, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = manualSmsText,
                        onValueChange = { manualSmsText = it },
                        label = { Text("Paste full bKash / Nagad / Rocket / Upay / Cellfin SMS") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_sms_paste_input")
                    )
                    Button(
                        enabled = !isSmsSyncRunning && manualSmsText.isNotBlank(),
                        onClick = {
                            onIngestManualSms(manualSmsText, manualSmsProvider)
                            manualSmsText = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("admin_sms_paste_submit_btn")
                    ) {
                        Text("Parse & Upload SMS")
                    }
                }
            }

            Text(
                "Recent Ingested SMS Logs (${dashboard.smsPaymentLogs.size})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            if (dashboard.smsPaymentLogs.isEmpty()) {
                Text(
                    "No payment SMS uploaded to server yet. Enable the switch and tap 'Sync SMS Inbox Now'.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                dashboard.smsPaymentLogs.take(15).forEach { log ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${log.provider} • ${log.trxId} • ৳${String.format(Locale.US, "%.2f", log.amountBdt)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${log.sender.ifBlank { log.provider }} • ${log.createdAtIso}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (log.consumed) MaterialTheme.colorScheme.surfaceVariant else ext.profitGreen.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (log.consumed) "USED" else "READY",
                                color = if (log.consumed) MaterialTheme.colorScheme.onSurfaceVariant else ext.profitGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            // Webhook Secret Key (X-SMS-Secret) for background SMS receiver
            var showSecretPaste by remember { mutableStateOf(false) }
            var secretPasteInput by remember { mutableStateOf("") }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, ext.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Webhook Secret Key (X-SMS-Secret)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Server: ${if (autoPaySecretStatus.configured) "Configured" else "Not Set"}" +
                            (if (autoPaySecretStatus.envConfigured) " (ENV)" else "") +
                            " • This Device: ${if (autoPayDeviceSecretSaved) "Encrypted & Saved" else "Missing"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (autoPaySecretStatus.configured && autoPayDeviceSecretSaved) ext.profitGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !isAutoPayBusy,
                            onClick = onRotateAndSaveAutoPaySecret,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("admin_autopay_rotate_secret_btn")
                        ) {
                            Text(if (autoPayDeviceSecretSaved) "Rotate & Save Key" else "Generate & Save Key")
                        }
                        OutlinedButton(
                            onClick = { showSecretPaste = !showSecretPaste },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_autopay_paste_secret_toggle")
                        ) {
                            Text(if (showSecretPaste) "Hide" else "Paste")
                        }
                    }
                    if (showSecretPaste) {
                        OutlinedTextField(
                            value = secretPasteInput,
                            onValueChange = { secretPasteInput = it },
                            label = { Text("Paste SMS Webhook Secret") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSaveLocalAutoPaySecret(secretPasteInput.trim())
                                secretPasteInput = ""
                                showSecretPaste = false
                            },
                            enabled = secretPasteInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_autopay_save_local_secret_btn")
                        ) {
                            Text("Save Secret on This Device")
                        }
                    }
                }
            }
        }

        // 1b. AutoPay Payment Requests (Pending / Verified / Rejected)
        AdminBox("AutoPay Payment Requests (${autoPayRequests.count { it.status.equals("PENDING", true) }} Pending)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Users submit method, amount, sender mobile, and TrxID. Verified automatically when the matching SMS arrives.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onRefreshAutoPay,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_autopay_refresh_btn")
                ) {
                    Text("Refresh")
                }
            }
            if (autoPayRequests.isEmpty()) {
                Text(
                    "No AutoPay payment requests yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                autoPayRequests.take(25).forEach { req ->
                    val statusUpper = req.status.uppercase(Locale.US)
                    val badgeColor = when (statusUpper) {
                        "VERIFIED" -> ext.profitGreen
                        "REJECTED" -> MaterialTheme.colorScheme.error
                        else -> androidx.compose.ui.graphics.Color(0xFFF59E0B)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, ext.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${req.method} • ${req.trxId} • ৳${String.format(Locale.US, "%.2f", req.amountBdt)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "User: ${req.userName.ifBlank { req.uid }} (${req.uid})" +
                                            (if (req.senderMobile.isNotBlank()) " • From: ${req.senderMobile}" else "") +
                                            " • ${req.createdAtIso}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = statusUpper,
                                        color = badgeColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (statusUpper == "PENDING") {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        enabled = !isAutoPayBusy,
                                        onClick = { onReviewAutoPayRequest(req.id, "APPROVE") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_autopay_approve_${req.id}")
                                    ) {
                                        Text("Approve & Credit")
                                    }
                                    OutlinedButton(
                                        enabled = !isAutoPayBusy,
                                        onClick = { onReviewAutoPayRequest(req.id, "REJECT") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_autopay_reject_${req.id}")
                                    ) {
                                        Text("Reject")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Company Profit Direct Control
        AdminBox("Company Profit (Default ৳1,500)") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = profitInput,
                    onValueChange = { profitInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Total Profit (BDT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onSetCompanyProfit(profitInput.toDoubleOrNull() ?: 1500.0) },
                    modifier = Modifier.height(54.dp)
                ) { Text("Update") }
            }
        }

        // 3. Local Payment Banks CRUD
        AdminBox("Local Payment Banks (${dashboard.localPaymentBanks.size})") {
            dashboard.localPaymentBanks.forEach { b ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${b.name} (${b.providerKey})", fontWeight = FontWeight.Bold)
                        Text("${b.accountNumber} • ${b.cardColorHex}", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onDeleteLocalBank(b.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete Bank", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = bankProvider, onValueChange = { bankProvider = it.uppercase() }, label = { Text("Provider Key") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = bankAcc, onValueChange = { bankAcc = it }, label = { Text("Account Number") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = bankInstructions, onValueChange = { bankInstructions = it }, label = { Text("Instructions") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = bankLogo, onValueChange = { bankLogo = it }, label = { Text("Logo URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = bankCardHex, onValueChange = { bankCardHex = it }, label = { Text("Card Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = bankBtnHex, onValueChange = { bankBtnHex = it }, label = { Text("Button Hex") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    onUpsertLocalBank(
                        UpsertLocalBankRequest(
                            name = bankName.trim(),
                            providerKey = bankProvider.trim(),
                            accountNumber = bankAcc.trim(),
                            instructions = bankInstructions.trim(),
                            logoUrl = bankLogo.ifBlank { null },
                            cardColorHex = bankCardHex.ifBlank { "#E2136E" },
                            buttonColorHex = bankBtnHex.ifBlank { "#E2136E" }
                        )
                    )
                    bankName = ""; bankAcc = ""; bankLogo = ""
                },
                enabled = bankName.isNotBlank() && bankAcc.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_add_local_bank_btn")
            ) { Text("Add Local Payment Bank") }
        }

        // 4. KYC Verification Queue
        AdminBox("KYC Verification Queue (${dashboard.kycRequests.size})") {
            if (dashboard.kycRequests.isEmpty()) {
                Text("No KYC submissions yet.", style = MaterialTheme.typography.bodySmall)
            } else {
                dashboard.kycRequests.forEach { k ->
                    val otpDraft = otpDrafts[k.id] ?: k.adminOtpCode.orEmpty()
                    val rejectDraft = rejectReasonDrafts[k.id] ?: "Documents unclear or invalid"
                    val isVerified = k.status == "VERIFIED"
                    val photoSlots = listOf(
                        Triple("Front Photo", resolveKycMediaUrl(k.frontPhotoUrl), "kyc_${k.uid}_front.jpg"),
                        Triple("Back Photo", resolveKycMediaUrl(k.backPhotoUrl), "kyc_${k.uid}_back.jpg"),
                        Triple("Selfie", resolveKycMediaUrl(k.selfiePhotoUrl), "kyc_${k.uid}_selfie.jpg")
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (isVerified) ext.profitGreen.copy(alpha = 0.45f) else ext.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${k.userName.ifBlank { "User" }} (${k.uid})",
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isVerified) ext.profitGreen.copy(alpha = 0.16f) else FleearnMagentaBright.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = if (isVerified) "VERIFIED • SAVED" else k.status,
                                        color = if (isVerified) ext.profitGreen else FleearnMagentaBright,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                "Doc: ${k.docType} • Fee: ${formatMoney(k.feeBdt)} • ${k.createdAtIso}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (k.userMobile.isNotBlank() || k.userEmail.isNotBlank()) {
                                Text(
                                    buildString {
                                        if (k.userMobile.isNotBlank()) append("Mobile: ${k.userMobile}")
                                        if (k.userEmail.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Email: ${k.userEmail}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (k.userAddress.isNotBlank()) {
                                Text(
                                    "Address: ${k.userAddress}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("OTP Phone: ${k.otpPhone}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(k.otpPhone))
                                        onCopyToast("Phone copied")
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) { Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Phone") }
                            }

                            // Uploaded KYC Photos Preview & Download
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Submitted Photos (Tap to Zoom)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                TextButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            var savedCount = 0
                                            photoSlots.forEach { (_, url, fileName) ->
                                                if (url.isNotBlank() && downloadKycImageToDevice(context, url, fileName).isSuccess) {
                                                    savedCount++
                                                }
                                            }
                                            onCopyToast(
                                                if (savedCount > 0) "Downloaded $savedCount KYC photo(s)"
                                                else "Could not download KYC photos"
                                            )
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_kyc_download_all_${k.id}")
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = "Download all KYC photos", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Download All", fontSize = 12.sp)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                photoSlots.forEach { (label, photoUrl, fileName) ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(88.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .clickable(enabled = photoUrl.isNotBlank()) {
                                                    previewPhoto = Triple(label, photoUrl, fileName)
                                                }
                                                .testTag("admin_kyc_preview_${k.id}_${label.lowercase().replace(" ", "_")}")
                                        ) {
                                            if (photoUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = photoUrl,
                                                    contentDescription = "${k.userName} $label",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = Color.Black.copy(alpha = 0.55f),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.ZoomIn,
                                                        contentDescription = "Zoom $label",
                                                        tint = Color.White,
                                                        modifier = Modifier.padding(4.dp).size(14.dp)
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    "No photo",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.align(Alignment.Center)
                                                )
                                            }
                                        }
                                        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        OutlinedButton(
                                            onClick = {
                                                coroutineScope.launch {
                                                    downloadingPhotoUrl = photoUrl
                                                    val res = downloadKycImageToDevice(context, photoUrl, fileName)
                                                    downloadingPhotoUrl = null
                                                    onCopyToast(res.getOrElse { "Download failed: ${it.message}" })
                                                }
                                            },
                                            enabled = photoUrl.isNotBlank() && downloadingPhotoUrl != photoUrl,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_kyc_download_${k.id}_${label.lowercase().replace(" ", "_")}")
                                        ) {
                                            if (downloadingPhotoUrl == photoUrl) {
                                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(Icons.Outlined.Download, contentDescription = "Download $label", modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Save", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            if (!isVerified) {
                                OutlinedTextField(
                                    value = rejectDraft,
                                    onValueChange = { rejectReasonDrafts[k.id] = it },
                                    label = { Text("Rejection Reason (if rejecting)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onReviewKyc(k.id, "REJECT", null, rejectDraft.ifBlank { "Document unclear" })
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_kyc_reject_${k.id}")
                                    ) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Reject and delete KYC", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reject & Delete", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { onReviewKyc(k.id, "APPROVE", null, null) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_kyc_approve_${k.id}")
                                    ) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = "Approve KYC", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Approve", fontSize = 12.sp)
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = otpDraft,
                                        onValueChange = { otpDrafts[k.id] = it.filter { ch -> ch.isDigit() }.take(5) },
                                        label = { Text("Optional 5-digit OTP") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = { onReviewKyc(k.id, "SET_OTP", otpDraft, null) },
                                        enabled = otpDraft.length == 5,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Set OTP") }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. All 8 Withdraw Bank Toggles
        AdminBox("Withdraw Bank Controls (8 Banks + Swift)") {
            val wb = dashboard.withdrawBanks
            BankToggleRow("bKash", wb.bkashEnabled) { onUpdateWithdrawBanks(wb.copy(bkashEnabled = it)) }
            BankToggleRow("Nagad", wb.nagadEnabled) { onUpdateWithdrawBanks(wb.copy(nagadEnabled = it)) }
            BankToggleRow("Upay", wb.upayEnabled) { onUpdateWithdrawBanks(wb.copy(upayEnabled = it)) }
            BankToggleRow("Redotpay", wb.redotpayEnabled) { onUpdateWithdrawBanks(wb.copy(redotpayEnabled = it)) }
            BankToggleRow("Binance", wb.binanceEnabled) { onUpdateWithdrawBanks(wb.copy(binanceEnabled = it)) }
            BankToggleRow("Wise", wb.wiseEnabled) { onUpdateWithdrawBanks(wb.copy(wiseEnabled = it)) }
            BankToggleRow("Payoneer", wb.payoneerEnabled) { onUpdateWithdrawBanks(wb.copy(payoneerEnabled = it)) }
            BankToggleRow("VISA Card", wb.visaCardEnabled) { onUpdateWithdrawBanks(wb.copy(visaCardEnabled = it)) }
            BankToggleRow("Swift Bank", wb.swiftEnabled) { onUpdateWithdrawBanks(wb.copy(swiftEnabled = it)) }
        }

        // 6. Daily Quiz Builder (12 Questions × 4 Options + Plan Rewards)
        val completedQuizCount = (0 until 12).count { qi ->
            qInputs[qi].isNotBlank() && qOpts[qi].all { it.isNotBlank() }
        }
        AdminBox("Daily Quiz Builder (12 Questions · Basic/Std/Prem Rewards)") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = quizBasicReward,
                    onValueChange = { quizBasicReward = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Basic ৳") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = quizStandardReward,
                    onValueChange = { quizStandardReward = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Std ৳") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = quizPremiumReward,
                    onValueChange = { quizPremiumReward = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Prem ৳") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Ready: $completedQuizCount / 12 questions",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (completedQuizCount == 12) ext.profitGreen else FleearnMagentaBright
                )
                TextButton(
                    onClick = {
                        val todayKey = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
                        val seed = QuizBank.dailyQuestionsForDate(todayKey)
                        qInputs = (0 until 12).map { qi -> qInputs[qi].ifBlank { seed.getOrNull(qi)?.question.orEmpty() } }
                        qOpts = (0 until 12).map { qi ->
                            val cur = qOpts[qi]
                            if (cur.all { it.isNotBlank() }) cur else (seed.getOrNull(qi)?.options ?: listOf("", "", "", ""))
                        }
                        qCorrect = (0 until 12).map { qi ->
                            if (qInputs[qi].isNotBlank()) qCorrect[qi] else (seed.getOrNull(qi)?.correctIndex ?: 0)
                        }
                    }
                ) { Text("Load 12 Templates") }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (0 until 12).forEach { qi ->
                    val isDone = qInputs[qi].isNotBlank() && qOpts[qi].all { it.isNotBlank() }
                    FilterChip(
                        selected = selectedQuizIdx == qi,
                        onClick = { selectedQuizIdx = qi },
                        label = { Text(if (isDone) "Q${qi + 1} ✓" else "Q${qi + 1}") }
                    )
                }
            }
            val qi = selectedQuizIdx.coerceIn(0, 11)
            Text("Question ${qi + 1} of 12", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(
                value = qInputs[qi],
                onValueChange = { v -> qInputs = qInputs.toMutableList().also { it[qi] = v } },
                label = { Text("Question ${qi + 1} Prompt") },
                singleLine = false,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..1).forEach { oi ->
                    OutlinedTextField(
                        value = qOpts[qi][oi],
                        onValueChange = { v ->
                            qOpts = qOpts.toMutableList().also { list ->
                                list[qi] = list[qi].toMutableList().also { opts -> opts[oi] = v }
                            }
                        },
                        label = { Text("Opt ${oi + 1}") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (2..3).forEach { oi ->
                    OutlinedTextField(
                        value = qOpts[qi][oi],
                        onValueChange = { v ->
                            qOpts = qOpts.toMutableList().also { list ->
                                list[qi] = list[qi].toMutableList().also { opts -> opts[oi] = v }
                            }
                        },
                        label = { Text("Opt ${oi + 1}") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Correct:", modifier = Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.labelSmall)
                (0..3).forEach { idx ->
                    FilterChip(
                        selected = qCorrect[qi] == idx,
                        onClick = { qCorrect = qCorrect.toMutableList().also { it[qi] = idx } },
                        label = { Text("${idx + 1}") }
                    )
                }
            }
            Button(
                onClick = {
                    val todayKey = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
                    val basicR = quizBasicReward.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 2.0
                    val stdR = quizStandardReward.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 4.0
                    val premR = quizPremiumReward.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 6.0
                    val list = (0 until 12).map { index ->
                        DailyQuizQuestion(
                            question = qInputs[index].trim(),
                            options = qOpts[index].map { it.trim() },
                            correctIndex = qCorrect[index]
                        )
                    }
                    onSaveDailyQuiz(
                        AdminUpsertDailyQuizRequest(
                            dateKey = todayKey,
                            rewardBdt = stdR,
                            basicRewardBdt = basicR,
                            standardRewardBdt = stdR,
                            premiumRewardBdt = premR,
                            questions = list
                        )
                    )
                },
                enabled = completedQuizCount == 12,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_publish_12_quiz_btn")
            ) { Text("Publish Today's 12-Question Quiz") }
        }

        // 7. Drive Operators CRUD
        AdminBox("Drive Operators (${dashboard.driveOperators.size})") {
            dashboard.driveOperators.forEach { op ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(op.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                    IconButton(onClick = { onDeleteDriveOperator(op.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete Operator", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = opName, onValueChange = { opName = it }, label = { Text("Operator Name") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = { onUpsertDriveOperator(AdminUpsertDriveOperatorRequest(name = opName.trim())); opName = "" }, enabled = opName.isNotBlank(), modifier = Modifier.height(54.dp)) {
                    Text("Add")
                }
            }
        }

        // 8. Top-Up Games CRUD
        AdminBox("Top-Up Games (${dashboard.topUpGames.size})") {
            dashboard.topUpGames.forEach { g ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${g.name} (${g.unitLabel})", modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                    IconButton(onClick = { onDeleteTopUpGame(g.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete Game", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = gameName, onValueChange = { gameName = it }, label = { Text("Game") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = gameUnit, onValueChange = { gameUnit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(0.8f))
                Button(onClick = { onUpsertTopUpGame(AdminUpsertTopUpGameRequest(name = gameName.trim(), unitLabel = gameUnit.trim())); gameName = "" }, enabled = gameName.isNotBlank(), modifier = Modifier.height(54.dp)) {
                    Text("Add")
                }
            }
        }

        // 9. Delete Any Team
        AdminBox("Teams Management (${dashboard.teams.size})") {
            if (dashboard.teams.isEmpty()) {
                Text("No teams created yet.", style = MaterialTheme.typography.bodySmall)
            } else {
                dashboard.teams.forEach { t ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.name, fontWeight = FontWeight.Bold)
                            Text("Leader: ${t.leaderUid} • ${t.memberCount} members", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = { onDeleteTeam(t.id.ifBlank { t.name }) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete Team", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // 10. Roasting Campaign Config & Moderation Queue
        AdminBox("Roasting Campaign & Review Queue (${dashboard.roastingSubmissions.size})") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Campaign Active", fontWeight = FontWeight.SemiBold)
                Switch(
                    checked = roastActive,
                    onCheckedChange = { roastActive = it },
                    modifier = Modifier.testTag("admin_roasting_active_switch")
                )
            }
            OutlinedTextField(
                value = roastTitle,
                onValueChange = { roastTitle = it },
                label = { Text("Campaign Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_roasting_title_input")
            )
            OutlinedTextField(
                value = roastPrompt,
                onValueChange = { roastPrompt = it },
                label = { Text("Prompt / Question") },
                singleLine = false,
                modifier = Modifier.fillMaxWidth().testTag("admin_roasting_prompt_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = roastReward,
                    onValueChange = { roastReward = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Reward (BDT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        roastImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (roastImageUri != null) "Photo Picked" else "Pick Photo")
                }
            }
            OutlinedTextField(
                value = roastImageUrl,
                onValueChange = { roastImageUrl = it },
                label = { Text("Or Photo URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val previewModel: Any? = roastImageUri ?: roastImageUrl.takeIf { it.isNotBlank() }
            if (previewModel != null) {
                AsyncImage(
                    model = previewModel,
                    contentDescription = "Roasting Campaign Image Preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Button(
                onClick = {
                    onSaveRoastingConfig(
                        rConf.campaignId.ifBlank { "rc_default" },
                        roastTitle.trim(),
                        roastPrompt.trim(),
                        roastImageUri,
                        roastImageUrl.trim(),
                        roastActive,
                        roastReward.toDoubleOrNull() ?: 1.0
                    )
                },
                enabled = roastTitle.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_roasting_btn")
            ) {
                Text("Save Roasting Campaign")
            }

            if (dashboard.roastingSubmissions.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    "Submitted Roasts (${dashboard.roastingSubmissions.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = FleearnMagentaBright
                )
                dashboard.roastingSubmissions.forEach { sub ->
                    val expanded = expandedRoastIds[sub.id] == true
                    val isLong = sub.commentText.length > 90
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, ext.glassBorder),
                        modifier = Modifier.fillMaxWidth().testTag("admin_roasting_sub_${sub.id}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${sub.userName.ifBlank { sub.uid }} (${sub.uid}) • ${sub.status}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(sub.commentText))
                                        onCopyToast("Roast comment copied")
                                    }
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Roast", modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = sub.commentText,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = if (expanded) Int.MAX_VALUE else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isLong) {
                                TextButton(
                                    onClick = { expandedRoastIds[sub.id] = !expanded },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Text(if (expanded) "Show less" else "Show more", color = FleearnMagentaBright, fontSize = 12.sp)
                                }
                            }
                            Text(
                                text = "Reward: ${formatMoney(sub.rewardBdt)} • ${sub.dateKey}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (sub.status == "PENDING") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onReviewRoasting(sub.id, "REJECTED") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text("Reject", color = MaterialTheme.colorScheme.error)
                                    }
                                    Button(
                                        onClick = { onReviewRoasting(sub.id, "APPROVED") },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Text("Approve")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewPhoto?.let { (label, photoUrl, fileName) ->
        Dialog(
            onDismissRequest = { previewPhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.94f),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            label,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { previewPhoto = null },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close preview", tint = Color.White)
                        }
                    }

                    AsyncImage(
                        model = photoUrl,
                        contentDescription = label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { previewPhoto = null },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Close", color = Color.White)
                        }
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    downloadingPhotoUrl = photoUrl
                                    val res = downloadKycImageToDevice(context, photoUrl, fileName)
                                    downloadingPhotoUrl = null
                                    onCopyToast(res.getOrElse { "Download failed: ${it.message}" })
                                }
                            },
                            enabled = downloadingPhotoUrl != photoUrl,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            if (downloadingPhotoUrl == photoUrl) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.Download, contentDescription = "Download photo", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBox(title: String, content: @Composable ColumnScope.() -> Unit) {
    val ext = LocalFleearnColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.glassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun BankToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun resolveKycMediaUrl(rawUrl: String): String {
    val clean = rawUrl.trim()
    if (clean.isBlank()) return ""
    return if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
        clean
    } else if (clean.startsWith("/")) {
        "https://250660.fleearnworkspace.workers.dev$clean"
    } else {
        "https://250660.fleearnworkspace.workers.dev/$clean"
    }
}

private suspend fun downloadKycImageToDevice(
    context: Context,
    imageUrl: String,
    fileName: String
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val cleanUrl = resolveKycMediaUrl(imageUrl)
        require(cleanUrl.isNotBlank()) { "Empty image URL" }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 20000
                requestMethod = "GET"
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code")
            }
            val contentType = conn.contentType?.substringBefore(";")?.trim()?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
            val bytes = conn.inputStream.use { it.readBytes() }
            conn.disconnect()

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, contentType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FleearnKYC")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create MediaStore file")
            resolver.openOutputStream(itemUri)?.use { out ->
                out.write(bytes)
            } ?: error("Unable to write image")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(itemUri, values, null, null)
            "Saved $fileName to Pictures/FleearnKYC"
        } else {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
                ?: error("DownloadManager unavailable")
            val req = DownloadManager.Request(Uri.parse(cleanUrl)).apply {
                setTitle(fileName)
                setDescription("Downloading KYC photo")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            dm.enqueue(req)
            "Download started: $fileName"
        }
    }
}

