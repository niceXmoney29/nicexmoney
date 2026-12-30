package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.UserProfile
import com.example.data.remote.ConnectivityObserver
import com.example.data.repository.TamimRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePreferences
import com.example.i18n.LocalStrings
import com.example.i18n.stringsFor
import com.example.ui.admin.AdminApprovalsScreen
import com.example.ui.admin.AdminOverviewScreen
import com.example.ui.admin.AdminPackagesScreen
import com.example.ui.admin.AdminSettingsAndNoticesScreen
import com.example.ui.admin.AdminUsersAndReferralsScreen
import com.example.ui.admin.AdminViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.CompleteRegistrationScreen
import com.example.ui.auth.signOut
import com.example.ui.components.AppBrandLogoBadge
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.OfflineWarningOverlay
import com.example.ui.components.OnlineStatusPill
import com.example.ui.components.SkyGradientBrush
import com.example.ui.components.TopCheckmarkBannerOverlay
import com.example.ui.components.TopCheckmarkBannerState
import com.example.ui.theme.MenuBlue
import com.example.ui.theme.SkyCanvasTop
import com.example.ui.theme.TamimEarningTheme
import com.example.ui.user.ProfileLoadState
import com.example.ui.user.UserAppShell
import com.example.ui.user.UserViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

import com.example.ui.components.websiteWarmGridBackground
import com.example.ui.theme.LocalBrandPalette

class MainActivity : ComponentActivity() {
    private var incomingReferralCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingReferralCode = resolveAndPersistReferralCode(intent)

        setContent {
            val context = LocalContext.current
            val livePrimaryHex by remember(context) {
                val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                TamimRepository(db).observePublicThemeColor()
            }.collectAsStateWithLifecycle(initialValue = "#EC0F65")

            TamimEarningTheme(primaryHex = livePrimaryHex) {
                TamimAppRoot(
                    initialRefCode = incomingReferralCode,
                    onConsumeReferralCode = { clearPersistedReferralCode() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val newRef = resolveAndPersistReferralCode(intent)
        if (!newRef.isNullOrBlank()) {
            incomingReferralCode = newRef
        }
    }

    private fun resolveAndPersistReferralCode(intent: Intent?): String? {
        val prefs = getSharedPreferences("nice_many_prefs", Context.MODE_PRIVATE)
        val extracted = extractReferralCode(intent)
        if (!extracted.isNullOrBlank()) {
            prefs.edit().putString("pending_ref_code", extracted).apply()
            return extracted
        }
        return prefs.getString("pending_ref_code", null)
    }

    private fun clearPersistedReferralCode() {
        getSharedPreferences("nice_many_prefs", Context.MODE_PRIVATE)
            .edit()
            .remove("pending_ref_code")
            .apply()
        incomingReferralCode = null
    }

    private fun extractReferralCode(intent: Intent?): String? {
        val ref = intent?.data?.getQueryParameter("ref")
        return ref?.trim()?.uppercase()?.filter { it.isLetterOrDigit() }?.takeIf { it.length >= 4 }
    }
}

private enum class AdminTab { OVERVIEW, APPROVALS, USERS, PACKAGES, SETTINGS }

@Composable
private fun TamimAppRoot(
    initialRefCode: String?,
    onConsumeReferralCode: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languagePrefs = remember(context) { LanguagePreferences(context) }
    val currentLanguage by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.BN)

    val connectivityObserver = remember(context) { ConnectivityObserver(context) }
    val isOnline by connectivityObserver.observeOnline().collectAsStateWithLifecycle(
        initialValue = connectivityObserver.isCurrentlyOnline()
    )
    var manualRefreshTick by remember { mutableIntStateOf(0) }
    val effectiveOnline = remember(isOnline, manualRefreshTick) {
        isOnline || connectivityObserver.isCurrentlyOnline()
    }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val localizedStrings = remember(currentLanguage) { stringsFor(currentLanguage) }
    var topBanner by remember { mutableStateOf<TopCheckmarkBannerState?>(null) }
    val showTopFeedback: (String, Boolean) -> Unit = remember {
        { msg, isSuccess ->
            topBanner = TopCheckmarkBannerState(
                id = System.nanoTime(),
                message = msg,
                isSuccess = isSuccess
            )
        }
    }

    CompositionLocalProvider(
        LocalStrings provides localizedStrings,
        LocalTopFeedback provides showTopFeedback
    ) {
        Box(modifier = Modifier.fillMaxSize().websiteWarmGridBackground()) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    currentLanguage = currentLanguage,
                    onToggleLanguage = {
                        scope.launch {
                            val next = if (currentLanguage == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
                            languagePrefs.setLanguage(next)
                        }
                    },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                key(user.uid) {
                    AuthenticatedShell(
                        firebaseUser = user,
                        initialRefCode = initialRefCode,
                        onConsumeReferralCode = onConsumeReferralCode,
                        currentLanguage = currentLanguage,
                        isOnline = effectiveOnline,
                        onToggleLanguage = {
                            scope.launch {
                                val next = if (currentLanguage == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
                                languagePrefs.setLanguage(next)
                            }
                        }
                    )
                }
            }

            OfflineWarningOverlay(
                isOffline = !effectiveOnline,
                onRetry = { manualRefreshTick++ }
            )

            TopCheckmarkBannerOverlay(
                banner = topBanner,
                onDismiss = { topBanner = null },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    firebaseUser: FirebaseUser,
    initialRefCode: String?,
    onConsumeReferralCode: () -> Unit,
    currentLanguage: AppLanguage,
    isOnline: Boolean,
    onToggleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalStrings.current

    val userViewModel: UserViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                UserViewModel(
                    repository = TamimRepository(db),
                    currentUserId = firebaseUser.uid,
                    userEmail = firebaseUser.email,
                    emailVerified = firebaseUser.isEmailVerified
                )
            }
        }
    )

    val profileState by userViewModel.profileState.collectAsStateWithLifecycle()
    val isAdmin by userViewModel.isAdmin.collectAsStateWithLifecycle()

    val performLogout: () -> Unit = {
        signOut(credentialManager = credentialManager, scope = scope)
    }

    var justRegisteredWelcome by rememberSaveable(firebaseUser.uid) { mutableStateOf(false) }
    val topFeedback = LocalTopFeedback.current

    when (val state = profileState) {
        ProfileLoadState.Loading -> {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(color = Color.White)
            }
        }

        ProfileLoadState.NeedsRegistration -> {
            CompleteRegistrationScreen(
                firebaseUser = firebaseUser,
                initialReferralCode = initialRefCode,
                currentLanguage = currentLanguage,
                onToggleLanguage = onToggleLanguage,
                onSubmit = { name, phone, pin, refCode, onDone ->
                    userViewModel.registerProfile(name, phone, pin, refCode, onDone)
                },
                onRegistrationSuccess = {
                    onConsumeReferralCode()
                    justRegisteredWelcome = true
                    topFeedback(strings.welcomeBonusCreditedToast, true)
                },
                onLogout = performLogout
            )
        }

        is ProfileLoadState.Error -> {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
                Surface(shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 6.dp) {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        }

        is ProfileLoadState.Ready -> {
            val profile = state.profile
            var isAdminMode by remember { mutableStateOf(false) }
            var currentAdminTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
            var inspectedUser by remember { mutableStateOf<UserProfile?>(null) }

            LaunchedEffect(isAdminMode, isAdmin) {
                if (!isAdminMode || !isAdmin) {
                    inspectedUser = null
                }
            }

            val activeInspectUser = if (isAdminMode && isAdmin) inspectedUser else null

            if (activeInspectUser != null) {
                key(activeInspectUser.userId) {
                    val inspectViewModel: UserViewModel = viewModel(
                        key = "inspect_${activeInspectUser.userId}",
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                UserViewModel(
                                    repository = TamimRepository(db),
                                    currentUserId = activeInspectUser.userId,
                                    userEmail = activeInspectUser.email,
                                    emailVerified = true
                                )
                            }
                        }
                    )
                    val inspectProfileState by inspectViewModel.profileState.collectAsStateWithLifecycle()
                    val liveProfile = (inspectProfileState as? ProfileLoadState.Ready)?.profile ?: activeInspectUser
                    UserAppShell(
                        viewModel = inspectViewModel,
                        profile = liveProfile,
                        currentLanguage = currentLanguage,
                        isOnline = isOnline,
                        onToggleLanguage = onToggleLanguage,
                        onLogout = { inspectedUser = null },
                        isAdmin = false,
                        isReadOnlyInspect = true,
                        onExitInspect = { inspectedUser = null },
                        autoShowTelegramPopup = false
                    )
                }
            } else if (isAdminMode && isAdmin) {
                if (currentAdminTab != AdminTab.OVERVIEW) {
                    BackHandler { currentAdminTab = AdminTab.OVERVIEW }
                }

                val adminBrand = LocalBrandPalette.current
                BoxWithConstraints(modifier = Modifier.fillMaxSize().websiteWarmGridBackground()) {
                    val useRail = maxWidth >= 600.dp
                    val adminNavItems = remember(strings) {
                        listOf(
                            Triple(AdminTab.OVERVIEW, strings.adminOverview, Icons.Default.Dashboard),
                            Triple(AdminTab.APPROVALS, strings.adminPayments, Icons.Default.VerifiedUser),
                            Triple(AdminTab.USERS, strings.adminUsers, Icons.Default.Group),
                            Triple(AdminTab.PACKAGES, strings.adminPackages, Icons.Default.Inventory2),
                            Triple(AdminTab.SETTINGS, strings.adminSettings, Icons.Default.Settings)
                        )
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        topBar = {
                            TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = adminBrand.primary,
                                    titleContentColor = Color.White
                                ),
                                title = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AppBrandLogoBadge(sizeDp = 36)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "${strings.appName} • ${strings.adminPanel}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                            OnlineStatusPill(isOnline = isOnline)
                                        }
                                    }
                                },
                                actions = {
                                    Surface(
                                        onClick = { isAdminMode = false },
                                        shape = RoundedCornerShape(50),
                                        color = MenuBlue,
                                        border = BorderStroke(1.dp, Color.White),
                                        modifier = Modifier.padding(end = 6.dp).testTag("admin_mode_toggle")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AdminPanelSettings,
                                                contentDescription = strings.userPanel,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = strings.userPanel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    LanguageToggleChip(
                                        currentLanguage = currentLanguage,
                                        onToggle = onToggleLanguage,
                                        modifier = Modifier.padding(end = 10.dp)
                                    )
                                }
                            )
                        },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(containerColor = Color.White) {
                                    adminNavItems.forEach { (tab, label, icon) ->
                                        NavigationBarItem(
                                            selected = currentAdminTab == tab,
                                            onClick = { currentAdminTab = tab },
                                            icon = { Icon(icon, contentDescription = label) },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag("admin_nav_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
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
                                    adminNavItems.forEach { (tab, label, icon) ->
                                        NavigationRailItem(
                                            selected = currentAdminTab == tab,
                                            onClick = { currentAdminTab = tab },
                                            icon = { Icon(icon, contentDescription = label) },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                AdminPanelHost(
                                    uid = firebaseUser.uid,
                                    currentTab = currentAdminTab,
                                    onTabChange = { currentAdminTab = it },
                                    onInspectUser = { inspectedUser = it }
                                )
                            }
                        }
                    }
                }
            } else {
                UserAppShell(
                    viewModel = userViewModel,
                    profile = profile,
                    currentLanguage = currentLanguage,
                    isOnline = isOnline,
                    onToggleLanguage = onToggleLanguage,
                    onLogout = performLogout,
                    isAdmin = isAdmin,
                    onSwitchToAdminPanel = { isAdminMode = true },
                    isReadOnlyInspect = false,
                    justRegisteredWelcome = justRegisteredWelcome,
                    onDismissWelcomeBonus = { justRegisteredWelcome = false },
                    autoShowTelegramPopup = true
                )
            }
        }
    }
}

@Composable
private fun AdminPanelHost(
    uid: String,
    currentTab: AdminTab,
    onTabChange: (AdminTab) -> Unit,
    onInspectUser: (UserProfile) -> Unit
) {
    val adminViewModel: AdminViewModel = viewModel(
        key = "admin_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AdminViewModel(TamimRepository(db))
            }
        }
    )

    val users by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val deposits by adminViewModel.allDeposits.collectAsStateWithLifecycle()
    val withdrawals by adminViewModel.allWithdrawals.collectAsStateWithLifecycle()
    val tasks by adminViewModel.allTasks.collectAsStateWithLifecycle()
    val referrals by adminViewModel.allReferrals.collectAsStateWithLifecycle()
    val transactions by adminViewModel.allTransactions.collectAsStateWithLifecycle()
    val packages by adminViewModel.allPackages.collectAsStateWithLifecycle()
    val notices by adminViewModel.allNotices.collectAsStateWithLifecycle()
    val userMessages by adminViewModel.allUserMessages.collectAsStateWithLifecycle()
    val ads by adminViewModel.allSponsoredAds.collectAsStateWithLifecycle()
    val banners by adminViewModel.allHomeBanners.collectAsStateWithLifecycle()
    val microJobs by adminViewModel.allMicroJobs.collectAsStateWithLifecycle()
    val microJobSubmissions by adminViewModel.allMicroJobSubmissions.collectAsStateWithLifecycle()
    val gmailSubmissions by adminViewModel.allGmailSubmissions.collectAsStateWithLifecycle()
    val appConfig by adminViewModel.appConfig.collectAsStateWithLifecycle()

    var settingsSubTab by rememberSaveable { mutableIntStateOf(0) }
    var settingsNavTick by rememberSaveable { mutableIntStateOf(0) }
    var packagesSubTab by rememberSaveable { mutableIntStateOf(0) }
    var packagesNavTick by rememberSaveable { mutableIntStateOf(0) }

    val activeMicroJobsCount = microJobs.count { it.status == "ACTIVE" && it.remainingSpots > 0L }
    val pendingMicroJobReviewsCount = microJobSubmissions.count { it.status == "PENDING" } +
        microJobs.count { it.creatorRole == "USER" && it.status == "PENDING" }

    val adminStateHolder = rememberSaveableStateHolder()
    adminStateHolder.SaveableStateProvider(key = "admin_${currentTab.name}") {
        when (currentTab) {
            AdminTab.OVERVIEW -> AdminOverviewScreen(
                users = users,
                deposits = deposits,
                withdrawals = withdrawals,
                tasks = tasks,
                transactions = transactions,
                activeAdsCount = ads.count { it.active },
                activeBannersCount = banners.count { it.active },
                activeMicroJobsCount = activeMicroJobsCount,
                pendingMicroJobReviewsCount = pendingMicroJobReviewsCount,
                pendingGmailCount = gmailSubmissions.count { it.status == "PENDING" },
                onGoApprovals = { onTabChange(AdminTab.APPROVALS) },
                onGoManageAds = {
                    settingsSubTab = 1
                    settingsNavTick++
                    onTabChange(AdminTab.SETTINGS)
                },
                onGoManageThumbnails = {
                    settingsSubTab = 2
                    settingsNavTick++
                    onTabChange(AdminTab.SETTINGS)
                },
                onGoManageMyJobs = {
                    packagesSubTab = 1
                    packagesNavTick++
                    onTabChange(AdminTab.PACKAGES)
                }
            )
            AdminTab.APPROVALS -> AdminApprovalsScreen(
                deposits = deposits,
                withdrawals = withdrawals,
                tasks = tasks,
                gmailSubmissions = gmailSubmissions,
                onReviewDeposit = adminViewModel::reviewDeposit,
                onReviewWithdrawal = adminViewModel::reviewWithdrawal,
                onReviewTask = adminViewModel::reviewTask,
                onReviewGmailSubmission = adminViewModel::reviewGmailSubmission,
                onDeleteGmailSubmission = adminViewModel::deleteGmailSubmission,
                onDeleteDeposit = adminViewModel::deleteDeposit,
                onDeleteWithdrawal = adminViewModel::deleteWithdrawal,
                onDeleteTask = adminViewModel::deleteTaskSubmission
            )
            AdminTab.USERS -> AdminUsersAndReferralsScreen(
                users = users,
                referrals = referrals,
                userMessages = userMessages,
                onToggleUserStatus = adminViewModel::toggleUserStatus,
                onVerifyReferral = adminViewModel::verifyReferral,
                onSendMessageToUser = adminViewModel::sendMessageToUser,
                onSendMessageToAllUsers = adminViewModel::sendMessageToAllUsers,
                onDeleteUserMessage = adminViewModel::deleteUserMessage,
                onInspectUser = onInspectUser,
                onAdjustUserBalance = adminViewModel::adjustUserBalance,
                onDeleteUser = adminViewModel::deleteUser
            )
            AdminTab.PACKAGES -> AdminPackagesScreen(
                packages = packages,
                microJobs = microJobs,
                microJobSubmissions = microJobSubmissions,
                initialSubTab = packagesSubTab,
                subTabNavTick = packagesNavTick,
                onSeedDefaults = adminViewModel::seedDefaults,
                onSavePackage = adminViewModel::savePackage,
                onSaveMicroJob = adminViewModel::saveMicroJob,
                onDeleteMicroJob = adminViewModel::deleteMicroJob,
                onSeedStarterMicroJobs = adminViewModel::seedStarterMicroJobs,
                onReviewMicroJobCampaign = adminViewModel::reviewMicroJobCampaign,
                onReviewMicroJobSubmission = adminViewModel::reviewMicroJobSubmission
            )
            AdminTab.SETTINGS -> AdminSettingsAndNoticesScreen(
                appConfig = appConfig,
                notices = notices,
                ads = ads,
                banners = banners,
                initialSubTab = settingsSubTab,
                subTabNavTick = settingsNavTick,
                onUpdateConfig = adminViewModel::updateConfig,
                onPublishNotice = adminViewModel::publishNotice,
                onToggleNotice = adminViewModel::toggleNotice,
                onDeleteNotice = adminViewModel::deleteNotice,
                onSaveAd = adminViewModel::saveSponsoredAd,
                onDeleteAd = adminViewModel::deleteSponsoredAd,
                onSeedStarterAds = adminViewModel::seedStarterAds,
                onSaveBanner = adminViewModel::saveHomeBanner,
                onDeleteBanner = adminViewModel::deleteHomeBanner
            )
        }
    }
}
