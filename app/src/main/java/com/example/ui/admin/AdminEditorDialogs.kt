package com.example.ui.admin

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.core.crypto.TotpManager
import com.example.core.localization.formatMoney
import com.example.data.remote.*
import com.example.domain.logic.AdminFunction
import com.example.domain.logic.FleearnDomainEngine
import com.example.domain.model.*
import com.example.ui.components.FleearnPinCapableDialog
import com.example.ui.components.FleearnPinInputField
import com.example.ui.components.FleearnPrimaryButton
import com.example.ui.theme.FleearnMagentaBright
import com.example.ui.theme.LocalFleearnColors
import com.example.ui.theme.LocalFleearnFontFamily
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun TotpQrCodeCanvas(
    otpAuthUri: String,
    modifier: Modifier = Modifier
) {
    val matrix = remember(otpAuthUri) {
        runCatching { TotpManager.generateQrMatrix(otpAuthUri, size = 48) }.getOrNull()
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, LocalFleearnColors.current.glassBorder),
        modifier = modifier.size(196.dp)
    ) {
        if (matrix.isNullOrEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text("QR Unavailable", color = Color.Black, style = MaterialTheme.typography.bodySmall)
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                val rows = matrix.size
                val cols = matrix.first().size
                val cellW = size.width / cols
                val cellH = size.height / rows
                for (y in 0 until rows) {
                    val row = matrix[y]
                    for (x in 0 until cols) {
                        if (row[x]) {
                            drawRect(
                                color = Color.Black,
                                topLeft = Offset(x * cellW, y * cellH),
                                size = Size(cellW + 0.5f, cellH + 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleAuthenticatorSetupDialog(
    setup: TotpSetupPayload,
    isLoading: Boolean,
    isInitialLinkMode: Boolean,
    errorBanner: String?,
    onVerifyAndLink: ((String) -> Unit)? = null,
    onRotateSecret: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ext = LocalFleearnColors.current
    var code by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }
    var remainingSecs by remember { mutableIntStateOf(TotpManager.remainingSecondsInStep()) }

    LaunchedEffect(Unit) {
        while (true) {
            remainingSecs = TotpManager.remainingSecondsInStep()
            delay(1000L)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Security, contentDescription = null, tint = FleearnMagentaBright)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isInitialLinkMode) "Link Google Authenticator" else "Google Authenticator 2FA",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Scan this QR code or enter the Base32 setup key inside Google Authenticator for UID ${setup.uid} (${setup.roleLabel}).",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TotpQrCodeCanvas(otpAuthUri = setup.otpAuthUri)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, ext.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "MANUAL SETUP KEY (BASE32)",
                            style = MaterialTheme.typography.labelSmall,
                            color = FleearnMagentaBright
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = setup.secretBase32,
                            fontFamily = LocalFleearnFontFamily.current,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(setup.secretBase32))
                                    copiedNotice = true
                                },
                                modifier = Modifier.weight(1f).testTag("totp_copy_key_btn")
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (copiedNotice) "Copied" else "Copy Key", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, setup.otpAuthUri.toUri())
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("totp_open_app_btn")
                            ) {
                                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open App", fontSize = 12.sp)
                            }
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { remainingSecs / 30f },
                    color = FleearnMagentaBright,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Code rotates in ${remainingSecs}s (30s RFC 6238 window)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                errorBanner?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                if (isInitialLinkMode || onRotateSecret != null) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { if (it.length <= 6) code = it.filter(Char::isDigit) },
                        label = { Text(if (isInitialLinkMode) "Enter 6-Digit Authenticator Code" else "Current 6-Digit Code (to Rotate)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("totp_verify_code_input")
                    )
                }
            }
        },
        confirmButton = {
            if (isInitialLinkMode && onVerifyAndLink != null) {
                FleearnPrimaryButton(
                    text = if (isLoading) "Verifying..." else "Verify & Enter Console",
                    enabled = !isLoading && code.length == 6,
                    onClick = { onVerifyAndLink(code) },
                    testTag = "totp_verify_link_btn"
                )
            } else if (onRotateSecret != null) {
                FleearnPrimaryButton(
                    text = "Rotate Key",
                    enabled = !isLoading && code.length == 6,
                    onClick = {
                        val c = code
                        code = ""
                        onRotateSecret(c)
                    },
                    testTag = "totp_rotate_btn"
                )
            } else {
                FleearnPrimaryButton(text = "Done", onClick = onDismiss)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isInitialLinkMode) "Cancel" else "Close")
            }
        }
    )
}

@Composable
fun UserFullEditDialog(
    user: UserProfile,
    actorRole: UserRole = UserRole.MODERATOR,
    locationHistory: List<UserLocationHistoryItem> = emptyList(),
    isLoadingLocationHistory: Boolean = false,
    onRefreshLocationHistory: () -> Unit = {},
    onDismiss: () -> Unit,
    onRenewPlan: ((String) -> Unit)? = null,
    onSave: (AdminEditUserFullRequest) -> Unit
) {
    val context = LocalContext.current
    val canManagePin = actorRole == UserRole.ADMIN || actorRole == UserRole.SUPER_ADMIN
    var name by remember { mutableStateOf(user.name) }
    var mobile by remember { mutableStateOf(user.mobile) }
    var email by remember { mutableStateOf(user.email) }
    var address by remember { mutableStateOf(user.address) }
    var country by remember { mutableStateOf(user.country) }
    var selectedPlan by remember { mutableStateOf(user.activePlan) }
    var badge by remember { mutableStateOf(user.hasBlueVerifyBadge) }
    var selectedStatus by remember { mutableStateOf(user.accountStatus) }
    var newPin by remember { mutableStateOf("") }
    var isPinKeypadActive by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("Admin full profile update") }

    FleearnPinCapableDialog(
        onDismissRequest = onDismiss,
        pinKeyboardVisible = canManagePin && isPinKeypadActive,
        onDismissPinKeyboard = { isPinKeypadActive = false },
        onPinDigit = { digit -> if (newPin.length < 6) newPin += digit },
        onPinDelete = { if (newPin.isNotEmpty()) newPin = newPin.dropLast(1) },
        onPinNext = { isPinKeypadActive = false },
        title = { Text("Edit User (${user.uid})", fontWeight = FontWeight.Bold) },
        confirmButton = {
            FleearnPrimaryButton(
                text = "Save User",
                enabled = name.isNotBlank() && reason.isNotBlank() && (!canManagePin || newPin.isEmpty() || newPin.length == 6),
                onClick = {
                    onSave(
                        AdminEditUserFullRequest(
                            targetUid = user.uid,
                            name = name,
                            mobile = mobile,
                            email = email,
                            address = address,
                            country = country,
                            planTier = selectedPlan.name,
                            hasBlueVerifyBadge = badge,
                            accountStatus = selectedStatus.name,
                            reason = reason,
                            mfaCode = "",
                            newPin = newPin.takeIf { canManagePin && it.length == 6 }
                        )
                    )
                },
                testTag = "admin_save_user_btn"
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        if (canManagePin) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, LocalFleearnColors.current.glassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Current PIN: ${user.adminVisiblePin ?: "---"}",
                        fontFamily = LocalFleearnFontFamily.current,
                        fontWeight = FontWeight.Bold,
                        color = FleearnMagentaBright
                    )
                    Text(
                        text = "Visible only to Admin & Super Admin",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FleearnPinInputField(
                value = newPin,
                placeholder = "6-digit PIN (Optional)",
                label = "Set New 6-Digit PIN (Optional)",
                isActive = isPinKeypadActive,
                onActivate = { isPinKeypadActive = true },
                outlinedStyle = true,
                testTag = "admin_user_new_pin_input"
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, LocalFleearnColors.current.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = FleearnMagentaBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("Live GPS Location", fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                }
                if (user.latitude != null && user.longitude != null) {
                    val coords = String.format(java.util.Locale.US, "%.5f, %.5f", user.latitude, user.longitude)
                    Text(
                        text = user.locationAddress?.takeIf { it.isNotBlank() } ?: coords,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Coords: $coords" + (user.locationUpdatedAtIso?.takeIf { it.isNotBlank() }?.let { " • Updated: ${it.take(19).replace("T", " ")}" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            runCatching {
                                val uri = "geo:${user.latitude},${user.longitude}?q=${user.latitude},${user.longitude}(${android.net.Uri.encode(user.name)})".toUri()
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text("Open in Maps", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        text = "Location not shared yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Old & Activity Locations (${locationHistory.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = onRefreshLocationHistory,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text("Refresh")
                    }
                }
                when {
                    isLoadingLocationHistory -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("Loading location history...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    locationHistory.isEmpty() -> {
                        Text(
                            text = "No past location history recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        locationHistory.take(15).forEach { item ->
                            LocationHistoryRowCard(
                                item = item,
                                userName = user.name
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Full Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) isPinKeypadActive = false }
        )
        OutlinedTextField(
            value = mobile,
            onValueChange = { mobile = it.filter(Char::isDigit) },
            label = { Text("Mobile") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) isPinKeypadActive = false }
        )
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) isPinKeypadActive = false }
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Address") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) isPinKeypadActive = false }
        )
        OutlinedTextField(
            value = country,
            onValueChange = { country = it },
            label = { Text("Country") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) isPinKeypadActive = false }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (user.planExpired) "Membership Plan (Expired)" else "Membership Plan (${user.planDaysRemaining}d)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            if (onRenewPlan != null && selectedPlan != PlanTier.NONE) {
                TextButton(onClick = { onRenewPlan(selectedPlan.name) }) {
                    Text("Renew +30d", color = FleearnMagentaBright, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PlanTier.entries.forEach { tier ->
                FilterChip(
                    selected = selectedPlan == tier,
                    onClick = { selectedPlan = tier },
                    label = { Text(tier.displayName) }
                )
            }
        }

        Text("Account Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AccountStatus.entries.forEach { st ->
                FilterChip(
                    selected = selectedStatus == st,
                    onClick = { selectedStatus = st },
                    label = { Text(st.name) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Blue Verify Badge")
            Switch(checked = badge, onCheckedChange = { badge = it })
        }

        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("Audit Reason") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) isPinKeypadActive = false }
        )
    }
}

private val MODERATOR_PERMISSION_GROUPS: List<Pair<String, List<Pair<AdminFunction, String>>>> = listOf(
    "User & Balance Control" to listOf(
        AdminFunction.VIEW_USERS to "View Users",
        AdminFunction.EDIT_USER_PROFILE to "Edit Profiles & Badges",
        AdminFunction.CHANGE_UID to "Edit User UID",
        AdminFunction.CHANGE_BALANCE to "Adjust User Balance",
        AdminFunction.CHANGE_MEMBERSHIP_PLAN to "Change Plan Tier",
        AdminFunction.BAN_ACCOUNT to "Ban / Suspend Users",
        AdminFunction.UNBAN_ACCOUNT to "Unban Users",
        AdminFunction.DELETE_ACCOUNT to "Delete Accounts"
    ),
    "Marketplace & Content CMS" to listOf(
        AdminFunction.APPROVE_MICRO_JOBS to "Approve Micro Jobs",
        AdminFunction.REJECT_MICRO_JOBS to "Reject Micro Jobs",
        AdminFunction.EDIT_CONTENT_MARKETPLACE to "Create / Edit / Delete Jobs, Banners & Products",
        AdminFunction.MANAGE_ADVERTISEMENTS to "Manage & Edit Ads",
        AdminFunction.APPROVE_PRODUCTS to "Approve Resell Products",
        AdminFunction.MANAGE_NOTICES to "Publish & Delete Notices",
        AdminFunction.MANAGE_FEED to "Manage Feed Posts",
        AdminFunction.MANAGE_AUDIO to "Manage BGM & Caller Tunes",
        AdminFunction.CREATE_SMM to "Create & Manage SMM"
    ),
    "Finance, Services & Settings" to listOf(
        AdminFunction.MANAGE_WITHDRAWALS to "Approve / Reject Withdrawals",
        AdminFunction.PROCESS_RECHARGE to "Process Recharges & TopUps",
        AdminFunction.EDIT_SERVICES_AND_RATES to "Edit Drive Offers, TopUps & SMM",
        AdminFunction.MANAGE_APP_SETTINGS to "Edit Company Info & App Rates",
        AdminFunction.MANAGE_WITHDRAW_BANKS to "Toggle Withdraw Banks",
        AdminFunction.MANAGE_APP_UPDATES to "Manage App Update Popup",
        AdminFunction.MANAGE_COMPANY_PROFIT_SETTINGS to "View Company Profit"
    ),
    "Tickets, Reports & Audit" to listOf(
        AdminFunction.VIEW_SUPPORT_TICKETS to "View Support Tickets",
        AdminFunction.REPLY_SUPPORT_TICKETS to "Reply & Resolve Tickets",
        AdminFunction.VIEW_REPORTS to "View Abuse Reports",
        AdminFunction.RESOLVE_REPORTS to "Resolve Reports",
        AdminFunction.PERMANENTLY_BAN_REPORTED_USERS to "Ban Reported Users",
        AdminFunction.VIEW_LIMITED_AUDIT_LOGS to "View Recent Audit Logs",
        AdminFunction.VIEW_FULL_AUDIT_LOGS to "View Full Audit Logs"
    )
)

@Composable
fun ModeratorEditorDialog(
    existingStaff: UserProfile?,
    onDismiss: () -> Unit,
    onCreateStaff: (name: String, mobile: String, email: String, pin: String, permissions: List<AdminFunction>, requireTotp: Boolean, mfaCode: String) -> Unit,
    onUpdatePermissions: (targetUid: String, permissions: List<AdminFunction>, requireTotp: Boolean, resetPin: String?, mfaCode: String) -> Unit
) {
    val isCreate = existingStaff == null
    var name by remember { mutableStateOf(existingStaff?.name.orEmpty()) }
    var mobile by remember { mutableStateOf(existingStaff?.mobile.orEmpty()) }
    var email by remember { mutableStateOf(existingStaff?.email.orEmpty()) }
    var pin by remember { mutableStateOf("") }
    var isPinKeypadActive by remember { mutableStateOf(false) }
    var requireTotp by remember { mutableStateOf(existingStaff?.mfaEnabled ?: false) }
    val selected = remember {
        mutableStateListOf<AdminFunction>().apply {
            if (existingStaff != null) addAll(existingStaff.grantedPermissions)
            else {
                add(AdminFunction.VIEW_USERS)
                add(AdminFunction.VIEW_SUPPORT_TICKETS)
                add(AdminFunction.REPLY_SUPPORT_TICKETS)
            }
        }
    }

    FleearnPinCapableDialog(
        onDismissRequest = onDismiss,
        pinKeyboardVisible = isPinKeypadActive,
        onDismissPinKeyboard = { isPinKeypadActive = false },
        onPinDigit = { digit -> if (pin.length < 6) pin += digit },
        onPinDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
        onPinNext = { isPinKeypadActive = false },
        title = {
            Text(
                if (isCreate) "Create Moderator Account" else "Permissions: ${existingStaff?.name} (${existingStaff?.uid})",
                fontWeight = FontWeight.Bold
            )
        },
        confirmButton = {
            val valid = if (isCreate) {
                name.isNotBlank() && mobile.length >= 6 && email.contains("@") && pin.length == 6
            } else {
                pin.isEmpty() || pin.length == 6
            }
            FleearnPrimaryButton(
                text = if (isCreate) "Create Moderator" else "Save Permissions",
                enabled = valid,
                onClick = {
                    if (isCreate) {
                        onCreateStaff(name.trim(), mobile.trim(), email.trim(), pin, selected.toList(), requireTotp, "")
                    } else {
                        val staffUid = existingStaff?.uid ?: return@FleearnPrimaryButton
                        onUpdatePermissions(staffUid, selected.toList(), requireTotp, pin.takeIf { it.length == 6 }, "")
                    }
                },
                testTag = "save_moderator_btn"
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    ) {
        if (isCreate) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Moderator Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) isPinKeypadActive = false }
            )
            OutlinedTextField(
                value = mobile,
                onValueChange = { mobile = it.filter(Char::isDigit) },
                label = { Text("Mobile") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) isPinKeypadActive = false }
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) isPinKeypadActive = false }
            )
            FleearnPinInputField(
                value = pin,
                placeholder = "Enter 6-digit login PIN",
                label = "6-Digit Login PIN",
                isActive = isPinKeypadActive,
                onActivate = { isPinKeypadActive = true },
                outlinedStyle = true,
                testTag = "moderator_pin_input"
            )
        } else {
            FleearnPinInputField(
                value = pin,
                placeholder = "6-digit PIN (Optional)",
                label = "Reset 6-Digit PIN (Optional)",
                isActive = isPinKeypadActive,
                onActivate = { isPinKeypadActive = true },
                outlinedStyle = true,
                testTag = "moderator_pin_input"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Require Google Authenticator 2FA", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Switch(checked = requireTotp, onCheckedChange = { requireTotp = it })
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                selected.clear()
                selected.addAll(MODERATOR_PERMISSION_GROUPS.flatMap { g -> g.second.map { it.first } })
            }) { Text("Select All", fontSize = 12.sp) }
            OutlinedButton(onClick = { selected.clear() }) { Text("Clear", fontSize = 12.sp) }
        }

        MODERATOR_PERMISSION_GROUPS.forEach { (groupTitle, items) ->
            Text(groupTitle, style = MaterialTheme.typography.labelLarge, color = FleearnMagentaBright, fontWeight = FontWeight.Bold)
            items.forEach { (fn, label) ->
                val checked = fn in selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            if (checked) selected.remove(fn) else selected.add(fn)
                        }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = {
                        if (it) { if (fn !in selected) selected.add(fn) } else selected.remove(fn)
                    })
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun JobEditorDialog(
    initial: MicroJob?,
    onDismiss: () -> Unit,
    onSave: (AdminUpsertJobRequest) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var categoryName by remember { mutableStateOf(initial?.categoryName ?: "Social Tasks") }
    var price by remember { mutableStateOf(initial?.pricePerSlotBdt?.toString() ?: "15") }
    var slots by remember { mutableStateOf(initial?.totalSlots?.toString() ?: "50") }
    var regionType by remember { mutableStateOf(initial?.regionType ?: "LOCAL") }
    var status by remember { mutableStateOf(initial?.status ?: "APPROVED") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Micro Job" else "Edit Micro Job") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Job Title") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Instructions") })
                OutlinedTextField(value = categoryName, onValueChange = { categoryName = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Reward / Slot (BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = slots, onValueChange = { slots = it.filter(Char::isDigit) }, label = { Text("Total Slots") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LOCAL", "INTERNATIONAL").forEach { reg ->
                        FilterChip(selected = regionType == reg, onClick = { regionType = reg }, label = { Text(reg) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("APPROVED", "PENDING", "REJECTED").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            val p = price.toDoubleOrNull() ?: 0.0
            val s = slots.toIntOrNull() ?: 0
            FleearnPrimaryButton("Save Job", enabled = title.isNotBlank() && p > 0 && s > 0, onClick = {
                onSave(
                    AdminUpsertJobRequest(
                        id = initial?.id,
                        title = title,
                        description = description,
                        categoryId = categoryName.lowercase().replace(" ", "_"),
                        categoryName = categoryName,
                        proofFields = initial?.proofFields.orEmpty(),
                        pricePerSlotBdt = p,
                        totalSlots = s,
                        remainingSlots = initial?.remainingSlots ?: s,
                        status = status,
                        regionType = regionType
                    )
                )
            })
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun BannerEditorDialog(
    initial: BannerItem?,
    onDismiss: () -> Unit,
    onSave: (AdminUpsertBannerRequest) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "https://www.fleearn.site/assets/hero.jpg") }
    var targetUrl by remember { mutableStateOf(initial?.targetUrl ?: "https://www.fleearn.site") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Home Banner" else "Edit Home Banner") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Banner Title") }, singleLine = true)
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("Image URL") }, singleLine = true)
                OutlinedTextField(value = targetUrl, onValueChange = { targetUrl = it }, label = { Text("Target URL (Optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            FleearnPrimaryButton("Save Banner", enabled = title.isNotBlank() && imageUrl.isNotBlank(), onClick = {
                onSave(AdminUpsertBannerRequest(initial?.id, title, imageUrl, targetUrl))
            })
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdEditorDialog(
    initial: AdBannerItem?,
    onDismiss: () -> Unit,
    onSave: (AdminUpsertAdRequest) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var mediaUrl by remember { mutableStateOf(initial?.mediaUrl ?: "https://www.fleearn.site/assets/ad.jpg") }
    var targetUrl by remember { mutableStateOf(initial?.targetUrl.orEmpty()) }
    var days by remember { mutableStateOf((initial?.durationDays ?: 30).toString()) }
    var status by remember { mutableStateOf(initial?.status ?: "ACTIVE") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Sponsored Ad" else "Edit Sponsored Ad") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Ad Title") }, singleLine = true)
                OutlinedTextField(value = mediaUrl, onValueChange = { mediaUrl = it }, label = { Text("Media URL") }, singleLine = true)
                OutlinedTextField(value = targetUrl, onValueChange = { targetUrl = it }, label = { Text("Target URL (Optional)") }, singleLine = true)
                OutlinedTextField(value = days, onValueChange = { days = it.filter(Char::isDigit) }, label = { Text("Duration (Days)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ACTIVE", "PENDING", "REJECTED").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            FleearnPrimaryButton("Save Ad", enabled = title.isNotBlank() && mediaUrl.isNotBlank(), onClick = {
                onSave(
                    AdminUpsertAdRequest(
                        id = initial?.id,
                        title = title,
                        mediaUrl = mediaUrl,
                        isVideo = false,
                        durationDays = days.toIntOrNull() ?: 30,
                        status = status,
                        targetUrl = targetUrl.trim().takeIf { it.isNotEmpty() }
                    )
                )
            })
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ProductEditorDialog(
    initial: ResellProduct?,
    onDismiss: () -> Unit,
    onSave: (AdminUpsertProductRequest) -> Unit
) {
    var code by remember { mutableStateOf(initial?.productCode ?: "FL-${(100..999).random()}") }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Electronics") }
    var adminPrice by remember { mutableStateOf(initial?.adminPriceBdt?.toString() ?: "500") }
    var resellPrice by remember { mutableStateOf(initial?.resellPriceBdt?.toString() ?: "700") }
    var stock by remember { mutableStateOf(initial?.stockSlots?.toString() ?: "20") }
    var regionType by remember { mutableStateOf(initial?.regionType ?: "LOCAL") }
    var status by remember { mutableStateOf(initial?.status ?: "APPROVED") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Resell Product" else "Edit Product") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Product Code") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = adminPrice, onValueChange = { adminPrice = it }, label = { Text("Admin Price (BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = resellPrice, onValueChange = { resellPrice = it }, label = { Text("Resell Price (BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = stock, onValueChange = { stock = it.filter(Char::isDigit) }, label = { Text("Stock Slots") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LOCAL", "INTERNATIONAL").forEach { reg ->
                        FilterChip(selected = regionType == reg, onClick = { regionType = reg }, label = { Text(reg) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("APPROVED", "PENDING", "REJECTED").forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                    }
                }
            }
        },
        confirmButton = {
            val ap = adminPrice.toDoubleOrNull() ?: 0.0
            val rp = resellPrice.toDoubleOrNull() ?: 0.0
            FleearnPrimaryButton("Save Product", enabled = title.isNotBlank() && ap > 0 && rp >= ap, onClick = {
                onSave(
                    AdminUpsertProductRequest(
                        id = initial?.id,
                        productCode = code,
                        title = title,
                        description = description,
                        category = category,
                        variants = initial?.variants.orEmpty(),
                        adminPriceBdt = ap,
                        resellPriceBdt = rp,
                        stockSlots = stock.toIntOrNull() ?: 10,
                        regionType = regionType,
                        status = status
                    )
                )
            })
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun NoticeEditorDialog(
    initial: NoticeItem?,
    onDismiss: () -> Unit,
    onSave: (AdminUpsertNoticeRequest) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var body by remember { mutableStateOf(initial?.bodyText.orEmpty()) }
    var attachmentUrl by remember { mutableStateOf(initial?.attachmentUrl.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Publish Notice" else "Edit Notice") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Notice Title") }, singleLine = true)
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Notice Message") })
                OutlinedTextField(value = attachmentUrl, onValueChange = { attachmentUrl = it }, label = { Text("Link / Attachment URL (Optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            FleearnPrimaryButton("Publish Notice", enabled = title.isNotBlank() && body.isNotBlank(), onClick = {
                onSave(AdminUpsertNoticeRequest(initial?.id, title, body, attachmentUrl.takeIf { it.isNotBlank() }, "TEXT"))
            })
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DriveOfferEditorDialog(
    initial: DriveOffer?,
    onDismiss: () -> Unit,
    onSave: (AdminUpsertDriveOfferRequest) -> Unit
) {
    var operator by remember { mutableStateOf(initial?.operatorName ?: "Grameenphone") }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var dataGb by remember { mutableStateOf(initial?.dataGb ?: "10 GB") }
    var mins by remember { mutableStateOf(initial?.voiceMinutes ?: "100 Min") }
    var days by remember { mutableStateOf((initial?.validityDays ?: 30).toString()) }
    var price by remember { mutableStateOf((initial?.priceBdt ?: 299.0).toString()) }
    var profit by remember { mutableStateOf((initial?.commissionProfitBdt ?: 15.0).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Drive Offer" else "Edit Drive Offer") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = operator, onValueChange = { operator = it }, label = { Text("Operator") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Title") }, singleLine = true)
                OutlinedTextField(value = dataGb, onValueChange = { dataGb = it }, label = { Text("Data Pack") }, singleLine = true)
                OutlinedTextField(value = mins, onValueChange = { mins = it }, label = { Text("Minutes") }, singleLine = true)
                OutlinedTextField(value = days, onValueChange = { days = it.filter(Char::isDigit) }, label = { Text("Validity Days") }, singleLine = true)
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Price (BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = profit, onValueChange = { profit = it }, label = { Text("Commission (BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
        },
        confirmButton = {
            FleearnPrimaryButton("Save Offer", enabled = title.isNotBlank() && (price.toDoubleOrNull() ?: 0.0) > 0, onClick = {
                onSave(AdminUpsertDriveOfferRequest(initial?.id, operator, title, dataGb, mins, days.toIntOrNull() ?: 30, price.toDouble(), profit.toDoubleOrNull() ?: 0.0))
            })
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun TopUpPackageEditorDialog(
    initial: TopUpPackage?,
    onDismiss: () -> Unit,
    onSave: (AdminUpsertTopUpPackageRequest) -> Unit
) {
    var game by remember { mutableStateOf(initial?.gameName ?: "Free Fire") }
    var label by remember { mutableStateOf(initial?.diamondsLabel ?: "115 Diamonds") }
    var price by remember { mutableStateOf((initial?.priceBdt ?: 95.0).toString()) }
    var cashback by remember { mutableStateOf((initial?.cashbackBdt ?: 5.0).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Game TopUp" else "Edit Game TopUp") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = game, onValueChange = { game = it }, label = { Text("Game Name") }, singleLine = true)
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Package Label") }, singleLine = true)
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Price (BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = cashback, onValueChange = { cashback = it }, label = { Text("Cashback (BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
        },
        confirmButton = {
            FleearnPrimaryButton("Save Package", enabled = game.isNotBlank() && label.isNotBlank() && (price.toDoubleOrNull() ?: 0.0) > 0, onClick = {
                onSave(AdminUpsertTopUpPackageRequest(initial?.id, game, label, price.toDouble(), cashback.toDoubleOrNull() ?: 0.0))
            })
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SmmPlatformEditorDialog(
    initial: SmmPlatform?,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        name: String,
        instructions: String,
        rewardPriceBdt: Double,
        videoUri: Uri?,
        existingVideoUrl: String?,
        credentialFields: List<String>,
        totalSlots: Int,
        emails: List<String>
    ) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var instructions by remember { mutableStateOf(initial?.instructions.orEmpty()) }
    var reward by remember { mutableStateOf((initial?.rewardPriceBdt ?: 10.0).toString()) }
    var totalSlotsText by remember { mutableStateOf((initial?.totalSlots?.takeIf { it > 0 } ?: 10).toString()) }
    var existingVideoUrl by remember { mutableStateOf(initial?.tutorialVideoUrl.orEmpty()) }
    var pickedVideoUri by remember { mutableStateOf<Uri?>(null) }
    val boxTitles = remember {
        mutableStateListOf<String>().apply {
            val seed = initial?.credentialFields?.takeIf { it.isNotEmpty() } ?: listOf("UID", "PIN")
            addAll(seed)
        }
    }
    var newBoxTitle by remember { mutableStateOf("") }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedVideoUri = uri
    }

    val slotsVal = totalSlotsText.toIntOrNull() ?: 0
    val rewardVal = reward.toDoubleOrNull() ?: 0.0
    val placementFee = if (initial == null) FleearnDomainEngine.SMM_PLACEMENT_FEE_BDT else 0.0
    val escrowPreview = slotsVal * rewardVal
    val totalDeductPreview = escrowPreview + placementFee

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create SMM" else "Edit SMM", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("SMM Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("smm_editor_title_input")
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth().testTag("smm_editor_desc_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reward,
                        onValueChange = { reward = it },
                        label = { Text("Reward (BDT/FSD)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("smm_editor_reward_input")
                    )
                    OutlinedTextField(
                        value = totalSlotsText,
                        onValueChange = { totalSlotsText = it.filter(Char::isDigit) },
                        label = { Text("Total Slots") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("smm_editor_slots_input")
                    )
                }

                Text(
                    text = if (initial == null) {
                        "Wallet Deduction: ${formatMoney(totalDeductPreview)} " +
                            "($slotsVal slots × ${formatMoney(rewardVal)} + ${formatMoney(placementFee)} placement fee)"
                    } else {
                        "Slot Budget: ${formatMoney(escrowPreview)} ($slotsVal slots × ${formatMoney(rewardVal)})"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalFleearnColors.current.warningAmber
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Tutorial Video (Optional)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (pickedVideoUri != null) "Video Selected ✓" else "Upload Video")
                    }
                    if (pickedVideoUri != null || existingVideoUrl.isNotBlank()) {
                        TextButton(onClick = { pickedVideoUri = null; existingVideoUrl = "" }) {
                            Text("Clear", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                OutlinedTextField(
                    value = existingVideoUrl,
                    onValueChange = { existingVideoUrl = it },
                    label = { Text("Or Tutorial Video URL (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    "User Credential Boxes",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                    color = FleearnMagentaBright
                )
                boxTitles.forEachIndexed { idx, boxTitle ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = boxTitle,
                            onValueChange = { boxTitles[idx] = it },
                            label = { Text("Box ${idx + 1} Title") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (boxTitles.size > 1) {
                            IconButton(onClick = { boxTitles.removeAt(idx) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Remove box", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newBoxTitle,
                        onValueChange = { newBoxTitle = it },
                        label = { Text("New Box Title (e.g. UID, PIN)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("smm_editor_new_box_input")
                    )
                    OutlinedButton(
                        onClick = {
                            val clean = newBoxTitle.trim()
                            if (clean.isNotEmpty()) {
                                boxTitles.add(clean)
                                newBoxTitle = ""
                            }
                        },
                        modifier = Modifier.testTag("smm_editor_create_box_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create Box")
                    }
                }
            }
        },
        confirmButton = {
            val finalBoxes = boxTitles.map { it.trim() }.filter { it.isNotEmpty() }
            FleearnPrimaryButton(
                "Save SMM",
                enabled = name.isNotBlank() && rewardVal > 0 && slotsVal > 0 && finalBoxes.isNotEmpty(),
                onClick = {
                    onSave(
                        initial?.id,
                        name.trim(),
                        instructions.trim(),
                        rewardVal,
                        pickedVideoUri,
                        existingVideoUrl.trim().takeIf { it.isNotEmpty() },
                        finalBoxes,
                        slotsVal,
                        emptyList()
                    )
                },
                testTag = "smm_editor_save_btn"
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SmmSubmissionsDialog(
    submissions: List<SmmSubmission>,
    actor: UserProfile,
    onDismiss: () -> Unit,
    onReview: (id: String, status: String) -> Unit,
    onUpdateCode: (submissionId: String, code: String) -> Unit = { _, _ -> }
) {
    val clipboard = LocalClipboardManager.current
    val ext = LocalFleearnColors.current
    var searchQuery by remember { mutableStateOf("") }
    var copiedLabel by remember { mutableStateOf<String?>(null) }
    val codeInputs = remember { mutableStateMapOf<String, String>() }

    val filtered = remember(submissions, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) submissions else submissions.filter { sub ->
            sub.moderatorCode.lowercase().contains(q) ||
            sub.userUid.lowercase().contains(q) ||
            sub.userName.lowercase().contains(q) ||
            sub.platformName.lowercase().contains(q) ||
            sub.entries.any { it.label.lowercase().contains(q) || it.value.lowercase().contains(q) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("SMM Submissions", fontWeight = FontWeight.Bold)
                Text(
                    "Your Wallet Balance: ${formatMoney(actor.balanceBdt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = FleearnMagentaBright
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search by code, UID, name, entry...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                copiedLabel?.let { msg ->
                    Text(msg, color = ext.profitGreen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                if (filtered.isEmpty()) {
                    Text("No matching SMM submissions found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    filtered.forEach { sub ->
                        val codeVal = codeInputs[sub.id] ?: sub.moderatorCode
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ext.glassBorder),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(sub.platformName, fontWeight = FontWeight.Bold)
                                    Text(
                                        sub.status,
                                        fontWeight = FontWeight.Bold,
                                        color = when (sub.status) {
                                            "APPROVED" -> ext.profitGreen
                                            "REJECTED" -> MaterialTheme.colorScheme.error
                                            else -> FleearnMagentaBright
                                        }
                                    )
                                }
                                Text(
                                    "User: ${sub.userName} (${sub.userUid}) · Reward: ${formatMoney(sub.rewardPriceBdt)}" +
                                        if (sub.moderatorCode.isNotBlank()) " · Code: #${sub.moderatorCode}" else "",
                                    fontFamily = LocalFleearnFontFamily.current,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                sub.entries.forEach { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${entry.label}: ${entry.value}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(entry.value))
                                                copiedLabel = "Copied ${entry.label}!"
                                            }
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy ${entry.label}", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = codeVal,
                                        onValueChange = { codeInputs[sub.id] = it },
                                        label = { Text("Code #") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = { onUpdateCode(sub.id, codeVal) },
                                        modifier = Modifier.height(52.dp)
                                    ) {
                                        Text("Save Code", fontSize = 12.sp)
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = {
                                        val combined = sub.entries.joinToString("\n") { "${it.label}: ${it.value}" }
                                        clipboard.setText(AnnotatedString(combined))
                                        copiedLabel = "Copied all entries for ${sub.userName}!"
                                    }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy All Entries", fontSize = 12.sp)
                                    }
                                }

                                if (sub.status == "PENDING") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FleearnPrimaryButton(
                                            text = "Approve",
                                            onClick = { onReview(sub.id, "APPROVED") },
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = { onReview(sub.id, "REJECTED") },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("Reject", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FleearnPrimaryButton("Close", onClick = onDismiss)
        }
    )
}

@Composable
fun PromoCodeEditorDialog(
    initial: PromoCodeItem?,
    onDismiss: () -> Unit,
    onSave: (AdminUpsertPromoRequest) -> Unit
) {
    var code by remember { mutableStateOf(initial?.code.orEmpty()) }
    var discount by remember { mutableStateOf((initial?.discountBdt ?: 50.0).toString()) }
    var promoType by remember {
        mutableStateOf(initial?.promoType?.takeIf { it == "LIMITED" } ?: "PERMANENT")
    }
    var maxUsesText by remember {
        mutableStateOf((initial?.maxUses?.takeIf { it > 0 } ?: 10).toString())
    }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Promo Code" else "Edit Promo Code", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' } },
                    label = { Text("Promo Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("promo_editor_code_input")
                )
                OutlinedTextField(
                    value = discount,
                    onValueChange = { discount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Discount Amount (BDT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("promo_editor_discount_input")
                )
                Text("Promo Mode", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = promoType == "PERMANENT",
                        onClick = { promoType = "PERMANENT" },
                        label = { Text("Permanent (Unlimited)") },
                        modifier = Modifier.weight(1f).testTag("promo_mode_permanent_chip")
                    )
                    FilterChip(
                        selected = promoType == "LIMITED",
                        onClick = { promoType = "LIMITED" },
                        label = { Text("Limited Uses") },
                        modifier = Modifier.weight(1f).testTag("promo_mode_limited_chip")
                    )
                }
                if (promoType == "LIMITED") {
                    OutlinedTextField(
                        value = maxUsesText,
                        onValueChange = { maxUsesText = it.filter(Char::isDigit) },
                        label = { Text("Max Allowed Claims / Uses") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("promo_editor_max_uses_input")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Promo Active")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            val discVal = discount.toDoubleOrNull() ?: 0.0
            val maxUsesVal = if (promoType == "LIMITED") (maxUsesText.toIntOrNull() ?: 0) else 0
            FleearnPrimaryButton(
                "Save Promo",
                enabled = code.isNotBlank() && discVal > 0.0 && (promoType == "PERMANENT" || maxUsesVal > 0),
                onClick = {
                    onSave(
                        AdminUpsertPromoRequest(
                            id = initial?.id,
                            code = code.trim().uppercase(),
                            discountBdt = discVal,
                            promoType = promoType,
                            maxUses = maxUsesVal,
                            active = active
                        )
                    )
                },
                testTag = "promo_editor_save_btn"
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CategoryEditorDialog(
    onDismiss: () -> Unit,
    onSave: (targetType: String, name: String) -> Unit
) {
    var targetType by remember { mutableStateOf("JOB") }
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Marketplace Category", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = targetType == "JOB", onClick = { targetType = "JOB" }, label = { Text("Micro Job Category") })
                    FilterChip(selected = targetType == "PRODUCT", onClick = { targetType = "PRODUCT" }, label = { Text("Reselling Product Category") })
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("category_editor_name_input")
                )
            }
        },
        confirmButton = {
            FleearnPrimaryButton(
                "Add Category",
                enabled = name.isNotBlank(),
                onClick = { onSave(targetType, name.trim()) },
                testTag = "category_editor_save_btn"
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DiscoverGroupEditorDialog(
    initial: DiscoverGroup?,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        name: String,
        description: String,
        avatarUri: Uri?,
        existingAvatarUrl: String?,
        allowedPlans: List<String>,
        allowMemberMessages: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var existingAvatarUrl by remember { mutableStateOf(initial?.avatarUrl.orEmpty()) }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var allowMemberMessages by remember { mutableStateOf(initial?.allowMemberMessages ?: true) }
    val selectedPlans = remember {
        mutableStateListOf<String>().apply {
            val seed = initial?.allowedPlans?.takeIf { it.isNotEmpty() } ?: listOf("PREMIUM")
            addAll(seed)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedAvatarUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Discover Group" else "Edit Group (#${initial.code5})", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("group_editor_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Text(if (pickedAvatarUri != null) "Group Avatar Selected ✓" else "Upload Group Avatar (Optional)")
                }
                OutlinedTextField(
                    value = existingAvatarUrl,
                    onValueChange = { existingAvatarUrl = it },
                    label = { Text("Or Avatar Image URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Allowed Membership Plans", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PREMIUM", "STANDARD", "BASIC", "NONE").forEach { plan ->
                        val active = plan in selectedPlans
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active && selectedPlans.size > 1) selectedPlans.remove(plan)
                                else if (!active) selectedPlans.add(plan)
                            },
                            label = { Text(plan) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow Members to Send Messages")
                    Switch(checked = allowMemberMessages, onCheckedChange = { allowMemberMessages = it })
                }
            }
        },
        confirmButton = {
            FleearnPrimaryButton(
                "Save Group",
                enabled = name.isNotBlank() && selectedPlans.isNotEmpty(),
                onClick = {
                    onSave(
                        initial?.id,
                        name.trim(),
                        description.trim(),
                        pickedAvatarUri,
                        existingAvatarUrl.trim().takeIf { it.isNotEmpty() },
                        selectedPlans.toList(),
                        allowMemberMessages
                    )
                },
                testTag = "group_editor_save_btn"
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun FeedPostEditorDialog(
    initial: FeedPost?,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        title: String,
        body: String,
        mediaType: String,
        mediaUri: Uri?,
        existingUrl: String?
    ) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var body by remember { mutableStateOf(initial?.body.orEmpty()) }
    var mediaType by remember { mutableStateOf(initial?.mediaType?.uppercase() ?: "TEXT") }
    var existingUrl by remember { mutableStateOf(initial?.mediaUrl.orEmpty()) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Publish Feed Post" else "Edit Feed Post", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Post Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("feed_editor_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Post Body / Caption") },
                    modifier = Modifier.fillMaxWidth().testTag("feed_editor_body_input")
                )
                Text("Post Type", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("TEXT", "PHOTO", "VIDEO").forEach { type ->
                        FilterChip(
                            selected = mediaType == type,
                            onClick = {
                                mediaType = type
                                if (type == "TEXT") {
                                    pickedUri = null
                                }
                            },
                            label = { Text(type) }
                        )
                    }
                }
                if (mediaType != "TEXT") {
                    OutlinedButton(
                        onClick = {
                            val visualType = if (mediaType == "VIDEO") {
                                ActivityResultContracts.PickVisualMedia.VideoOnly
                            } else {
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            }
                            mediaPicker.launch(PickVisualMediaRequest(visualType))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            if (mediaType == "VIDEO") Icons.Outlined.VideoLibrary else Icons.Outlined.Image,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (pickedUri != null) "Media Selected ✓" else "Upload $mediaType")
                    }
                    OutlinedTextField(
                        value = existingUrl,
                        onValueChange = { existingUrl = it },
                        label = { Text("Or Media URL (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            FleearnPrimaryButton(
                text = "Save Post",
                enabled = title.isNotBlank() && (mediaType == "TEXT" || pickedUri != null || existingUrl.isNotBlank()),
                onClick = {
                    onSave(
                        initial?.id,
                        title.trim(),
                        body.trim(),
                        mediaType,
                        pickedUri,
                        existingUrl.trim().takeIf { it.isNotEmpty() }
                    )
                },
                testTag = "feed_editor_save_btn"
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AudioTrackEditorDialog(
    initial: AudioTrackItem?,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        title: String,
        category: String,
        audioUri: Uri?,
        existingUrl: String?
    ) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category?.uppercase() ?: "BOTH") }
    var existingUrl by remember { mutableStateOf(initial?.audioUrl.orEmpty()) }
    var pickedAudioUri by remember { mutableStateOf<Uri?>(null) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickedAudioUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Upload Audio Track" else "Edit Audio Track", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Track Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("audio_editor_title_input")
                )
                Text("Audio Usage Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("BGM", "CALLER_TUNE", "BOTH").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = {
                                Text(
                                    when (cat) {
                                        "BGM" -> "BGM Only"
                                        "CALLER_TUNE" -> "Caller Tune"
                                        else -> "Both"
                                    }
                                )
                            }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth().testTag("audio_editor_pick_btn")
                ) {
                    Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedAudioUri != null) "Audio File Selected ✓" else "Pick Audio File (MP3 / M4A)")
                }
                OutlinedTextField(
                    value = existingUrl,
                    onValueChange = { existingUrl = it },
                    label = { Text("Or Audio URL (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FleearnPrimaryButton(
                text = "Save Track",
                enabled = title.isNotBlank() && (pickedAudioUri != null || existingUrl.isNotBlank()),
                onClick = {
                    onSave(
                        initial?.id,
                        title.trim(),
                        category,
                        pickedAudioUri,
                        existingUrl.trim().takeIf { it.isNotEmpty() }
                    )
                },
                testTag = "audio_editor_save_btn"
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun LocationHistoryRowCard(
    item: UserLocationHistoryItem,
    userName: String
) {
    val context = LocalContext.current
    val ext = LocalFleearnColors.current
    val coords = String.format(Locale.US, "%.5f, %.5f", item.latitude, item.longitude)
    val eventUpper = item.eventType.uppercase(Locale.US)
    val badgeColor = when (eventUpper) {
        "SIGNUP" -> ext.goldAccent
        "LOGIN" -> FleearnMagentaBright
        else -> ext.profitGreen
    }
    val timeLabel = item.createdAtIso.takeIf { it.isNotBlank() }?.take(19)?.replace("T", " ")
        ?: if (item.createdAtMs > 0L) {
            java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(java.util.Date(item.createdAtMs))
        } else {
            ""
        }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.glassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = eventUpper,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (timeLabel.isNotBlank()) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = item.locationAddress.ifBlank { coords },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = coords,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = {
                    runCatching {
                        val uri = "geo:${item.latitude},${item.longitude}?q=${item.latitude},${item.longitude}(${Uri.encode("$userName [$eventUpper]")})".toUri()
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }
                },
                modifier = Modifier.testTag("loc_history_map_${item.id}")
            ) {
                Text("Map")
            }
        }
    }
}

@Composable
fun UserLocationHistoryDialog(
    user: UserProfile,
    history: List<UserLocationHistoryItem>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalFleearnColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.MyLocation,
                contentDescription = "Location Activity History",
                tint = FleearnMagentaBright
            )
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${user.name} (${user.role.name})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "UID: ${user.uid} • Live & Activity Locations",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("admin_loc_history_refresh_btn")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Location History")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ext.profitGreen.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, ext.profitGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "CURRENT LIVE LOCATION",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ext.profitGreen
                        )
                        if (user.latitude != null && user.longitude != null) {
                            val coords = String.format(Locale.US, "%.5f, %.5f", user.latitude, user.longitude)
                            Text(
                                text = user.locationAddress?.takeIf { it.isNotBlank() } ?: coords,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Coords: $coords" + (user.locationUpdatedAtIso?.takeIf { it.isNotBlank() }?.let { " • ${it.take(19).replace("T", " ")}" } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    runCatching {
                                        val uri = "geo:${user.latitude},${user.longitude}?q=${user.latitude},${user.longitude}(${Uri.encode("${user.name} Live")})".toUri()
                                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Text("Open Live Map", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text(
                                text = "No live location captured yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = "Old, Login, Signup & Activity History (${history.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                when {
                    isLoading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Loading history...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    history.isEmpty() -> {
                        Text(
                            text = "No activity location logs stored yet for this account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(history, key = { it.id.ifBlank { "${it.createdAtMs}_${it.latitude}_${it.longitude}" } }) { item ->
                                LocationHistoryRowCard(
                                    item = item,
                                    userName = user.name
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            FleearnPrimaryButton(
                text = "Close",
                onClick = onDismiss,
                testTag = "admin_loc_history_close_btn"
            )
        }
    )
}


