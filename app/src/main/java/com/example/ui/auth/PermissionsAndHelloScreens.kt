package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.core.localization.AppLanguage
import com.example.core.localization.LocalAppCurrency
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.LocalFleearnStrings
import com.example.ui.admin.GoogleAuthenticatorSetupDialog
import com.example.ui.components.FleearnCompanyFooter
import com.example.ui.components.FleearnDarkInputField
import com.example.ui.components.FleearnLuxuryCard
import com.example.ui.components.FleearnPrimaryButton
import com.example.ui.components.FleearnTrackedLabel
import com.example.ui.components.brandGradientBackground
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.FleearnMagenta
import com.example.ui.theme.FleearnMagentaBright
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFleearnColors
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.PendingTotpLoginState
import com.example.ui.viewmodel.ServerConnectionState

@Composable
fun HelloWelcomeScreen(
    isDarkTheme: Boolean = true,
    serverConnection: ServerConnectionState = ServerConnectionState.Checking,
    onRetryServerCheck: () -> Unit = {},
    onSelectLanguage: (String) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onOpenLogin: () -> Unit,
    onSignUpAsUser: () -> Unit,
    onSignUpAsPublisher: () -> Unit
) {
    val strings = LocalFleearnStrings.current
    val ext = LocalFleearnColors.current
    val currentLanguage = LocalAppLanguage.current
    val currentCurrency = LocalAppCurrency.current

    var showRoleModal by remember { mutableStateOf(false) }
    var showLanguageMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(ext.heroGlow.copy(alpha = 0.65f), MaterialTheme.colorScheme.background),
                    radius = 950f
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: FSD rate pill + language globe + theme toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 0.dp,
                    border = BorderStroke(1.dp, ext.glassBorder)
                ) {
                    Text(
                        text = "${currentCurrency.code}  ·  1 FSD = 130 BDT",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.6.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            tonalElevation = 0.dp,
                            border = BorderStroke(1.dp, ext.glassBorder),
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable { showLanguageMenu = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = "Select Language",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showLanguageMenu,
                            onDismissRequest = { showLanguageMenu = false },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = lang.displayName,
                                            fontWeight = if (lang == currentLanguage) FontWeight.Bold else FontWeight.Normal,
                                            color = if (lang == currentLanguage) FleearnMagentaBright else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        showLanguageMenu = false
                                        onSelectLanguage(lang.code)
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, ext.glassBorder),
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleTheme)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Outlined.WbSunny else Icons.Outlined.DarkMode,
                                contentDescription = "Toggle Theme",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Center Brand Hero
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 24.dp, bottom = 18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    tonalElevation = 0.dp,
                    border = BorderStroke(3.dp, Color(0xFF422735)),
                    modifier = Modifier.size(96.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_fleearn_brand_logo),
                        contentDescription = "Fleearn Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.height(20.dp))

                Text(
                    text = strings.appName,
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = strings.slogan.uppercase(),
                    color = FleearnMagentaBright,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.5.sp
                )

                Spacer(Modifier.height(20.dp))

                Text(
                    text = strings.helloDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 13.5.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }

            // Action Cards: Live Server Pill + Solid Magenta Login + Dark Sign Up + Footer
            Column(modifier = Modifier.fillMaxWidth()) {
                ServerConnectionBanner(
                    serverConnection = serverConnection,
                    onRetry = onRetryServerCheck,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .brandGradientBackground()
                        .clickable(onClick = onOpenLogin)
                        .testTag("hello_login_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Login,
                                contentDescription = "Login",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.loginTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Continue with your Fleearn ID",
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                FleearnLuxuryCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                    onClick = { showRoleModal = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hello_signup_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ext.softAccentBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Sign up",
                                tint = FleearnMagentaBright,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sign up",
                                style = MaterialTheme.typography.titleLarge,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Create a new Fleearn account",
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                FleearnCompanyFooter()
            }
        }
    }

    if (showRoleModal) {
        SignUpRoleModal(
            onDismiss = { showRoleModal = false },
            onSelectUser = {
                showRoleModal = false
                onSignUpAsUser()
            },
            onSelectPublisher = {
                showRoleModal = false
                onSignUpAsPublisher()
            }
        )
    }
}

@Composable
private fun SignUpRoleModal(
    onDismiss: () -> Unit,
    onSelectUser: () -> Unit,
    onSelectPublisher: () -> Unit
) {
    val ext = LocalFleearnColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = if (ext.isDark) Color(0xFF160F13) else MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                border = BorderStroke(1.dp, ext.glassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Sign up as",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Create a new Fleearn account",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(22.dp))

                    // User role card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (ext.isDark) Color(0xFF1B1317) else MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, ext.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onSelectUser)
                            .testTag("signup_role_user_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(FleearnMagenta),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = "User",
                                    tint = Color.White,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "User",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Work, refer and earn daily",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Publisher / Client role card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (ext.isDark) Color(0xFF1B1317) else MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 0.dp,
                        border = BorderStroke(1.dp, ext.glassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onSelectPublisher)
                            .testTag("signup_role_publisher_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (ext.isDark) Color.White else Color(0xFF181115)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WorkOutline,
                                    contentDescription = "Publisher / Client",
                                    tint = if (ext.isDark) Color(0xFF140D11) else Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Publisher / Client",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Post jobs, ads and products",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    isLoading: Boolean,
    errorBanner: String?,
    statusBanner: String?,
    serverConnection: ServerConnectionState = ServerConnectionState.Checking,
    pendingTotpSetup: PendingTotpLoginState? = null,
    maintenancePopupTitle: String? = null,
    onRetryServerCheck: () -> Unit = {},
    onBootstrapSuperAdmin: (pin: String, name: String, email: String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit,
    onLoginSubmit: (uid: String, pin: String, mfaCode: String?) -> Unit,
    onVerifyInitialTotp: (String) -> Unit = {},
    onDismissTotpSetup: () -> Unit = {},
    onDismissMaintenancePopup: () -> Unit = {},
    onResetPin: (uid: String, contactVerification: String, mfaCode: String?, newPin: String) -> Unit,
    onGoToSignUp: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalFleearnStrings.current
    val ext = LocalFleearnColors.current

    var uid by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var mfaCode by remember { mutableStateOf("") }
    var showMfaField by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var showClaimSuperAdminDialog by remember { mutableStateOf(false) }

    LaunchedEffect(errorBanner) {
        if (errorBanner != null && (
                errorBanner.contains("2FA", ignoreCase = true) ||
                    errorBanner.contains("Authenticator", ignoreCase = true)
                )
        ) {
            showMfaField = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(ext.heroGlow.copy(alpha = 0.45f), MaterialTheme.colorScheme.background),
                    radius = 900f
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 6.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.backText,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.backText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "FLEEARN ID ACCESS",
                color = FleearnMagentaBright,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.loginTitle,
                style = MaterialTheme.typography.displayMedium,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.loginSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            errorBanner?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            statusBanner?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = ext.profitGreen, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(14.dp))

            ServerConnectionBanner(
                serverConnection = serverConnection,
                onRetry = onRetryServerCheck,
                modifier = Modifier.fillMaxWidth()
            )

            val showClaimPrompt = serverConnection is ServerConnectionState.LiveReady &&
                !serverConnection.superAdminClaimed
            AnimatedVisibility(visible = showClaimPrompt) {
                FleearnLuxuryCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .border(1.dp, ChampagneGold.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ChampagneGold.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AdminPanelSettings,
                                contentDescription = "First-time Super Admin setup",
                                tint = ChampagneGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "First-Run Super Admin Setup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "UID 2506602591 is unclaimed. Set your 6-digit PIN from here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    FleearnPrimaryButton(
                        text = "Set Super Admin PIN (2506602591)",
                        enabled = !isLoading,
                        onClick = { showClaimSuperAdminDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "claim_super_admin_btn"
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            FleearnLuxuryCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(18.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                FleearnTrackedLabel(strings.uidLabel)
                FleearnDarkInputField(
                    value = uid,
                    onValueChange = { if (it.length <= 10) uid = it.filter(Char::isDigit) },
                    placeholder = "10-digit UID",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 17.sp
                    ),
                    testTag = "login_uid_input"
                )

                Spacer(Modifier.height(16.dp))
                FleearnTrackedLabel(strings.pinLabel)
                FleearnDarkInputField(
                    value = pin,
                    onValueChange = { if (it.length <= 6) pin = it.filter(Char::isDigit) },
                    placeholder = "6-digit PIN",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 17.sp,
                        letterSpacing = 4.sp
                    ),
                    testTag = "login_pin_input"
                )

                if (showMfaField) {
                    Spacer(Modifier.height(16.dp))
                    FleearnTrackedLabel("GOOGLE AUTHENTICATOR (6-DIGIT CODE)")
                    FleearnDarkInputField(
                        value = mfaCode,
                        onValueChange = { if (it.length <= 6) mfaCode = it.filter(Char::isDigit) },
                        placeholder = "6-digit 2FA code",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 17.sp,
                            letterSpacing = 4.sp
                        ),
                        testTag = "login_totp_input"
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { showMfaField = !showMfaField }) {
                        Text(
                            text = if (showMfaField) "Hide 2FA Code" else "Have 2FA enabled?",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    TextButton(
                        onClick = { showForgotDialog = true },
                        modifier = Modifier.testTag("forgot_password_btn")
                    ) {
                        Text(strings.forgotPassword, color = FleearnMagentaBright, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(10.dp))
                FleearnPrimaryButton(
                    text = if (isLoading) "Authenticating..." else strings.loginTitle,
                    enabled = !isLoading && uid.length == 10 && pin.length == 6,
                    onClick = { onLoginSubmit(uid, pin, mfaCode.takeIf { showMfaField && it.isNotBlank() }) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "login_submit_btn"
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = strings.noAccountSignUp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable(onClick = onGoToSignUp)
                    .padding(12.dp)
                    .testTag("login_to_signup_link")
            )
        }
    }

    if (showForgotDialog) {
        ForgotPinDialog(
            onDismiss = { showForgotDialog = false },
            onSubmit = { targetUid, contact, mfa, newPin ->
                showForgotDialog = false
                onResetPin(targetUid, contact, mfa, newPin)
            }
        )
    }

    if (showClaimSuperAdminDialog) {
        ClaimSuperAdminDialog(
            isLoading = isLoading,
            onDismiss = { showClaimSuperAdminDialog = false },
            onSubmit = { chosenPin, ownerName, ownerEmail ->
                showClaimSuperAdminDialog = false
                onBootstrapSuperAdmin(chosenPin, ownerName, ownerEmail)
            }
        )
    }

    pendingTotpSetup?.let { pending ->
        GoogleAuthenticatorSetupDialog(
            setup = pending.setup,
            isLoading = isLoading,
            isInitialLinkMode = true,
            errorBanner = errorBanner,
            onVerifyAndLink = onVerifyInitialTotp,
            onDismiss = onDismissTotpSetup
        )
    }

    maintenancePopupTitle?.let { mTitle ->
        AlertDialog(
            onDismissRequest = onDismissMaintenancePopup,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Build,
                    contentDescription = "Maintenance Mode",
                    tint = FleearnMagentaBright
                )
            },
            title = {
                Text(
                    text = mTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "দয়া করে নির্দিষ্ট সময় পর চেষ্টা করুন",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = onDismissMaintenancePopup,
                    modifier = Modifier.testTag("maintenance_popup_ok_btn")
                ) {
                    Text("ঠিক আছে")
                }
            }
        )
    }
}

@Composable
private fun ServerConnectionBanner(
    serverConnection: ServerConnectionState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalFleearnColors.current
    val (accentColor, icon, title, subtitle) = when (serverConnection) {
        is ServerConnectionState.Checking -> Quadruple(
            FleearnMagentaBright,
            Icons.Outlined.CloudSync,
            "Connecting to server...",
            "Checking server status"
        )
        is ServerConnectionState.LiveReady -> Quadruple(
            ProfitGreen,
            Icons.Outlined.CloudDone,
            if (serverConnection.superAdminClaimed) "App is connected with server" else "App is connected with server · Ready for Admin Setup",
            "Live server connection active"
        )
        is ServerConnectionState.SetupIncomplete -> Quadruple(
            WarningAmber,
            Icons.Outlined.CloudOff,
            "Server connection incomplete",
            serverConnection.reason
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onRetry)
            .testTag("server_status_pill")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (serverConnection is ServerConnectionState.Checking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = accentColor
                )
            } else {
                IconButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("retry_server_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Retry Server Check",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun ClaimSuperAdminDialog(
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (pin: String, name: String, email: String) -> Unit
) {
    var name by remember { mutableStateOf("Primary Super Admin") }
    var email by remember { mutableStateOf("hello.fleearn@yahoo.com") }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }

    val pinMismatch = confirmPin.isNotEmpty() && pin != confirmPin
    val isValid = pin.length == 6 && pin == confirmPin && name.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Set Super Admin PIN",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Primary UID: 2506602591\nAfter saving your PIN, Google Authenticator linking will open automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Admin Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Admin Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6) pin = it.filter(Char::isDigit) },
                    label = { Text("New 6-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claim_admin_pin_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6) confirmPin = it.filter(Char::isDigit) },
                    label = { Text("Confirm 6-Digit PIN") },
                    isError = pinMismatch,
                    supportingText = if (pinMismatch) {
                        { Text("PINs do not match") }
                    } else null,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("claim_admin_confirm_pin_input")
                )
            }
        },
        confirmButton = {
            FleearnPrimaryButton(
                text = if (isLoading) "Saving..." else "Create & Link 2FA",
                enabled = isValid && !isLoading,
                onClick = { onSubmit(pin, name.trim(), email.trim()) },
                testTag = "claim_admin_submit_btn"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ForgotPinDialog(
    onDismiss: () -> Unit,
    onSubmit: (uid: String, contactVerification: String, mfaCode: String?, newPin: String) -> Unit
) {
    var targetUid by remember { mutableStateOf("") }
    var contactVerification by remember { mutableStateOf("") }
    var mfaCode by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset PIN", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = targetUid,
                    onValueChange = { if (it.length <= 10) targetUid = it.filter(Char::isDigit) },
                    label = { Text("10-Digit UID") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactVerification,
                    onValueChange = { contactVerification = it },
                    label = { Text("Registered Mobile or Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mfaCode,
                    onValueChange = { if (it.length <= 6) mfaCode = it.filter(Char::isDigit) },
                    label = { Text("2FA Code (if enabled)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6) newPin = it.filter(Char::isDigit) },
                    label = { Text("New 6-Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val valid = targetUid.length == 10 && contactVerification.isNotBlank() && newPin.length == 6
            FleearnPrimaryButton(
                text = "Reset PIN",
                enabled = valid,
                onClick = {
                    onSubmit(
                        targetUid,
                        contactVerification.trim(),
                        mfaCode.takeIf { it.isNotBlank() },
                        newPin
                    )
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
