package com.example.ui.user

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AdWatchClaim
import com.example.data.model.SponsoredAd
import com.example.data.model.UserProfile
import com.example.i18n.LocalStrings
import com.example.ui.components.ActionSuccessDialog
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.formatTotalPoishaAsBdt
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlinx.coroutines.delay

private val AdsPageBg = Color(0xFFF8F9FB)
private val AdsHeroStart = Color(0xFFEC0F65)
private val AdsHeroEnd = Color(0xFFC8004E)
private val AdsSoftPink = Color(0xFFFDE4EE)
private val AdsSoftMint = Color(0xFFFDE4EE)
private val AdsMintGreen = Color(0xFFEC0F65)
private val AdsAmber = Color(0xFFEC0F65)
private val AdsCardBorder = Color(0xFFF8BBD0)

@Composable
fun WatchAdsScreen(
    profile: UserProfile,
    ads: List<SponsoredAd>,
    watchedAdIds: Set<String>,
    myAdClaims: List<AdWatchClaim>,
    myPostedAds: List<SponsoredAd>,
    onBack: () -> Unit,
    onGoDeposit: () -> Unit,
    onSubmitAdWatch: (SponsoredAd, (Result<Long>) -> Unit) -> Unit,
    onPostNewAd: (
        user: UserProfile,
        title: String,
        description: String,
        actionUrl: String,
        durationSeconds: Long,
        rewardCoins: Long,
        targetViews: Long,
        onDone: (Result<String>) -> Unit
    ) -> Unit,
    onDeleteMyAd: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) }
) {
    val strings = LocalStrings.current
    val wStr = strings.watchAds
    val topFeedback = LocalTopFeedback.current
    val haptic = LocalHapticFeedback.current

    var selectedAdForDetail by remember(profile.userId) { mutableStateOf<SponsoredAd?>(null) }
    var showPostAdDialog by remember { mutableStateOf(false) }
    var showMyAdsDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    var adSuccessRewardUnits by remember { mutableStateOf<Long?>(null) }

    var optimisticFloorPoisha by remember(profile.userId) { mutableLongStateOf(0L) }
    var optimisticClaimedIds by remember(profile.userId) { mutableStateOf<Set<String>>(emptySet()) }

    val effectiveWatchedIds = watchedAdIds + optimisticClaimedIds
    val profileTotalPoisha = profile.totalBalancePoisha.coerceAtLeast(0L)
    val displayedTotalPoisha = maxOf(profileTotalPoisha, optimisticFloorPoisha)
    val isActiveAccount = profile.status == "ACTIVE"

    val availableAds = remember(ads, effectiveWatchedIds, profile.userId) {
        ads.filter { ad ->
            ad.active &&
                ad.status != "COMPLETED" &&
                ad.remainingViews > 0L &&
                ad.id !in effectiveWatchedIds &&
                (ad.creatorRole == "ADMIN" || ad.creatorUid != profile.userId)
        }.sortedWith(compareBy<SponsoredAd> { it.sortOrder }.thenByDescending { it.createdAt?.seconds ?: 0L })
    }

    val myActiveUncompletedAds = remember(myPostedAds) {
        myPostedAds.filter { it.active && !it.isCompletedCampaign }
    }
    val myCompletedCampaigns = remember(myPostedAds) {
        myPostedAds.filter { it.isCompletedCampaign }
    }

    val detailAd = selectedAdForDetail
    if (detailAd != null) {
        WatchAdDetailScreen(
            ad = detailAd,
            isActiveAccount = isActiveAccount,
            onBack = { selectedAdForDetail = null },
            onClaimVerified = { ad, onDone ->
                val rewardUnits = ((ad.rewardCoins.coerceIn(10L, 2000L) / 10L) * 10L).coerceIn(10L, 2000L)
                val rewardPoisha = rewardUnits / 10L
                optimisticClaimedIds = optimisticClaimedIds + ad.id
                optimisticFloorPoisha = maxOf(optimisticFloorPoisha, profileTotalPoisha) + rewardPoisha
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                onSubmitAdWatch(ad) { result ->
                    result.onSuccess { credited ->
                        adSuccessRewardUnits = credited
                        selectedAdForDetail = null
                    }.onFailure { err ->
                        optimisticClaimedIds = optimisticClaimedIds - ad.id
                        optimisticFloorPoisha = (optimisticFloorPoisha - rewardPoisha)
                            .coerceAtLeast(profileTotalPoisha)
                        topFeedback(err.localizedMessage ?: strings.actionFailedMsg, false)
                    }
                    onDone(result)
                }
            }
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .background(AdsPageBg)
        ) {
            // Top Header Pill Row
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        border = BorderStroke(1.dp, AdsCardBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("watch_ads_back_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backToHome,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.backToHome,
                                color = TextPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = strings.menuWatchAds,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Crimson-Magenta Wallet Hero Banner (Pure BDT / Poisha, zero coins)
            item {
                val heroShape = RoundedCornerShape(22.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .shadow(10.dp, heroShape)
                        .clip(heroShape)
                        .background(Brush.linearGradient(listOf(AdsHeroStart, AdsHeroEnd)))
                        .padding(horizontal = 18.dp, vertical = 20.dp)
                ) {
                    // Decorative circles matching screenshot glow
                    Box(
                        modifier = Modifier
                            .size(150.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = 42.dp, y = (-42).dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                    )
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .align(Alignment.BottomStart)
                            .offset(x = (-30).dp, y = 34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = wStr.currentBalanceShort,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = wStr.currentBalanceShort,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White.copy(alpha = 0.95f),
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = formatTotalPoishaAsBdt(displayedTotalPoisha, forceDecimals = true),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 32.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("watch_ads_balance_value")
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // 3 Hero Pill Buttons: + অ্যাড দিন | আমার অ্যাড | হিস্ট্রি
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HeroActionPill(
                                label = wStr.postAdBtn,
                                icon = Icons.Default.AddCircleOutline,
                                onClick = {
                                    if (!isActiveAccount) return@HeroActionPill
                                    showPostAdDialog = true
                                },
                                testTag = "watch_ads_post_btn",
                                modifier = Modifier.weight(1.1f)
                            )
                            HeroActionPill(
                                label = if (myActiveUncompletedAds.isNotEmpty()) {
                                    "${wStr.myAdsBtn} (${myActiveUncompletedAds.size})"
                                } else {
                                    wStr.myAdsBtn
                                },
                                icon = Icons.AutoMirrored.Filled.ListAlt,
                                onClick = { showMyAdsDialog = true },
                                testTag = "watch_ads_my_ads_btn",
                                modifier = Modifier.weight(1.05f)
                            )
                            HeroActionPill(
                                label = wStr.historyBtn,
                                icon = Icons.Default.History,
                                onClick = { showHistoryDialog = true },
                                testTag = "watch_ads_history_btn",
                                modifier = Modifier.weight(0.85f)
                            )
                        }
                    }
                }
            }

            // ⚡ Available Tasks Pill Header
            item {
                Row(
                    horizontalArrangement = Arrangement.Start,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AdsSoftPink,
                        modifier = Modifier.testTag("watch_ads_available_header")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = AdsHeroStart,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = wStr.availableTasksPill,
                                style = MaterialTheme.typography.titleSmall,
                                color = AdsHeroStart,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            if (availableAds.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AdsCardBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .testTag("watch_ads_empty_box")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (ads.isEmpty()) wStr.noActiveMyAdsBody else strings.watchAdsAllCompletedTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = strings.watchAdsAllCompletedBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { showPostAdDialog = true },
                                enabled = isActiveAccount,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AdsHeroStart, contentColor = Color.White),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(wStr.postAdBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(availableAds, key = { _, ad -> ad.id }) { idx, ad ->
                    SponsoredAdFeedCard(
                        ad = ad,
                        onWatchClick = { selectedAdForDetail = ad },
                        enabled = isActiveAccount,
                        testTag = "watch_ad_card_$idx"
                    )
                }
            }
        }
    }

    if (showPostAdDialog) {
        PostSponsoredAdDialog(
            profile = profile,
            onDismiss = { showPostAdDialog = false },
            onGoDeposit = onGoDeposit,
            onPostNewAd = onPostNewAd
        )
    }

    if (showMyAdsDialog) {
        MyPostedAdsDialog(
            myActiveAds = myActiveUncompletedAds,
            onDismiss = { showMyAdsDialog = false },
            onDeleteAd = { adId, cb ->
                onDeleteMyAd(adId) { res ->
                    if (res.isSuccess) {
                        topFeedback(strings.statusCompleted, true)
                    } else {
                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                    }
                    cb(res)
                }
            }
        )
    }

    if (showHistoryDialog) {
        AdWatchHistoryDialog(
            claims = myAdClaims,
            completedPostedAds = myCompletedCampaigns,
            onDismiss = { showHistoryDialog = false },
            onDeleteAd = { adId, cb ->
                onDeleteMyAd(adId) { res ->
                    if (res.isSuccess) {
                        topFeedback(strings.statusCompleted, true)
                    } else {
                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                    }
                    cb(res)
                }
            }
        )
    }

    adSuccessRewardUnits?.let { reward ->
        ActionSuccessDialog(
            title = wStr.adSuccessTitle,
            subtitle = wStr.adSuccessSubtitle,
            amountText = "+৳${formatCoinsAsBdt(reward)}",
            onDismiss = { adSuccessRewardUnits = null }
        )
    }
}

@Composable
private fun HeroActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f)),
        modifier = modifier.heightIn(min = 48.dp).testTag(testTag)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SponsoredAdFeedCard(
    ad: SponsoredAd,
    onWatchClick: () -> Unit,
    enabled: Boolean,
    testTag: String
) {
    val wStr = LocalStrings.current.watchAds

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AdsCardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .testTag(testTag)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = ad.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Time & Reward Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AdsSoftPink)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = AdsHeroStart,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${ad.durationSeconds} ${wStr.secShortSuffix}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AdsSoftMint)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CardGiftcard,
                                contentDescription = null,
                                tint = AdsMintGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "৳${formatCoinsAsBdt(ad.rewardCoins)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = AdsMintGreen,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Target / Completed / Remaining row
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Group, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(15.dp))
                    Text(
                        text = "${wStr.targetLabel} ${ad.safeTargetViews}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AdsHeroStart, modifier = Modifier.size(15.dp))
                    Text(
                        text = "${wStr.doneLabel} ${ad.safeCompletedViews}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AdsHeroStart,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.HourglassBottom, contentDescription = null, tint = AdsAmber, modifier = Modifier.size(15.dp))
                    Text(
                        text = "${wStr.remainingLabel} ${ad.remainingViews}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AdsAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = onWatchClick,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AdsHeroStart, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("${testTag}_btn")
            ) {
                Text(
                    text = wStr.watchAdCardBtn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun WatchAdDetailScreen(
    ad: SponsoredAd,
    isActiveAccount: Boolean,
    onBack: () -> Unit,
    onClaimVerified: (SponsoredAd, (Result<Long>) -> Unit) -> Unit
) {
    val strings = LocalStrings.current
    val wStr = strings.watchAds
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val topFeedback = LocalTopFeedback.current

    var isWaitingExternalTab by remember(ad.id) { mutableStateOf(false) }
    var tabStartElapsedMs by remember(ad.id) { mutableLongStateOf(0L) }
    var liveElapsedSeconds by remember(ad.id) { mutableIntStateOf(0) }
    var isInAppFallbackRunning by remember(ad.id) { mutableStateOf(false) }
    var fallbackSecondsLeft by remember(ad.id) { mutableIntStateOf(ad.durationSeconds.toInt()) }
    var earlyReturnError by remember(ad.id) { mutableStateOf<String?>(null) }
    var isClaiming by remember(ad.id) { mutableStateOf(false) }

    BackHandler(enabled = !isClaiming) {
        isWaitingExternalTab = false
        isInAppFallbackRunning = false
        onBack()
    }

    // Track elapsed seconds while user is browsing the external ad tab
    LaunchedEffect(isWaitingExternalTab, tabStartElapsedMs) {
        while (isWaitingExternalTab) {
            liveElapsedSeconds = ((SystemClock.elapsedRealtime() - tabStartElapsedMs) / 1000L).toInt().coerceAtLeast(0)
            delay(1000L)
        }
    }

    // Fallback in-app timer if an admin ad has no external URL
    LaunchedEffect(isInAppFallbackRunning, ad.id) {
        if (isInAppFallbackRunning) {
            val total = ad.durationSeconds.toInt().coerceIn(5, 60)
            for (sec in total downTo 1) {
                fallbackSecondsLeft = sec
                delay(1000L)
            }
            isInAppFallbackRunning = false
            isClaiming = true
            onClaimVerified(ad) { isClaiming = false }
        }
    }

    // Verify stay duration when user resumes back from the browser tab
    DisposableEffect(lifecycleOwner, ad.id) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && isWaitingExternalTab && !isClaiming) {
                val elapsedSec = (SystemClock.elapsedRealtime() - tabStartElapsedMs) / 1000L
                isWaitingExternalTab = false
                if (elapsedSec < ad.durationSeconds) {
                    val msg = String.format(Locale.US, wStr.earlyReturnFailedFmt, ad.durationSeconds.toInt(), elapsedSec.toInt())
                    earlyReturnError = msg
                    topFeedback(msg, false)
                } else {
                    earlyReturnError = null
                    isClaiming = true
                    onClaimVerified(ad) { isClaiming = false }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(AdsPageBg)
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 110.dp)
    ) {
        // Centered Top White Pill Back Button (Screenshot 2)
        Surface(
            onClick = {
                if (!isClaiming) {
                    isWaitingExternalTab = false
                    isInAppFallbackRunning = false
                    onBack()
                }
            },
            shape = RoundedCornerShape(50),
            color = Color.White,
            border = BorderStroke(1.dp, AdsCardBorder),
            shadowElevation = 3.dp,
            modifier = Modifier.heightIn(min = 48.dp).testTag("watch_ad_detail_back_btn")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = wStr.backBtnLabel,
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = wStr.backBtnLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // White Card with Crimson Top Border Strip (Screenshot 2)
        val detailShape = RoundedCornerShape(22.dp)
        Surface(
            shape = detailShape,
            color = Color.White,
            border = BorderStroke(1.dp, AdsCardBorder),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                // Top crimson accent bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(AdsHeroStart)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 26.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(AdsSoftPink)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = ad.title,
                            tint = AdsHeroStart,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Text(
                        text = ad.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    if (ad.description.isNotBlank() && ad.description.trim() != ad.title.trim()) {
                        Text(
                            text = ad.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Instruction Warning Box matching Screenshot 2
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val annotatedInstruction = buildAnnotatedString {
                            append(wStr.warningBeforeTab)
                            withStyle(SpanStyle(color = AdsHeroStart, fontWeight = FontWeight.Bold)) {
                                append(wStr.warningHighlightTab)
                            }
                            append(wStr.warningMidSeconds)
                            withStyle(SpanStyle(color = AdsHeroStart, fontWeight = FontWeight.Bold)) {
                                append("${ad.durationSeconds}${wStr.warningSecondsSuffix}")
                            }
                            append(wStr.warningAfterCancel)
                        }
                        Text(
                            text = annotatedInstruction,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                        )
                    }

                    earlyReturnError?.let { errMsg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFF0F5),
                            border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errMsg,
                                style = MaterialTheme.typography.labelMedium,
                                color = CrimsonError,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (isWaitingExternalTab) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFF0F5),
                            border = BorderStroke(1.dp, AdsHeroStart.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = "${wStr.waitingInTabLabel} (${liveElapsedSeconds} / ${ad.durationSeconds} ${wStr.secShortSuffix})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AdsHeroStart,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                LinearProgressIndicator(
                                    progress = {
                                        (liveElapsedSeconds.toFloat() / ad.durationSeconds.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                    },
                                    color = AdsHeroStart,
                                    trackColor = Color.White,
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    } else if (isInAppFallbackRunning) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFF0F5),
                            border = BorderStroke(1.dp, AdsHeroStart.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, wStr.inAppTimerFallbackFmt, fallbackSecondsLeft),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AdsHeroStart,
                                    fontWeight = FontWeight.Bold
                                )
                                LinearProgressIndicator(
                                    progress = {
                                        val total = ad.durationSeconds.toFloat().coerceAtLeast(1f)
                                        ((total - fallbackSecondsLeft) / total).coerceIn(0f, 1f)
                                    },
                                    color = AdsHeroStart,
                                    trackColor = Color.White,
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (!isActiveAccount || isClaiming || isInAppFallbackRunning) return@Button
                            earlyReturnError = null
                            val url = ad.actionUrl?.trim()
                            if (!url.isNullOrBlank()) {
                                tabStartElapsedMs = SystemClock.elapsedRealtime()
                                liveElapsedSeconds = 0
                                isWaitingExternalTab = true
                                openExternalUrl(context, url)
                            } else {
                                isInAppFallbackRunning = true
                            }
                        },
                        enabled = isActiveAccount && !isClaiming && !isInAppFallbackRunning,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AdsHeroStart, contentColor = Color.White),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("watch_ad_open_btn")
                    ) {
                        if (isClaiming) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = wStr.openAdBtn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}
