package com.example.ui.user

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.localization.LocalAppCurrency
import com.example.core.localization.formatMoney
import com.example.domain.model.VerifiedWelcomeInfo
import com.example.ui.components.FleearnPrimaryButton
import com.example.ui.theme.FleearnMagentaBright
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFleearnColors
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun VerifiedWelcomeScreen(
    info: VerifiedWelcomeInfo,
    onContinue: () -> Unit
) {
    val ext = LocalFleearnColors.current
    val currency = LocalAppCurrency.current

    Dialog(
        onDismissRequest = onContinue,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onContinue)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(ext.heroGlow.copy(alpha = 0.85f), MaterialTheme.colorScheme.background),
                        radius = 1050f
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, FleearnMagentaBright.copy(alpha = 0.55f)),
                tonalElevation = 0.dp,
                shadowElevation = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(ext.profitGreen.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Plan Activated Checkmark",
                                tint = ext.profitGreen,
                                modifier = Modifier.size(64.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.5.dp, FleearnMagentaBright),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Verified,
                                    contentDescription = "Verified Badge",
                                    tint = FleearnMagentaBright,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ext.softAccentBg,
                        border = BorderStroke(1.dp, FleearnMagentaBright.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = FleearnMagentaBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "MEMBERSHIP ACTIVATED · PLAN RECEIPT",
                                color = FleearnMagentaBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "Congratulations!",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = "Your ${info.planName} membership is now active for 30 days. Here is your official plan activation receipt.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(20.dp))

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, ext.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WelcomeDetailRow(label = "Member Name", value = info.userName)
                            WelcomeDetailRow(label = "Account UID", value = info.uid, mono = true)
                            WelcomeDetailRow(label = "Activated Plan", value = info.planName, highlight = true)
                            if (info.planPriceBdt > 0.0) {
                                WelcomeDetailRow(label = "Plan Price", value = formatMoney(info.planPriceBdt, currency))
                            }
                            if (info.discountBdt > 0.0) {
                                WelcomeDetailRow(label = "Promo Discount", value = "-${formatMoney(info.discountBdt, currency)}")
                            }
                            if (info.netPaidBdt > 0.0) {
                                WelcomeDetailRow(label = "Net Paid", value = formatMoney(info.netPaidBdt, currency), highlight = true)
                            }
                            WelcomeDetailRow(label = "Activated On", value = info.purchasedAtFormatted)
                            WelcomeDetailRow(
                                label = "Expires On (30 Days)",
                                value = info.expiresAtFormatted.ifBlank { "30 days from activation" }
                            )
                            WelcomeDetailRow(label = "Status", value = "Active · 30-Day Cycle")
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    FleearnPrimaryButton(
                        text = "Continue to Fleearn",
                        onClick = onContinue,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "verified_welcome_continue_btn"
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeDetailRow(
    label: String,
    value: String,
    mono: Boolean = false,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontFamily = if (mono) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
            fontWeight = FontWeight.Bold,
            color = if (highlight) FleearnMagentaBright else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        )
    }
}
