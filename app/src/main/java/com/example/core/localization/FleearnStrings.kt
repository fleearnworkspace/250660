package com.example.core.localization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean = false) {
    ENGLISH("en", "English"),
    BANGLA("bn", "বাংলা (Bangla)"),
    CHINESE("zh", "中文 (Chinese)"),
    ARABIC("ar", "العربية (Arabic)", isRtl = true),
    SPANISH("es", "Español (Spanish)"),
    ITALIAN("it", "Italiano (Italian)"),
    BANGLISH("bn-Latn", "Banglish"),
    HINDI("hi", "हिन्दी (Hindi)");

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class AppCurrency(val code: String, val symbol: String) {
    FSD("FSD", "FSD"),
    USD("USD", "$"),
    BDT("BDT", "৳");

    companion object {
        fun fromCode(code: String): AppCurrency = entries.firstOrNull { it.code == code } ?: FSD
    }
}

fun convertAmountFromBdt(amountBdt: Double, currency: AppCurrency): Double = when (currency) {
    AppCurrency.FSD -> amountBdt / 130.0
    AppCurrency.USD -> amountBdt / 130.0
    AppCurrency.BDT -> amountBdt
}

fun formatAmountNumber(amount: Double): String {
    val rounded = kotlin.math.round(amount * 100.0) / 100.0
    return if (kotlin.math.abs(rounded % 1.0) < 0.0001) {
        String.format(Locale.US, "%,.0f", rounded)
    } else {
        String.format(Locale.US, "%,.2f", rounded)
    }
}

fun formatMoney(amountBdt: Double, currency: AppCurrency = AppCurrency.FSD): String {
    val converted = convertAmountFromBdt(amountBdt, currency)
    return when (currency) {
        AppCurrency.USD -> "$${formatAmountNumber(converted)} USD"
        AppCurrency.BDT -> "৳${formatAmountNumber(converted)} BDT"
        AppCurrency.FSD -> "${formatAmountNumber(converted)} FSD"
    }
}


@Immutable
data class FleearnStrings(
    val appName: String,
    val slogan: String,
    val versionTag: String,
    val helloDescription: String,
    val loginTitle: String,
    val loginSubtitle: String,
    val signUpTitle: String,
    val signUpSubtitle: String,
    val uidLabel: String,
    val pinLabel: String,
    val forgotPassword: String,
    val noAccountSignUp: String,
    val continueText: String,
    val backText: String,
    val submitText: String,
    val cancelText: String,
    val confirmText: String,
    val navSetting: String,
    val navJob: String,
    val navHome: String,
    val navReselling: String,
    val navDiscover: String,
    val navCreate: String,
    val navDashboard: String,
    val navExplore: String,
    val balanceLabel: String,
    val totalWithdrawnLabel: String,
    val loginStreakLabel: String,
    val accountAgeLabel: String,
    val activateIdBanner: String,
    val depositTitle: String,
    val withdrawTitle: String,
    val sendMoneyTitle: String,
    val mobileRechargeTitle: String,
    val subscriptionTitle: String,
    val topUpTitle: String,
    val serviceUnavailable: String,
    val targetBonusTitle: String,
    val referralTitle: String,
    val courseTitle: String,
    val postJobTitle: String,
    val noticeTitle: String,
    val leaderboardTitle: String,
    val teamTitle: String,
    val typingJobTitle: String,
    val adsViewTitle: String,
    val smmTitle: String,
    val quizJobTitle: String,
    val dailyActivityLabel: String,
    val searchProductCodeHint: String,
    val favoritesLabel: String,
    val trackOrdersLabel: String,
    val orderNowLabel: String,
    val learnMoreLabel: String,
    val searchUidHint: String,
    val chatsTab: String,
    val callsTab: String,
    val settingsTab: String,
    val storiesLabel: String,
    val planTitle: String,
    val myPlanTab: String,
    val discoverPlanTab: String,
    val supportTitle: String,
    val reportTitle: String,
    val feedbackTitle: String,
    val transactionHistoryTitle: String,
    val accessibilityTitle: String,
    val themeLabel: String,
    val languageLabel: String,
    val currencyLabel: String,
    val darkLabel: String,
    val lightLabel: String,
    val logoutLabel: String,
    val deleteAccountLabel: String,
    val adminPanelTitle: String,
    val superAdminPanelTitle: String,
    val permissionsHeader: String,
    val permissionsSubtitle: String,
    val allowAllPermissions: String
)

private val EnglishStrings = FleearnStrings(
    appName = "Fleearn",
    slogan = "Earn Your Way",
    versionTag = "Fleearn Social",
    helloDescription = "Fleearn is a trusted and secure online earning platform where you can easily earn money daily from the comfort of your home. With a 100% safe payment system and reliable support, turn your free time into extra income with complete peace of mind!",
    loginTitle = "Login",
    loginSubtitle = "Access your account with 10-digit UID & 6-digit PIN",
    signUpTitle = "Sign Up",
    signUpSubtitle = "Join as a User or Publisher / Client",
    uidLabel = "10-Digit UID",
    pinLabel = "6-Digit PIN",
    forgotPassword = "Forgot Password?",
    noAccountSignUp = "Don't have an account? Sign Up",
    continueText = "Continue",
    backText = "Back",
    submitText = "Submit",
    cancelText = "Cancel",
    confirmText = "Confirm",
    navSetting = "Settings",
    navJob = "Job",
    navHome = "HOME",
    navReselling = "Reselling",
    navDiscover = "Discover",
    navCreate = "Create",
    navDashboard = "Dashboard",
    navExplore = "Explore",
    balanceLabel = "Balance",
    totalWithdrawnLabel = "Total Withdrawn",
    loginStreakLabel = "Login Streak",
    accountAgeLabel = "Account Age",
    activateIdBanner = "Activate Your ID to Continue",
    depositTitle = "Deposit",
    withdrawTitle = "Withdraw",
    sendMoneyTitle = "Send Money",
    mobileRechargeTitle = "Mobile Recharge",
    subscriptionTitle = "Subscription",
    topUpTitle = "TopUp",
    serviceUnavailable = "This service is currently closed.",
    targetBonusTitle = "Target & Bonus",
    referralTitle = "Referral",
    courseTitle = "Feed",
    postJobTitle = "Post job",
    noticeTitle = "Notice",
    leaderboardTitle = "Leaderboard",
    teamTitle = "Team",
    typingJobTitle = "Typing job",
    adsViewTitle = "Ads view",
    smmTitle = "SMM",
    quizJobTitle = "Quiz job",
    dailyActivityLabel = "Daily activity",
    searchProductCodeHint = "Search product code",
    favoritesLabel = "Favorites",
    trackOrdersLabel = "Track",
    orderNowLabel = "Order Now",
    learnMoreLabel = "Learn More",
    searchUidHint = "Search any UID",
    chatsTab = "Chat",
    callsTab = "Call",
    settingsTab = "Settings",
    storiesLabel = "Story",
    planTitle = "Plan",
    myPlanTab = "My Plan",
    discoverPlanTab = "Discover Plan",
    supportTitle = "Support",
    reportTitle = "Report",
    feedbackTitle = "Feedback",
    transactionHistoryTitle = "Transaction history",
    accessibilityTitle = "Accessibility",
    themeLabel = "Theme",
    languageLabel = "Language",
    currencyLabel = "Currency",
    darkLabel = "Dark",
    lightLabel = "Light",
    logoutLabel = "Log out session",
    deleteAccountLabel = "Delete account",
    adminPanelTitle = "Admin Operations Panel",
    superAdminPanelTitle = "Super Admin Authority Console",
    permissionsHeader = "Permissions Required",
    permissionsSubtitle = "Please allow Notifications, Gallery, Camera, Location, Contacts, and Microphone for full Fleearn security, uploads, and encrypted calls.",
    allowAllPermissions = "Grant All Permissions & Continue"
)

private val BanglaStrings = EnglishStrings.copy(
    slogan = "আপনার পথেই আয় করুন",
    loginTitle = "লগইন",
    loginSubtitle = "১০ ডিজিটের ইউআইডি ও ৬ ডিজিটের পিন দিয়ে লগইন করুন",
    signUpTitle = "সাইন আপ",
    signUpSubtitle = "ইউজার বা পাবলিশার হিসেবে একাউন্ট খুলুন",
    uidLabel = "১০ ডিজিটের ইউআইডি",
    pinLabel = "৬ ডিজিটের পিন",
    forgotPassword = "পাসওয়ার্ড ভুলে গেছেন?",
    noAccountSignUp = "একাউন্ট নেই? সাইন আপ করুন",
    continueText = "চালিয়ে যান",
    backText = "পেছনে",
    submitText = "সাবমিট",
    cancelText = "বাতিল",
    confirmText = "নিশ্চিত করুন",
    navSetting = "সেটিং",
    navJob = "জব",
    navHome = "হোম",
    navReselling = "রিসেলিং",
    navDiscover = "ডিসকভার",
    navCreate = "ক্রিয়েট",
    navDashboard = "ড্যাশবোর্ড",
    navExplore = "এক্সপ্লোর",
    balanceLabel = "ব্যালেন্স",
    totalWithdrawnLabel = "মোট উইথড্র",
    loginStreakLabel = "লগইন স্ট্রিক",
    accountAgeLabel = "একাউন্টের বয়স",
    activateIdBanner = "চালিয়ে যেতে আপনার আইডি একটিভ করুন — প্ল্যান দেখতে ট্যাপ করুন",
    depositTitle = "ডিপোজিট",
    withdrawTitle = "উইথড্র",
    sendMoneyTitle = "সেন্ড মানি",
    mobileRechargeTitle = "মোবাইল রিচার্জ",
    subscriptionTitle = "সাবস্ক্রিপশন",
    topUpTitle = "টপআপ",
    serviceUnavailable = "এই সার্ভিসটি আপাতত বন্ধ রয়েছে।",
    targetBonusTitle = "টার্গেট ও বোনাস",
    referralTitle = "রেফারেল",
    courseTitle = "ফিড",
    postJobTitle = "পোস্ট জব",
    noticeTitle = "নোটিশ",
    leaderboardTitle = "লিডারবোর্ড",
    teamTitle = "টিম",
    typingJobTitle = "টাইপিং জব",
    adsViewTitle = "অ্যাডস ভিউ",
    smmTitle = "এসএমএম",
    quizJobTitle = "কুইজ জব",
    dailyActivityLabel = "দৈনিক এক্টিভিটি প্রোগ্রেস",
    searchProductCodeHint = "প্রোডাক্ট কোড লিখে খুঁজুন...",
    favoritesLabel = "ফেভারিট",
    trackOrdersLabel = "ট্র্যাক",
    orderNowLabel = "অর্ডার নাও",
    learnMoreLabel = "বিস্তারিত দেখুন",
    searchUidHint = "চ্যাট বা কল করতে ইউআইডি খুঁজুন...",
    chatsTab = "চ্যাট",
    callsTab = "কল",
    settingsTab = "সেটিং",
    storiesLabel = "স্টোরি",
    planTitle = "প্ল্যান",
    myPlanTab = "মাই প্ল্যান",
    discoverPlanTab = "ডিসকভার প্ল্যান",
    supportTitle = "সাপোর্ট",
    reportTitle = "রিপোর্ট",
    feedbackTitle = "ফিডব্যাক",
    transactionHistoryTitle = "ট্রানজেকশন হিস্ট্রি",
    accessibilityTitle = "অ্যাক্সেসিবিলিটি",
    themeLabel = "থিম",
    languageLabel = "ভাষা",
    currencyLabel = "কারেন্সি",
    darkLabel = "ডার্ক",
    lightLabel = "লাইট",
    logoutLabel = "লগ আউট সেশন",
    deleteAccountLabel = "ডিলিট একাউন্ট",
    permissionsHeader = "প্রয়োজনীয় পারমিশন",
    permissionsSubtitle = "নিরাপদ ব্যবহার, ছবি আপলোড এবং এনক্রিপ্টেড কলের জন্য নোটিফিকেশন, গ্যালারি, ক্যামেরা, লোকেশন, কন্টাক্ট ও মাইক্রোফোন পারমিশন দিন।",
    allowAllPermissions = "সকল পারমিশন দিন ও এগিয়ে যান"
)

private val BanglishStrings = EnglishStrings.copy(
    slogan = "Apnar Pothe Earn Korun",
    loginTitle = "Login",
    signUpTitle = "Sign Up",
    uidLabel = "10 Digit er UID",
    pinLabel = "6 Digit er PIN",
    forgotPassword = "Password vule gechen?",
    noAccountSignUp = "Account nai? Sign Up korun",
    continueText = "Shamne Jan",
    backText = "Pichone",
    navSetting = "Setting",
    navJob = "Job",
    navHome = "Home",
    navReselling = "Reselling",
    navDiscover = "Discover",
    balanceLabel = "Balance",
    activateIdBanner = "Continue korte apnar ID active korun",
    serviceUnavailable = "Ei service ta ekhon bondho ache."
)

private val ChineseStrings = EnglishStrings.copy(
    loginTitle = "登录",
    signUpTitle = "注册",
    navSetting = "设置",
    navJob = "任务",
    navHome = "首页",
    navReselling = "转售",
    navDiscover = "发现",
    navCreate = "创建",
    navDashboard = "仪表盘",
    navExplore = "探索",
    balanceLabel = "真实余额",
    withdrawTitle = "提现",
    sendMoneyTitle = "转账",
    chatsTab = "聊天",
    callsTab = "通话",
    settingsTab = "隐私设置",
    themeLabel = "主题",
    languageLabel = "语言",
    currencyLabel = "货币",
    darkLabel = "深色",
    lightLabel = "浅色"
)

private val ArabicStrings = EnglishStrings.copy(
    loginTitle = "تسجيل الدخول",
    signUpTitle = "إنشاء حساب",
    navSetting = "الإعدادات",
    navJob = "المهام",
    navHome = "الرئيسية",
    navReselling = "إعادة البيع",
    navDiscover = "اكتشف",
    navCreate = "إنشاء",
    navDashboard = "لوحة التحكم",
    navExplore = "استكشاف",
    balanceLabel = "الرصيد الحقيقي",
    withdrawTitle = "سحب",
    sendMoneyTitle = "إرسال أموال",
    chatsTab = "المحادثات",
    callsTab = "المكالمات",
    settingsTab = "الإعدادات",
    themeLabel = "المظهر",
    languageLabel = "اللغة",
    currencyLabel = "العملة",
    darkLabel = "داكن",
    lightLabel = "فاتح"
)

private val SpanishStrings = EnglishStrings.copy(
    loginTitle = "Iniciar sesión",
    signUpTitle = "Registrarse",
    navSetting = "Ajustes",
    navJob = "Trabajos",
    navHome = "Inicio",
    navReselling = "Reventa",
    navDiscover = "Descubrir",
    navCreate = "Crear",
    navDashboard = "Panel",
    navExplore = "Explorar",
    balanceLabel = "Saldo Auténtico",
    withdrawTitle = "Retirar",
    sendMoneyTitle = "Enviar Dinero",
    chatsTab = "Chats",
    callsTab = "Llamadas",
    themeLabel = "Tema",
    languageLabel = "Idioma",
    currencyLabel = "Moneda",
    darkLabel = "Oscuro",
    lightLabel = "Claro"
)

private val ItalianStrings = EnglishStrings.copy(
    loginTitle = "Accedi",
    signUpTitle = "Registrati",
    navSetting = "Impostazioni",
    navJob = "Lavori",
    navHome = "Home",
    navReselling = "Rivendita",
    navDiscover = "Scopri",
    navCreate = "Crea",
    navDashboard = "Dashboard",
    navExplore = "Esplora",
    balanceLabel = "Saldo Autentico",
    withdrawTitle = "Preleva",
    sendMoneyTitle = "Invia Denaro",
    chatsTab = "Chat",
    callsTab = "Chiamate",
    themeLabel = "Tema",
    languageLabel = "Lingua",
    currencyLabel = "Valuta",
    darkLabel = "Scuro",
    lightLabel = "Chiaro"
)

private val HindiStrings = EnglishStrings.copy(
    loginTitle = "लॉगिन",
    signUpTitle = "साइन अप",
    navSetting = "सेटिंग्स",
    navJob = "जॉब्स",
    navHome = "होम",
    navReselling = "रीसेलिंग",
    navDiscover = "डिस्कवर",
    navCreate = "क्रिएट",
    navDashboard = "डैशबोर्ड",
    navExplore = "एक्सप्लोर",
    balanceLabel = "असली बैलेंस",
    withdrawTitle = "निकासी",
    sendMoneyTitle = "पैसे भेजें",
    chatsTab = "चैट",
    callsTab = "कॉल",
    themeLabel = "थीम",
    languageLabel = "भाषा",
    currencyLabel = "मुद्रा",
    darkLabel = "डार्क",
    lightLabel = "लाइट"
)

fun stringsForLanguage(language: AppLanguage): FleearnStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.BANGLA -> BanglaStrings
    AppLanguage.CHINESE -> ChineseStrings
    AppLanguage.ARABIC -> ArabicStrings
    AppLanguage.SPANISH -> SpanishStrings
    AppLanguage.ITALIAN -> ItalianStrings
    AppLanguage.BANGLISH -> BanglishStrings
    AppLanguage.HINDI -> HindiStrings
}

val LocalFleearnStrings = staticCompositionLocalOf { EnglishStrings }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }
val LocalAppCurrency = staticCompositionLocalOf { AppCurrency.FSD }

@Composable
fun ProvideFleearnLocale(
    language: AppLanguage,
    currency: AppCurrency,
    content: @Composable () -> Unit
) {
    val layoutDir = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalFleearnStrings provides stringsForLanguage(language),
        LocalAppLanguage provides language,
        LocalAppCurrency provides currency,
        LocalLayoutDirection provides layoutDir,
        content = content
    )
}
