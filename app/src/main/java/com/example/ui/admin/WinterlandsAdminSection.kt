package com.example.ui.admin

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.core.localization.formatMoney
import com.example.data.remote.*
import com.example.domain.logic.QuizBank
import com.example.domain.model.*
import com.example.ui.theme.FleearnMagentaBright
import com.example.ui.theme.LocalFleearnColors
import java.util.Locale

@Composable
fun WinterlandsAdminControlsCard(
    dashboard: AdminDashboardResponse,
    adminSmsSyncEnabled: Boolean,
    onToggleAdminSmsSync: (Boolean) -> Unit,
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
        val ok = grants[Manifest.permission.RECEIVE_SMS] == true || grants[Manifest.permission.READ_SMS] == true
        onToggleAdminSmsSync(ok)
    }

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

    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {

        // 1. Admin-Device-Only Automatic Payment SMS Sync
        AdminBox("Admin-Only Auto Payment SMS Reader") {
            Text(
                "Only this Admin device reads bKash (16247), Nagad (16167), Rocket (16216), Upay (16268), and Cellfin SMS logs to verify deposits automatically. Regular user devices never request SMS permissions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Sms, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Collect Payment SMS on This Device", fontWeight = FontWeight.SemiBold)
                }
                Switch(
                    checked = adminSmsSyncEnabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            val hasReceive = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
                            if (hasReceive) {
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
            Text("Recent Ingested SMS Logs (${dashboard.smsPaymentLogs.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            dashboard.smsPaymentLogs.take(5).forEach { log ->
                Text(
                    "• ${log.provider} | ${log.trxId} | ৳${String.format(Locale.US, "%.2f", log.amountBdt)} | ${if (log.consumed) "USED (${log.matchedUid})" else "READY"}",
                    style = MaterialTheme.typography.labelSmall
                )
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
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, ext.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${k.userName} (${k.uid}) • ${k.status}", fontWeight = FontWeight.Bold)
                            Text("Doc: ${k.docType}", style = MaterialTheme.typography.labelSmall)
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
                            if (k.status != "VERIFIED") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = otpDraft,
                                        onValueChange = { otpDrafts[k.id] = it.filter { ch -> ch.isDigit() }.take(5) },
                                        label = { Text("5-digit OTP") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = { onReviewKyc(k.id, "SET_OTP", otpDraft, null) },
                                        enabled = otpDraft.length == 5,
                                        modifier = Modifier.height(50.dp)
                                    ) { Text("Set OTP") }
                                }
                                TextButton(onClick = { onReviewKyc(k.id, "REJECT", null, "Document unclear") }) {
                                    Text("Reject KYC", color = MaterialTheme.colorScheme.error)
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
