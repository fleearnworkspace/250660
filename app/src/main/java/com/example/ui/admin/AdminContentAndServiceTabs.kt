package com.example.ui.admin

import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.remote.*
import com.example.domain.logic.AdminFunction
import com.example.domain.logic.FleearnDomainEngine
import com.example.domain.model.*
import com.example.ui.components.FleearnLuxuryCard
import com.example.ui.components.FleearnPrimaryButton
import com.example.ui.theme.FleearnMagentaBright
import com.example.ui.theme.LocalFleearnColors
import com.example.ui.theme.LocalFleearnFontFamily

@Composable
fun AdminContentMarketplaceTab(
    actor: UserProfile,
    dashboard: AdminDashboardResponse?,
    adminBusySection: String? = null,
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
    onUpsertCategory: (String, String) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    onUpsertDiscoverGroup: (String?, String, String, Uri?, String?, List<String>, Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteDiscoverGroup: (String) -> Unit = {},
    onUpsertFeedPostWithUpload: (id: String?, title: String, body: String, mediaType: String, mediaUri: Uri?, existingMediaUrl: String?) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteFeedPost: (String) -> Unit = {},
    onUpsertAudioTrackWithUpload: (id: String?, title: String, category: String, audioUri: Uri?, existingAudioUrl: String?) -> Unit = { _, _, _, _, _ -> },
    onDeleteAudioTrack: (String) -> Unit = {}
) {
    val ext = LocalFleearnColors.current
    val canMarket = FleearnDomainEngine.hasPermission(actor.role, AdminFunction.EDIT_CONTENT_MARKETPLACE, actor.grantedPermissions)
    val canAds = FleearnDomainEngine.hasPermission(actor.role, AdminFunction.MANAGE_ADVERTISEMENTS, actor.grantedPermissions)
    val canNotices = FleearnDomainEngine.hasPermission(actor.role, AdminFunction.MANAGE_NOTICES, actor.grantedPermissions)
    val canFeed = canMarket || FleearnDomainEngine.hasPermission(actor.role, AdminFunction.MANAGE_FEED, actor.grantedPermissions)
    val canAudio = FleearnDomainEngine.hasPermission(actor.role, AdminFunction.MANAGE_AUDIO, actor.grantedPermissions) ||
        FleearnDomainEngine.hasPermission(actor.role, AdminFunction.MANAGE_APP_SETTINGS, actor.grantedPermissions)

    val sections = remember(canMarket, canAds, canNotices, canFeed, canAudio) {
        buildList {
            if (canMarket) add("Jobs")
            if (canMarket) add("Banners")
            if (canAds) add("Ads")
            if (canMarket) add("Products")
            if (canMarket) add("Categories")
            if (canMarket) add("Groups")
            if (canNotices) add("Notices")
            if (canFeed) add("Feed")
            if (canAudio) add("Audio")
        }
    }
    var selectedSection by remember(sections) { mutableStateOf(sections.firstOrNull() ?: "Jobs") }

    var editingJob by remember { mutableStateOf<MicroJob?>(null) }
    var showJobDialog by remember { mutableStateOf(false) }
    var editingBanner by remember { mutableStateOf<BannerItem?>(null) }
    var showBannerDialog by remember { mutableStateOf(false) }
    var editingAd by remember { mutableStateOf<AdBannerItem?>(null) }
    var showAdDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ResellProduct?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var editingNotice by remember { mutableStateOf<NoticeItem?>(null) }
    var showNoticeDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<DiscoverGroup?>(null) }
    var showGroupDialog by remember { mutableStateOf(false) }
    var editingFeedPost by remember { mutableStateOf<FeedPost?>(null) }
    var showFeedDialog by remember { mutableStateOf(false) }
    var editingAudioTrack by remember { mutableStateOf<AudioTrackItem?>(null) }
    var showAudioDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sections.forEach { sec ->
                FilterChip(
                    selected = selectedSection == sec,
                    onClick = { selectedSection = sec },
                    label = { Text(sec) }
                )
            }
        }

        val activeSectionKey = when (selectedSection) {
            "Jobs" -> "JOBS"
            "Banners" -> "BANNERS"
            "Ads" -> "ADS"
            "Products" -> "PRODUCTS"
            "Categories" -> "CATEGORIES"
            "Groups" -> "GROUPS"
            "Notices" -> "NOTICES"
            "Feed" -> "FEED"
            "Audio" -> "AUDIO"
            else -> null
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (adminBusySection != null && adminBusySection == activeSectionKey) {
                item { AdminSectionLoadingCard(selectedSection) }
            }
            when (selectedSection) {
                "Jobs" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Add Micro Job",
                            icon = Icons.Outlined.Add,
                            onClick = { editingJob = null; showJobDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_job_btn")
                        )
                    }
                    items(dashboard?.allJobs.orEmpty(), key = { it.id }) { job ->
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text(job.title, fontWeight = FontWeight.Bold)
                            Text("${job.categoryName} • ${job.pricePerSlotBdt} BDT/slot • ${job.remainingSlots}/${job.totalSlots} • ${job.status}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingJob = job; showJobDialog = true }) { Text("Edit") }
                                OutlinedButton(onClick = { onDeleteJob(job.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                "Banners" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Add Home Banner",
                            icon = Icons.Outlined.Add,
                            onClick = { editingBanner = null; showBannerDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_banner_btn")
                        )
                    }
                    items(dashboard?.homeBanners.orEmpty(), key = { it.id }) { banner ->
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text(banner.title, fontWeight = FontWeight.Bold)
                            Text(banner.imageUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingBanner = banner; showBannerDialog = true }) { Text("Edit") }
                                OutlinedButton(onClick = { onDeleteBanner(banner.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                "Ads" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Add Sponsored Ad",
                            icon = Icons.Outlined.Add,
                            onClick = { editingAd = null; showAdDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_ad_btn")
                        )
                    }
                    items(dashboard?.allAds.orEmpty(), key = { it.id }) { ad ->
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text(ad.title, fontWeight = FontWeight.Bold)
                            Text("${ad.durationDays} days • Views: ${ad.viewCount} • Status: ${ad.status}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!ad.targetUrl.isNullOrBlank()) {
                                Text("URL: ${ad.targetUrl}", style = MaterialTheme.typography.labelSmall, color = FleearnMagentaBright)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingAd = ad; showAdDialog = true }) { Text("Edit") }
                                OutlinedButton(onClick = { onDeleteAd(ad.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                "Products" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Add Resell Product",
                            icon = Icons.Outlined.Add,
                            onClick = { editingProduct = null; showProductDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_product_btn")
                        )
                    }
                    items(dashboard?.allProducts.orEmpty(), key = { it.id }) { prod ->
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${prod.title} (#${prod.productCode})", fontWeight = FontWeight.Bold)
                            Text("${prod.category} • Admin ${prod.adminPriceBdt} / Resell ${prod.resellPriceBdt} BDT • Stock ${prod.stockSlots} • ${prod.status}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingProduct = prod; showProductDialog = true }) { Text("Edit") }
                                OutlinedButton(onClick = { onDeleteProduct(prod.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                "Categories" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Add Job / Product Category",
                            icon = Icons.Outlined.Add,
                            onClick = { showCategoryDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_category_btn")
                        )
                    }
                    items(dashboard?.categories.orEmpty(), key = { it.id }) { cat ->
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(cat.name, fontWeight = FontWeight.Bold)
                                    Text("Type: ${cat.targetType}", style = MaterialTheme.typography.labelSmall, color = FleearnMagentaBright)
                                }
                                OutlinedButton(onClick = { onDeleteCategory(cat.id) }) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                "Groups" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Create Discover Group",
                            icon = Icons.Outlined.GroupAdd,
                            onClick = { editingGroup = null; showGroupDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_group_btn")
                        )
                    }
                    items(dashboard?.discoverGroups.orEmpty(), key = { it.id }) { grp ->
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${grp.name} (#${grp.code5})", fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                            if (grp.description.isNotBlank()) {
                                Text(grp.description, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                "Plans: ${grp.allowedPlans.joinToString(", ")} • Member Msg: ${if (grp.allowMemberMessages) "Open" else "Admin Only"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingGroup = grp; showGroupDialog = true }) { Text("Edit") }
                                OutlinedButton(onClick = { onDeleteDiscoverGroup(grp.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                "Notices" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Publish Notice",
                            icon = Icons.Outlined.Campaign,
                            onClick = { editingNotice = null; showNoticeDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_notice_btn")
                        )
                    }
                    items(dashboard?.notices.orEmpty(), key = { it.id }) { n ->
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text(n.title, fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                            Text(n.bodyText, style = MaterialTheme.typography.bodySmall)
                            Text(n.createdAtIso, style = MaterialTheme.typography.labelSmall, color = ext.goldAccent)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingNotice = n; showNoticeDialog = true }) { Text("Edit") }
                                OutlinedButton(onClick = { onDeleteNotice(n.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                "Feed" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Publish Feed Post",
                            icon = Icons.Outlined.DynamicFeed,
                            onClick = { editingFeedPost = null; showFeedDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_feed_btn")
                        )
                    }
                    items(dashboard?.feedPosts.orEmpty(), key = { it.id }) { post ->
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${post.title} • [${post.mediaType}]", fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                            if (post.body.isNotBlank()) {
                                Text(post.body, style = MaterialTheme.typography.bodySmall)
                            }
                            if (!post.mediaUrl.isNullOrBlank()) {
                                Text(post.mediaUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingFeedPost = post; showFeedDialog = true }) { Text("Edit") }
                                OutlinedButton(onClick = { onDeleteFeedPost(post.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                "Audio" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Upload BGM / Caller Tune",
                            icon = Icons.Outlined.MusicNote,
                            onClick = { editingAudioTrack = null; showAudioDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_audio_btn")
                        )
                    }
                    items(dashboard?.audioTracks.orEmpty(), key = { it.id }) { track ->
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text(track.title, fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                            Text("Category: ${track.category} • By: ${track.uploadedBy.ifBlank { "Admin" }}", style = MaterialTheme.typography.labelSmall)
                            Text(track.audioUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingAudioTrack = track; showAudioDialog = true }) { Text("Edit") }
                                OutlinedButton(onClick = { onDeleteAudioTrack(track.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJobDialog) {
        JobEditorDialog(editingJob, { showJobDialog = false }) { req ->
            showJobDialog = false
            onUpsertJob(req)
        }
    }
    if (showBannerDialog) {
        BannerEditorDialog(editingBanner, { showBannerDialog = false }) { req ->
            showBannerDialog = false
            onUpsertBanner(req)
        }
    }
    if (showAdDialog) {
        AdEditorDialog(editingAd, { showAdDialog = false }) { req ->
            showAdDialog = false
            onUpsertAd(req)
        }
    }
    if (showProductDialog) {
        ProductEditorDialog(editingProduct, { showProductDialog = false }) { req ->
            showProductDialog = false
            onUpsertProduct(req)
        }
    }
    if (showNoticeDialog) {
        NoticeEditorDialog(editingNotice, { showNoticeDialog = false }) { req ->
            showNoticeDialog = false
            onUpsertNotice(req)
        }
    }
    if (showCategoryDialog) {
        CategoryEditorDialog(onDismiss = { showCategoryDialog = false }) { type, name ->
            showCategoryDialog = false
            onUpsertCategory(type, name)
        }
    }
    if (showGroupDialog) {
        DiscoverGroupEditorDialog(editingGroup, onDismiss = { showGroupDialog = false }) { id, name, desc, uri, existingUrl, plans, allowMsg ->
            showGroupDialog = false
            onUpsertDiscoverGroup(id, name, desc, uri, existingUrl, plans, allowMsg)
        }
    }
    if (showFeedDialog) {
        FeedPostEditorDialog(editingFeedPost, onDismiss = { showFeedDialog = false }) { id, title, body, mediaType, mediaUri, existingUrl ->
            showFeedDialog = false
            onUpsertFeedPostWithUpload(id, title, body, mediaType, mediaUri, existingUrl)
        }
    }
    if (showAudioDialog) {
        AudioTrackEditorDialog(editingAudioTrack, onDismiss = { showAudioDialog = false }) { id, title, category, audioUri, existingUrl ->
            showAudioDialog = false
            onUpsertAudioTrackWithUpload(id, title, category, audioUri, existingUrl)
        }
    }
}

@Composable
fun AdminServicesAndSettingsTab(
    actor: UserProfile,
    dashboard: AdminDashboardResponse?,
    adminBusySection: String? = null,
    onDepositClick: () -> Unit,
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
    onUpsertPromoCode: (AdminUpsertPromoRequest) -> Unit = {},
    onDeletePromoCode: (String) -> Unit = {},
    onSaveCompanyAndRates: (CompanyConfig, PlatformRatesConfig, String) -> Unit,
    onUpdateWithdrawBanks: (WithdrawBankSettings) -> Unit = {},
    onSaveAppUpdatePopup: (title: String, linkUrl: String, latestVersionCode: Int) -> Unit = { _, _, _ -> },
    onDeleteAppUpdatePopup: () -> Unit = {}
) {
    val canServices = FleearnDomainEngine.hasPermission(actor.role, AdminFunction.EDIT_SERVICES_AND_RATES, actor.grantedPermissions)
    val canCreateSmm = FleearnDomainEngine.hasPermission(actor.role, AdminFunction.CREATE_SMM, actor.grantedPermissions)
    val canAppSettings = FleearnDomainEngine.hasPermission(actor.role, AdminFunction.MANAGE_APP_SETTINGS, actor.grantedPermissions)
    val canWithdrawBanks = canAppSettings || FleearnDomainEngine.hasPermission(actor.role, AdminFunction.MANAGE_WITHDRAW_BANKS, actor.grantedPermissions)
    val canAppUpdates = canAppSettings || FleearnDomainEngine.hasPermission(actor.role, AdminFunction.MANAGE_APP_UPDATES, actor.grantedPermissions)
    val sections = remember(canServices, canCreateSmm, canAppSettings, canWithdrawBanks, canAppUpdates) {
        buildList {
            if (canAppSettings) add("Company & Rates")
            if (canAppSettings || canServices) add("Promo Codes")
            if (canAppSettings || canServices) add("Ad Links")
            if (canWithdrawBanks) add("Withdraw Banks")
            if (canAppUpdates) add("App Update")
            if (canServices) add("Drive Offers")
            if (canServices) add("Game TopUp")
            if (canServices || canCreateSmm) add("SMM")
        }
    }
    var selectedSection by remember(sections) { mutableStateOf(sections.firstOrNull() ?: "Company & Rates") }

    var editingDrive by remember { mutableStateOf<DriveOffer?>(null) }
    var showDriveDialog by remember { mutableStateOf(false) }
    var editingTopUp by remember { mutableStateOf<TopUpPackage?>(null) }
    var showTopUpDialog by remember { mutableStateOf(false) }
    var editingSmm by remember { mutableStateOf<SmmPlatform?>(null) }
    var showSmmDialog by remember { mutableStateOf(false) }
    var showSmmSubmissionsDialog by remember { mutableStateOf(false) }
    var editingPromo by remember { mutableStateOf<PromoCodeItem?>(null) }
    var showPromoDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sections.forEach { sec ->
                FilterChip(
                    selected = selectedSection == sec,
                    onClick = { selectedSection = sec },
                    label = { Text(sec) }
                )
            }
        }

        val activeSectionKey = when (selectedSection) {
            "Company & Rates" -> "COMPANY_RATES"
            "Promo Codes" -> "PROMO_CODES"
            "Ad Links" -> "AD_LINKS"
            "Withdraw Banks" -> "WITHDRAW_BANKS"
            "App Update" -> "APP_UPDATE"
            "Drive Offers" -> "DRIVE_OFFERS"
            "Game TopUp" -> "GAME_TOPUP"
            "SMM" -> "SMM"
            else -> null
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (adminBusySection != null && adminBusySection == activeSectionKey) {
                item { AdminSectionLoadingCard(selectedSection) }
            }
            when (selectedSection) {
                "Company & Rates" -> {
                    item {
                        val comp = dashboard?.companyConfig ?: CompanyConfig()
                        val r = dashboard?.ratesConfig ?: PlatformRatesConfig()
                        var cName by remember(comp) { mutableStateOf(comp.companyName) }
                        var cEmail by remember(comp) { mutableStateOf(comp.email) }
                        var cAddr by remember(comp) { mutableStateOf(comp.address) }
                        var cWeb by remember(comp) { mutableStateOf(comp.website) }
                        var sendFee by remember(r) { mutableStateOf(r.sendMoneyFeeBdt.toString()) }
                        var jobRate by remember(r) { mutableStateOf(r.jobPostFeeRate.toString()) }
                        var teamFee by remember(r) { mutableStateOf(r.teamCreateFeeBdt.toString()) }
                        var prodFee by remember(r) { mutableStateOf(r.productPostFeeBdt.toString()) }
                        var typingReward by remember(r) { mutableStateOf(r.typingJobRewardBdt.toString()) }
                        var typingTopic by remember(r) { mutableStateOf(r.typingJobTitle) }
                        var adReward by remember(r) { mutableStateOf(r.adViewRewardBdt.toString()) }
                        var premRenewPrice by remember(r) { mutableStateOf(r.premiumRenewPriceBdt.toString()) }
                        var ref1 by remember(r) { mutableStateOf(r.referralGen1Bdt.toString()) }
                        var ref2 by remember(r) { mutableStateOf(r.referralGen2Bdt.toString()) }
                        var ref3 by remember(r) { mutableStateOf(r.referralGen3Bdt.toString()) }
                        var ref4 by remember(r) { mutableStateOf(r.referralGen4Bdt.toString()) }
                        var ref5 by remember(r) { mutableStateOf(r.referralGen5Bdt.toString()) }
                        var bRef1 by remember(r) { mutableStateOf(r.basicRefGen1.toString()) }
                        var bRef2 by remember(r) { mutableStateOf(r.basicRefGen2.toString()) }
                        var bRef3 by remember(r) { mutableStateOf(r.basicRefGen3.toString()) }
                        var bRef4 by remember(r) { mutableStateOf(r.basicRefGen4.toString()) }
                        var bRef5 by remember(r) { mutableStateOf(r.basicRefGen5.toString()) }
                        var sRef1 by remember(r) { mutableStateOf(r.standardRefGen1.toString()) }
                        var sRef2 by remember(r) { mutableStateOf(r.standardRefGen2.toString()) }
                        var sRef3 by remember(r) { mutableStateOf(r.standardRefGen3.toString()) }
                        var sRef4 by remember(r) { mutableStateOf(r.standardRefGen4.toString()) }
                        var sRef5 by remember(r) { mutableStateOf(r.standardRefGen5.toString()) }
                        var pRef1 by remember(r) { mutableStateOf(r.premiumRefGen1.toString()) }
                        var pRef2 by remember(r) { mutableStateOf(r.premiumRefGen2.toString()) }
                        var pRef3 by remember(r) { mutableStateOf(r.premiumRefGen3.toString()) }
                        var pRef4 by remember(r) { mutableStateOf(r.premiumRefGen4.toString()) }
                        var pRef5 by remember(r) { mutableStateOf(r.premiumRefGen5.toString()) }
                        var typingLimit by remember(r) { mutableStateOf(r.typingDailyLimit.toString()) }
                        var aiSupportUrl by remember(r) { mutableStateOf(r.instantAiSupportUrl) }
                        var courseEnabled by remember(r) { mutableStateOf(r.courseEnabled) }
                        var p2pEnabled by remember(r) { mutableStateOf(r.p2pEnabled) }
                        var maintenanceMode by remember(r) { mutableStateOf(r.maintenanceMode) }
                        var maintTitle by remember(r) { mutableStateOf(r.maintenanceTitle) }

                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Platform Contact Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = cEmail, onValueChange = { cEmail = it }, label = { Text("Support Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(value = cWeb, onValueChange = { cWeb = it }, label = { Text("Website") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                            Spacer(Modifier.height(14.dp))
                            Text("Fees, Rewards & Service Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = sendFee, onValueChange = { sendFee = it }, label = { Text("Send Fee (BDT)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = jobRate, onValueChange = { jobRate = it }, label = { Text("Job Fee Rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = teamFee, onValueChange = { teamFee = it }, label = { Text("Team Fee") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = prodFee, onValueChange = { prodFee = it }, label = { Text("Product Fee") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = typingReward, onValueChange = { typingReward = it }, label = { Text("Typing Reward") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = adReward, onValueChange = { adReward = it }, label = { Text("Ad View Reward") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = premRenewPrice,
                                onValueChange = { premRenewPrice = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Premium Monthly Renew Price (BDT)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_premium_renew_price_input")
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = typingTopic,
                                onValueChange = { typingTopic = it },
                                label = { Text("Daily Typing Job Topic / Title") },
                                placeholder = { Text("Enter today's typing job topic...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_typing_topic_input")
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = typingLimit,
                                onValueChange = { typingLimit = it.filter(Char::isDigit) },
                                label = { Text("Typing Jobs Per Day Limit") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = aiSupportUrl,
                                onValueChange = { aiSupportUrl = it },
                                label = { Text("Instant AI Support URL") },
                                placeholder = { Text("https://...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("5-Gen Referral Commission — Basic Plan (BDT)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(value = bRef1, onValueChange = { bRef1 = it }, label = { Text("G1") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = bRef2, onValueChange = { bRef2 = it }, label = { Text("G2") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = bRef3, onValueChange = { bRef3 = it }, label = { Text("G3") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = bRef4, onValueChange = { bRef4 = it }, label = { Text("G4") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = bRef5, onValueChange = { bRef5 = it }, label = { Text("G5") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("5-Gen Referral Commission — Standard Plan (BDT)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(value = sRef1, onValueChange = { sRef1 = it }, label = { Text("G1") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = sRef2, onValueChange = { sRef2 = it }, label = { Text("G2") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = sRef3, onValueChange = { sRef3 = it }, label = { Text("G3") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = sRef4, onValueChange = { sRef4 = it }, label = { Text("G4") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = sRef5, onValueChange = { sRef5 = it }, label = { Text("G5") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("5-Gen Referral Commission — Premium Plan (BDT)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(value = pRef1, onValueChange = { pRef1 = it }, label = { Text("G1") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = pRef2, onValueChange = { pRef2 = it }, label = { Text("G2") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = pRef3, onValueChange = { pRef3 = it }, label = { Text("G3") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = pRef4, onValueChange = { pRef4 = it }, label = { Text("G4") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = pRef5, onValueChange = { pRef5 = it }, label = { Text("G5") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("Fallback Referral Gen 1-5", style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(value = ref1, onValueChange = { ref1 = it }, label = { Text("G1") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = ref2, onValueChange = { ref2 = it }, label = { Text("G2") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = ref3, onValueChange = { ref3 = it }, label = { Text("G3") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = ref4, onValueChange = { ref4 = it }, label = { Text("G4") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = ref5, onValueChange = { ref5 = it }, label = { Text("G5") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            }

                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Course Section Enabled")
                                Switch(checked = courseEnabled, onCheckedChange = { courseEnabled = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("P2P Transfer Enabled")
                                Switch(checked = p2pEnabled, onCheckedChange = { p2pEnabled = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Maintenance Mode")
                                Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it }, modifier = Modifier.testTag("admin_maintenance_switch"))
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = maintTitle,
                                onValueChange = { maintTitle = it },
                                label = { Text("Maintenance Title / Notice") },
                                placeholder = { Text("e.g. Server maintenance in progress...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_maintenance_title_input")
                            )

                            Spacer(Modifier.height(10.dp))
                            FleearnPrimaryButton(
                                text = "Save Platform Settings",
                                enabled = cEmail.isNotBlank(),
                                onClick = {
                                    val updatedCompany = CompanyConfig(cName.trim(), cEmail.trim(), cAddr.trim(), cWeb.trim())
                                    val updatedRates = r.copy(
                                        sendMoneyFeeBdt = sendFee.toDoubleOrNull() ?: r.sendMoneyFeeBdt,
                                        jobPostFeeRate = jobRate.toDoubleOrNull() ?: r.jobPostFeeRate,
                                        teamCreateFeeBdt = teamFee.toDoubleOrNull() ?: r.teamCreateFeeBdt,
                                        productPostFeeBdt = prodFee.toDoubleOrNull() ?: r.productPostFeeBdt,
                                        typingJobRewardBdt = typingReward.toDoubleOrNull() ?: r.typingJobRewardBdt,
                                        typingDailyLimit = typingLimit.toIntOrNull()?.coerceIn(1, 20) ?: r.typingDailyLimit,
                                        typingJobTitle = typingTopic.trim(),
                                        adViewRewardBdt = adReward.toDoubleOrNull() ?: r.adViewRewardBdt,
                                        premiumRenewPriceBdt = premRenewPrice.toDoubleOrNull() ?: r.premiumRenewPriceBdt,
                                        referralGen1Bdt = ref1.toDoubleOrNull() ?: r.referralGen1Bdt,
                                        referralGen2Bdt = ref2.toDoubleOrNull() ?: r.referralGen2Bdt,
                                        referralGen3Bdt = ref3.toDoubleOrNull() ?: r.referralGen3Bdt,
                                        referralGen4Bdt = ref4.toDoubleOrNull() ?: r.referralGen4Bdt,
                                        referralGen5Bdt = ref5.toDoubleOrNull() ?: r.referralGen5Bdt,
                                        basicRefGen1 = bRef1.toDoubleOrNull() ?: r.basicRefGen1,
                                        basicRefGen2 = bRef2.toDoubleOrNull() ?: r.basicRefGen2,
                                        basicRefGen3 = bRef3.toDoubleOrNull() ?: r.basicRefGen3,
                                        basicRefGen4 = bRef4.toDoubleOrNull() ?: r.basicRefGen4,
                                        basicRefGen5 = bRef5.toDoubleOrNull() ?: r.basicRefGen5,
                                        standardRefGen1 = sRef1.toDoubleOrNull() ?: r.standardRefGen1,
                                        standardRefGen2 = sRef2.toDoubleOrNull() ?: r.standardRefGen2,
                                        standardRefGen3 = sRef3.toDoubleOrNull() ?: r.standardRefGen3,
                                        standardRefGen4 = sRef4.toDoubleOrNull() ?: r.standardRefGen4,
                                        standardRefGen5 = sRef5.toDoubleOrNull() ?: r.standardRefGen5,
                                        premiumRefGen1 = pRef1.toDoubleOrNull() ?: r.premiumRefGen1,
                                        premiumRefGen2 = pRef2.toDoubleOrNull() ?: r.premiumRefGen2,
                                        premiumRefGen3 = pRef3.toDoubleOrNull() ?: r.premiumRefGen3,
                                        premiumRefGen4 = pRef4.toDoubleOrNull() ?: r.premiumRefGen4,
                                        premiumRefGen5 = pRef5.toDoubleOrNull() ?: r.premiumRefGen5,
                                        instantAiSupportUrl = aiSupportUrl.trim(),
                                        courseEnabled = courseEnabled,
                                        p2pEnabled = p2pEnabled,
                                        maintenanceMode = maintenanceMode,
                                        maintenanceTitle = maintTitle.trim(),
                                        adViewLinks = r.adViewLinks
                                    )
                                    onSaveCompanyAndRates(updatedCompany, updatedRates, "")
                                },
                                modifier = Modifier.fillMaxWidth().testTag("admin_save_company_rates_btn")
                            )
                        }
                    }
                }

                "Promo Codes" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Add Promo Code",
                            icon = Icons.Outlined.LocalOffer,
                            onClick = { editingPromo = null; showPromoDialog = true },
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_promo_btn")
                        )
                    }
                    items(dashboard?.promoCodes.orEmpty(), key = { it.id }) { promo ->
                        val modeBadge = if (promo.promoType == "LIMITED") {
                            "LIMITED (${promo.usedCount}/${promo.maxUses})"
                        } else {
                            "PERMANENT (${promo.usedCount} used)"
                        }
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(promo.code, fontFamily = LocalFleearnFontFamily.current, fontWeight = FontWeight.Bold, color = FleearnMagentaBright)
                                    Text(
                                        "Discount: ${promo.discountBdt} BDT • $modeBadge • ${if (promo.active) "ACTIVE" else "INACTIVE"}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { editingPromo = promo; showPromoDialog = true }) { Text("Edit") }
                                    OutlinedButton(onClick = { onDeletePromoCode(promo.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }

                "Ad Links" -> {
                    item {
                        val comp = dashboard?.companyConfig ?: CompanyConfig()
                        val r = dashboard?.ratesConfig ?: PlatformRatesConfig()
                        val initialLinks = remember(r.adViewLinks) {
                            (0 until 5).map { idx -> r.adViewLinks.getOrElse(idx) { "" } }
                        }
                        var link1 by remember(initialLinks) { mutableStateOf(initialLinks[0]) }
                        var link2 by remember(initialLinks) { mutableStateOf(initialLinks[1]) }
                        var link3 by remember(initialLinks) { mutableStateOf(initialLinks[2]) }
                        var link4 by remember(initialLinks) { mutableStateOf(initialLinks[3]) }
                        var link5 by remember(initialLinks) { mutableStateOf(initialLinks[4]) }

                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Ad View Links (5 Links · 1h Reset)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FleearnMagentaBright
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Set 5 sponsored URLs. Users earn 0.15 BDT (15 Poisha) after staying 1m 30s on each link (resets every 1 hour).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = link1,
                                onValueChange = { link1 = it },
                                label = { Text("Ad Link 1 URL") },
                                placeholder = { Text("https://example.com/ad-1") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_ad_link_1")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = link2,
                                onValueChange = { link2 = it },
                                label = { Text("Ad Link 2 URL") },
                                placeholder = { Text("https://example.com/ad-2") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_ad_link_2")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = link3,
                                onValueChange = { link3 = it },
                                label = { Text("Ad Link 3 URL") },
                                placeholder = { Text("https://example.com/ad-3") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_ad_link_3")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = link4,
                                onValueChange = { link4 = it },
                                label = { Text("Ad Link 4 URL") },
                                placeholder = { Text("https://example.com/ad-4") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_ad_link_4")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = link5,
                                onValueChange = { link5 = it },
                                label = { Text("Ad Link 5 URL") },
                                placeholder = { Text("https://example.com/ad-5") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_ad_link_5")
                            )
                            Spacer(Modifier.height(12.dp))
                            FleearnPrimaryButton(
                                text = "Save 5 Ad Links",
                                onClick = {
                                    val cleaned = listOf(link1, link2, link3, link4, link5).map { it.trim() }
                                    onSaveCompanyAndRates(comp, r.copy(adViewLinks = cleaned), "")
                                },
                                modifier = Modifier.fillMaxWidth().testTag("admin_save_ad_links_btn")
                            )
                        }
                    }
                }

                "Withdraw Banks" -> {
                    item {
                        val currentBanks = dashboard?.withdrawBanks ?: WithdrawBankSettings()
                        var bkash by remember(currentBanks) { mutableStateOf(currentBanks.bkashEnabled) }
                        var nagad by remember(currentBanks) { mutableStateOf(currentBanks.nagadEnabled) }
                        var upay by remember(currentBanks) { mutableStateOf(currentBanks.upayEnabled) }
                        var redotpay by remember(currentBanks) { mutableStateOf(currentBanks.redotpayEnabled) }
                        var binance by remember(currentBanks) { mutableStateOf(currentBanks.binanceEnabled) }
                        var wise by remember(currentBanks) { mutableStateOf(currentBanks.wiseEnabled) }
                        var payoneer by remember(currentBanks) { mutableStateOf(currentBanks.payoneerEnabled) }
                        var visa by remember(currentBanks) { mutableStateOf(currentBanks.visaCardEnabled) }
                        var swift by remember(currentBanks) { mutableStateOf(currentBanks.swiftEnabled) }

                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Withdraw Banks Toggle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FleearnMagentaBright
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Turn individual withdrawal channels ON or OFF immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("bKash Withdrawal")
                                Switch(checked = bkash, onCheckedChange = { bkash = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Nagad Withdrawal")
                                Switch(checked = nagad, onCheckedChange = { nagad = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Upay Withdrawal")
                                Switch(checked = upay, onCheckedChange = { upay = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Redotpay (UID / Email)")
                                Switch(checked = redotpay, onCheckedChange = { redotpay = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Binance Pay (UID / Email)")
                                Switch(checked = binance, onCheckedChange = { binance = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Wise Transfer")
                                Switch(checked = wise, onCheckedChange = { wise = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Payoneer Account")
                                Switch(checked = payoneer, onCheckedChange = { payoneer = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("VISA Card Withdrawal")
                                Switch(checked = visa, onCheckedChange = { visa = it })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Swift Bank Transfer")
                                Switch(checked = swift, onCheckedChange = { swift = it })
                            }
                            Spacer(Modifier.height(12.dp))
                            FleearnPrimaryButton(
                                text = "Save Bank Controls",
                                onClick = {
                                    onUpdateWithdrawBanks(
                                        WithdrawBankSettings(
                                            bkashEnabled = bkash,
                                            nagadEnabled = nagad,
                                            upayEnabled = upay,
                                            redotpayEnabled = redotpay,
                                            binanceEnabled = binance,
                                            wiseEnabled = wise,
                                            payoneerEnabled = payoneer,
                                            visaCardEnabled = visa,
                                            swiftEnabled = swift
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("admin_save_withdraw_banks_btn")
                            )
                        }
                    }
                }

                "App Update" -> {
                    item {
                        val currentPopup = dashboard?.appUpdatePopup ?: AppUpdatePopupConfig()
                        var popupTitle by remember(currentPopup) { mutableStateOf(currentPopup.title) }
                        var linkUrl by remember(currentPopup) { mutableStateOf(currentPopup.linkUrl) }
                        var versionCodeText by remember(currentPopup) {
                            mutableStateOf(if (currentPopup.latestVersionCode > 0) currentPopup.latestVersionCode.toString() else "1")
                        }

                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "App Update Popup Configuration",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = FleearnMagentaBright
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "When latestVersionCode exceeds the installed APK versionCode, users see this update popup once per hour.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = popupTitle,
                                onValueChange = { popupTitle = it },
                                label = { Text("Update Popup Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_update_popup_title_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = linkUrl,
                                onValueChange = { linkUrl = it },
                                label = { Text("APK / Download URL") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_update_popup_url_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = versionCodeText,
                                onValueChange = { versionCodeText = it.filter(Char::isDigit) },
                                label = { Text("Latest Version Code (Integer)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_update_popup_version_input")
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FleearnPrimaryButton(
                                    text = "Save Popup",
                                    enabled = popupTitle.isNotBlank() && linkUrl.isNotBlank() && (versionCodeText.toIntOrNull() ?: 0) > 0,
                                    onClick = {
                                        onSaveAppUpdatePopup(popupTitle, linkUrl, versionCodeText.toIntOrNull() ?: 1)
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "admin_save_update_popup_btn"
                                )
                                OutlinedButton(
                                    onClick = onDeleteAppUpdatePopup,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                "Drive Offers" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Add Drive Offer",
                            icon = Icons.Outlined.Add,
                            onClick = { editingDrive = null; showDriveDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(dashboard?.driveOffers.orEmpty(), key = { it.id }) { offer ->
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${offer.operatorName} • ${offer.title}", fontWeight = FontWeight.Bold)
                            Text("${offer.dataGb} + ${offer.voiceMinutes} (${offer.validityDays}d) • ${offer.priceBdt} BDT (Cashback ${offer.commissionProfitBdt})", fontFamily = LocalFleearnFontFamily.current)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingDrive = offer; showDriveDialog = true }) { Text("Edit") }
                                OutlinedButton(onClick = { onDeleteDriveOffer(offer.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                "Game TopUp" -> {
                    item {
                        FleearnPrimaryButton(
                            text = "Add TopUp Package",
                            icon = Icons.Outlined.Add,
                            onClick = { editingTopUp = null; showTopUpDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(dashboard?.topUpPackages.orEmpty(), key = { it.id }) { pkg ->
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${pkg.gameName} • ${pkg.diamondsLabel}", fontWeight = FontWeight.Bold)
                            Text("Price: ${pkg.priceBdt} BDT • Cashback: ${pkg.cashbackBdt} BDT", fontFamily = LocalFleearnFontFamily.current)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingTopUp = pkg; showTopUpDialog = true }) { Text("Edit") }
                                OutlinedButton(onClick = { onDeleteTopUp(pkg.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }

                "SMM" -> {
                    val allSubmissions = dashboard?.smmSubmissions.orEmpty()
                    val pendingCount = allSubmissions.count { it.status == "PENDING" }
                    item {
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("SMM Payout Wallet", fontWeight = FontWeight.Bold)
                                    Text(
                                        "Balance: ${com.example.core.localization.formatMoney(actor.balanceBdt)}",
                                        color = LocalFleearnColors.current.profitGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = LocalFleearnFontFamily.current
                                    )
                                    Text(
                                        "Posting SMM deducts (Slots × Reward) + 20 BDT/FSD placement fee from your wallet; only the poster reviews submissions.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = onDepositClick, modifier = Modifier.testTag("staff_smm_deposit_btn")) {
                                    Icon(Icons.Outlined.AddCard, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Deposit")
                                }
                            }
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FleearnPrimaryButton(
                                text = "Create SMM",
                                icon = Icons.Outlined.Add,
                                onClick = { editingSmm = null; showSmmDialog = true },
                                modifier = Modifier.weight(1f),
                                testTag = "admin_create_smm_btn"
                            )
                            OutlinedButton(
                                onClick = { showSmmSubmissionsDialog = true },
                                modifier = Modifier.weight(1f).height(52.dp).testTag("admin_view_smm_submissions_btn")
                            ) {
                                Text(
                                    if (pendingCount > 0) "View Submissions ($pendingCount)" else "View Submissions",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    items(dashboard?.smmPlatforms.orEmpty(), key = { it.id }) { smm ->
                        val canModify = actor.role == UserRole.SUPER_ADMIN ||
                            smm.creatorUid == actor.uid ||
                            (smm.creatorUid.isBlank() && actor.role == UserRole.ADMIN)
                        FleearnLuxuryCard(modifier = Modifier.fillMaxWidth()) {
                            Text(smm.name, fontWeight = FontWeight.Bold)
                            Text(smm.instructions, style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Reward: ${com.example.core.localization.formatMoney(smm.rewardPriceBdt)} • Slots: ${smm.remainingSlots}/${smm.totalSlots}",
                                fontFamily = LocalFleearnFontFamily.current,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                "Boxes: ${smm.credentialFields.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!smm.tutorialVideoUrl.isNullOrBlank()) {
                                Text("Tutorial video attached ✓", color = FleearnMagentaBright, style = MaterialTheme.typography.labelSmall)
                            }
                            if (canModify) {
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { editingSmm = smm; showSmmDialog = true }) { Text("Edit") }
                                    OutlinedButton(onClick = { onDeleteSmm(smm.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDriveDialog) {
        DriveOfferEditorDialog(editingDrive, { showDriveDialog = false }) { req ->
            showDriveDialog = false
            onUpsertDriveOffer(req)
        }
    }
    if (showTopUpDialog) {
        TopUpPackageEditorDialog(editingTopUp, { showTopUpDialog = false }) { req ->
            showTopUpDialog = false
            onUpsertTopUp(req)
        }
    }
    if (showSmmDialog) {
        SmmPlatformEditorDialog(editingSmm, { showSmmDialog = false }) { id, name, instructions, reward, videoUri, existingVideoUrl, fields, totalSlots, emails ->
            showSmmDialog = false
            onUpsertSmmWithVideo(id, name, instructions, reward, videoUri, existingVideoUrl, fields, totalSlots, emails)
        }
    }
    if (showSmmSubmissionsDialog) {
        SmmSubmissionsDialog(
            submissions = dashboard?.smmSubmissions.orEmpty(),
            actor = actor,
            onDismiss = { showSmmSubmissionsDialog = false },
            onReview = onReviewSmmSubmission,
            onUpdateCode = onUpdateSmmSubmissionCode
        )
    }
    if (showPromoDialog) {
        PromoCodeEditorDialog(editingPromo, { showPromoDialog = false }) { req ->
            showPromoDialog = false
            onUpsertPromoCode(req)
        }
    }
}
