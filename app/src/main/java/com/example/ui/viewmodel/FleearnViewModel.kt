package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.audio.AudioPlayerManager
import com.example.core.crypto.E2ECryptoManager
import com.example.core.launcher.AppIconSwitcher
import com.example.core.localization.AppCurrency
import com.example.core.localization.AppLanguage
import com.example.core.network.NetworkConnectivityObserver
import com.example.core.rtc.CloudflareSfuManager
import com.example.core.security.BiometricAuthManager
import com.example.data.local.*
import com.example.data.remote.*
import com.example.data.repository.FleearnRepository
import com.example.data.repository.LoginOutcome
import com.example.data.repository.RepoResult
import com.example.domain.logic.AdminFunction
import com.example.domain.logic.DailyQuizState
import com.example.domain.logic.FleearnDomainEngine
import com.example.domain.logic.QuizBank
import com.example.domain.logic.QuizQuestion
import com.example.domain.model.*
import com.example.ui.theme.AppFontOption
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

data class PendingTotpLoginState(
    val setup: TotpSetupPayload,
    val pin: String
)

data class PendingPublisherLocationLoginState(
    val uid: String,
    val pin: String? = null,
    val mfaCode: String? = null,
    val isBiometric: Boolean = false
)

sealed interface ServerConnectionState {
    data object Checking : ServerConnectionState
    data class LiveReady(
        val d1Ready: Boolean,
        val r2Ready: Boolean,
        val superAdminClaimed: Boolean
    ) : ServerConnectionState
    data class SetupIncomplete(val reason: String) : ServerConnectionState
}

data class FleearnUiState(
    val isLoading: Boolean = false,
    val statusBanner: String? = null,
    val errorBanner: String? = null,
    val serverConnection: ServerConnectionState = ServerConnectionState.Checking,
    val preferences: UserAppPreferences = UserAppPreferences(),
    val currentUser: UserProfile? = null,
    val homeBanners: List<BannerItem> = emptyList(),
    val targetProgress: TargetProgress = TargetProgress(),
    val companyConfig: CompanyConfig = CompanyConfig(),
    val ratesConfig: PlatformRatesConfig = PlatformRatesConfig(),
    val availableTeams: List<TeamInfo> = emptyList(),
    val transactions: List<TransactionRecord> = emptyList(),
    val notices: List<NoticeItem> = emptyList(),
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val referrals: ReferralOverviewResponse? = null,
    val myTeamMembers: List<TeamMemberSafeView> = emptyList(),
    val smmPlatforms: List<SmmPlatform> = emptyList(),
    val jobMarketplace: JobMarketplaceResponse? = null,
    val resellingFeed: ResellingFeedResponse? = null,
    val myResellOrders: List<ResellOrder> = emptyList(),
    val publisherDashboard: PublisherDashboardResponse? = null,
    val adminDashboard: AdminDashboardResponse? = null,
    val stories: List<StoryItem> = emptyList(),
    val activeNagorikCheckout: DepositCreateResponse? = null,
    val activePeerLookup: PeerKeyLookupResponse? = null,
    val generatedUidResult: String? = null,
    val pendingTotpSetup: PendingTotpLoginState? = null,
    val activeTotpInspector: TotpSetupPayload? = null,
    val verifiedWelcomeInfo: VerifiedWelcomeInfo? = null,
    val dailyQuizQuestions: List<QuizQuestion> = QuizBank.dailyQuestionsForDate(todayDateKey()),
    val dailyQuizState: DailyQuizState = DailyQuizState(),
    val dailyAdViewState: DailyAdViewState = DailyAdViewState(),
    val incomingSfuCall: SfuCallSessionInfo? = null,
    val incomingP2pCall: P2pCallSignalInfo? = null,
    val maintenancePopupTitle: String? = null,
    val claimedSmmEmails: List<SmmClaimedEmail> = emptyList(),
    val appliedPromoValidation: PromoValidationResponse? = null,
    val discoverAdmins: List<PeerKeyLookupResponse> = emptyList(),
    val discoverGroups: List<DiscoverGroup> = emptyList(),
    val activeGroupMessages: List<DiscoverGroupMessage> = emptyList(),
    val activeGroupInfo: DiscoverGroupInfoResponse? = null,
    val activePublisherChatMessages: List<PublisherChatMessage> = emptyList(),
    val jobRegionFilter: String = "LOCAL",
    val jobRateSort: String = "DEFAULT",
    val resellRegionFilter: String = "LOCAL",
    val feedPosts: List<FeedPost> = emptyList(),
    val audioTracks: List<AudioTrackItem> = emptyList(),
    val notifications: List<UserNotificationItem> = emptyList(),
    val unreadNotificationCount: Int = 0,
    val withdrawBanks: WithdrawBankSettings = WithdrawBankSettings(),
    val appUpdatePopup: AppUpdatePopupConfig = AppUpdatePopupConfig(),
    val showUpdatePopupDialog: Boolean = false,
    val publisherChats: List<PublisherChatThreadSummary> = emptyList(),
    val savedAccounts: List<SavedAccountEntry> = emptyList(),
    val userPostedJobs: UserPostedJobsResponse? = null,
    val lastQuizAttemptAtMs: Long = 0L,
    val isInternetConnected: Boolean = true,
    val isPreparingDeposit: Boolean = false,
    val adminBusySection: String? = null,
    val isAdminRefreshing: Boolean = false,
    val pendingPublisherLocationLogin: PendingPublisherLocationLoginState? = null,
    val pendingUserPostLoginLocationUid: String? = null,
    val selectedUserLocationHistory: List<UserLocationHistoryItem> = emptyList(),
    val locationHistoryUid: String? = null,
    val isLoadingLocationHistory: Boolean = false
) {
    val language: AppLanguage get() = AppLanguage.fromCode(preferences.languageCode)
    val currency: AppCurrency get() = AppCurrency.fromCode(preferences.currencyCode)
    val isBackendConfigured: Boolean get() = !NetworkModule.isUsingPlaceholderBackend()
    val isCurrentUserPremiumActive: Boolean
        get() = currentUser?.let { it.activePlan == PlanTier.PREMIUM && !it.planExpired } == true
    val isCurrentUserBiometricEnabled: Boolean
        get() = isCurrentUserPremiumActive && (currentUser?.uid in preferences.biometricEncryptedPins)
}

class FleearnViewModel(application: Application) : AndroidViewModel(application) {

    private val database = FleearnDatabase.getInstance(application)
    private val prefsRepo = AppPreferencesRepository(application)
    private val repository = FleearnRepository(
        context = application,
        api = NetworkModule.apiService,
        localDao = database.localDao(),
        prefs = prefsRepo
    )
    val sfuManager = CloudflareSfuManager(application, NetworkModule.apiService)
    private val connectivityObserver = NetworkConnectivityObserver(application)

    private val _uiState = MutableStateFlow(
        FleearnUiState(isInternetConnected = connectivityObserver.isConnected.value)
    )
    val uiState: StateFlow<FleearnUiState> = _uiState.asStateFlow()

    @Volatile
    private var sessionVerifiedPin: String? = null

    val recentThreads: StateFlow<List<E2EMessageEntity>> = repository.recentThreadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callLogs: StateFlow<List<CallLogEntity>> = repository.callLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedUids: StateFlow<List<BlockedUidEntity>> = repository.blockedUidsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteProductEntity>> = repository.favoriteProductsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val quizMapAdapter = moshi.adapter<Map<String, DailyQuizState>>(
        Types.newParameterizedType(Map::class.java, String::class.java, DailyQuizState::class.java)
    )
    private val adViewMapAdapter = moshi.adapter<Map<String, DailyAdViewState>>(
        Types.newParameterizedType(Map::class.java, String::class.java, DailyAdViewState::class.java)
    )

    init {
        E2ECryptoManager.init(application)
        viewModelScope.launch {
            var wasConnected = connectivityObserver.isConnected.value
            connectivityObserver.isConnected.collect { connected ->
                _uiState.update { it.copy(isInternetConnected = connected) }
                if (!wasConnected && connected) {
                    checkServerConnection()
                    if (_uiState.value.currentUser != null) {
                        refreshSessionData()
                    }
                }
                wasConnected = connected
            }
        }
        viewModelScope.launch {
            var lastBootstrappedSessionKey: String? = null
            repository.preferencesFlow.collect { prefs ->
                NetworkModule.currentBearerToken = prefs.authToken
                val cachedUser = if (!prefs.authToken.isNullOrBlank() && _uiState.value.currentUser == null) {
                    repository.parseCachedProfile(prefs.cachedProfileJson)
                } else null
                val parsedSaved = repository.parseSavedAccounts(prefs.savedAccountsJson)
                _uiState.update { state ->
                    val withUser = when {
                        prefs.authToken.isNullOrBlank() -> state.copy(
                            preferences = prefs,
                            savedAccounts = parsedSaved,
                            currentUser = null,
                            pendingUserPostLoginLocationUid = null,
                            adminDashboard = null,
                            publisherDashboard = null,
                            activeGroupInfo = null
                        )
                        cachedUser != null && state.currentUser == null -> state.copy(
                            preferences = prefs,
                            savedAccounts = parsedSaved,
                            currentUser = cachedUser,
                            adminDashboard = null,
                            publisherDashboard = null
                        )
                        else -> state.copy(preferences = prefs, savedAccounts = parsedSaved)
                    }
                    syncQuizState(withUser)
                }
                syncBgmForCurrentState()
                val sessionKey = if (prefs.authToken.isNullOrBlank()) {
                    null
                } else {
                    "${prefs.authToken}|${prefs.activeUid.orEmpty()}"
                }
                if (sessionKey != null && sessionKey != lastBootstrappedSessionKey) {
                    lastBootstrappedSessionKey = sessionKey
                    if (cachedUser != null) {
                        refreshRoleWorkspace(cachedUser.role, fetchHomeFeedInUserFeeds = false)
                    }
                    refreshSessionData()
                } else if (sessionKey == null) {
                    lastBootstrappedSessionKey = null
                }
            }
        }
        checkServerConnection()
        startLiveSyncLoop()
    }

    override fun onCleared() {
        connectivityObserver.release()
        super.onCleared()
    }

    fun recheckInternetConnection() {
        val online = connectivityObserver.refreshNow()
        _uiState.update { it.copy(isInternetConnected = online) }
        if (online) {
            checkServerConnection()
            if (_uiState.value.currentUser != null) {
                refreshSessionData()
            }
        }
    }

    fun syncUserLocation(
        latitude: Double,
        longitude: Double,
        address: String,
        eventType: String = "LIVE"
    ) {
        if (_uiState.value.currentUser == null) return
        viewModelScope.launch {
            val res = repository.updateUserLocation(latitude, longitude, address, eventType)
            if (res is RepoResult.Success) {
                _uiState.update { it.copy(currentUser = res.data) }
            }
        }
    }

    private fun syncBgmForCurrentState() {
        val state = _uiState.value
        val user = state.currentUser
        val hasPremium = user != null && user.activePlan == PlanTier.PREMIUM && !user.planExpired
        AudioPlayerManager.updateBgmPreference(
            context = getApplication(),
            enabled = hasPremium && state.preferences.bgmEnabled,
            url = state.preferences.selectedBgmUrl
        )
    }

    private fun maybeTriggerUpdatePopup(popup: AppUpdatePopupConfig, prefs: UserAppPreferences): Boolean {
        if (popup.latestVersionCode <= BuildConfig.VERSION_CODE || popup.title.isBlank()) return false
        val now = System.currentTimeMillis()
        if ((now - prefs.lastUpdatePopupShownMs) < 3_600_000L) return false
        viewModelScope.launch { repository.recordUpdatePopupShown(now) }
        return true
    }

    private fun startLiveSyncLoop() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(8000L)
                val user = _uiState.value.currentUser ?: continue
                if (!_uiState.value.isInternetConnected) continue
                if (NetworkModule.isUsingPlaceholderBackend()) continue

                try {
                    val home = repository.fetchHomeFeed()
                    if (home is RepoResult.Success) {
                        val triggerPopup = maybeTriggerUpdatePopup(home.data.appUpdatePopup, _uiState.value.preferences)
                        _uiState.update {
                            syncQuizState(
                                it.copy(
                                    currentUser = home.data.profile,
                                    homeBanners = home.data.homeBanners,
                                    targetProgress = home.data.targetProgress,
                                    companyConfig = home.data.companyConfig,
                                    ratesConfig = home.data.ratesConfig,
                                    lastQuizAttemptAtMs = home.data.lastQuizAttemptAtMs,
                                    unreadNotificationCount = home.data.unreadNotificationCount,
                                    withdrawBanks = home.data.withdrawBanks,
                                    appUpdatePopup = home.data.appUpdatePopup,
                                    showUpdatePopupDialog = it.showUpdatePopupDialog || triggerPopup
                                )
                            )
                        }
                        syncBgmForCurrentState()
                        checkAndEnforceMaintenance(home.data.profile, home.data.ratesConfig)
                    }
                    if (user.role == UserRole.USER) {
                        repository.pollAndDecryptMessages()
                        if (sfuManager.callState.value is com.example.core.rtc.CallUiState.Idle) {
                            val incomingP2p = repository.pollIncomingP2pCall()
                            _uiState.update {
                                it.copy(incomingP2pCall = incomingP2p, incomingSfuCall = null)
                            }
                        }
                    } else if (user.role == UserRole.PUBLISHER) {
                        val pub = repository.fetchPublisherDashboard()
                        if (pub is RepoResult.Success) {
                            _uiState.update { it.copy(publisherDashboard = pub.data, currentUser = pub.data.profile) }
                        }
                        if (sfuManager.callState.value is com.example.core.rtc.CallUiState.Idle) {
                            val incomingP2p = repository.pollIncomingP2pCall()
                            _uiState.update { it.copy(incomingP2pCall = incomingP2p, incomingSfuCall = null) }
                        }
                    } else {
                        val adm = repository.fetchAdminDashboard()
                        if (adm is RepoResult.Success) {
                            _uiState.update {
                                it.copy(
                                    adminDashboard = adm.data,
                                    companyConfig = adm.data.companyConfig,
                                    ratesConfig = adm.data.ratesConfig,
                                    withdrawBanks = adm.data.withdrawBanks,
                                    appUpdatePopup = adm.data.appUpdatePopup
                                )
                            }
                        }
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    // Prevent transient network/JSON issues in background live-sync from crashing the app
                }
            }
        }
    }

    private fun checkAndEnforceMaintenance(user: UserProfile, rates: PlatformRatesConfig) {
        if (rates.maintenanceMode && user.role in setOf(UserRole.USER, UserRole.PUBLISHER)) {
            val title = rates.maintenanceTitle.trim().ifBlank { "অ্যাপটি এখন মেইনটেন্যান্স মোডে রয়েছে" }
            viewModelScope.launch {
                sfuManager.endCall()
                repository.logout()
                _uiState.update {
                    it.copy(
                        currentUser = null,
                        incomingP2pCall = null,
                        incomingSfuCall = null,
                        maintenancePopupTitle = title
                    )
                }
            }
        }
    }

    private fun parseQuizStates(json: String?): Map<String, DailyQuizState> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching { quizMapAdapter.fromJson(json) }.getOrNull() ?: emptyMap()
    }

    private fun parseAdViewStates(json: String?): Map<String, DailyAdViewState> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching { adViewMapAdapter.fromJson(json) }.getOrNull() ?: emptyMap()
    }

    private fun normalizeAdSlotStatuses(raw: List<String>): List<String> {
        val padded = (raw + List(FleearnDomainEngine.AD_VIEW_DAILY_LIMIT) { "PENDING" })
            .take(FleearnDomainEngine.AD_VIEW_DAILY_LIMIT)
        return padded.map { if (it == "COMPLETED" || it == "LOCKED") it else "PENDING" }
    }

    private fun syncQuizState(state: FleearnUiState): FleearnUiState {
        val today = todayDateKey()
        val nowMs = System.currentTimeMillis()
        val uid = state.currentUser?.uid ?: return state.copy(
            dailyQuizQuestions = QuizBank.dailyQuestionsForDate(today),
            dailyQuizState = DailyQuizState(),
            dailyAdViewState = DailyAdViewState()
        )
        val stored = parseQuizStates(state.preferences.quizStatesJson)[uid]
        val cooldownMs = state.currentUser?.let {
            FleearnDomainEngine.quizCooldownMsForPlan(it.activePlan, it.planExpired)
        } ?: FleearnDomainEngine.quizCooldownMsForPlan(PlanTier.BASIC, false)
        val serverLastMs = state.lastQuizAttemptAtMs
        val localLastMs = stored?.lastAttemptAtMs ?: 0L
        val effectiveLastMs = maxOf(serverLastMs, localLastMs)
        val cooldownCleared = effectiveLastMs > 0L && (nowMs - effectiveLastMs) >= cooldownMs
        val active = when {
            stored == null -> DailyQuizState(uid = uid, dateKey = today, lastAttemptAtMs = serverLastMs)
            cooldownCleared -> DailyQuizState(uid = uid, dateKey = today, lastAttemptAtMs = effectiveLastMs)
            stored.dateKey != today && effectiveLastMs > 0L && (nowMs - effectiveLastMs) < cooldownMs ->
                stored.copy(lastAttemptAtMs = effectiveLastMs)
            stored.dateKey != today -> DailyQuizState(uid = uid, dateKey = today, lastAttemptAtMs = serverLastMs)
            else -> stored.copy(lastAttemptAtMs = effectiveLastMs)
        }
        val storedAd = parseAdViewStates(state.preferences.adViewStatesJson)[uid]
        val activeAd = when {
            storedAd == null -> DailyAdViewState(uid = uid, dateKey = today)
            storedAd.cycleStartedAtMs > 0L && (nowMs - storedAd.cycleStartedAtMs) >= FleearnDomainEngine.AD_VIEW_COOLDOWN_MS ->
                DailyAdViewState(uid = uid, dateKey = today, slotStatuses = List(FleearnDomainEngine.AD_VIEW_DAILY_LIMIT) { "PENDING" }, cycleStartedAtMs = 0L)
            storedAd.cycleStartedAtMs == 0L && storedAd.dateKey != today ->
                DailyAdViewState(uid = uid, dateKey = today)
            else -> storedAd.copy(slotStatuses = normalizeAdSlotStatuses(storedAd.slotStatuses))
        }
        return state.copy(
            dailyQuizQuestions = QuizBank.dailyQuestionsForDate(today),
            dailyQuizState = active,
            dailyAdViewState = activeAd
        )
    }

    fun dismissVerifiedWelcome() {
        _uiState.update { it.copy(verifiedWelcomeInfo = null) }
    }

    fun observeChatMessages(peerUid: String): Flow<List<E2EMessageEntity>> =
        repository.observeMessagesForPeer(peerUid)

    fun clearBanners() {
        _uiState.update { it.copy(statusBanner = null, errorBanner = null) }
    }

    fun showMessage(message: String, isError: Boolean = true) {
        _uiState.update {
            if (isError) it.copy(errorBanner = message, statusBanner = null)
            else it.copy(statusBanner = message, errorBanner = null)
        }
    }

    fun markStartupPermissionsPrompted() {
        viewModelScope.launch { repository.markPermissionsPrompted() }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { repository.setDarkTheme(dark) }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { repository.setLanguage(code) }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch { repository.setCurrency(code) }
    }

    fun setPremiumCustomization(icon: String, graphics: String) {
        val me = _uiState.value.currentUser
        val hasPremium = me?.activePlan == PlanTier.PREMIUM && !me.planExpired
        if (!hasPremium && (icon != "Classic" || !graphics.equals("Obsidian", ignoreCase = true))) {
            _uiState.update { it.copy(errorBanner = "Custom App Icons & Graphics require an active Premium plan.") }
            return
        }
        val prevIcon = _uiState.value.preferences.customIconStyle
        viewModelScope.launch {
            if (!prevIcon.equals(icon, ignoreCase = true)) {
                AppIconSwitcher.applyLauncherIcon(getApplication(), icon)
            }
            repository.setPremiumCustomization(icon, graphics)
            _uiState.update { it.copy(statusBanner = "Customization updated ($icon · $graphics)") }
        }
    }

    fun setCustomFont(fontKey: String) {
        val option = AppFontOption.fromKey(fontKey)
        val me = _uiState.value.currentUser
        val hasPremium = me?.activePlan == PlanTier.PREMIUM && !me.planExpired
        if (option.premiumOnly && !hasPremium) {
            _uiState.update { it.copy(errorBanner = "Custom Fonts require an active Premium plan.") }
            return
        }
        viewModelScope.launch {
            repository.setCustomFontStyle(option.key)
            _uiState.update { it.copy(statusBanner = "App font updated to ${option.label}") }
        }
    }

    fun updateDiscoverPrivacy(lastSeen: Boolean, photo: Boolean, typing: Boolean, read: Boolean) {
        viewModelScope.launch { repository.updateDiscoverPrivacy(lastSeen, photo, typing, read) }
    }

    fun checkServerConnection() {
        viewModelScope.launch {
            _uiState.update { it.copy(serverConnection = ServerConnectionState.Checking) }
            if (NetworkModule.isUsingPlaceholderBackend()) {
                _uiState.update {
                    it.copy(serverConnection = ServerConnectionState.SetupIncomplete("Live server URL is not configured."))
                }
                return@launch
            }
            if (NetworkModule.isClientKeyMissing()) {
                _uiState.update {
                    it.copy(serverConnection = ServerConnectionState.SetupIncomplete("Server client key is missing."))
                }
                return@launch
            }
            when (val res = repository.fetchBootstrapStatus()) {
                is RepoResult.Success -> {
                    val status = res.data
                    val nextState = when {
                        status.d1SchemaMissing ->
                            ServerConnectionState.SetupIncomplete("Server database setup is incomplete.")
                        !status.d1Ready || !status.r2Ready ->
                            ServerConnectionState.SetupIncomplete("Server storage bindings are incomplete.")
                        else ->
                            ServerConnectionState.LiveReady(
                                d1Ready = status.d1Ready,
                                r2Ready = status.r2Ready,
                                superAdminClaimed = status.superAdminClaimed
                            )
                    }
                    val popup = status.appUpdatePopup
                    val showPopup = maybeTriggerUpdatePopup(popup, _uiState.value.preferences)
                    _uiState.update {
                        it.copy(
                            serverConnection = nextState,
                            appUpdatePopup = popup,
                            showUpdatePopupDialog = it.showUpdatePopupDialog || showPopup
                        )
                    }
                    val curUser = _uiState.value.currentUser
                    if (status.maintenanceMode && curUser != null && curUser.role in setOf(UserRole.USER, UserRole.PUBLISHER)) {
                        val title = status.maintenanceTitle.trim().ifBlank { "অ্যাপটি এখন মেইনটেন্যান্স মোডে রয়েছে" }
                        sfuManager.endCall()
                        repository.logout()
                        _uiState.update {
                            it.copy(
                                currentUser = null,
                                incomingP2pCall = null,
                                incomingSfuCall = null,
                                maintenancePopupTitle = title
                            )
                        }
                    }
                }
                is RepoResult.Error -> {
                    _uiState.update {
                        it.copy(serverConnection = ServerConnectionState.SetupIncomplete(res.message))
                    }
                }
            }
        }
    }

    fun bootstrapSuperAdmin(pin: String, name: String, email: String) {
        val cleanPin = pin.trim()
        if (cleanPin.length != 6 || cleanPin.any { !it.isDigit() }) {
            showMessage("Please enter a 6-digit numeric PIN.", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null, statusBanner = null) }
            val req = BootstrapSuperAdminRequest(
                pin = cleanPin,
                name = name.trim().ifBlank { "Primary Super Admin" },
                email = email.trim().ifBlank { "hello.fleearn@yahoo.com" }
            )
            when (val res = repository.bootstrapSuperAdmin(req)) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingTotpSetup = PendingTotpLoginState(res.data, cleanPin),
                            serverConnection = ServerConnectionState.LiveReady(
                                d1Ready = true,
                                r2Ready = true,
                                superAdminClaimed = true
                            ),
                            statusBanner = res.message ?: "Super Admin PIN set! Link Google Authenticator."
                        )
                    }
                }
                is RepoResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
                    checkServerConnection()
                }
            }
        }
    }

    fun loadPublicTeams() {
        viewModelScope.launch {
            when (val res = repository.fetchPublicTeams()) {
                is RepoResult.Success -> _uiState.update { it.copy(availableTeams = res.data) }
                is RepoResult.Error -> Unit
            }
        }
    }

    fun dismissMaintenancePopup() {
        _uiState.update { it.copy(maintenancePopupTitle = null) }
    }

    fun login(
        uid: String,
        pin: String,
        mfaCode: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        locationAddress: String? = null
    ) {
        val cleanUid = uid.trim()
        val cleanPin = pin.trim()
        val cleanMfa = mfaCode?.trim()?.takeIf { it.isNotEmpty() }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorBanner = null,
                    statusBanner = null,
                    maintenancePopupTitle = null
                )
            }
            when (val res = repository.login(cleanUid, cleanPin, cleanMfa, latitude, longitude, locationAddress)) {
                is LoginOutcome.Authenticated -> {
                    sessionVerifiedPin = cleanPin
                    val profile = res.session.profile
                    val isActivePremium = profile.activePlan == PlanTier.PREMIUM && !profile.planExpired
                    if (!isActivePremium && profile.uid in _uiState.value.preferences.biometricEncryptedPins) {
                        repository.removeBiometricEnrollment(profile.uid)
                    } else if (isActivePremium && profile.uid in _uiState.value.preferences.biometricEncryptedPins) {
                        BiometricAuthManager.encryptPin(cleanPin)?.let { enc ->
                            repository.setBiometricEnrollment(profile.uid, profile.name, profile.profilePhotoUrl, enc)
                        }
                    }
                    _uiState.update {
                        syncQuizState(
                            it.copy(
                                isLoading = false,
                                currentUser = profile,
                                adminDashboard = null,
                                publisherDashboard = null,
                                transactions = emptyList(),
                                referrals = null,
                                myResellOrders = emptyList(),
                                activeGroupInfo = null,
                                pendingTotpSetup = null,
                                pendingPublisherLocationLogin = null,
                                pendingUserPostLoginLocationUid = if (profile.role == UserRole.USER) profile.uid else null,
                                maintenancePopupTitle = null,
                                statusBanner = res.message ?: "Welcome back, ${profile.name}"
                            )
                        )
                    }
                    refreshRoleWorkspace(profile.role)
                }
                is LoginOutcome.TotpSetupRequired -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingPublisherLocationLogin = null,
                            pendingTotpSetup = PendingTotpLoginState(res.setup, cleanPin),
                            statusBanner = "Link Google Authenticator to activate Admin access."
                        )
                    }
                }
                is LoginOutcome.Error -> {
                    if (res.message.contains("PUBLISHER_LOCATION_REQUIRED:")) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorBanner = null,
                                pendingPublisherLocationLogin = PendingPublisherLocationLoginState(
                                    uid = cleanUid,
                                    pin = cleanPin,
                                    mfaCode = cleanMfa,
                                    isBiometric = false
                                )
                            )
                        }
                    } else if (res.message.contains("MAINTENANCE_MODE:")) {
                        val title = res.message.substringAfter("MAINTENANCE_MODE:")
                            .trim()
                            .ifBlank { "অ্যাপটি এখন মেইনটেন্যান্স মোডে রয়েছে" }
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorBanner = null,
                                pendingPublisherLocationLogin = null,
                                maintenancePopupTitle = title
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                pendingPublisherLocationLogin = null,
                                errorBanner = res.message
                            )
                        }
                    }
                }
            }
        }
    }

    fun loginWithBiometric(
        targetUid: String,
        mfaCode: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        locationAddress: String? = null
    ) {
        val cleanUid = targetUid.trim()
        val cleanMfa = mfaCode?.trim()?.takeIf { it.isNotEmpty() }
        val encrypted = _uiState.value.preferences.biometricEncryptedPins[cleanUid]
        val decryptedPin = BiometricAuthManager.decryptPin(encrypted)
        if (decryptedPin.isNullOrBlank() || decryptedPin.length != 6) {
            viewModelScope.launch { repository.removeBiometricEnrollment(cleanUid) }
            showMessage("এই অ্যাকাউন্টের বায়োমেট্রিক ডেটা পাওয়া যায়নি। PIN দিয়ে লগইন করুন।")
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorBanner = null,
                    statusBanner = null,
                    maintenancePopupTitle = null
                )
            }
            when (val res = repository.login(cleanUid, decryptedPin, cleanMfa, latitude, longitude, locationAddress)) {
                is LoginOutcome.Authenticated -> {
                    val profile = res.session.profile
                    val isActivePremium = profile.activePlan == PlanTier.PREMIUM && !profile.planExpired
                    if (!isActivePremium) {
                        sessionVerifiedPin = null
                        repository.logout()
                        repository.removeBiometricEnrollment(profile.uid)
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                currentUser = null,
                                pendingPublisherLocationLogin = null,
                                errorBanner = "Biometric Login শুধু সক্রিয় Premium প্ল্যান ইউজারদের জন্য। আপনার Premium প্ল্যান সক্রিয় নয়, তাই PIN দিয়ে লগইন করুন।"
                            )
                        }
                        return@launch
                    }
                    sessionVerifiedPin = decryptedPin
                    if (!encrypted.isNullOrBlank()) {
                        repository.setBiometricEnrollment(profile.uid, profile.name, profile.profilePhotoUrl, encrypted)
                    }
                    _uiState.update {
                        syncQuizState(
                            it.copy(
                                isLoading = false,
                                currentUser = profile,
                                adminDashboard = null,
                                publisherDashboard = null,
                                transactions = emptyList(),
                                referrals = null,
                                myResellOrders = emptyList(),
                                activeGroupInfo = null,
                                pendingTotpSetup = null,
                                pendingPublisherLocationLogin = null,
                                pendingUserPostLoginLocationUid = if (profile.role == UserRole.USER) profile.uid else null,
                                maintenancePopupTitle = null,
                                statusBanner = "Biometric Login সফল হয়েছে! স্বাগতম, ${profile.name}"
                            )
                        )
                    }
                    refreshRoleWorkspace(profile.role)
                }
                is LoginOutcome.TotpSetupRequired -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingPublisherLocationLogin = null,
                            pendingTotpSetup = PendingTotpLoginState(res.setup, decryptedPin),
                            statusBanner = "Link Google Authenticator to activate Admin access."
                        )
                    }
                }
                is LoginOutcome.Error -> {
                    if (res.message.contains("PUBLISHER_LOCATION_REQUIRED:")) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorBanner = null,
                                pendingPublisherLocationLogin = PendingPublisherLocationLoginState(
                                    uid = cleanUid,
                                    pin = null,
                                    mfaCode = cleanMfa,
                                    isBiometric = true
                                )
                            )
                        }
                    } else if (res.message.contains("MAINTENANCE_MODE:")) {
                        val title = res.message.substringAfter("MAINTENANCE_MODE:")
                            .trim()
                            .ifBlank { "অ্যাপটি এখন মেইনটেন্যান্স মোডে রয়েছে" }
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorBanner = null,
                                pendingPublisherLocationLogin = null,
                                maintenancePopupTitle = title
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                pendingPublisherLocationLogin = null,
                                errorBanner = res.message
                            )
                        }
                    }
                }
            }
        }
    }

    fun requirePublisherLocationBeforeLogin(
        uid: String,
        pin: String?,
        mfaCode: String?,
        isBiometric: Boolean
    ) {
        _uiState.update {
            it.copy(
                pendingPublisherLocationLogin = PendingPublisherLocationLoginState(
                    uid = uid.trim(),
                    pin = pin?.trim(),
                    mfaCode = mfaCode?.trim()?.takeIf { c -> c.isNotEmpty() },
                    isBiometric = isBiometric
                )
            )
        }
    }

    fun completePendingPublisherLocationLogin(
        latitude: Double,
        longitude: Double,
        locationAddress: String
    ) {
        val pending = _uiState.value.pendingPublisherLocationLogin ?: return
        _uiState.update { it.copy(pendingPublisherLocationLogin = null) }
        if (pending.isBiometric) {
            loginWithBiometric(
                targetUid = pending.uid,
                mfaCode = pending.mfaCode,
                latitude = latitude,
                longitude = longitude,
                locationAddress = locationAddress
            )
        } else {
            login(
                uid = pending.uid,
                pin = pending.pin.orEmpty(),
                mfaCode = pending.mfaCode,
                latitude = latitude,
                longitude = longitude,
                locationAddress = locationAddress
            )
        }
    }

    fun dismissPendingPublisherLocationLogin() {
        _uiState.update { it.copy(pendingPublisherLocationLogin = null) }
    }

    fun dismissUserPostLoginLocationPrompt() {
        _uiState.update { it.copy(pendingUserPostLoginLocationUid = null) }
    }

    fun enableBiometricForCurrentUser(pin: String) {
        val user = _uiState.value.currentUser ?: return
        val isActivePremium = user.activePlan == PlanTier.PREMIUM && !user.planExpired
        if (!isActivePremium) {
            showMessage("Biometric Login ও PIN Bypass শুধু সক্রিয় Premium প্ল্যান ইউজারদের জন্য।")
            return
        }
        val cleanPin = pin.trim()
        if (cleanPin.length != 6 || cleanPin.any { !it.isDigit() }) {
            showMessage("সঠিক ৬-ডিজিট PIN দিন।")
            return
        }
        val cachedPin = sessionVerifiedPin
        if (cachedPin != null && cachedPin != cleanPin) {
            showMessage("বর্তমান অ্যাকাউন্টের PIN মেলেনি। সঠিক PIN দিন।")
            return
        }
        val encrypted = BiometricAuthManager.encryptPin(cleanPin)
        if (encrypted.isNullOrBlank()) {
            showMessage("বায়োমেট্রিক কী সংরক্ষণ করা যায়নি। আবার চেষ্টা করুন।")
            return
        }
        sessionVerifiedPin = cleanPin
        viewModelScope.launch {
            repository.setBiometricEnrollment(user.uid, user.name, user.profilePhotoUrl, encrypted)
            _uiState.update {
                it.copy(statusBanner = "Biometric Login ও PIN Bypass চালু হয়েছে!")
            }
        }
    }

    fun disableBiometricForCurrentUser() {
        val uid = _uiState.value.currentUser?.uid ?: return
        viewModelScope.launch {
            repository.removeBiometricEnrollment(uid)
            _uiState.update {
                it.copy(statusBanner = "Biometric Login ও PIN Bypass বন্ধ করা হয়েছে।")
            }
        }
    }

    fun decryptCurrentUserBiometricPin(): String? {
        val state = _uiState.value
        if (!state.isCurrentUserBiometricEnabled) {
            showMessage("Biometric PIN Bypass শুধু সক্রিয় Premium ইউজারদের জন্য যারা এটি চালু করেছেন।")
            return null
        }
        val uid = state.currentUser?.uid ?: return null
        val decrypted = BiometricAuthManager.decryptPin(state.preferences.biometricEncryptedPins[uid])
        if (decrypted.isNullOrBlank() || decrypted.length != 6) {
            viewModelScope.launch { repository.removeBiometricEnrollment(uid) }
            showMessage("বায়োমেট্রিক PIN পুনরায় সেটআপ করতে হবে।")
            return null
        }
        return decrypted
    }

    fun verifyInitialTotpAndLogin(code: String) {
        val pending = _uiState.value.pendingTotpSetup ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null) }
            when (val res = repository.verifyAndLinkTotp(pending.setup.uid, pending.pin, code.trim())) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            pendingTotpSetup = null,
                            adminDashboard = null,
                            publisherDashboard = null,
                            transactions = emptyList(),
                            referrals = null,
                            myResellOrders = emptyList(),
                            activeGroupInfo = null,
                            currentUser = res.data.profile,
                            pendingUserPostLoginLocationUid = if (res.data.profile.role == UserRole.USER) res.data.profile.uid else null,
                            statusBanner = "Google Authenticator verified & linked!"
                        )
                    }
                    refreshRoleWorkspace(res.data.profile.role)
                }
                is RepoResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
                }
            }
        }
    }

    fun dismissPendingTotpSetup() {
        _uiState.update { it.copy(pendingTotpSetup = null) }
    }

    fun registerUser(
        name: String,
        fatherName: String,
        profilePhotoUri: Uri?,
        mobile: String,
        address: String,
        email: String,
        gender: String,
        age: Int,
        country: String,
        nid: String?,
        referralCode: String?,
        teamName: String?,
        pin: String,
        mfaEnabled: Boolean = false,
        mfaSecretBase32: String? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null, generatedUidResult = null) }
            var photoUrl: String? = null
            if (profilePhotoUri != null) {
                when (val up = repository.uploadUriToR2(profilePhotoUri, "avatars")) {
                    is RepoResult.Success -> photoUrl = up.data
                    is RepoResult.Error -> {
                        _uiState.update { it.copy(isLoading = false, errorBanner = up.message) }
                        return@launch
                    }
                }
            }
            val req = RegisterUserRequest(
                name = name,
                fatherName = fatherName,
                profilePhotoUrl = photoUrl,
                mobile = mobile,
                address = address,
                email = email,
                gender = gender,
                age = age,
                country = country,
                nidOrBirthReg = nid?.takeIf { it.isNotBlank() },
                referralCode = referralCode?.takeIf { it.isNotBlank() },
                teamName = teamName?.takeIf { it.isNotBlank() },
                pin = pin,
                mfaEnabled = mfaEnabled,
                mfaSecretBase32 = mfaSecretBase32?.takeIf { mfaEnabled && it.isNotBlank() }
            )
            when (val res = repository.registerUser(req)) {
                is RepoResult.Success -> {
                    val uid = res.data.uid.ifBlank {
                        FleearnDomainEngine.generateUid(res.data.serialNumber, mobile)
                    }
                    _uiState.update { it.copy(isLoading = false, generatedUidResult = uid) }
                }
                is RepoResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
                }
            }
        }
    }

    fun registerPublisher(
        name: String,
        profilePhotoUri: Uri?,
        mobile: String,
        address: String,
        email: String,
        gender: String,
        age: Int,
        country: String,
        nid: String?,
        orgName: String,
        orgEmailOrWeb: String,
        orgPhotoUri: Uri?,
        pin: String,
        mfaEnabled: Boolean = false,
        mfaSecretBase32: String? = null,
        latitude: Double,
        longitude: Double,
        locationAddress: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null, generatedUidResult = null) }
            var photoUrl: String? = null
            if (profilePhotoUri != null) {
                when (val up = repository.uploadUriToR2(profilePhotoUri, "avatars")) {
                    is RepoResult.Success -> photoUrl = up.data
                    is RepoResult.Error -> {
                        _uiState.update { it.copy(isLoading = false, errorBanner = up.message) }
                        return@launch
                    }
                }
            }
            var orgPhotoUrl: String? = null
            if (orgPhotoUri != null) {
                when (val up = repository.uploadUriToR2(orgPhotoUri, "organizations")) {
                    is RepoResult.Success -> orgPhotoUrl = up.data
                    is RepoResult.Error -> {
                        _uiState.update { it.copy(isLoading = false, errorBanner = up.message) }
                        return@launch
                    }
                }
            }
            val req = RegisterPublisherRequest(
                name = name,
                profilePhotoUrl = photoUrl,
                mobile = mobile,
                address = address,
                email = email,
                gender = gender,
                age = age,
                country = country,
                nidOrBirthReg = nid?.takeIf { it.isNotBlank() },
                organizationName = orgName,
                organizationEmailOrWeb = orgEmailOrWeb,
                organizationPhotoUrl = orgPhotoUrl,
                pin = pin,
                mfaEnabled = mfaEnabled,
                mfaSecretBase32 = mfaSecretBase32?.takeIf { mfaEnabled && it.isNotBlank() },
                latitude = latitude,
                longitude = longitude,
                locationAddress = locationAddress
            )
            when (val res = repository.registerPublisher(req)) {
                is RepoResult.Success -> {
                    val uid = res.data.uid.ifBlank {
                        FleearnDomainEngine.generateUid(res.data.serialNumber, mobile)
                    }
                    _uiState.update { it.copy(isLoading = false, generatedUidResult = uid) }
                }
                is RepoResult.Error -> {
                    val cleanMsg = res.message.substringAfter("PUBLISHER_LOCATION_REQUIRED:").trim()
                    _uiState.update { it.copy(isLoading = false, errorBanner = cleanMsg) }
                }
            }
        }
    }

    fun clearGeneratedUid() {
        _uiState.update { it.copy(generatedUidResult = null, errorBanner = null) }
    }

    fun resetPin(uid: String, contactVerification: String, mfaCode: String?, newPin: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null) }
            val req = ResetPinRequest(
                uid = uid.trim(),
                newPin = newPin.trim(),
                contactVerification = contactVerification.trim(),
                mfaCode = mfaCode?.trim()?.takeIf { it.isNotEmpty() }
            )
            when (val res = repository.resetPin(req)) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(isLoading = false, statusBanner = "PIN reset successful. Please login.")
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun refreshSessionData() {
        viewModelScope.launch {
            launch { repository.publishMyE2EPublicKey() }
            when (val home = repository.fetchHomeFeed()) {
                is RepoResult.Success -> {
                    val triggerPopup = maybeTriggerUpdatePopup(home.data.appUpdatePopup, _uiState.value.preferences)
                    _uiState.update {
                        syncQuizState(
                            it.copy(
                                currentUser = home.data.profile,
                                homeBanners = home.data.homeBanners,
                                targetProgress = home.data.targetProgress,
                                companyConfig = home.data.companyConfig,
                                ratesConfig = home.data.ratesConfig,
                                lastQuizAttemptAtMs = home.data.lastQuizAttemptAtMs,
                                unreadNotificationCount = home.data.unreadNotificationCount,
                                withdrawBanks = home.data.withdrawBanks,
                                appUpdatePopup = home.data.appUpdatePopup,
                                showUpdatePopupDialog = it.showUpdatePopupDialog || triggerPopup
                            )
                        )
                    }
                    syncBgmForCurrentState()
                    checkAndEnforceMaintenance(home.data.profile, home.data.ratesConfig)
                    refreshRoleWorkspace(home.data.profile.role, fetchHomeFeedInUserFeeds = false)
                }
                is RepoResult.Error -> Unit
            }
        }
    }

    private fun refreshRoleWorkspace(role: UserRole, fetchHomeFeedInUserFeeds: Boolean = true) {
        when (role) {
            UserRole.USER -> {
                _uiState.update { it.copy(adminDashboard = null, publisherDashboard = null) }
                loadUserFeeds(includeHomeFeed = fetchHomeFeedInUserFeeds)
            }
            UserRole.PUBLISHER -> {
                _uiState.update { it.copy(adminDashboard = null) }
                loadPublisherDashboard()
                loadNotices()
                loadPublisherChats()
                loadAudioCatalog()
            }
            UserRole.MODERATOR, UserRole.ADMIN, UserRole.SUPER_ADMIN -> {
                loadAdminDashboard()
                loadAudioCatalog()
            }
        }
    }

    fun loadUserFeeds(includeHomeFeed: Boolean = true) {
        viewModelScope.launch {
            if (includeHomeFeed) {
                launch {
                    val res = repository.fetchHomeFeed()
                    if (res is RepoResult.Success) {
                        val triggerPopup = maybeTriggerUpdatePopup(res.data.appUpdatePopup, _uiState.value.preferences)
                        _uiState.update {
                            syncQuizState(
                                it.copy(
                                    currentUser = res.data.profile,
                                    homeBanners = res.data.homeBanners,
                                    targetProgress = res.data.targetProgress,
                                    companyConfig = res.data.companyConfig,
                                    ratesConfig = res.data.ratesConfig,
                                    lastQuizAttemptAtMs = res.data.lastQuizAttemptAtMs,
                                    unreadNotificationCount = res.data.unreadNotificationCount,
                                    withdrawBanks = res.data.withdrawBanks,
                                    appUpdatePopup = res.data.appUpdatePopup,
                                    showUpdatePopupDialog = it.showUpdatePopupDialog || triggerPopup
                                )
                            )
                        }
                        syncBgmForCurrentState()
                    }
                }
            }
            launch {
                val res = repository.fetchJobMarketplace()
                if (res is RepoResult.Success) _uiState.update { it.copy(jobMarketplace = res.data) }
            }
            launch {
                val res = repository.fetchResellingFeed()
                if (res is RepoResult.Success) _uiState.update { it.copy(resellingFeed = res.data) }
            }
            launch {
                val res = repository.fetchFeedPosts()
                if (res is RepoResult.Success) _uiState.update { it.copy(feedPosts = res.data) }
            }
            launch {
                val res = repository.fetchAudioCatalog()
                if (res is RepoResult.Success) _uiState.update { it.copy(audioTracks = res.data) }
            }
            launch { repository.pollAndDecryptMessages() }
        }
    }

    fun initiateNagorikDeposit(amountBdt: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isPreparingDeposit = true, errorBanner = null) }
            when (val res = repository.createNagorikDeposit(amountBdt)) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(isLoading = false, isPreparingDeposit = false, activeNagorikCheckout = res.data)
                }
                is RepoResult.Error -> _uiState.update {
                    it.copy(isLoading = false, isPreparingDeposit = false, errorBanner = res.message)
                }
            }
        }
    }

    fun completeNagorikCheckout(transactionRef: String, nagorikTxnId: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(activeNagorikCheckout = null, isLoading = true, errorBanner = null) }
            var res = repository.verifyDeposit(transactionRef, nagorikTxnId)
            var attempt = 0
            while (res is RepoResult.Error && attempt < 2 &&
                (res.message.contains("not completed", ignoreCase = true) ||
                    res.message.contains("incomplete", ignoreCase = true))
            ) {
                attempt += 1
                kotlinx.coroutines.delay(1600L)
                res = repository.verifyDeposit(transactionRef, nagorikTxnId)
            }
            when (val finalRes = res) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentUser = finalRes.data,
                            statusBanner = "Deposit verified and credited to your balance!"
                        )
                    }
                    loadTransactions()
                    when (finalRes.data.role) {
                        UserRole.USER -> loadUserFeeds()
                        UserRole.PUBLISHER -> loadPublisherDashboard()
                        else -> loadAdminDashboard()
                    }
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = finalRes.message) }
            }
        }
    }

    fun dismissNagorikCheckout() {
        _uiState.update { it.copy(activeNagorikCheckout = null) }
    }

    fun submitWithdraw(
        method: String,
        walletNumber: String,
        amountBdt: Double,
        pin: String,
        bankDetails: BankDetailsPayload? = null
    ) {
        val user = _uiState.value.currentUser ?: return
        val banks = _uiState.value.withdrawBanks
        val bankEnabled = when (method.lowercase()) {
            "bkash" -> banks.bkashEnabled
            "nagad" -> banks.nagadEnabled
            "redotpay" -> banks.redotpayEnabled
            else -> banks.swiftEnabled
        }
        if (!bankEnabled) {
            _uiState.update { it.copy(errorBanner = "এই ব্যাংক উইথড্র বন্ধ রয়েছে") }
            return
        }
        val err = FleearnDomainEngine.validateWithdrawal(
            amountBdt = amountBdt,
            plan = user.activePlan,
            monthlyWithdrawsUsed = user.monthlyWithdrawalsUsed,
            balanceBdt = user.balanceBdt,
            planExpired = user.planExpired
        )
        if (err != null) {
            _uiState.update { it.copy(errorBanner = err) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null) }
            when (val res = repository.submitWithdraw(WithdrawSubmitRequest(method, walletNumber, amountBdt, pin, bankDetails))) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentUser = res.data,
                        statusBanner = "উইথড্র রিকোয়েস্ট জমা হয়েছে (১–৩৬ ঘন্টার মধ্যে ম্যানুয়ালি প্রসেস হবে)।"
                    )
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun sendMoney(receiverUid: String, amountBdt: Double, pin: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null) }
            when (val res = repository.sendMoney(SendMoneyRequest(receiverUid, amountBdt, pin))) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentUser = res.data,
                        statusBanner = "Sent ${amountBdt.toInt()} BDT (+10 BDT fee) to $receiverUid"
                    )
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun validatePromoCode(code: String) {
        val clean = code.trim()
        if (clean.isBlank()) {
            _uiState.update { it.copy(appliedPromoValidation = null, errorBanner = "Enter a promo code first.") }
            return
        }
        viewModelScope.launch {
            when (val res = repository.validatePromoCode(clean)) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(
                        appliedPromoValidation = res.data,
                        statusBanner = if (res.data.valid) "Promo '${res.data.code}' applied (-${res.data.discountBdt} BDT)!" else null,
                        errorBanner = if (!res.data.valid) (res.data.message ?: "Invalid or inactive promo code.") else null
                    )
                }
                is RepoResult.Error -> _uiState.update { it.copy(appliedPromoValidation = null, errorBanner = res.message) }
            }
        }
    }

    fun clearPromoValidation() {
        _uiState.update { it.copy(appliedPromoValidation = null) }
    }

    fun purchasePlan(planTier: PlanTier, promoCode: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null) }
            when (val res = repository.purchaseOrUpgradePlan(planTier, promoCode)) {
                is RepoResult.Success -> {
                    val dtFmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
                    val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
                    val purchasedAt = if (res.data.purchasedAtMs > 0L) res.data.purchasedAtMs else System.currentTimeMillis()
                    val expiresAt = if (res.data.expiresAtMs > 0L) res.data.expiresAtMs else purchasedAt + 30L * 86_400_000L
                    val receipt = VerifiedWelcomeInfo(
                        userName = res.data.profile.name,
                        uid = res.data.profile.uid,
                        planName = planTier.displayName,
                        purchasedAtFormatted = dtFmt.format(Date(purchasedAt)),
                        planPriceBdt = res.data.originalPriceBdt.takeIf { it > 0.0 } ?: planTier.lifetimePriceBdt,
                        discountBdt = res.data.discountBdt,
                        netPaidBdt = res.data.netPaidBdt.takeIf { it > 0.0 } ?: planTier.lifetimePriceBdt,
                        expiresAtFormatted = dateFmt.format(Date(expiresAt))
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentUser = res.data.profile,
                            appliedPromoValidation = null,
                            verifiedWelcomeInfo = receipt,
                            statusBanner = "${planTier.displayName} plan activated!"
                        )
                    }
                    loadTransactions()
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun renewPlan() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null) }
            when (val res = repository.renewPlan()) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(isLoading = false, currentUser = res.data, statusBanner = "Plan renewed successfully")
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun loadTransactions() {
        viewModelScope.launch {
            when (val res = repository.fetchTransactions(30)) {
                is RepoResult.Success -> _uiState.update { it.copy(transactions = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun loadReferrals() {
        viewModelScope.launch {
            when (val res = repository.fetchReferrals()) {
                is RepoResult.Success -> _uiState.update { it.copy(referrals = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun claimTargetOrBonus(type: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = repository.claimTargetOrStreak(type)) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(isLoading = false, currentUser = res.data, statusBanner = "Bonus claimed!")
                    }
                    loadUserFeeds()
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun loadNotices() {
        viewModelScope.launch {
            when (val res = repository.fetchNotices()) {
                is RepoResult.Success -> _uiState.update { it.copy(notices = res.data) }
                is RepoResult.Error -> Unit
            }
        }
    }

    fun loadLeaderboard(teamName: String? = null) {
        viewModelScope.launch {
            when (val res = repository.fetchLeaderboard(teamName)) {
                is RepoResult.Success -> _uiState.update { it.copy(leaderboard = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun createTeam(
        name: String,
        description: String = "",
        teamLink: String = "",
        leaderTelegram: String = "",
        admin1Telegram: String = "",
        admin2Telegram: String = ""
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val req = CreateTeamRequest(
                teamName = name,
                description = description,
                teamLink = teamLink,
                leaderTelegram = leaderTelegram,
                admin1Telegram = admin1Telegram,
                admin2Telegram = admin2Telegram
            )
            when (val res = repository.createTeam(req)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, statusBanner = "Team '${res.data.name}' created!") }
                    refreshSessionData()
                    loadMyTeamMembers()
                    loadPublicTeams()
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun switchTeam(teamName: String) {
        val clean = teamName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = repository.joinOrSwitchTeam(clean)) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentUser = res.data,
                            statusBanner = "আপনি '${res.data.teamName}' টিমে যুক্ত হয়েছেন!"
                        )
                    }
                    loadMyTeamMembers()
                    loadPublicTeams()
                    refreshSessionData()
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun loadMyTeamMembers() {
        viewModelScope.launch {
            when (val res = repository.fetchMyTeamMembers()) {
                is RepoResult.Success -> _uiState.update { it.copy(myTeamMembers = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun submitTypingJob(articleText: String) {
        val err = FleearnDomainEngine.validateTypingArticle(articleText)
        if (err != null) {
            _uiState.update { it.copy(errorBanner = err) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = repository.submitTypingJob(articleText)) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(isLoading = false, statusBanner = "Article submitted for Admin review (+50 Poisha upon approval).")
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun claimAdViewReward() {
        val user = _uiState.value.currentUser ?: return
        if (!FleearnDomainEngine.canPerformWork(user)) {
            _uiState.update { it.copy(errorBanner = "কাজ শুরু করতে প্রথমে একটি প্ল্যান অ্যাক্টিভ করুন।") }
            return
        }
        val reward = FleearnDomainEngine.adRewardForPlan(user.activePlan, user.planExpired)
        val poisha = (reward * 100).toInt()
        viewModelScope.launch {
            when (val res = repository.claimAdViewReward()) {
                is RepoResult.Success -> {
                    repository.recordAdViewTimestamp(System.currentTimeMillis())
                    _uiState.update {
                        it.copy(currentUser = res.data, statusBanner = "${String.format("%.2f", reward)} BDT ($poisha পয়সা) Ad View reward added!")
                    }
                }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun recordAdImpression(adId: String) {
        if (adId.isBlank()) return
        viewModelScope.launch {
            repository.recordAdImpression(adId)
        }
    }

    fun lockAdViewSlot(slotIndex: Int) {
        val user = _uiState.value.currentUser ?: return
        if (slotIndex !in 0 until FleearnDomainEngine.AD_VIEW_DAILY_LIMIT) return
        val today = todayDateKey()
        val nowMs = System.currentTimeMillis()
        val currentMap = parseAdViewStates(_uiState.value.preferences.adViewStatesJson).toMutableMap()
        val existing = currentMap[user.uid]
        val prev = if (existing != null && (existing.cycleStartedAtMs == 0L || (nowMs - existing.cycleStartedAtMs) < FleearnDomainEngine.AD_VIEW_COOLDOWN_MS)) {
            existing
        } else {
            DailyAdViewState(uid = user.uid, dateKey = today)
        }
        val nextSlots = normalizeAdSlotStatuses(prev.slotStatuses).toMutableList()
        if (nextSlots[slotIndex] != "PENDING") return
        nextSlots[slotIndex] = "LOCKED"
        val updated = prev.copy(
            dateKey = today,
            slotStatuses = nextSlots,
            cycleStartedAtMs = if (prev.cycleStartedAtMs > 0L) prev.cycleStartedAtMs else nowMs
        )
        currentMap[user.uid] = updated
        _uiState.update {
            it.copy(
                dailyAdViewState = updated,
                errorBanner = "২ মিনিট পূর্ণ হওয়ার আগেই ব্যাক করায় রিওয়ার্ড দেওয়া হয়নি এবং এই লিংকটি ৪০ মিনিটের জন্য লকড হয়ে গেছে।"
            )
        }
        viewModelScope.launch {
            repository.saveAdViewStatesJson(adViewMapAdapter.toJson(currentMap))
        }
    }

    fun completeAdViewSlot(slotIndex: Int) {
        val user = _uiState.value.currentUser ?: return
        if (!FleearnDomainEngine.canPerformWork(user)) {
            _uiState.update { it.copy(errorBanner = "কাজ শুরু করতে প্রথমে একটি প্ল্যান অ্যাক্টিভ করুন।") }
            return
        }
        if (slotIndex !in 0 until FleearnDomainEngine.AD_VIEW_DAILY_LIMIT) return
        val today = todayDateKey()
        val nowMs = System.currentTimeMillis()
        val reward = FleearnDomainEngine.adRewardForPlan(user.activePlan, user.planExpired)
        val poisha = (reward * 100).toInt()
        val currentMap = parseAdViewStates(_uiState.value.preferences.adViewStatesJson).toMutableMap()
        val existing = currentMap[user.uid]
        val prev = if (existing != null && (existing.cycleStartedAtMs == 0L || (nowMs - existing.cycleStartedAtMs) < FleearnDomainEngine.AD_VIEW_COOLDOWN_MS)) {
            existing
        } else {
            DailyAdViewState(uid = user.uid, dateKey = today)
        }
        val nextSlots = normalizeAdSlotStatuses(prev.slotStatuses).toMutableList()
        if (nextSlots[slotIndex] != "PENDING") return

        viewModelScope.launch {
            when (val res = repository.claimAdViewReward()) {
                is RepoResult.Success -> {
                    nextSlots[slotIndex] = "COMPLETED"
                    val updated = prev.copy(
                        dateKey = today,
                        slotStatuses = nextSlots,
                        cycleStartedAtMs = if (prev.cycleStartedAtMs > 0L) prev.cycleStartedAtMs else nowMs
                    )
                    currentMap[user.uid] = updated
                    repository.recordAdViewTimestamp(nowMs)
                    repository.saveAdViewStatesJson(adViewMapAdapter.toJson(currentMap))
                    _uiState.update {
                        it.copy(
                            currentUser = res.data,
                            dailyAdViewState = updated,
                            statusBanner = "অভিনন্দন! $poisha পয়সা (${String.format("%.2f", reward)} BDT) আপনার অ্যাকাউন্টে যোগ হয়েছে।"
                        )
                    }
                }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun submitQuizAnswer(selectedIndex: Int) {
        val user = _uiState.value.currentUser ?: return
        if (!FleearnDomainEngine.canPerformWork(user)) {
            _uiState.update { it.copy(errorBanner = "কুইজ খেলতে প্রথমে একটি প্ল্যান অ্যাক্টিভ করুন।") }
            return
        }
        val today = todayDateKey()
        val nowMs = System.currentTimeMillis()
        val questions = QuizBank.dailyQuestionsForDate(today)
        val currentMap = parseQuizStates(_uiState.value.preferences.quizStatesJson).toMutableMap()
        val prev = _uiState.value.dailyQuizState.takeIf { it.uid == user.uid } ?: DailyQuizState(uid = user.uid, dateKey = today)
        val cooldownMs = FleearnDomainEngine.quizCooldownMsForPlan(user.activePlan, user.planExpired)
        val inCooldown = prev.lastAttemptAtMs > 0L && (nowMs - prev.lastAttemptAtMs) < cooldownMs && (prev.lockedWrong || prev.rewardClaimed)
        if (inCooldown || prev.lockedWrong || prev.rewardClaimed || prev.answeredCount >= QuizBank.DAILY_QUESTION_LIMIT) {
            return
        }
        val q = questions.getOrNull(prev.answeredCount) ?: return
        val isCorrect = selectedIndex == q.correctIndex
        val nextState = if (isCorrect) {
            val nextCorrect = prev.correctCount + 1
            val completedAll = nextCorrect >= QuizBank.DAILY_QUESTION_LIMIT
            prev.copy(
                dateKey = today,
                answeredCount = prev.answeredCount + 1,
                correctCount = nextCorrect,
                rewardClaimed = completedAll,
                lastAttemptAtMs = if (completedAll) nowMs else prev.lastAttemptAtMs
            )
        } else {
            prev.copy(
                dateKey = today,
                answeredCount = prev.answeredCount + 1,
                lockedWrong = true,
                rewardClaimed = false,
                lastAttemptAtMs = nowMs
            )
        }
        currentMap[user.uid] = nextState
        viewModelScope.launch {
            quizMapAdapter.toJson(currentMap)?.let { repository.saveQuizStatesJson(it) }
            _uiState.update {
                it.copy(
                    dailyQuizState = nextState,
                    lastQuizAttemptAtMs = if (nextState.lastAttemptAtMs > 0L) nextState.lastAttemptAtMs else it.lastQuizAttemptAtMs
                )
            }
            if (!isCorrect) {
                repository.creditQuizReward(today, nextState.correctCount, 0.0, timedOutOrWrong = true)
                _uiState.update {
                    it.copy(errorBanner = "ভুল উত্তর! এই সেশনের কুইজ লক হয়ে গেছে।")
                }
            } else if (nextState.rewardClaimed) {
                when (val res = repository.creditQuizReward(today, QuizBank.DAILY_QUESTION_LIMIT, QuizBank.DAILY_REWARD_BDT, timedOutOrWrong = false)) {
                    is RepoResult.Success -> _uiState.update {
                        it.copy(
                            currentUser = res.data,
                            statusBanner = "5/5 সঠিক! ৫০ পয়সা (0.50 BDT) আপনার ওয়ালেটে যোগ হয়েছে!"
                        )
                    }
                    is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
                }
            } else {
                _uiState.update {
                    it.copy(statusBanner = "সঠিক উত্তর! (${nextState.correctCount}/${QuizBank.DAILY_QUESTION_LIMIT})")
                }
            }
        }
    }

    fun handleQuizTimeout() {
        val user = _uiState.value.currentUser ?: return
        val prev = _uiState.value.dailyQuizState
        if (prev.lockedWrong || prev.rewardClaimed || prev.answeredCount >= QuizBank.DAILY_QUESTION_LIMIT) return
        val today = todayDateKey()
        val nowMs = System.currentTimeMillis()
        val currentMap = parseQuizStates(_uiState.value.preferences.quizStatesJson).toMutableMap()
        val nextState = prev.copy(
            dateKey = today,
            answeredCount = prev.answeredCount + 1,
            lockedWrong = true,
            rewardClaimed = false,
            lastAttemptAtMs = nowMs
        )
        currentMap[user.uid] = nextState
        viewModelScope.launch {
            quizMapAdapter.toJson(currentMap)?.let { repository.saveQuizStatesJson(it) }
            _uiState.update { it.copy(dailyQuizState = nextState, lastQuizAttemptAtMs = nowMs) }
            repository.creditQuizReward(today, nextState.correctCount, 0.0, timedOutOrWrong = true)
            _uiState.update {
                it.copy(errorBanner = "২০ সেকেন্ড সময় শেষ! এই সেশনের কুইজ লক হয়ে গেছে।")
            }
        }
    }

    fun loadSmmPlatforms() {
        viewModelScope.launch {
            when (val res = repository.fetchSmmPlatforms()) {
                is RepoResult.Success -> _uiState.update { it.copy(smmPlatforms = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun claimSmmEmail(platformId: String) {
        _uiState.update { it.copy(errorBanner = "SMM Email option has been disabled.") }
    }

    fun submitSmmOrder(platformId: String, credential: String, password: String) {
        submitDynamicSmmOrder(
            platformId = platformId,
            entries = listOf(
                SmmFieldEntry("Credential", credential),
                SmmFieldEntry("Password", password)
            ).filter { it.value.isNotBlank() }
        )
    }

    fun submitDynamicSmmOrder(platformId: String, entries: List<SmmFieldEntry>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val req = SmmOrderSubmitRequest(
                platformId = platformId,
                credential = entries.getOrNull(0)?.value.orEmpty(),
                password = entries.getOrNull(1)?.value.orEmpty(),
                entries = entries
            )
            when (val res = repository.submitSmmOrder(req)) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(isLoading = false, statusBanner = "SMM submission sent! You can submit again anytime.")
                    }
                    loadSmmPlatforms()
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun setJobRegionFilter(region: String) {
        _uiState.update { it.copy(jobRegionFilter = region) }
    }

    fun setJobRateSort(sort: String) {
        _uiState.update { it.copy(jobRateSort = sort) }
    }

    fun setResellRegionFilter(region: String) {
        _uiState.update { it.copy(resellRegionFilter = region) }
    }

    fun createMicroJobWithUploads(
        title: String,
        description: String,
        categoryId: String,
        thumbnailUris: List<Uri>,
        pricePerSlot: Double,
        totalSlots: Int,
        regionType: String = "LOCAL",
        categoryName: String = "",
        proofFields: List<MicroJobProofField> = emptyList()
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null) }
            val uploadedUrls = mutableListOf<String>()
            for (uri in thumbnailUris.take(5)) {
                val up = repository.uploadUriToR2(uri, "jobs")
                if (up is RepoResult.Success) uploadedUrls.add(up.data)
            }
            val req = CreateMicroJobRequest(
                title = title,
                description = description,
                categoryId = categoryId,
                categoryName = categoryName.ifBlank { categoryId },
                thumbnails = uploadedUrls,
                proofFields = proofFields,
                pricePerSlotBdt = pricePerSlot,
                totalSlots = totalSlots,
                regionType = regionType
            )
            when (val res = repository.createMicroJob(req)) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(isLoading = false, statusBanner = "Micro job posted (+10% platform fee applied).")
                    }
                    loadUserFeeds()
                    loadUserPostedJobs()
                    if (_uiState.value.currentUser?.role == UserRole.PUBLISHER) {
                        loadPublisherDashboard()
                    }
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun submitMicroJobProof(
        jobId: String,
        proofText: String,
        proofUri: Uri?,
        proofEntries: List<MicroJobProofEntry> = emptyList()
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            var mediaUrl: String? = null
            if (proofUri != null) {
                val up = repository.uploadUriToR2(proofUri, "job_proofs")
                if (up is RepoResult.Success) mediaUrl = up.data
            }
            when (val res = repository.submitMicroJob(JobSubmissionRequest(jobId, proofText, mediaUrl, proofEntries))) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(isLoading = false, statusBanner = "Job proof submitted for review.")
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun loadUserPostedJobs() {
        viewModelScope.launch {
            when (val res = repository.fetchPostedJobSubmissions()) {
                is RepoResult.Success -> _uiState.update { it.copy(userPostedJobs = res.data) }
                is RepoResult.Error -> Unit
            }
        }
    }

    fun reviewUserPostedJobSubmission(submissionId: String, status: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = repository.reviewPostedJobSubmission(submissionId, status)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, statusBanner = "Job submission $status") }
                    loadUserPostedJobs()
                    refreshSessionData()
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun submitMobileRecharge(operatorName: String, mobileNumber: String, amountBdt: Double, driveOfferId: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = repository.submitMobileRecharge(RechargeSubmitRequest(operatorName, mobileNumber, amountBdt, driveOfferId))) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(isLoading = false, currentUser = res.data, statusBanner = "রিচার্জ/ড্রাইভ রিকোয়েস্ট জমা হয়েছে (১–৩৬ ঘন্টার মধ্যে ম্যানুয়ালি প্রসেস হবে)।")
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun submitGameTopUp(gameName: String, packageId: String, playerUid: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = repository.submitGameTopUp(TopUpSubmitRequest(gameName, packageId, playerUid))) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(isLoading = false, currentUser = res.data, statusBanner = "টপ-আপ রিকোয়েস্ট জমা হয়েছে (১–৩৬ ঘন্টার মধ্যে ম্যানুয়ালি প্রসেস হবে)।")
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun searchReselling(category: String? = null, code: String? = null) {
        viewModelScope.launch {
            when (val res = repository.fetchResellingFeed(category, code)) {
                is RepoResult.Success -> _uiState.update { it.copy(resellingFeed = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun placeResellOrder(
        product: ResellProduct,
        name: String,
        mobile: String,
        address: String,
        email: String?,
        customerVillage: String = "",
        customerUpazila: String = "",
        customerDistrict: String = "",
        customerDivision: String = "",
        customerCountry: String = "",
        customerGender: String = "",
        selectedVariants: List<SmmFieldEntry> = emptyList()
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val req = ResellOrderRequest(
                productId = product.id,
                customerName = name,
                customerMobile = mobile,
                customerAddress = address,
                customerEmail = email?.takeIf { it.isNotBlank() },
                customerVillage = customerVillage,
                customerUpazila = customerUpazila,
                customerDistrict = customerDistrict,
                customerDivision = customerDivision,
                customerCountry = customerCountry,
                customerGender = customerGender,
                selectedVariants = selectedVariants
            )
            when (val res = repository.placeResellOrder(req)) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusBanner = "অর্ডার প্লেস হয়েছে (${product.resellPriceBdt.toInt()} BDT ডেবিট হয়েছে)। পাবলিশার ডেলিভারি কনফার্ম করলে ক্যাশব্যাক আনলক হবে।"
                        )
                    }
                    refreshSessionData()
                    loadResellOrders()
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun loadPublisherChat(buyerUid: String, publisherUid: String) {
        viewModelScope.launch {
            when (val res = repository.fetchPublisherChat(buyerUid, publisherUid)) {
                is RepoResult.Success -> _uiState.update { it.copy(activePublisherChatMessages = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun sendPublisherChatText(buyerUid: String, publisherUid: String, contextId: String = "", text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            val req = SendPublisherChatRequest(
                buyerUid = buyerUid,
                publisherUid = publisherUid,
                contextId = contextId,
                messageType = "TEXT",
                content = text.trim()
            )
            when (val res = repository.sendPublisherChat(req)) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(activePublisherChatMessages = it.activePublisherChatMessages + res.data)
                }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun sendPublisherChatVoice(
        buyerUid: String,
        publisherUid: String,
        contextId: String = "",
        audioFile: File,
        durationSec: Int
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusBanner = "Sending voice note...") }
            when (val up = repository.uploadFileToR2(audioFile, "audio/mp4", "publisher_chat_voice")) {
                is RepoResult.Success -> {
                    val req = SendPublisherChatRequest(
                        buyerUid = buyerUid,
                        publisherUid = publisherUid,
                        contextId = contextId,
                        messageType = "VOICE",
                        content = up.data,
                        voiceDurationSec = durationSec.coerceAtLeast(1)
                    )
                    when (val res = repository.sendPublisherChat(req)) {
                        is RepoResult.Success -> _uiState.update {
                            it.copy(activePublisherChatMessages = it.activePublisherChatMessages + res.data, statusBanner = null)
                        }
                        is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message, statusBanner = null) }
                    }
                }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = up.message, statusBanner = null) }
            }
            runCatching { audioFile.delete() }
        }
    }

    fun loadResellOrders() {
        viewModelScope.launch {
            when (val res = repository.fetchMyResellOrders()) {
                is RepoResult.Success -> _uiState.update { it.copy(myResellOrders = res.data) }
                is RepoResult.Error -> Unit
            }
        }
    }

    fun toggleFavoriteProduct(product: ResellProduct, saved: Boolean) {
        viewModelScope.launch { repository.toggleFavorite(product, saved) }
    }

    fun updateProfile(address: String, gender: String, age: Int, country: String, nid: String?, fatherName: String?, newPhotoUri: Uri?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            var photoUrl = _uiState.value.currentUser?.profilePhotoUrl
            if (newPhotoUri != null) {
                when (val up = repository.uploadUriToR2(newPhotoUri, "avatars")) {
                    is RepoResult.Success -> photoUrl = up.data
                    is RepoResult.Error -> {
                        _uiState.update { it.copy(isLoading = false, errorBanner = up.message) }
                        return@launch
                    }
                }
            }
            val req = UpdateProfileRequest(address, gender, age, country, nid, fatherName, photoUrl)
            when (val res = repository.updateProfile(req)) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(isLoading = false, currentUser = res.data, statusBanner = "Profile updated.")
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun updatePin(oldPin: String, newPin: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = repository.updatePin(UpdatePinRequest(oldPin, newPin))) {
                is RepoResult.Success -> {
                    sessionVerifiedPin = newPin.trim()
                    val user = _uiState.value.currentUser
                    if (user != null && _uiState.value.isCurrentUserBiometricEnabled) {
                        BiometricAuthManager.encryptPin(newPin.trim())?.let { enc ->
                            repository.setBiometricEnrollment(user.uid, user.name, user.profilePhotoUrl, enc)
                        }
                    }
                    _uiState.update { it.copy(isLoading = false, statusBanner = "PIN updated.") }
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun toggleUserTotp(secretBase32: String?, code: String?, enable: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorBanner = null) }
            when (val res = repository.toggleUserTotp(secretBase32, code, enable)) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentUser = res.data,
                        statusBanner = res.message ?: if (enable) "2FA enabled." else "2FA disabled."
                    )
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun submitSupportOrReport(type: String, title: String, desc: String, telegram: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = repository.submitSupportOrReport(SupportOrReportRequest(type, title, desc, telegram))) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(isLoading = false, statusBanner = "$type ticket submitted! Our team will reach out on Telegram.")
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun submitFeedback(stars: Int, comment: String) {
        viewModelScope.launch {
            when (val res = repository.submitFeedback(stars, comment)) {
                is RepoResult.Success -> _uiState.update { it.copy(statusBanner = "Thank you for your $stars-star feedback!") }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun logout() {
        sessionVerifiedPin = null
        viewModelScope.launch {
            AudioPlayerManager.stopAll()
            sfuManager.endCall()
            repository.logout()
            _uiState.update {
                it.copy(
                    currentUser = null,
                    adminDashboard = null,
                    publisherDashboard = null,
                    transactions = emptyList(),
                    referrals = null,
                    myResellOrders = emptyList(),
                    activeGroupMessages = emptyList(),
                    activeGroupInfo = null,
                    incomingSfuCall = null,
                    incomingP2pCall = null,
                    activePeerLookup = null,
                    pendingUserPostLoginLocationUid = null,
                    statusBanner = "Logged out safely."
                )
            }
        }
    }

    fun switchSavedAccount(entry: SavedAccountEntry) {
        sessionVerifiedPin = null
        viewModelScope.launch {
            AudioPlayerManager.stopAll()
            sfuManager.endCall()
            repository.switchToSavedAccount(entry)
            _uiState.update {
                it.copy(
                    adminDashboard = null,
                    publisherDashboard = null,
                    transactions = emptyList(),
                    referrals = null,
                    myResellOrders = emptyList(),
                    activeGroupMessages = emptyList(),
                    activeGroupInfo = null,
                    pendingUserPostLoginLocationUid = null,
                    statusBanner = "অ্যাকাউন্ট সুইচ করা হয়েছে (${entry.name})"
                )
            }
            refreshSessionData()
        }
    }

    fun removeSavedAccount(uid: String) {
        viewModelScope.launch {
            repository.removeSavedAccount(uid)
        }
    }

    fun deleteAccount(pin: String) {
        val deletedUid = _uiState.value.currentUser?.uid
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = repository.deleteAccount(pin)) {
                is RepoResult.Success -> {
                    sessionVerifiedPin = null
                    if (!deletedUid.isNullOrBlank()) {
                        repository.removeBiometricEnrollment(deletedUid)
                    }
                    AudioPlayerManager.stopAll()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentUser = null,
                            adminDashboard = null,
                            publisherDashboard = null,
                            transactions = emptyList(),
                            referrals = null,
                            myResellOrders = emptyList(),
                            activeGroupMessages = emptyList(),
                            activeGroupInfo = null,
                            pendingUserPostLoginLocationUid = null,
                            statusBanner = "Account deleted permanently."
                        )
                    }
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    // --- Feed, Audio, Notifications, Update Popup ---
    fun loadFeedPosts() {
        viewModelScope.launch {
            when (val res = repository.fetchFeedPosts()) {
                is RepoResult.Success -> _uiState.update { it.copy(feedPosts = res.data) }
                is RepoResult.Error -> Unit
            }
        }
    }

    fun loadAudioCatalog() {
        viewModelScope.launch {
            when (val res = repository.fetchAudioCatalog()) {
                is RepoResult.Success -> _uiState.update { it.copy(audioTracks = res.data) }
                is RepoResult.Error -> Unit
            }
        }
    }

    fun setBgmSettings(enabled: Boolean, track: AudioTrackItem?) {
        val me = _uiState.value.currentUser
        val hasPremium = me != null && me.activePlan == PlanTier.PREMIUM && !me.planExpired
        if (!hasPremium && enabled) {
            _uiState.update { it.copy(errorBanner = "ব্যাকগ্রাউন্ড মিউজিক শুধুমাত্র প্রিমিয়াম প্ল্যানের জন্য।") }
            return
        }
        viewModelScope.launch {
            val url = track?.audioUrl ?: _uiState.value.preferences.selectedBgmUrl
            val title = track?.title ?: _uiState.value.preferences.selectedBgmTitle
            repository.setBgmSettings(enabled, url, title)
            _uiState.update {
                it.copy(statusBanner = if (enabled) "ব্যাকগ্রাউন্ড মিউজিক চালু হয়েছে" else "ব্যাকগ্রাউন্ড মিউজিক বন্ধ করা হয়েছে")
            }
        }
    }

    fun selectCallerTune(track: AudioTrackItem?) {
        val me = _uiState.value.currentUser
        val hasPremium = me != null && me.activePlan == PlanTier.PREMIUM && !me.planExpired
        if (!hasPremium) {
            _uiState.update { it.copy(errorBanner = "কলার টিউন শুধুমাত্র প্রিমিয়াম প্ল্যানের জন্য।") }
            return
        }
        viewModelScope.launch {
            when (val res = repository.setCallerTune(track?.audioUrl)) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(
                        currentUser = res.data,
                        statusBanner = if (track != null) "কলার টিউন '${track.title}' সেট হয়েছে!" else "কলার টিউন সরানো হয়েছে।"
                    )
                }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun loadNotifications() {
        viewModelScope.launch {
            when (val res = repository.fetchNotifications()) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(
                        notifications = res.data,
                        unreadNotificationCount = res.data.count { n -> !n.isRead }
                    )
                }
                is RepoResult.Error -> Unit
            }
        }
    }

    fun markNotificationsRead() {
        viewModelScope.launch {
            when (repository.markNotificationsRead()) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(
                        unreadNotificationCount = 0,
                        notifications = it.notifications.map { n -> n.copy(isRead = true) }
                    )
                }
                is RepoResult.Error -> Unit
            }
        }
    }

    fun dismissAppUpdatePopup() {
        _uiState.update { it.copy(showUpdatePopupDialog = false) }
    }

    // --- Publisher Operations ---
    fun loadPublisherDashboard() {
        viewModelScope.launch {
            when (val res = repository.fetchPublisherDashboard()) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(publisherDashboard = res.data, currentUser = res.data.profile)
                }
                is RepoResult.Error -> Unit
            }
        }
    }

    fun loadPublisherChats() {
        viewModelScope.launch {
            when (val res = repository.fetchPublisherChats()) {
                is RepoResult.Success -> _uiState.update { it.copy(publisherChats = res.data) }
                is RepoResult.Error -> Unit
            }
        }
    }

    fun createAdCampaign(title: String, mediaUri: Uri?, isVideo: Boolean, pkg: AdPackageOption, targetUrl: String? = null) {
        createAdCampaignByCode(title, mediaUri, isVideo, pkg.name, targetUrl)
    }

    fun createAdCampaignByCode(title: String, mediaUri: Uri?, isVideo: Boolean, packageCode: String, targetUrl: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val uri = mediaUri ?: run {
                _uiState.update { it.copy(isLoading = false, errorBanner = "Please select a banner image or video.") }
                return@launch
            }
            val up = repository.uploadUriToR2(uri, "ads")
            if (up !is RepoResult.Success) {
                _uiState.update { it.copy(isLoading = false, errorBanner = (up as RepoResult.Error).message) }
                return@launch
            }
            val req = CreateAdCampaignRequest(
                title = title,
                mediaUrl = up.data,
                isVideo = isVideo,
                packageCode = packageCode,
                targetUrl = targetUrl?.trim()?.takeIf { it.isNotBlank() }
            )
            when (val res = repository.createAdCampaign(req)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, statusBanner = "Ad campaign submitted for approval.") }
                    loadPublisherDashboard()
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun createProductPost(
        title: String,
        description: String,
        category: String,
        imageUris: List<Uri>,
        stockSlots: Int,
        adminPriceBdt: Double,
        resellPriceBdt: Double,
        variants: List<ProductVariantBox> = emptyList(),
        regionType: String = "LOCAL"
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val urls = mutableListOf<String>()
            for (u in imageUris.take(7)) {
                val up = repository.uploadUriToR2(u, "products")
                if (up is RepoResult.Success) urls.add(up.data)
            }
            val fee = FleearnDomainEngine.calculateProductPlacementFee(adminPriceBdt)
            val req = CreateProductPostRequest(
                title = title,
                description = description,
                category = category,
                images = urls,
                variants = variants,
                stockSlots = stockSlots,
                adminPriceBdt = adminPriceBdt,
                resellPriceBdt = resellPriceBdt,
                regionType = regionType
            )
            when (val res = repository.createProductPost(req)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, statusBanner = "Product posted (${String.format("%.2f", fee)} BDT 10% placement fee applied).") }
                    loadPublisherDashboard()
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun publisherReviewJobSubmission(submissionId: String, status: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = repository.reviewPublisherJobSubmission(submissionId, status)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, statusBanner = "Job submission $status") }
                    loadPublisherDashboard()
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    fun publisherConfirmResellOrder(orderId: String, status: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val res = repository.confirmPublisherResellOrder(orderId, status)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, statusBanner = "Resell order $status") }
                    loadPublisherDashboard()
                }
                is RepoResult.Error -> _uiState.update { it.copy(isLoading = false, errorBanner = res.message) }
            }
        }
    }

    // --- Discover E2E, Groups & Calls ---
    fun lookupPeerForDiscover(uid: String) {
        val trimmed = uid.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(activePeerLookup = null) }
            return
        }
        viewModelScope.launch {
            when (val res = repository.lookupPeer(trimmed)) {
                is RepoResult.Success -> _uiState.update { it.copy(activePeerLookup = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(activePeerLookup = null, errorBanner = res.message) }
            }
        }
    }

    fun loadDiscoverAdmins() {
        viewModelScope.launch {
            when (val res = repository.fetchDiscoverAdmins()) {
                is RepoResult.Success -> _uiState.update { it.copy(discoverAdmins = res.data) }
                is RepoResult.Error -> Unit
            }
        }
    }

    fun loadDiscoverGroups(code5: String? = null) {
        viewModelScope.launch {
            when (val res = repository.fetchDiscoverGroups(code5)) {
                is RepoResult.Success -> _uiState.update { it.copy(discoverGroups = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun joinDiscoverGroupInbox(groupId: String) {
        viewModelScope.launch {
            repository.addJoinedGroupId(groupId)
            when (val res = repository.joinDiscoverGroup(groupId)) {
                is RepoResult.Success -> _uiState.update { it.copy(activeGroupInfo = res.data) }
                is RepoResult.Error -> Unit
            }
            loadDiscoverGroups()
        }
    }

    fun leaveDiscoverGroupInbox(groupId: String) {
        viewModelScope.launch {
            repository.removeJoinedGroupId(groupId)
            repository.leaveDiscoverGroup(groupId)
            _uiState.update {
                if (it.activeGroupInfo?.groupId == groupId) it.copy(activeGroupInfo = null) else it
            }
            loadDiscoverGroups()
        }
    }

    fun loadDiscoverGroupInfo(groupId: String) {
        viewModelScope.launch {
            when (val res = repository.fetchDiscoverGroupInfo(groupId)) {
                is RepoResult.Success -> _uiState.update { it.copy(activeGroupInfo = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun clearDiscoverGroupInfo() {
        _uiState.update { it.copy(activeGroupInfo = null) }
    }

    fun loadDiscoverGroupMessages(groupId: String) {
        viewModelScope.launch {
            when (val res = repository.fetchDiscoverGroupMessages(groupId)) {
                is RepoResult.Success -> _uiState.update { it.copy(activeGroupMessages = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun sendDiscoverGroupMessage(groupId: String, text: String) {
        val me = _uiState.value.currentUser ?: return
        if (me.activePlan != PlanTier.PREMIUM || me.planExpired) {
            _uiState.update { it.copy(errorBanner = "Discover Group messaging requires an active Premium plan.") }
            return
        }
        viewModelScope.launch {
            when (val res = repository.sendDiscoverGroupMessage(SendGroupMessageRequest(groupId, "TEXT", text.trim()))) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(activeGroupMessages = it.activeGroupMessages + res.data)
                }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun sendDiscoverGroupAttachment(groupId: String, uri: Uri, kind: String) {
        val me = _uiState.value.currentUser ?: return
        if (me.activePlan != PlanTier.PREMIUM || me.planExpired) {
            _uiState.update { it.copy(errorBanner = "Group media attachments require an active Premium plan.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(statusBanner = "Uploading attachment...") }
            val fileName = repository.getDisplayNameFromUri(uri)
            when (val up = repository.uploadUriToR2(uri, "group_media")) {
                is RepoResult.Success -> {
                    val payload = "${up.data}|$fileName"
                    when (val res = repository.sendDiscoverGroupMessage(SendGroupMessageRequest(groupId, kind, payload))) {
                        is RepoResult.Success -> _uiState.update {
                            it.copy(activeGroupMessages = it.activeGroupMessages + res.data, statusBanner = null)
                        }
                        is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message, statusBanner = null) }
                    }
                }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = up.message, statusBanner = null) }
            }
        }
    }

    fun sendDiscoverGroupVoiceNote(groupId: String, audioFile: File, durationSec: Int) {
        val me = _uiState.value.currentUser ?: return
        if (me.activePlan != PlanTier.PREMIUM || me.planExpired) {
            runCatching { audioFile.delete() }
            _uiState.update { it.copy(errorBanner = "Voice messages require an active Premium plan.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(statusBanner = "Sending voice note...") }
            when (val up = repository.uploadFileToR2(audioFile, "audio/mp4", "group_voice")) {
                is RepoResult.Success -> {
                    val safeDuration = durationSec.coerceAtLeast(1)
                    val payload = "${up.data}|$safeDuration"
                    when (val res = repository.sendDiscoverGroupMessage(SendGroupMessageRequest(groupId, "VOICE", payload, safeDuration))) {
                        is RepoResult.Success -> _uiState.update {
                            it.copy(activeGroupMessages = it.activeGroupMessages + res.data, statusBanner = null)
                        }
                        is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message, statusBanner = null) }
                    }
                }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = up.message, statusBanner = null) }
            }
            runCatching { audioFile.delete() }
        }
    }

    fun startDiscoverGroupCall(groupId: String, groupName: String, isVideo: Boolean) {
        val me = _uiState.value.currentUser ?: return
        if (me.activePlan != PlanTier.PREMIUM || me.planExpired) {
            _uiState.update { it.copy(errorBanner = "Group Audio/Video calls require an active Premium plan.") }
            return
        }
        sfuManager.startOrJoinGroupCall(groupId = groupId, groupName = groupName, myUid = me.uid, isVideo = isVideo)
    }

    fun sendDiscoverMessage(peerUid: String, peerName: String, peerPubKey: String, text: String) {
        val me = _uiState.value.currentUser ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (me.activePlan != PlanTier.PREMIUM || me.planExpired) {
            _uiState.update { it.copy(errorBanner = "Discover inbox messaging is exclusive to the Premium plan.") }
            return
        }
        viewModelScope.launch {
            when (val res = repository.sendE2EMessage(me.uid, me.name, peerUid, peerName, peerPubKey, text, today)) {
                is RepoResult.Success -> Unit
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun startDiscoverCall(peerUid: String, peerName: String, isVideo: Boolean) {
        val me = _uiState.value.currentUser ?: return
        if (me.activePlan != PlanTier.PREMIUM || me.planExpired) {
            _uiState.update { it.copy(errorBanner = "Voice and Video calls require an active Premium plan.") }
            return
        }
        sfuManager.startCall(peerUid, peerName, isVideo)
        viewModelScope.launch {
            repository.saveCallLog(
                CallLogEntity(
                    id = "${System.currentTimeMillis()}_$peerUid",
                    peerUid = peerUid,
                    peerName = peerName,
                    isVideo = isVideo,
                    isOutgoing = true,
                    durationSeconds = 0,
                    status = "STARTED",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun acceptIncomingP2pCall(callInfo: P2pCallSignalInfo) {
        _uiState.update { it.copy(incomingP2pCall = null) }
        sfuManager.answerIncomingP2pCall(callInfo)
        viewModelScope.launch {
            repository.saveCallLog(
                CallLogEntity(
                    id = callInfo.callId,
                    peerUid = callInfo.callerUid,
                    peerName = callInfo.callerName,
                    isVideo = callInfo.isVideo,
                    isOutgoing = false,
                    durationSeconds = 0,
                    status = "CONNECTED",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun declineIncomingP2pCall(callInfo: P2pCallSignalInfo) {
        _uiState.update { it.copy(incomingP2pCall = null) }
        viewModelScope.launch {
            repository.rejectIncomingP2pCall(callInfo.callId)
        }
    }

    fun acceptIncomingCall(callInfo: SfuCallSessionInfo) {
        _uiState.update { it.copy(incomingSfuCall = null) }
        sfuManager.answerIncomingCall(callInfo)
        viewModelScope.launch {
            repository.saveCallLog(
                CallLogEntity(
                    id = callInfo.callId,
                    peerUid = callInfo.callerUid,
                    peerName = callInfo.callerName,
                    isVideo = callInfo.isVideo,
                    isOutgoing = false,
                    durationSeconds = 0,
                    status = "CONNECTED",
                    timestampMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun declineIncomingCall(callInfo: SfuCallSessionInfo) {
        _uiState.update { it.copy(incomingSfuCall = null) }
        viewModelScope.launch {
            repository.rejectIncomingSfuCall(callInfo.callId)
        }
    }

    fun postStory(mediaUri: Uri?, caption: String) {
        viewModelScope.launch {
            val url = if (mediaUri != null) {
                when (val up = repository.uploadUriToR2(mediaUri, "stories")) {
                    is RepoResult.Success -> up.data
                    is RepoResult.Error -> {
                        _uiState.update { it.copy(errorBanner = up.message) }
                        return@launch
                    }
                }
            } else ""
            when (val res = repository.postStory(url, caption)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(statusBanner = "Story published!") }
                    loadUserFeeds()
                }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message) }
            }
        }
    }

    fun sendDiscoverAttachment(
        peerUid: String,
        peerName: String,
        peerPubKey: String,
        uri: Uri,
        kind: String // IMAGE, VIDEO, FILE
    ) {
        val me = _uiState.value.currentUser ?: return
        if (me.activePlan != PlanTier.PREMIUM) {
            _uiState.update { it.copy(errorBanner = "Sending photos, videos, and files requires the Premium plan.") }
            return
        }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        viewModelScope.launch {
            _uiState.update { it.copy(statusBanner = "Uploading attachment...") }
            val fileName = repository.getDisplayNameFromUri(uri)
            when (val up = repository.uploadUriToR2(uri, "chat_media")) {
                is RepoResult.Success -> {
                    val payload = "${up.data}|$fileName"
                    when (val res = repository.sendE2EMessage(
                        myUid = me.uid,
                        myName = me.name,
                        peerUid = peerUid,
                        peerName = peerName,
                        peerPublicKeyBase64 = peerPubKey,
                        plaintext = payload,
                        dateKey = today,
                        messageType = kind
                    )) {
                        is RepoResult.Success -> _uiState.update { it.copy(statusBanner = null) }
                        is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message, statusBanner = null) }
                    }
                }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = up.message, statusBanner = null) }
            }
        }
    }

    fun sendDiscoverVoiceNote(
        peerUid: String,
        peerName: String,
        peerPubKey: String,
        audioFile: File,
        durationSec: Int
    ) {
        val me = _uiState.value.currentUser ?: return
        if (me.activePlan != PlanTier.PREMIUM) {
            runCatching { audioFile.delete() }
            _uiState.update { it.copy(errorBanner = "Voice messages require the Premium plan.") }
            return
        }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        viewModelScope.launch {
            _uiState.update { it.copy(statusBanner = "Sending voice note...") }
            when (val up = repository.uploadFileToR2(audioFile, "audio/mp4", "chat_voice")) {
                is RepoResult.Success -> {
                    val safeDuration = durationSec.coerceAtLeast(1)
                    val payload = "${up.data}|$safeDuration"
                    when (val res = repository.sendE2EMessage(
                        myUid = me.uid,
                        myName = me.name,
                        peerUid = peerUid,
                        peerName = peerName,
                        peerPublicKeyBase64 = peerPubKey,
                        plaintext = payload,
                        dateKey = today,
                        messageType = "VOICE",
                        voiceDurationSec = safeDuration
                    )) {
                        is RepoResult.Success -> _uiState.update { it.copy(statusBanner = null) }
                        is RepoResult.Error -> _uiState.update { it.copy(errorBanner = res.message, statusBanner = null) }
                    }
                }
                is RepoResult.Error -> _uiState.update { it.copy(errorBanner = up.message, statusBanner = null) }
            }
            runCatching { audioFile.delete() }
        }
    }

    fun deleteChatThread(peerUid: String) {
        viewModelScope.launch {
            repository.deleteChatThread(peerUid)
            _uiState.update { it.copy(statusBanner = "Conversation deleted") }
        }
    }

    fun toggleMuteThread(uid: String) {
        viewModelScope.launch {
            val nowMuted = repository.toggleMuteThread(uid)
            _uiState.update {
                it.copy(statusBanner = if (nowMuted) "Notifications muted for UID $uid" else "Notifications unmuted for UID $uid")
            }
        }
    }

    fun setThreadCustomName(uid: String, customName: String) {
        viewModelScope.launch {
            repository.setThreadCustomName(uid, customName)
            val cleaned = customName.trim()
            _uiState.update {
                it.copy(statusBanner = if (cleaned.isEmpty()) "Custom name reset" else "Renamed to $cleaned")
            }
        }
    }

    fun blockUser(uid: String, name: String) {
        viewModelScope.launch {
            repository.blockUid(uid, name)
            _uiState.update { it.copy(statusBanner = "Blocked UID $uid") }
        }
    }

    fun unblockUser(uid: String) {
        viewModelScope.launch {
            repository.unblockUid(uid)
            _uiState.update { it.copy(statusBanner = "Unblocked UID $uid") }
        }
    }

    // --- Admin, Moderator & Super Admin Actions ---
    private suspend fun refreshAdminDashboardNow() {
        when (val res = repository.fetchAdminDashboard()) {
            is RepoResult.Success -> _uiState.update {
                it.copy(
                    adminDashboard = res.data,
                    companyConfig = res.data.companyConfig,
                    ratesConfig = res.data.ratesConfig,
                    withdrawBanks = res.data.withdrawBanks,
                    appUpdatePopup = res.data.appUpdatePopup,
                    isAdminRefreshing = false
                )
            }
            is RepoResult.Error -> _uiState.update {
                it.copy(isAdminRefreshing = false, errorBanner = res.message)
            }
        }
    }

    fun loadAdminDashboard(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isAdminRefreshing = true) }
            }
            refreshAdminDashboardNow()
        }
    }

    private fun runAdminSectionAction(
        section: String,
        action: suspend () -> RepoResult<*>,
        onSuccessMessage: (Any?) -> String,
        alsoRefreshFeed: Boolean = false,
        alsoRefreshAudio: Boolean = false,
        alsoRefreshSession: Boolean = false
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusySection = section, errorBanner = null) }
            when (val res = action()) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(statusBanner = onSuccessMessage(res.data)) }
                    if (alsoRefreshSession) refreshSessionData()
                    if (alsoRefreshFeed) loadFeedPosts()
                    if (alsoRefreshAudio) loadAudioCatalog()
                    refreshAdminDashboardNow()
                    _uiState.update { it.copy(adminBusySection = null) }
                }
                is RepoResult.Error -> _uiState.update {
                    it.copy(adminBusySection = null, errorBanner = res.message)
                }
            }
        }
    }

    fun adminReviewJob(id: String, status: String) {
        runAdminSectionAction(
            section = "OPERATIONS",
            action = { repository.reviewMicroJob(id, status) },
            onSuccessMessage = { "Micro job $status" }
        )
    }

    fun adminReviewAd(id: String, status: String) {
        runAdminSectionAction(
            section = "OPERATIONS",
            action = { repository.reviewAd(id, status) },
            onSuccessMessage = { "Ad $status" }
        )
    }

    fun adminReviewProduct(id: String, status: String) {
        runAdminSectionAction(
            section = "OPERATIONS",
            action = { repository.reviewProduct(id, status) },
            onSuccessMessage = { "Product $status" }
        )
    }

    fun adminProcessRechargeOrTopUp(id: String, status: String) {
        runAdminSectionAction(
            section = "OPERATIONS",
            action = { repository.processRechargeOrTopUp(id, status) },
            onSuccessMessage = { "Request marked $status" }
        )
    }

    fun adminReplyTicket(id: String, status: String, reply: String) {
        runAdminSectionAction(
            section = "TICKETS",
            action = { repository.replyTicketOrReport(id, status, reply) },
            onSuccessMessage = { "Ticket updated" }
        )
    }

    fun superAdminReviewWithdrawal(id: String, status: String, mfaCode: String) {
        runAdminSectionAction(
            section = "OPERATIONS",
            action = { repository.superAdminReviewWithdrawal(id, status, mfaCode) },
            onSuccessMessage = { "Withdrawal $status" }
        )
    }

    fun superAdminAdjustBalance(targetUid: String, deltaBdt: Double, reason: String, mfaCode: String) {
        runAdminSectionAction(
            section = "USERS",
            action = { repository.superAdminAdjustBalance(SuperAdminBalanceAdjustRequest(targetUid, deltaBdt, reason, mfaCode)) },
            onSuccessMessage = { "Audited balance adjustment logged." }
        )
    }

    fun superAdminEditUid(currentUid: String, newUid: String, reason: String, mfaCode: String) {
        runAdminSectionAction(
            section = "USERS",
            action = { repository.superAdminEditUid(SuperAdminUidEditRequest(currentUid, newUid, reason, mfaCode)) },
            onSuccessMessage = { "UID updated & audited." }
        )
    }

    fun superAdminAccountAction(targetUid: String, action: String, planTier: String?, reason: String, mfaCode: String) {
        runAdminSectionAction(
            section = "USERS",
            action = { repository.superAdminAccountAction(SuperAdminAccountActionRequest(targetUid, action, planTier, reason, mfaCode)) },
            onSuccessMessage = { "Action $action applied to $targetUid" },
            alsoRefreshSession = targetUid == _uiState.value.currentUser?.uid
        )
    }

    fun superAdminCreateAdmin(
        name: String,
        mobile: String,
        email: String,
        pin: String,
        mfaCode: String,
        role: String = "MODERATOR",
        permissions: List<AdminFunction> = emptyList(),
        requireTotp: Boolean = true
    ) {
        val req = SuperAdminCreateStaffRequest(
            name = name,
            mobile = mobile,
            email = email,
            pin = pin,
            mfaCode = mfaCode,
            role = role,
            permissions = permissions.map { it.name },
            requireTotp = requireTotp
        )
        runAdminSectionAction(
            section = "STAFF",
            action = { repository.superAdminCreateAdmin(req) },
            onSuccessMessage = { data ->
                val created = data as? UserProfile
                if (created != null) "${created.role.name} created: UID ${created.uid}" else "Staff account created."
            }
        )
    }

    fun updateStaffPermissions(
        targetUid: String,
        permissions: List<AdminFunction>,
        requireTotp: Boolean,
        resetPin: String?,
        mfaCode: String
    ) {
        val req = AdminUpdateStaffPermissionsRequest(
            targetUid = targetUid,
            permissions = permissions.map { it.name },
            requireTotp = requireTotp,
            resetPin = resetPin?.takeIf { it.isNotBlank() },
            mfaCode = mfaCode
        )
        runAdminSectionAction(
            section = "STAFF",
            action = { repository.updateStaffPermissions(req) },
            onSuccessMessage = { "Permissions updated for UID $targetUid" }
        )
    }

    fun superAdminRevokeAdmin(adminUid: String, mfaCode: String) {
        runAdminSectionAction(
            section = "STAFF",
            action = { repository.superAdminRevokeAdmin(adminUid, mfaCode) },
            onSuccessMessage = { "Staff access suspended: $adminUid" }
        )
    }

    fun adminEditUserFull(req: AdminEditUserFullRequest) {
        runAdminSectionAction(
            section = "USERS",
            action = { repository.adminEditUserFull(req) },
            onSuccessMessage = { data ->
                val u = data as? UserProfile
                "User ${u?.uid ?: req.targetUid} updated."
            }
        )
    }

    fun loadAdminUserLocationHistory(uid: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingLocationHistory = true,
                    locationHistoryUid = uid,
                    selectedUserLocationHistory = if (it.locationHistoryUid == uid) it.selectedUserLocationHistory else emptyList()
                )
            }
            when (val res = repository.fetchAdminUserLocationHistory(uid)) {
                is RepoResult.Success -> _uiState.update {
                    it.copy(
                        isLoadingLocationHistory = false,
                        locationHistoryUid = uid,
                        selectedUserLocationHistory = res.data
                    )
                }
                is RepoResult.Error -> _uiState.update {
                    it.copy(isLoadingLocationHistory = false, errorBanner = res.message)
                }
            }
        }
    }

    fun clearAdminUserLocationHistory() {
        _uiState.update {
            it.copy(
                isLoadingLocationHistory = false,
                locationHistoryUid = null,
                selectedUserLocationHistory = emptyList()
            )
        }
    }

    fun upsertMicroJob(req: AdminUpsertJobRequest) {
        runAdminSectionAction(
            section = "JOBS",
            action = { repository.upsertMicroJob(req) },
            onSuccessMessage = { "Micro job saved." }
        )
    }

    fun deleteMicroJob(id: String) {
        runAdminSectionAction(
            section = "JOBS",
            action = { repository.deleteMicroJob(id) },
            onSuccessMessage = { "Micro job deleted." }
        )
    }

    fun upsertAd(req: AdminUpsertAdRequest) {
        runAdminSectionAction(
            section = "ADS",
            action = { repository.upsertAd(req) },
            onSuccessMessage = { "Ad saved." }
        )
    }

    fun deleteAd(id: String) {
        runAdminSectionAction(
            section = "ADS",
            action = { repository.deleteAd(id) },
            onSuccessMessage = { "Ad deleted." }
        )
    }

    fun upsertBanner(req: AdminUpsertBannerRequest) {
        runAdminSectionAction(
            section = "BANNERS",
            action = { repository.upsertBanner(req) },
            onSuccessMessage = { "Home banner saved." }
        )
    }

    fun deleteBanner(id: String) {
        runAdminSectionAction(
            section = "BANNERS",
            action = { repository.deleteBanner(id) },
            onSuccessMessage = { "Home banner deleted." }
        )
    }

    fun upsertProduct(req: AdminUpsertProductRequest) {
        runAdminSectionAction(
            section = "PRODUCTS",
            action = { repository.upsertProduct(req) },
            onSuccessMessage = { "Product saved." }
        )
    }

    fun deleteProduct(id: String) {
        runAdminSectionAction(
            section = "PRODUCTS",
            action = { repository.deleteProduct(id) },
            onSuccessMessage = { "Product deleted." }
        )
    }

    fun upsertNotice(req: AdminUpsertNoticeRequest) {
        runAdminSectionAction(
            section = "NOTICES",
            action = { repository.upsertNotice(req) },
            onSuccessMessage = { "Notice published." }
        )
    }

    fun deleteNotice(id: String) {
        runAdminSectionAction(
            section = "NOTICES",
            action = { repository.deleteNotice(id) },
            onSuccessMessage = { "Notice deleted." }
        )
    }

    fun upsertDriveOffer(req: AdminUpsertDriveOfferRequest) {
        runAdminSectionAction(
            section = "DRIVE_OFFERS",
            action = { repository.upsertDriveOffer(req) },
            onSuccessMessage = { "Drive offer saved." }
        )
    }

    fun deleteDriveOffer(id: String) {
        runAdminSectionAction(
            section = "DRIVE_OFFERS",
            action = { repository.deleteDriveOffer(id) },
            onSuccessMessage = { "Drive offer deleted." }
        )
    }

    fun upsertTopUpPackage(req: AdminUpsertTopUpPackageRequest) {
        runAdminSectionAction(
            section = "GAME_TOPUP",
            action = { repository.upsertTopUpPackage(req) },
            onSuccessMessage = { "TopUp package saved." }
        )
    }

    fun deleteTopUpPackage(id: String) {
        runAdminSectionAction(
            section = "GAME_TOPUP",
            action = { repository.deleteTopUpPackage(id) },
            onSuccessMessage = { "TopUp package deleted." }
        )
    }

    fun upsertSmmPlatform(req: AdminUpsertSmmPlatformRequest) {
        runAdminSectionAction(
            section = "SMM",
            action = { repository.upsertSmmPlatform(req) },
            onSuccessMessage = { "SMM platform saved." }
        )
    }

    fun upsertSmmPlatformWithVideo(
        id: String?,
        name: String,
        instructions: String,
        rewardPriceBdt: Double,
        videoUri: Uri?,
        existingVideoUrl: String?,
        credentialFields: List<String>,
        totalSlots: Int = 0,
        emails: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusySection = "SMM", errorBanner = null) }
            var finalVideoUrl = existingVideoUrl?.trim()?.takeIf { it.isNotEmpty() }
            if (videoUri != null) {
                val up = repository.uploadUriToR2(videoUri, "smm_tutorials")
                if (up is RepoResult.Success) {
                    finalVideoUrl = up.data
                } else if (up is RepoResult.Error) {
                    _uiState.update { it.copy(adminBusySection = null, errorBanner = up.message) }
                    return@launch
                }
            }
            val req = AdminUpsertSmmPlatformRequest(
                id = id,
                name = name,
                instructions = instructions,
                rewardPriceBdt = rewardPriceBdt,
                tutorialVideoUrl = finalVideoUrl,
                credentialFields = credentialFields,
                totalSlots = totalSlots,
                emails = emails
            )
            when (val res = repository.upsertSmmPlatform(req)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(statusBanner = "SMM saved.") }
                    refreshSessionData()
                    refreshAdminDashboardNow()
                    _uiState.update { it.copy(adminBusySection = null) }
                }
                is RepoResult.Error -> _uiState.update { it.copy(adminBusySection = null, errorBanner = res.message) }
            }
        }
    }

    fun reviewSmmSubmission(id: String, status: String) {
        runAdminSectionAction(
            section = "SMM",
            action = { repository.reviewSmmSubmission(id, status) },
            onSuccessMessage = { "SMM submission $status!" },
            alsoRefreshSession = true
        )
    }

    fun adminReviewTypingSubmission(id: String, status: String) {
        runAdminSectionAction(
            section = "OPERATIONS",
            action = { repository.reviewTypingSubmission(id, status) },
            onSuccessMessage = { "Typing submission $status!" }
        )
    }

    fun deleteSmmPlatform(id: String) {
        runAdminSectionAction(
            section = "SMM",
            action = { repository.deleteSmmPlatform(id) },
            onSuccessMessage = { "SMM platform deleted." }
        )
    }

    fun updateCompanyAndRates(company: CompanyConfig, rates: PlatformRatesConfig, mfaCode: String) {
        val section = if (rates != _uiState.value.ratesConfig && company == _uiState.value.companyConfig &&
            rates.adViewLinks != _uiState.value.ratesConfig.adViewLinks
        ) "AD_LINKS" else "COMPANY_RATES"
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusySection = section, errorBanner = null) }
            when (val res = repository.updateCompanyAndRates(AdminCompanyAndRatesUpdateRequest(company, rates, mfaCode))) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(
                            companyConfig = company,
                            ratesConfig = rates,
                            statusBanner = "Company info & platform rates saved."
                        )
                    }
                    refreshAdminDashboardNow()
                    _uiState.update { it.copy(adminBusySection = null) }
                }
                is RepoResult.Error -> _uiState.update { it.copy(adminBusySection = null, errorBanner = res.message) }
            }
        }
    }

    fun inspectTotpSetup(targetUid: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusySection = "STAFF") }
            when (val res = repository.fetchTotpSetup(targetUid)) {
                is RepoResult.Success -> _uiState.update { it.copy(adminBusySection = null, activeTotpInspector = res.data) }
                is RepoResult.Error -> _uiState.update { it.copy(adminBusySection = null, errorBanner = res.message) }
            }
        }
    }

    fun rotateTotpSecret(targetUid: String, mfaCode: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusySection = "STAFF") }
            when (val res = repository.rotateTotpSecret(targetUid, mfaCode)) {
                is RepoResult.Success -> {
                    _uiState.update {
                        it.copy(
                            activeTotpInspector = res.data,
                            statusBanner = res.message ?: "New TOTP secret generated."
                        )
                    }
                    refreshAdminDashboardNow()
                    _uiState.update { it.copy(adminBusySection = null) }
                }
                is RepoResult.Error -> _uiState.update { it.copy(adminBusySection = null, errorBanner = res.message) }
            }
        }
    }

    fun dismissTotpInspector() {
        _uiState.update { it.copy(activeTotpInspector = null) }
    }

    fun adminUpsertPromoCode(req: AdminUpsertPromoRequest) {
        runAdminSectionAction(
            section = "PROMO_CODES",
            action = { repository.upsertPromoCode(req) },
            onSuccessMessage = { data ->
                val p = data as? PromoCodeItem
                "Promo code '${p?.code ?: req.code}' saved."
            }
        )
    }

    fun adminDeletePromoCode(id: String) {
        runAdminSectionAction(
            section = "PROMO_CODES",
            action = { repository.deletePromoCode(id) },
            onSuccessMessage = { "Promo code deleted." }
        )
    }

    fun adminUpsertCategory(targetType: String, name: String) {
        runAdminSectionAction(
            section = "CATEGORIES",
            action = { repository.upsertCategory(AdminUpsertCategoryRequest(targetType, name)) },
            onSuccessMessage = { data ->
                val c = data as? MarketplaceCategory
                "Category '${c?.name ?: name}' saved."
            }
        )
    }

    fun adminDeleteCategory(id: String) {
        runAdminSectionAction(
            section = "CATEGORIES",
            action = { repository.deleteCategory(id) },
            onSuccessMessage = { "Category deleted." }
        )
    }

    fun adminUpsertDiscoverGroup(
        id: String?,
        name: String,
        description: String,
        avatarUri: Uri?,
        existingAvatarUrl: String?,
        allowedPlans: List<String>,
        allowMemberMessages: Boolean
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusySection = "GROUPS", errorBanner = null) }
            var finalAvatarUrl = existingAvatarUrl?.trim()?.takeIf { it.isNotEmpty() }
            if (avatarUri != null) {
                val up = repository.uploadUriToR2(avatarUri, "group_avatars")
                if (up is RepoResult.Success) {
                    finalAvatarUrl = up.data
                } else if (up is RepoResult.Error) {
                    _uiState.update { it.copy(adminBusySection = null, errorBanner = up.message) }
                    return@launch
                }
            }
            val req = AdminUpsertGroupRequest(
                id = id,
                name = name.trim(),
                description = description.trim(),
                avatarUrl = finalAvatarUrl,
                allowedPlans = allowedPlans,
                allowMemberMessages = allowMemberMessages
            )
            when (val res = repository.upsertDiscoverGroup(req)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(statusBanner = "Group '${res.data.name}' (#${res.data.code5}) saved.") }
                    refreshAdminDashboardNow()
                    _uiState.update { it.copy(adminBusySection = null) }
                }
                is RepoResult.Error -> _uiState.update { it.copy(adminBusySection = null, errorBanner = res.message) }
            }
        }
    }

    fun adminDeleteDiscoverGroup(id: String) {
        runAdminSectionAction(
            section = "GROUPS",
            action = { repository.deleteDiscoverGroup(id) },
            onSuccessMessage = { "Discover group deleted." }
        )
    }

    fun updateSmmSubmissionCode(submissionId: String, code: String) {
        runAdminSectionAction(
            section = "SMM",
            action = { repository.updateSmmSubmissionCode(submissionId, code) },
            onSuccessMessage = { "SMM submission code saved." }
        )
    }

    fun adminUpsertFeedPostWithUpload(
        id: String?,
        title: String,
        body: String,
        mediaType: String,
        mediaUri: Uri?,
        existingMediaUrl: String?
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusySection = "FEED", errorBanner = null) }
            var finalUrl = existingMediaUrl?.trim()?.takeIf { it.isNotEmpty() }
            if (mediaUri != null && mediaType != "TEXT") {
                val up = repository.uploadUriToR2(mediaUri, "feed_media")
                if (up is RepoResult.Success) {
                    finalUrl = up.data
                } else if (up is RepoResult.Error) {
                    _uiState.update { it.copy(adminBusySection = null, errorBanner = up.message) }
                    return@launch
                }
            }
            val req = AdminUpsertFeedPostRequest(
                id = id,
                title = title.trim(),
                body = body.trim(),
                mediaType = mediaType,
                mediaUrl = if (mediaType == "TEXT") null else finalUrl
            )
            when (val res = repository.upsertFeedPost(req)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(statusBanner = "ফিড পোস্ট সেভ হয়েছে!") }
                    loadFeedPosts()
                    refreshAdminDashboardNow()
                    _uiState.update { it.copy(adminBusySection = null) }
                }
                is RepoResult.Error -> _uiState.update { it.copy(adminBusySection = null, errorBanner = res.message) }
            }
        }
    }

    fun adminDeleteFeedPost(id: String) {
        runAdminSectionAction(
            section = "FEED",
            action = { repository.deleteFeedPost(id) },
            onSuccessMessage = { "ফিড পোস্ট ডিলিট হয়েছে।" },
            alsoRefreshFeed = true
        )
    }

    fun adminUpsertAudioTrackWithUpload(
        id: String?,
        title: String,
        category: String,
        audioUri: Uri?,
        existingAudioUrl: String?
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusySection = "AUDIO", errorBanner = null) }
            var finalUrl = existingAudioUrl?.trim()?.takeIf { it.isNotEmpty() }
            if (audioUri != null) {
                val up = repository.uploadUriToR2(audioUri, "audio_tracks")
                if (up is RepoResult.Success) {
                    finalUrl = up.data
                } else if (up is RepoResult.Error) {
                    _uiState.update { it.copy(adminBusySection = null, errorBanner = up.message) }
                    return@launch
                }
            }
            if (finalUrl.isNullOrBlank()) {
                _uiState.update { it.copy(adminBusySection = null, errorBanner = "একটি অডিও ফাইল (MP3/M4A) সিলেক্ট করুন।") }
                return@launch
            }
            val req = AdminUpsertAudioTrackRequest(
                id = id,
                title = title.trim(),
                category = category,
                audioUrl = finalUrl
            )
            when (val res = repository.upsertAudioTrack(req)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(statusBanner = "অডিও ট্র্যাক সেভ হয়েছে!") }
                    loadAudioCatalog()
                    refreshAdminDashboardNow()
                    _uiState.update { it.copy(adminBusySection = null) }
                }
                is RepoResult.Error -> _uiState.update { it.copy(adminBusySection = null, errorBanner = res.message) }
            }
        }
    }

    fun adminDeleteAudioTrack(id: String) {
        runAdminSectionAction(
            section = "AUDIO",
            action = { repository.deleteAudioTrack(id) },
            onSuccessMessage = { "অডিও ট্র্যাক ডিলিট হয়েছে।" },
            alsoRefreshAudio = true
        )
    }

    fun adminUpdateWithdrawBanks(settings: WithdrawBankSettings) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusySection = "WITHDRAW_BANKS", errorBanner = null) }
            when (val res = repository.updateWithdrawBanks(settings)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(withdrawBanks = res.data, statusBanner = "উইথড্র ব্যাংক সেটিংস আপডেট হয়েছে।") }
                    refreshAdminDashboardNow()
                    _uiState.update { it.copy(adminBusySection = null) }
                }
                is RepoResult.Error -> _uiState.update { it.copy(adminBusySection = null, errorBanner = res.message) }
            }
        }
    }

    fun adminSaveAppUpdatePopup(title: String, linkUrl: String, latestVersionCode: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusySection = "APP_UPDATE", errorBanner = null) }
            val cfg = AppUpdatePopupConfig(title.trim(), linkUrl.trim(), latestVersionCode.coerceAtLeast(0))
            when (val res = repository.saveAppUpdatePopup(cfg)) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(appUpdatePopup = res.data, statusBanner = "অ্যাপ আপডেট পপআপ সেভ হয়েছে।") }
                    refreshAdminDashboardNow()
                    _uiState.update { it.copy(adminBusySection = null) }
                }
                is RepoResult.Error -> _uiState.update { it.copy(adminBusySection = null, errorBanner = res.message) }
            }
        }
    }

    fun adminDeleteAppUpdatePopup() {
        viewModelScope.launch {
            _uiState.update { it.copy(adminBusySection = "APP_UPDATE", errorBanner = null) }
            when (val res = repository.deleteAppUpdatePopup()) {
                is RepoResult.Success -> {
                    _uiState.update { it.copy(appUpdatePopup = res.data, showUpdatePopupDialog = false, statusBanner = "অ্যাপ আপডেট পপআপ ডিলিট হয়েছে।") }
                    refreshAdminDashboardNow()
                    _uiState.update { it.copy(adminBusySection = null) }
                }
                is RepoResult.Error -> _uiState.update { it.copy(adminBusySection = null, errorBanner = res.message) }
            }
        }
    }
}
