package com.example.ui.user

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EarningPackage
import com.example.data.model.MicroJob
import com.example.data.model.MicroJobCategory
import com.example.data.model.MicroJobSubmission
import com.example.data.model.PaymentMethod
import com.example.data.model.SponsoredAd
import com.example.data.model.UserPackage
import com.example.data.model.UserProfile
import com.example.data.repository.DefaultCatalog
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.ActionSuccessDialog
import com.example.ui.components.AppBrandLogoBadge
import com.example.ui.components.FloatingBottomNavBar
import com.example.ui.components.FloatingCheckInFab
import com.example.ui.components.FloatingHelplineFab
import com.example.ui.components.FloatingNavItem
import com.example.ui.components.HelplineDialog
import com.example.ui.components.HistoryCheckmarkBadge
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.JobBriefcaseIcon
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.SupportHeadsetIcon
import com.example.ui.components.OfficialTelegramWelcomeDialog
import com.example.ui.components.OnlineStatusPill
import com.example.ui.components.SkyGradientBrush
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.components.websiteWarmGridBackground
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalBrandPalette
import com.example.ui.theme.MenuBlue
import com.example.ui.theme.MenuPurple
import com.example.ui.theme.MenuTeal
import com.example.ui.theme.SkyCanvasTop
import com.example.ui.theme.SoftHeaderBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class UserTab {
    DASHBOARD,
    MY_PRODUCTS,
    PRODUCTS,
    TEAM,
    PROFILE,
    WALLET,
    TRANSACTIONS,
    WATCH_ADS,
    CAPTCHA,
    MOBILE_RECHARGE,
    MY_JOBS,
    GMAIL_SELL,
    SCRATCH_CARD,
    MY_TEAM,
    DAILY_MONTHLY,
    CATEGORY_HISTORY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserAppShell(
    viewModel: UserViewModel,
    profile: UserProfile,
    currentLanguage: AppLanguage,
    isOnline: Boolean,
    onToggleLanguage: () -> Unit,
    onLogout: () -> Unit,
    isAdmin: Boolean = false,
    onSwitchToAdminPanel: () -> Unit = {},
    isReadOnlyInspect: Boolean = false,
    onExitInspect: () -> Unit = {},
    justRegisteredWelcome: Boolean = false,
    onDismissWelcomeBonus: () -> Unit = {},
    autoShowTelegramPopup: Boolean = false
) {
    val strings = LocalStrings.current
    val topFeedback = LocalTopFeedback.current

    var currentUserTab by remember(profile.userId, isReadOnlyInspect) { mutableStateOf(UserTab.DASHBOARD) }
    var walletInitialTab by remember(profile.userId, isReadOnlyInspect) { mutableIntStateOf(0) }
    var walletNavTick by remember(profile.userId, isReadOnlyInspect) { mutableIntStateOf(0) }
    var selectedHistoryCategory by remember(profile.userId, isReadOnlyInspect) { mutableStateOf(HistoryCategory.WITHDRAW) }
    var historyNavTick by remember(profile.userId, isReadOnlyInspect) { mutableIntStateOf(0) }
    val tabStateHolder = rememberSaveableStateHolder()

    var hasShownSessionTelegramPopup by rememberSaveable(profile.userId) { mutableStateOf(false) }
    var showTelegramPopup by remember { mutableStateOf(false) }
    var showCheckInDialog by remember { mutableStateOf(false) }
    var showHelplineDialog by remember { mutableStateOf(false) }
    var showInboxDialog by remember { mutableStateOf(false) }

    LaunchedEffect(profile.userId, autoShowTelegramPopup, justRegisteredWelcome, isReadOnlyInspect) {
        if (!isReadOnlyInspect && autoShowTelegramPopup && !justRegisteredWelcome && !hasShownSessionTelegramPopup) {
            hasShownSessionTelegramPopup = true
            showTelegramPopup = true
        }
    }

    if (currentUserTab != UserTab.DASHBOARD) {
        BackHandler { currentUserTab = UserTab.DASHBOARD }
    } else if (isReadOnlyInspect) {
        BackHandler { onExitInspect() }
    }

    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val notices by viewModel.activeNotices.collectAsStateWithLifecycle()
    val packages by viewModel.packages.collectAsStateWithLifecycle()
    val packagesPublishedInDb by viewModel.packagesPublishedInDb.collectAsStateWithLifecycle()
    val userPackages by viewModel.userPackages.collectAsStateWithLifecycle()
    val taskSubmissions by viewModel.taskSubmissions.collectAsStateWithLifecycle()
    val deposits by viewModel.deposits.collectAsStateWithLifecycle()
    val withdrawals by viewModel.withdrawals.collectAsStateWithLifecycle()
    val referrals by viewModel.referrals.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val userMessages by viewModel.userMessages.collectAsStateWithLifecycle()
    val sponsoredAds by viewModel.sponsoredAds.collectAsStateWithLifecycle()
    val myAdClaims by viewModel.myAdClaims.collectAsStateWithLifecycle()
    val watchedAdIds by viewModel.watchedAdIds.collectAsStateWithLifecycle()
    val myPostedAds by viewModel.myPostedAds.collectAsStateWithLifecycle()
    val homeBanners by viewModel.homeBanners.collectAsStateWithLifecycle()
    val activeMicroJobs by viewModel.activeMicroJobs.collectAsStateWithLifecycle()
    val myPostedJobs by viewModel.myPostedJobs.collectAsStateWithLifecycle()
    val myJobSubmissions by viewModel.myJobSubmissions.collectAsStateWithLifecycle()
    val myPostedJobSubmissions by viewModel.myPostedJobSubmissions.collectAsStateWithLifecycle()
    val gmailSubmissions by viewModel.gmailSubmissions.collectAsStateWithLifecycle()
    val scratchPlays by viewModel.scratchPlays.collectAsStateWithLifecycle()
    val brand = LocalBrandPalette.current
    val isBn = strings.language == AppLanguage.BN

    val notifyReadOnly: () -> Unit = remember(strings.adminInspectReadOnlyMsg) {
        { topFeedback(strings.adminInspectReadOnlyMsg, false) }
    }
    val readOnlyException = remember(strings.adminInspectReadOnlyMsg) {
        IllegalStateException(strings.adminInspectReadOnlyMsg)
    }

    val handlePurchasePackage: (EarningPackage, (Result<Unit>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { pkg, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.purchasePackage(pkg, onDone)
                }
            }
        }
    val handleCollectDaily: (UserPackage, (Result<Long>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { userPackage, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.collectDailyReward(userPackage, onDone)
                }
            }
        }
    val handleSubmitTaskProof: (UserProfile, UserPackage, String, String, (Result<Unit>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { user, userPackage, title, proof, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.submitTaskProof(user, userPackage, title, proof, onDone)
                }
            }
        }
    val handleSubmitDeposit: (
        UserProfile,
        PaymentMethod,
        String,
        String,
        Long,
        String,
        String,
        String?,
        (Result<Unit>) -> Unit
    ) -> Unit = remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
        { user, method, paymentNum, senderNum, amount, trxId, note, img, onDone ->
            if (isReadOnlyInspect) {
                notifyReadOnly()
                onDone(Result.failure(readOnlyException))
            } else {
                viewModel.submitDeposit(user, method, paymentNum, senderNum, amount, trxId, note, img, onDone)
            }
        }
    }
    val handleSubmitWithdraw: (UserProfile, PaymentMethod, String, Long, String, (Result<Unit>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { user, method, accountNum, amount, pin, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.submitWithdrawal(user, method, accountNum, amount, pin, onDone)
                }
            }
        }
    val handleSubmitMobileRecharge: (UserProfile, String, String, String, Long, String, (Result<Unit>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { user, opCode, opName, phone, amount, pin, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.submitMobileRecharge(user, opCode, opName, phone, amount, pin, onDone)
                }
            }
        }
    val handleSubmitCaptchaSolve: ((Result<Long>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.submitCaptchaSolve(onDone)
                }
            }
        }
    val handleSubmitAdWatch: (SponsoredAd, (Result<Long>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { ad, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.submitAdWatch(ad, onDone)
                }
            }
        }
    val handlePostSponsoredAd: (UserProfile, String, String, String, Long, Long, Long, (Result<String>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { user, title, desc, url, dur, coins, views, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.postSponsoredAd(user, title, desc, url, dur, coins, views, onDone)
                }
            }
        }
    val handleDeleteMySponsoredAd: (String, (Result<Unit>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { adId, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.deleteMySponsoredAd(adId, onDone)
                }
            }
        }
    val handleClaimCaptchaBonus: ((Result<Long>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.claimCaptchaBonus(onDone)
                }
            }
        }
    val handleConvertCoins: ((Result<Long>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.convertTypingCoins(onDone)
                }
            }
        }
    val handleUpdateProfile: (String, String, (Result<Unit>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { name, phone, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.updateProfile(name, phone, onDone)
                }
            }
        }
    val handleResetPin: (String, (Result<Unit>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { newPin, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.updatePin(newPin, onDone)
                }
            }
        }
    val handleSubmitJobWork: (UserProfile, MicroJob, String, List<String>, (Result<Unit>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { user, job, proof, imgs, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.submitMicroJobWork(user, job, proof, imgs, onDone)
                }
            }
        }
    val handlePostNewJob: (UserProfile, MicroJobCategory, String, String, String?, Long, Long, List<String>, String?, (Result<String>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { user, cat, title, desc, url, reward, spots, proofSteps, sampleImg, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.postMicroJob(user, cat, title, desc, url, reward, spots, proofSteps, sampleImg, onDone)
                }
            }
        }
    val handleReviewPostedJobSubmission: (MicroJobSubmission, Boolean, String, (Result<Unit>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { submission, approve, note, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.reviewPostedJobSubmission(submission, approve, note, onDone)
                }
            }
        }
    val handleSubmitGmail: (UserProfile, String, String, Long, (Result<Unit>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { user, email, password, reward, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.submitGmailAccount(user, email, password, reward, onDone)
                }
            }
        }

    val handleBuyScratchCards: (Int, (Result<Unit>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { qty, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.buyScratchCards(qty, onDone)
                }
            }
        }
    val handleClaimScratchCard: (String, Long, (Result<Long>) -> Unit) -> Unit =
        remember(isReadOnlyInspect, viewModel, notifyReadOnly, readOnlyException) {
            { userName, prize, onDone ->
                if (isReadOnlyInspect) {
                    notifyReadOnly()
                    onDone(Result.failure(readOnlyException))
                } else {
                    viewModel.claimScratchCardPrize(userName, prize, onDone)
                }
            }
        }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().websiteWarmGridBackground()) {
        val useRail = maxWidth >= 600.dp

        val userNavItems = remember(strings, isBn) {
            listOf(
                FloatingNavItem(UserTab.DASHBOARD, if (isBn) "হোম" else "Home", Icons.Default.GridView, "nav_dashboard"),
                FloatingNavItem(UserTab.MY_JOBS, if (isBn) "মাইক্রো জব" else "Micro Job", JobBriefcaseIcon, "nav_my_jobs"),
                FloatingNavItem(UserTab.SCRATCH_CARD, if (isBn) "বোনাস" else "Bonus", Icons.Default.AutoAwesome, "nav_scratch_bonus"),
                FloatingNavItem(UserTab.TEAM, if (isBn) "রেফার" else "Refer", Icons.Default.CardGiftcard, "nav_referrals"),
                FloatingNavItem(UserTab.PROFILE, if (isBn) "প্রোফাইল" else "Profile", Icons.Default.AccountBox, "nav_profile")
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = SoftHeaderBlue,
                            titleContentColor = TextPrimary
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AppBrandLogoBadge(sizeDp = 36)
                                Spacer(modifier = Modifier.width(9.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isReadOnlyInspect) {
                                            Text(
                                                text = "${strings.adminInspectBannerBadge} • ${profile.name}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Black,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else {
                                            Text(
                                                text = "nice ",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "X ",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = brand.primary,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "money",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                    OnlineStatusPill(isOnline = isOnline)
                                }
                            }
                        },
                        actions = {
                            val unreadMsgCount = remember(userMessages) { userMessages.count { !it.read } }
                            if (userMessages.isNotEmpty()) {
                                Surface(
                                    onClick = { showInboxDialog = true },
                                    shape = RoundedCornerShape(50),
                                    color = if (unreadMsgCount > 0) Color(0xFFEC0F65) else Color.White.copy(alpha = 0.96f),
                                    border = BorderStroke(1.dp, Color.White),
                                    modifier = Modifier.padding(end = 6.dp).testTag("topbar_inbox_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Mail,
                                            contentDescription = strings.adminInboxTitle,
                                            tint = if (unreadMsgCount > 0) Color.White else MenuPurple,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        if (unreadMsgCount > 0) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = unreadMsgCount.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            if (!isReadOnlyInspect) {
                                Surface(
                                    onClick = { showHelplineDialog = true },
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.94f),
                                    border = BorderStroke(1.dp, Color.White),
                                    modifier = Modifier.padding(end = 6.dp).testTag("topbar_helpline_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = SupportHeadsetIcon,
                                            contentDescription = strings.menuHelpline,
                                            tint = MenuTeal,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.menuHelpline,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MenuTeal,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            if (isReadOnlyInspect) {
                                Surface(
                                    onClick = onExitInspect,
                                    shape = RoundedCornerShape(50),
                                    color = EmeraldSuccess,
                                    border = BorderStroke(1.dp, Color.White),
                                    modifier = Modifier.padding(end = 6.dp).testTag("exit_user_inspect_btn")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = strings.exitUserInspectBtn,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.exitUserInspectBtn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else if (isAdmin) {
                                Surface(
                                    onClick = onSwitchToAdminPanel,
                                    shape = RoundedCornerShape(50),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color.White),
                                    modifier = Modifier.padding(end = 6.dp).testTag("admin_mode_toggle")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AdminPanelSettings,
                                            contentDescription = strings.adminPanel,
                                            tint = MenuBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.adminPanel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MenuBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            LanguageToggleChip(
                                currentLanguage = currentLanguage,
                                onToggle = onToggleLanguage,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                        }
                    )
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = Color.White,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            userNavItems.forEach { item ->
                                val isSelected = currentUserTab == item.tab
                                NavigationRailItem(
                                    selected = isSelected,
                                    onClick = { currentUserTab = item.tab },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (isReadOnlyInspect) {
                            Surface(
                                color = Color(0xFFC8004E),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_inspect_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = strings.adminInspectBannerBadge,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${strings.adminInspectBannerBadge}: ${profile.name} (${profile.phone})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            val openDeposit: () -> Unit = remember {
                                {
                                    walletInitialTab = 0
                                    walletNavTick++
                                    currentUserTab = UserTab.WALLET
                                }
                            }
                            val openWithdraw: () -> Unit = remember {
                                {
                                    walletInitialTab = 1
                                    walletNavTick++
                                    currentUserTab = UserTab.WALLET
                                }
                            }
                            val openHistoryCategory: (HistoryCategory) -> Unit = remember {
                                { category ->
                                    selectedHistoryCategory = category
                                    historyNavTick++
                                    currentUserTab = UserTab.CATEGORY_HISTORY
                                }
                            }
                            val goDashboard: () -> Unit = remember { { currentUserTab = UserTab.DASHBOARD } }
                            val goMyProducts: () -> Unit = remember { { currentUserTab = UserTab.MY_PRODUCTS } }
                            val goPackages: () -> Unit = remember { { currentUserTab = UserTab.PRODUCTS } }
                            val goTeam: () -> Unit = remember { { currentUserTab = UserTab.TEAM } }
                            val goProfile: () -> Unit = remember { { currentUserTab = UserTab.PROFILE } }
                            val goTransactions: () -> Unit = remember { { currentUserTab = UserTab.TRANSACTIONS } }
                            val goWatchAds: () -> Unit = remember { { currentUserTab = UserTab.WATCH_ADS } }
                            val goCaptcha: () -> Unit = remember { { currentUserTab = UserTab.CAPTCHA } }
                            val goRecharge: () -> Unit = remember { { currentUserTab = UserTab.MOBILE_RECHARGE } }
                            val goMyJobs: () -> Unit = remember(appConfig.enableMyJobs, isAdmin) {
                                {
                                    if (!appConfig.enableMyJobs && !isAdmin) topFeedback(if (isBn) "এই ফিচারটি সাময়িকভাবে বন্ধ আছে" else "Temporarily paused", false)
                                    else currentUserTab = UserTab.MY_JOBS
                                }
                            }
                            val goGmailSell: () -> Unit = remember(appConfig.enableGmailSell, isAdmin) {
                                {
                                    if (!appConfig.enableGmailSell && !isAdmin) topFeedback(if (isBn) "জিমেইল সেল সাময়িকভাবে বন্ধ আছে" else "Gmail Sell paused", false)
                                    else currentUserTab = UserTab.GMAIL_SELL
                                }
                            }
                            val goScratchCard: () -> Unit = remember(appConfig.enableDailyGift, isAdmin) {
                                {
                                    if (!appConfig.enableDailyGift && !isAdmin) topFeedback(if (isBn) "গিফট কার্ড সাময়িকভাবে বন্ধ আছে" else "Gift cards paused", false)
                                    else currentUserTab = UserTab.SCRATCH_CARD
                                }
                            }
                            val goMyTeam: () -> Unit = remember(appConfig.enableTeam, isAdmin) {
                                {
                                    if (!appConfig.enableTeam && !isAdmin) topFeedback(if (isBn) "টিম সিস্টেম সাময়িকভাবে বন্ধ আছে" else "Team paused", false)
                                    else currentUserTab = UserTab.MY_TEAM
                                }
                            }
                            val goDailyMonthly: () -> Unit = remember(appConfig.enableDailyMonthly, isAdmin) {
                                {
                                    if (!appConfig.enableDailyMonthly && !isAdmin) topFeedback(if (isBn) "লিডারবোর্ড সাময়িকভাবে বন্ধ আছে" else "Leaderboard paused", false)
                                    else currentUserTab = UserTab.DAILY_MONTHLY
                                }
                            }
                            val openHelpline: () -> Unit = remember { { showHelplineDialog = true } }
                            val openTelegram: () -> Unit = remember { { showTelegramPopup = true } }
                            val todayCaptcha = remember(profile.captchaLastDate, profile.adWatchLastDate) { viewModel.todayCaptchaDate() }

                            Crossfade(
                                targetState = currentUserTab,
                                animationSpec = tween(durationMillis = 90),
                                label = "user_tab_crossfade"
                            ) { activeTab ->
                                tabStateHolder.SaveableStateProvider(key = "user_${profile.userId}_${isReadOnlyInspect}_${activeTab.name}") {
                                    when (activeTab) {
                                        UserTab.DASHBOARD -> UserDashboardScreen(
                                            profile = profile,
                                            notices = notices,
                                            transactions = transactions,
                                            onGoDeposit = openDeposit,
                                            onGoWithdraw = openWithdraw,
                                            onGoMyProducts = goMyProducts,
                                            onGoPackages = goPackages,
                                            onGoReferrals = goTeam,
                                            onViewAllTransactions = goTransactions,
                                            onOpenHelpline = openHelpline,
                                            onGoWatchAds = goWatchAds,
                                            onGoCaptcha = goCaptcha,
                                            onGoMobileRecharge = goRecharge,
                                            onGoMyJobs = goMyJobs,
                                            onGoGmailSell = goGmailSell,
                                            onGoScratchCard = goScratchCard,
                                            onGoMyTeam = goMyTeam,
                                            onGoDailyMonthly = goDailyMonthly,
                                            onOpenHistoryCategory = openHistoryCategory,
                                            todayCaptchaDate = todayCaptcha,
                                            referralCommissionPercent = appConfig.referralCommissionPercent,
                                            gmailReward = appConfig.gmailReward,
                                            homeNoticeMessage = appConfig.webTickerMessage,
                                            userMessages = userMessages,
                                            onMarkMessageRead = { msgId ->
                                                if (isReadOnlyInspect) notifyReadOnly()
                                                else viewModel.markMessageRead(msgId)
                                            },
                                            sponsoredAds = sponsoredAds,
                                            watchedAdIds = watchedAdIds,
                                            homeBanners = homeBanners,
                                            activeJobsCount = activeMicroJobs.count { it.remainingSpots > 0L },
                                            pendingJobApprovalsCount = myPostedJobSubmissions.count { it.status == "PENDING" }
                                        )
                                        UserTab.MY_PRODUCTS -> MyProductsScreen(
                                            profile = profile,
                                            userPackages = userPackages,
                                            taskSubmissions = taskSubmissions,
                                            onCollectDaily = handleCollectDaily,
                                            onSubmitTaskProof = handleSubmitTaskProof,
                                            onGoBrowseProducts = goPackages
                                        )
                                        UserTab.PRODUCTS -> ProductsCatalogScreen(
                                            profile = profile,
                                            packages = packages,
                                            packagesPublishedInDb = packagesPublishedInDb,
                                            onPurchasePackage = handlePurchasePackage,
                                            onGoDeposit = openDeposit,
                                            userPackages = userPackages,
                                            onCollectDaily = handleCollectDaily,
                                            onSubmitTaskProof = handleSubmitTaskProof
                                        )
                                        UserTab.TEAM -> ReferralScreen(
                                            profile = profile,
                                            referrals = referrals,
                                            commissionPercent = appConfig.referralCommissionPercent,
                                            referNoticeMessage = appConfig.referNoticeMessage,
                                            referralBaseUrl = appConfig.referralBaseUrl
                                        )
                                        UserTab.PROFILE -> ProfileSecurityScreen(
                                            profile = profile,
                                            currentLanguage = currentLanguage,
                                            onToggleLanguage = onToggleLanguage,
                                            onGoDeposit = openDeposit,
                                            onGoWithdraw = openWithdraw,
                                            onGoInviteLink = goTeam,
                                            onGoWithdrawHistory = remember { { openHistoryCategory(HistoryCategory.WITHDRAW) } },
                                            onGoWithdrawTimelineHistory = remember { { openHistoryCategory(HistoryCategory.WITHDRAW_TIMELINE) } },
                                            onGoDepositHistory = remember { { openHistoryCategory(HistoryCategory.DEPOSIT) } },
                                            onGoMobileRechargeHistory = remember { { openHistoryCategory(HistoryCategory.MOBILE_RECHARGE) } },
                                            onGoWorkHistory = remember { { openHistoryCategory(HistoryCategory.WORK) } },
                                            onShowTelegramPopup = openTelegram,
                                            onOpenHelpline = openHelpline,
                                            onGoWatchAds = goWatchAds,
                                            onGoCaptcha = goCaptcha,
                                            onGoMobileRecharge = goRecharge,
                                            onUpdateProfile = handleUpdateProfile,
                                            onResetPin = handleResetPin,
                                            onLogout = if (isReadOnlyInspect) onExitInspect else onLogout
                                        )
                                        UserTab.WALLET -> WalletScreen(
                                            initialTab = walletInitialTab,
                                            tabSelectionTick = walletNavTick,
                                            profile = profile,
                                            appConfig = appConfig,
                                            deposits = deposits,
                                            withdrawals = withdrawals,
                                            onBack = goProfile,
                                            onSubmitDeposit = handleSubmitDeposit,
                                            onSubmitWithdraw = handleSubmitWithdraw
                                        )
                                        UserTab.TRANSACTIONS -> TransactionHistoryScreen(
                                            transactions = transactions,
                                            onBack = goDashboard
                                        )
                                        UserTab.WATCH_ADS -> WatchAdsScreen(
                                            profile = profile,
                                            ads = sponsoredAds,
                                            watchedAdIds = watchedAdIds,
                                            myAdClaims = myAdClaims,
                                            myPostedAds = myPostedAds,
                                            onBack = goDashboard,
                                            onGoDeposit = openDeposit,
                                            onSubmitAdWatch = handleSubmitAdWatch,
                                            onPostNewAd = handlePostSponsoredAd,
                                            onDeleteMyAd = handleDeleteMySponsoredAd
                                        )
                                        UserTab.CAPTCHA -> CaptchaTypingScreen(
                                            profile = profile,
                                            todayDate = todayCaptcha,
                                            onBack = goDashboard,
                                            onSubmitSolve = handleSubmitCaptchaSolve,
                                            onClaimDailyBonus = handleClaimCaptchaBonus,
                                            onConvertCoins = handleConvertCoins
                                        )
                                        UserTab.MOBILE_RECHARGE -> MobileRechargeScreen(
                                            profile = profile,
                                            withdrawals = withdrawals,
                                            onBack = goDashboard,
                                            onSubmitRecharge = handleSubmitMobileRecharge
                                        )
                                        UserTab.MY_JOBS -> MyJobsScreen(
                                            profile = profile,
                                            activeJobs = activeMicroJobs,
                                            mySubmissions = myJobSubmissions,
                                            myPostedJobs = myPostedJobs,
                                            creatorJobSubmissions = myPostedJobSubmissions,
                                            onBack = goDashboard,
                                            onGoDeposit = openDeposit,
                                            onSubmitJobWork = handleSubmitJobWork,
                                            onPostNewJob = handlePostNewJob,
                                            onReviewPostedJobSubmission = handleReviewPostedJobSubmission
                                        )
                                        UserTab.GMAIL_SELL -> GmailSellScreen(
                                            profile = profile,
                                            appConfig = appConfig,
                                            submissions = gmailSubmissions,
                                            onBack = goDashboard,
                                            onSubmitGmail = handleSubmitGmail
                                        )
                                        UserTab.SCRATCH_CARD -> ScratchCardScreen(
                                            profile = profile,
                                            scratchPlays = scratchPlays,
                                            onBack = goDashboard,
                                            onGoDeposit = openDeposit,
                                            onBuyCards = handleBuyScratchCards,
                                            onClaimCard = handleClaimScratchCard
                                        )
                                        UserTab.MY_TEAM -> MyTeamSystemScreen(
                                            profile = profile,
                                            referrals = referrals,
                                            depositCommissionPercent = appConfig.referralCommissionPercent,
                                            onBack = goDashboard,
                                            onGoReferralShare = goTeam
                                        )
                                        UserTab.DAILY_MONTHLY -> DailyMonthlyLeaderboardScreen(
                                            profile = profile,
                                            onBack = goDashboard
                                        )
                                        UserTab.CATEGORY_HISTORY -> CategoryHistoryScreen(
                                            initialCategory = selectedHistoryCategory,
                                            selectionTick = historyNavTick,
                                            deposits = deposits,
                                            withdrawals = withdrawals,
                                            taskSubmissions = taskSubmissions,
                                            transactions = transactions,
                                            onBack = goDashboard
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!useRail) {
                val activeHighlightTab = when (currentUserTab) {
                    UserTab.WALLET, UserTab.CATEGORY_HISTORY -> UserTab.PROFILE
                    UserTab.MY_TEAM, UserTab.DAILY_MONTHLY -> UserTab.TEAM
                    UserTab.TRANSACTIONS, UserTab.WATCH_ADS, UserTab.CAPTCHA, UserTab.MOBILE_RECHARGE, UserTab.GMAIL_SELL, UserTab.MY_PRODUCTS, UserTab.PRODUCTS -> UserTab.DASHBOARD
                    else -> currentUserTab
                }
                FloatingBottomNavBar(
                    items = userNavItems,
                    selectedTab = activeHighlightTab,
                    onSelect = { currentUserTab = it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .testTag("side_floating_actions_column")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 12.dp,
                            bottom = if (useRail) 20.dp else 94.dp
                        )
                ) {
                    FloatingCheckInFab(
                        label = strings.checkinFabLabel,
                        onClick = { showCheckInDialog = true }
                    )
                    FloatingHelplineFab(
                        label = strings.menuHelpline,
                        onClick = { showHelplineDialog = true }
                    )
                }
            }
        }
    }

    if (!isReadOnlyInspect && justRegisteredWelcome) {
        ActionSuccessDialog(
            title = strings.welcomeDialogTitle,
            subtitle = strings.welcomeDialogSubtitle,
            amountText = "+${formatBdt(DefaultCatalog.WELCOME_BONUS_AMOUNT)}",
            onDismiss = onDismissWelcomeBonus
        )
    } else if (showTelegramPopup) {
        OfficialTelegramWelcomeDialog(
            onDismiss = { showTelegramPopup = false }
        )
    }

    if (showInboxDialog) {
        AlertDialog(
            onDismissRequest = { showInboxDialog = false },
            title = { Text(strings.adminInboxTitle, fontWeight = FontWeight.Bold) },
            text = {
                if (userMessages.isEmpty()) {
                    Text(strings.adminNoMessagesYet, color = TextSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        userMessages.take(8).forEach { msg ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (!msg.read) Color(0xFFFDE4EE) else Color.White,
                                border = BorderStroke(1.dp, if (!msg.read) Color(0xFFEC0F65) else Color(0xFFF8BBD0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = msg.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!msg.read) {
                                            TextButton(onClick = {
                                                if (isReadOnlyInspect) {
                                                    notifyReadOnly()
                                                } else {
                                                    viewModel.markMessageRead(msg.id)
                                                    topFeedback(strings.readBadgeLabel, true)
                                                }
                                            }) {
                                                Text(strings.markAsReadBtn, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            HistoryCheckmarkBadge("COMPLETED")
                                        }
                                    }
                                    Text(msg.body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text(formatTimestamp(msg.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInboxDialog = false }) { Text(strings.okBtn) }
            }
        )
    }

    if (showHelplineDialog) {
        HelplineDialog(
            onDismiss = { showHelplineDialog = false }
        )
    }

    if (showCheckInDialog) {
        DailyCheckInDialog(
            profile = profile,
            userPackages = userPackages,
            onCollectDaily = handleCollectDaily,
            onGoMyProducts = { currentUserTab = UserTab.MY_PRODUCTS },
            onGoBrowseProducts = { currentUserTab = UserTab.PRODUCTS },
            onDismiss = { showCheckInDialog = false }
        )
    }
}

