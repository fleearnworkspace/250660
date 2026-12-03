package com.example.ui.user

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.localization.LocalAppCurrency
import com.example.core.localization.LocalFleearnStrings
import com.example.core.localization.formatMoney
import com.example.domain.logic.DailyQuizState
import com.example.domain.logic.FleearnDomainEngine
import com.example.domain.logic.QuizBank
import com.example.domain.logic.QuizQuestion
import com.example.domain.model.PlanTier
import com.example.domain.model.UserProfile
import com.example.ui.components.FleearnLuxuryCard
import com.example.ui.components.FleearnPrimaryButton
import com.example.ui.theme.FleearnMagenta
import com.example.ui.theme.FleearnMagentaBright
import com.example.ui.theme.LocalFleearnColors
import com.example.ui.theme.LocalFleearnFontFamily
import kotlinx.coroutines.delay

@Composable
fun QuizJobScreen(
    profile: UserProfile?,
    questions: List<QuizQuestion>,
    quizState: DailyQuizState,
    isLoading: Boolean,
    onBack: () -> Unit,
    onSelectAnswer: (Int) -> Unit,
    onTimeout: () -> Unit = {}
) {
    val strings = LocalFleearnStrings.current
    val currency = LocalAppCurrency.current
    val ext = LocalFleearnColors.current
    val context = LocalContext.current

    // Prevent screenshots / screen recording while inside Quiz screen
    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    val canPerformWork = FleearnDomainEngine.canPerformWork(profile)
    val activePlan = profile?.activePlan ?: PlanTier.NONE
    val cooldownMs = FleearnDomainEngine.quizCooldownMsForPlan(activePlan, profile?.planExpired == true)
    val cooldownHours = when (activePlan) {
        PlanTier.PREMIUM -> 8
        PlanTier.STANDARD -> 12
        else -> 24
    }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(quizState.lastAttemptAtMs, quizState.lockedWrong, quizState.rewardClaimed) {
        while (quizState.lockedWrong || quizState.rewardClaimed) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val remainingCooldownMs = if (quizState.lastAttemptAtMs > 0L && (quizState.lockedWrong || quizState.rewardClaimed)) {
        (cooldownMs - (nowMs - quizState.lastAttemptAtMs)).coerceAtLeast(0L)
    } else 0L
    val remHours = (remainingCooldownMs / 3_600_000L).toInt()
    val remMinutes = ((remainingCooldownMs % 3_600_000L) / 60_000L).toInt()

    var selectedOption by remember(quizState.answeredCount, quizState.dateKey, quizState.lastAttemptAtMs) {
        mutableIntStateOf(-1)
    }

    val currentQuestion = questions.getOrNull(quizState.answeredCount)
    val isActiveQuestion = canPerformWork &&
        !quizState.lockedWrong &&
        !quizState.rewardClaimed &&
        quizState.answeredCount < QuizBank.DAILY_QUESTION_LIMIT &&
        currentQuestion != null

    var remainingSec by remember(quizState.answeredCount, quizState.dateKey, isActiveQuestion) {
        mutableIntStateOf(20)
    }

    LaunchedEffect(quizState.answeredCount, quizState.dateKey, isActiveQuestion) {
        if (!isActiveQuestion) return@LaunchedEffect
        remainingSec = 20
        while (remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        onTimeout()
    }

    SubScreenScaffold(
        title = strings.quizJobTitle,
        subtitle = "5 questions · 20s/question · Cooldown ${cooldownHours}h (${activePlan.displayName})",
        onBack = onBack
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 118.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!canPerformWork) {
                FleearnLuxuryCard(
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth().testTag("quiz_plan_required_card")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Plan Required",
                            tint = FleearnMagentaBright,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "প্ল্যান অ্যাক্টিভেশন প্রয়োজন",
                            fontFamily = LocalFleearnFontFamily.current,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "প্ল্যান না কিনলে বা মেয়াদ শেষ হলে কোনো কাজ বা কুইজ খেলা যাবে না। Settings -> Plan থেকে একটি প্ল্যান অ্যাক্টিভ করুন।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        FleearnPrimaryButton(
                            text = "ফিরে যান",
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                return@Column
            }

            FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Progress: ${quizState.correctCount} / ${QuizBank.DAILY_QUESTION_LIMIT}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "প্রতিটি প্রশ্নের জন্য ২০ সেকেন্ড সময়। ৫/৫ সঠিক হলে ৫০ পয়সা। কুলডাউন: বেসিক ২৪ ঘণ্টা, স্ট্যান্ডার্ড ১২ ঘণ্টা, প্রিমিয়াম ৮ ঘণ্টা।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ext.softAccentBg
                    ) {
                        Text(
                            text = "+${formatMoney(QuizBank.DAILY_REWARD_BDT, currency)}",
                            color = FleearnMagentaBright,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (quizState.correctCount.toFloat() / QuizBank.DAILY_QUESTION_LIMIT.toFloat()).coerceIn(0f, 1f) },
                    color = if (quizState.lockedWrong) MaterialTheme.colorScheme.error else FleearnMagenta,
                    trackColor = ext.softAccentBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )
            }

            when {
                quizState.lockedWrong -> {
                    FleearnLuxuryCard(
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_locked_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Quiz Locked",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Quiz Session Locked",
                                fontFamily = LocalFleearnFontFamily.current,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (remainingCooldownMs > 0L) {
                                    "ভুল উত্তর বা ২০ সেকেন্ড সময় শেষ হওয়ায় কুইজ লক হয়েছে। পরের সেশন খুলতে বাকি: ${remHours}ঘ ${remMinutes}মি (${cooldownHours}h cooldown)।"
                                } else {
                                    "ভুল উত্তর বা সময় শেষ হওয়ায় এই সেশনের কুইজ লক হয়েছে।"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = onBack,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Back to Home")
                            }
                        }
                    }
                }

                quizState.answeredCount >= QuizBank.DAILY_QUESTION_LIMIT || quizState.rewardClaimed -> {
                    FleearnLuxuryCard(
                        borderColor = ext.profitGreen.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_completed_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(ext.profitGreen.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.EmojiEvents,
                                    contentDescription = "Quiz Completed",
                                    tint = ext.profitGreen,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "5 / 5 Correct! Reward Credited",
                                fontFamily = LocalFleearnFontFamily.current,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = ext.profitGreen
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "আপনি ৫০ পয়সা (${formatMoney(QuizBank.DAILY_REWARD_BDT, currency)}) জিতেছেন! পরের কুইজ সেশন আনলক হতে বাকি: ${remHours}ঘ ${remMinutes}মি (${cooldownHours}h cooldown)।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))
                            FleearnPrimaryButton(
                                text = "Back to Home",
                                onClick = onBack,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                currentQuestion != null -> {
                    FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "QUESTION ${quizState.answeredCount + 1} OF ${QuizBank.DAILY_QUESTION_LIMIT}",
                                color = FleearnMagentaBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (remainingSec <= 5) MaterialTheme.colorScheme.error.copy(alpha = 0.2f) else ext.softAccentBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (remainingSec <= 5) MaterialTheme.colorScheme.error else FleearnMagenta
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Timer,
                                            contentDescription = "Countdown Timer",
                                            tint = if (remainingSec <= 5) MaterialTheme.colorScheme.error else FleearnMagentaBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${remainingSec}s",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (remainingSec <= 5) MaterialTheme.colorScheme.error else FleearnMagentaBright,
                                            modifier = Modifier.testTag("quiz_timer_text")
                                        )
                                    }
                                }
                                AssistChip(
                                    onClick = {},
                                    label = { Text(currentQuestion.category, fontSize = 11.sp) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (remainingSec / 20f).coerceIn(0f, 1f) },
                            color = if (remainingSec <= 5) MaterialTheme.colorScheme.error else FleearnMagentaBright,
                            trackColor = ext.softAccentBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = currentQuestion.question,
                            fontFamily = LocalFleearnFontFamily.current,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 24.sp
                        )
                        Spacer(Modifier.height(14.dp))

                        currentQuestion.options.forEachIndexed { idx, optText ->
                            val isSelected = selectedOption == idx
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) ext.softAccentBg else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) FleearnMagenta else ext.glassBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !isLoading) { selectedOption = idx }
                                    .testTag("quiz_option_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val letter = ('A' + idx).toString()
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) FleearnMagenta else Color.White.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = letter,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = optText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "Selected option",
                                            tint = FleearnMagentaBright,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        FleearnPrimaryButton(
                            text = if (isLoading) "Checking..." else "Submit Answer",
                            enabled = !isLoading && selectedOption >= 0,
                            onClick = {
                                val chosen = selectedOption
                                if (chosen >= 0) {
                                    selectedOption = -1
                                    onSelectAnswer(chosen)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "quiz_submit_answer_btn"
                        )
                    }
                }
            }
        }
    }
}
