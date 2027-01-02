package com.example.ui.user

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.EarningPackage
import com.example.data.model.TaskSubmission
import com.example.data.model.UserPackage
import com.example.data.model.UserProfile
import com.example.data.model.resolvedDailyCollectAmount
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.ActionSuccessDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.ResellCartCheckIcon
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberFabGold
import com.example.ui.theme.AmberPending
import com.example.ui.theme.BorderStroke as AppBorder
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.DeepBlueContainer
import com.example.ui.theme.DeepPurpleContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MenuBlue
import com.example.ui.theme.NavActiveCrimson
import com.example.ui.theme.PackagePink
import com.example.ui.theme.PackagePinkHalo
import com.example.ui.theme.PackagePinkHaloBorder
import com.example.ui.theme.PackageProfitGreen
import com.example.ui.theme.SkyCanvasMid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.delay

internal fun formatCooldown(remainingMs: Long): String {
    val totalSec = (remainingMs / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return "%02d:%02d:%02d".format(hrs, mins, secs)
}

private val PackageBdtNumberFormat = object : ThreadLocal<NumberFormat>() {
    override fun initialValue(): NumberFormat = NumberFormat.getNumberInstance(Locale.US)
}

private val PackageHeroGradientBrush = Brush.linearGradient(listOf(Color(0xFFEC0F65), Color(0xFFEC0F65), Color(0xFFC8004E)))
private val PackageSelectedPillBrush = Brush.horizontalGradient(listOf(Color(0xFFEC0F65), Color(0xFFEC0F65)))

private val PackageCoinPalettes = listOf(
    listOf(Color(0xFFEC0F65), Color(0xFFEC0F65), Color(0xFFC8004E)),
    listOf(Color(0xFFFDE4EE), Color(0xFFEC0F65), Color(0xFFEC0F65)),
    listOf(Color(0xFFEC0F65), Color(0xFFC8004E), Color(0xFFEC0F65)),
    listOf(Color(0xFFEC0F65), Color(0xFFEC0F65), Color(0xFFC8004E)),
    listOf(Color(0xFFFFFFFF), Color(0xFFFDE4EE), Color(0xFFEC0F65)),
    listOf(Color(0xFFEC0F65), Color(0xFFC8004E), Color(0xFFEC0F65)),
    listOf(Color(0xFFEC0F65), Color(0xFFEC0F65), Color(0xFFC8004E)),
    listOf(Color(0xFFFDE4EE), Color(0xFFEC0F65), Color(0xFFC8004E)),
    listOf(Color(0xFFEC0F65), Color(0xFFEC0F65), Color(0xFFC8004E)),
    listOf(Color(0xFFEC0F65), Color(0xFFC8004E), Color(0xFFEC0F65))
)

private val PackageCoinBorderColors = listOf(
    Color(0xFFF8BBD0),
    Color(0xFFF8BBD0),
    Color(0xFFFDE4EE),
    Color(0xFFF8BBD0),
    Color(0xFFF8BBD0),
    Color(0xFFF8BBD0),
    Color(0xFFFDE4EE),
    Color(0xFFF8BBD0),
    Color(0xFFF8BBD0),
    Color(0xFFF8BBD0)
)

private fun formatBdtDecimals(amount: Long): String =
    "৳${requireNotNull(PackageBdtNumberFormat.get()).format(amount)}.00"

@Composable
fun MyProductsScreen(
    profile: UserProfile,
    userPackages: List<UserPackage>,
    taskSubmissions: List<TaskSubmission>,
    onCollectDaily: (UserPackage, (Result<Long>) -> Unit) -> Unit,
    onSubmitTaskProof: (UserProfile, UserPackage, String, String, (Result<Unit>) -> Unit) -> Unit,
    onGoBrowseProducts: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current
    val isBn = strings.language == AppLanguage.BN

    var selectedForTask by remember { mutableStateOf<UserPackage?>(null) }
    var collectingPackageId by remember { mutableStateOf<String?>(null) }
    var collectSuccessAmount by remember { mutableStateOf<Long?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = strings.myActivePackages,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)
            )
        }

        if (userPackages.isEmpty()) {
            item {
                EmptyActivePackagesCard(
                    message = strings.noActiveProductsYet,
                    actionLabel = strings.browseProducts,
                    onAction = onGoBrowseProducts,
                    testTag = "empty_browse_products_btn"
                )
            }
        } else {
            items(userPackages, key = { it.id }) { up ->
                ActivePackageItemCard(
                    profile = profile,
                    userPackage = up,
                    collectingPackageId = collectingPackageId,
                    onCollect = { pkg, dailyAmt ->
                        collectingPackageId = pkg.id
                        onCollectDaily(pkg) { res ->
                            collectingPackageId = null
                            if (res.isSuccess) {
                                val amt = res.getOrDefault(dailyAmt)
                                collectSuccessAmount = amt
                                topFeedback("${strings.collectSuccessTitle} (+${formatBdt(amt)})", true)
                            } else {
                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                            }
                        }
                    },
                    onOpenWorkProof = { selectedForTask = up }
                )
            }
        }

        if (taskSubmissions.isNotEmpty()) {
            item {
                Text(
                    text = strings.pendingTasksLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)
                )
            }
            items(taskSubmissions, key = { it.id }) { sub ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(sub.taskTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(sub.workProof, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2)
                            if (!sub.adminNote.isNullOrBlank()) {
                                Text("${strings.adminNotePrefix} ${sub.adminNote}", style = MaterialTheme.typography.labelSmall, color = MenuBlue)
                            }
                            Text(formatTimestamp(sub.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "+${formatBdt(sub.rewardAmount)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusBadge(sub.status)
                        }
                    }
                }
            }
        }
    }

    selectedForTask?.let { userPkg ->
        SubmitWorkProofDialog(
            profile = profile,
            userPackage = userPkg,
            isProcessing = isProcessing,
            onDismiss = { selectedForTask = null },
            onSubmit = { title, proof ->
                isProcessing = true
                onSubmitTaskProof(profile, userPkg, title, proof) { res ->
                    isProcessing = false
                    selectedForTask = null
                    val msg = if (res.isSuccess) {
                        if (isBn) "কাজ যাচাইয়ের জন্য জমা হয়েছে!" else "Work submitted for verification!"
                    } else {
                        res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg
                    }
                    topFeedback(msg, res.isSuccess)
                }
            }
        )
    }

    collectSuccessAmount?.let { amount ->
        ActionSuccessDialog(
            title = strings.collectSuccessTitle,
            subtitle = if (isBn) "আজকের প্যাকেজ রিওয়ার্ড আপনার মূল ব্যালেন্সে যোগ হয়েছে।" else "Today's package reward has been added to your wallet balance.",
            amountText = "+${formatBdt(amount)}",
            onDismiss = { collectSuccessAmount = null }
        )
    }
}

@Composable
fun ProductsCatalogScreen(
    profile: UserProfile,
    packages: List<EarningPackage>,
    packagesPublishedInDb: Boolean,
    onPurchasePackage: (EarningPackage, (Result<Unit>) -> Unit) -> Unit,
    onGoDeposit: () -> Unit,
    userPackages: List<UserPackage> = emptyList(),
    onCollectDaily: (UserPackage, (Result<Long>) -> Unit) -> Unit = { _, cb -> cb(Result.failure(IllegalStateException())) },
    onSubmitTaskProof: (UserProfile, UserPackage, String, String, (Result<Unit>) -> Unit) -> Unit = { _, _, _, _, cb -> cb(Result.failure(IllegalStateException())) }
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current
    val haptic = LocalHapticFeedback.current
    val isBn = strings.language == AppLanguage.BN

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = All Packages, 1 = Active Packages
    var selectedForPurchase by remember { mutableStateOf<EarningPackage?>(null) }
    var selectedForTask by remember { mutableStateOf<UserPackage?>(null) }
    var collectingPackageId by remember { mutableStateOf<String?>(null) }
    var collectSuccessAmount by remember { mutableStateOf<Long?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedTab == 1) {
        selectedTab = 0
    }

    val packageEarnedBalance = remember(userPackages) {
        userPackages.sumOf { it.earnedAmount.coerceAtLeast(0L) }
    }
    val activePackageCount = remember(userPackages) {
        userPackages.count { it.status == "ACTIVE" }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Hero Balance Card matching Screenshot in App Signature Blue Gradient
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(PackageHeroGradientBrush)
                        .testTag("packages_balance_hero_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(130.dp)
                                .align(Alignment.TopEnd)
                                .offset(x = 34.dp, y = (-26).dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                        )
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .align(Alignment.BottomStart)
                                .offset(x = (-24).dp, y = 26.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.packageBalanceLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = formatBdtDecimals(packageEarnedBalance),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontSize = 36.sp
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Surface(
                                onClick = {
                                    val clickNowMs = System.currentTimeMillis()
                                    val readyPkg = userPackages.firstOrNull { up ->
                                        val lastMs = up.lastCollectedAt?.toDate()?.time
                                        val remMs = if (lastMs != null) (lastMs + 86_400_000L - clickNowMs).coerceAtLeast(0L) else 0L
                                        up.status == "ACTIVE" &&
                                            profile.status == "ACTIVE" &&
                                            up.collectedDays < up.durationDays &&
                                            remMs == 0L
                                    }
                                    if (readyPkg != null) {
                                        val dailyAmt = resolvedDailyCollectAmount(readyPkg.price, readyPkg.dailyCollectAmount)
                                        collectingPackageId = readyPkg.id
                                        onCollectDaily(readyPkg) { res ->
                                            collectingPackageId = null
                                            if (res.isSuccess) {
                                                val amt = res.getOrDefault(dailyAmt)
                                                collectSuccessAmount = amt
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                topFeedback("${strings.collectSuccessTitle} (+${formatBdt(amt)})", true)
                                            } else {
                                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                            }
                                        }
                                    } else if (userPackages.isNotEmpty()) {
                                        selectedTab = 1
                                        topFeedback(strings.packageMaturityConvertNote, true)
                                    } else {
                                        topFeedback(strings.noActiveProductsYet, false)
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("convert_package_balance_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                                ) {
                                    if (collectingPackageId != null) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MenuBlue,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.SwapHoriz,
                                            contentDescription = strings.convertBalanceBtn,
                                            tint = MenuBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.convertBalanceBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MenuBlue,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.packageMaturityConvertNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // 2. Segmented Pill Tabs: "ALL PACKAGES" vs "ACTIVE PACKAGES"
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                ) {
                    PackageSegmentPill(
                        label = strings.allPackagesTab,
                        icon = Icons.Default.Inventory2,
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f).testTag("tab_all_packages")
                    )
                    PackageSegmentPill(
                        label = if (activePackageCount > 0) "${strings.activePackagesTab} ($activePackageCount)" else strings.activePackagesTab,
                        icon = Icons.Default.Bolt,
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f).testTag("tab_active_packages")
                    )
                }
            }

            if (selectedTab == 0) {
                // 3. Swipe cue divider matching screenshot
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .padding(vertical = 2.dp)
                    ) {
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.swipeMoreOptionsPrompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        }
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 4. All 10 Packages Stacked Cleanly in One Single Vertical Line (Matching Screenshot)
                itemsIndexed(packages, key = { _, pkg -> pkg.id }) { index, pkg ->
                    PackageShowcaseCard(
                        packageItem = pkg,
                        index = index,
                        enabled = profile.status == "ACTIVE",
                        onActivate = { selectedForPurchase = pkg },
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                    )
                }

                // 5. Transparent policy note footer
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, AppBorder),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Icon(Icons.Default.Info, null, tint = MenuBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.packagesDisclaimer,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                // ACTIVE PACKAGES Tab
                if (userPackages.isEmpty()) {
                    item {
                        EmptyActivePackagesCard(
                            message = strings.noActiveProductsYet,
                            actionLabel = strings.browseProducts,
                            onAction = { selectedTab = 0 },
                            testTag = "active_tab_browse_packages_btn"
                        )
                    }
                } else {
                    items(userPackages, key = { it.id }) { up ->
                        ActivePackageItemCard(
                            profile = profile,
                            userPackage = up,
                            collectingPackageId = collectingPackageId,
                            onCollect = { pkg, dailyAmt ->
                                collectingPackageId = pkg.id
                                onCollectDaily(pkg) { res ->
                                    collectingPackageId = null
                                    if (res.isSuccess) {
                                        val amt = res.getOrDefault(dailyAmt)
                                        collectSuccessAmount = amt
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        topFeedback("${strings.collectSuccessTitle} (+${formatBdt(amt)})", true)
                                    } else {
                                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                    }
                                }
                            },
                            onOpenWorkProof = { selectedForTask = up }
                        )
                    }
                }
            }
        }
    }

    selectedForPurchase?.let { pkg ->
        val hasBalance = profile.balance >= pkg.price
        val dailyAmt = resolvedDailyCollectAmount(pkg.price, pkg.dailyCollectAmount)
        val totalProfit = dailyAmt * pkg.durationDays
        AlertDialog(
            onDismissRequest = { if (!isProcessing) selectedForPurchase = null },
            title = { Text(strings.confirmPurchase) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${pkg.nameEn} — ${formatBdtDecimals(pkg.price)}",
                        fontWeight = FontWeight.ExtraBold,
                        color = PackagePink
                    )
                    Text(
                        text = "${strings.dailyIncomeLabel} ${formatBdtDecimals(dailyAmt)} • ${strings.packageDurationLabel} ${pkg.durationDays} ${strings.daysUnit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "${strings.totalProfitLabel} ${formatBdt(totalProfit)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = PackageProfitGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (!packagesPublishedInDb) {
                            if (isBn) "প্যাকেজগুলো অ্যাডমিন দ্বারা প্রকাশিত হওয়া প্রয়োজন।" else "Packages must be published by Admin first."
                        } else if (hasBalance) {
                            strings.confirmPurchaseMsg
                        } else {
                            strings.insufficientBalanceMsg
                        }
                    )
                }
            },
            confirmButton = {
                if (hasBalance && packagesPublishedInDb) {
                    Button(
                        onClick = {
                            isProcessing = true
                            onPurchasePackage(pkg) { res ->
                                isProcessing = false
                                selectedForPurchase = null
                                if (res.isSuccess) {
                                    selectedTab = 1
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    topFeedback(
                                        if (isBn) "প্যাকেজ সফলভাবে সক্রিয় হয়েছে!" else "Package activated successfully!",
                                        true
                                    )
                                } else {
                                    topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                }
                            }
                        },
                        enabled = !isProcessing,
                        colors = ButtonDefaults.buttonColors(containerColor = PackagePink, contentColor = Color.White)
                    ) {
                        if (isProcessing) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text(strings.confirm)
                    }
                } else {
                    Button(
                        onClick = {
                            selectedForPurchase = null
                            onGoDeposit()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavActiveCrimson, contentColor = Color.White)
                    ) {
                        Text(strings.depositNow)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedForPurchase = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    selectedForTask?.let { userPkg ->
        SubmitWorkProofDialog(
            profile = profile,
            userPackage = userPkg,
            isProcessing = isProcessing,
            onDismiss = { selectedForTask = null },
            onSubmit = { title, proof ->
                isProcessing = true
                onSubmitTaskProof(profile, userPkg, title, proof) { res ->
                    isProcessing = false
                    selectedForTask = null
                    val msg = if (res.isSuccess) {
                        if (isBn) "কাজ যাচাইয়ের জন্য জমা হয়েছে!" else "Work submitted for verification!"
                    } else {
                        res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg
                    }
                    topFeedback(msg, res.isSuccess)
                }
            }
        )
    }

    collectSuccessAmount?.let { amount ->
        ActionSuccessDialog(
            title = strings.collectSuccessTitle,
            subtitle = if (isBn) "আজকের প্যাকেজ রিওয়ার্ড আপনার মূল ব্যালেন্সে যোগ হয়েছে।" else "Today's package reward has been added to your wallet balance.",
            amountText = "+${formatBdt(amount)}",
            onDismiss = { collectSuccessAmount = null }
        )
    }
}

@Composable
private fun PackageSegmentPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = if (selected) null else BorderStroke(1.dp, AppBorder),
        shadowElevation = if (selected) 5.dp else 2.dp,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .then(
                if (selected) {
                    Modifier.background(PackageSelectedPillBrush)
                } else {
                    Modifier.background(Color.White)
                }
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else TextSecondary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PackageShowcaseCard(
    packageItem: EarningPackage,
    index: Int,
    enabled: Boolean,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val dailyAmt = resolvedDailyCollectAmount(packageItem.price, packageItem.dailyCollectAmount)
    val totalProfit = dailyAmt * packageItem.durationDays
    val displayTitle = packageItem.nameEn.ifBlank { packageItem.nameBn }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PackagePinkHaloBorder),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            // Circular Coin Medallion inside soft pink halo matching screenshot
            PackageCoinEmblem(index = index)

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    letterSpacing = 0.6.sp
                ),
                color = PackagePink,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Spec Row 1: প্যাকেজের মূল্য: ৳500.00
            PackageSpecRow(
                label = strings.packagePriceLabel,
                value = formatBdtDecimals(packageItem.price),
                valueColor = TextPrimary
            )

            HorizontalDivider(color = Color(0xFFF1F5F9))

            // Spec Row 2: প্রতিদিনের আয়: ৳25.00
            PackageSpecRow(
                label = strings.dailyIncomeLabel,
                value = formatBdtDecimals(dailyAmt),
                valueColor = TextPrimary
            )

            HorizontalDivider(color = Color(0xFFF1F5F9))

            // Spec Row 3: মেয়াদ: 30 দিন
            PackageSpecRow(
                label = strings.packageDurationLabel,
                value = "${packageItem.durationDays} ${strings.daysUnit}",
                valueColor = TextPrimary
            )

            HorizontalDivider(color = Color(0xFFF1F5F9))

            // Spec Row 4: মোট প্রফিট: ৳750 (Emerald Green matching screenshot)
            PackageSpecRow(
                label = strings.totalProfitLabel,
                value = formatBdt(totalProfit),
                valueColor = PackageProfitGreen
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onActivate,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PackagePink,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("buy_pkg_${packageItem.id}")
            ) {
                Text(
                    text = strings.buyPackageBtnLabel,
                    style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 0.6.sp),
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = ResellCartCheckIcon,
                    contentDescription = strings.buyPackageBtnLabel,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun PackageSpecRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFeatureSettings = "tnum",
                fontSize = 18.sp
            ),
            color = valueColor,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun PackageCoinEmblem(index: Int) {
    val idx = index % 10
    val coinColors = PackageCoinPalettes[idx]
    val borderColor = PackageCoinBorderColors[idx]

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(92.dp)
            .clip(CircleShape)
            .background(PackagePinkHalo)
            .border(BorderStroke(1.5.dp, PackagePinkHaloBorder), CircleShape)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(coinColors))
                .border(BorderStroke(2.dp, borderColor), CircleShape)
        ) {
            when (index % 10) {
                1 -> Text(
                    text = "₮",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                3 -> Text(
                    text = "₿",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                4 -> Text(
                    text = "Ξ",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                5 -> Text(
                    text = "◆",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                6 -> Icon(
                    imageVector = Icons.Default.Diamond,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                8, 9 -> Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
                else -> Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyActivePackagesCard(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(DeepPurpleContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.ShoppingBag,
                    contentDescription = null,
                    tint = MenuBlue,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = MenuBlue, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp).testTag(testTag)
            ) {
                Icon(Icons.Default.Inventory2, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ActivePackageItemCard(
    profile: UserProfile,
    userPackage: UserPackage,
    collectingPackageId: String?,
    onCollect: (UserPackage, Long) -> Unit,
    onOpenWorkProof: () -> Unit
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    val dailyAmount = remember(userPackage.price, userPackage.dailyCollectAmount) {
        resolvedDailyCollectAmount(userPackage.price, userPackage.dailyCollectAmount)
    }
    val lastCollectMs = userPackage.lastCollectedAt?.toDate()?.time
    val nextEligibleMs = if (lastCollectMs != null) lastCollectMs + 86_400_000L else 0L
    var nowMs by remember(userPackage.id, nextEligibleMs) {
        mutableLongStateOf(System.currentTimeMillis())
    }
    val needsLiveTicker = userPackage.status == "ACTIVE" &&
        userPackage.collectedDays < userPackage.durationDays &&
        nextEligibleMs > nowMs
    LaunchedEffect(userPackage.id, nextEligibleMs, needsLiveTicker) {
        if (needsLiveTicker) {
            while (System.currentTimeMillis() < nextEligibleMs) {
                nowMs = System.currentTimeMillis()
                delay(1000L)
            }
            nowMs = System.currentTimeMillis()
        }
    }
    val remainingCooldownMs = (nextEligibleMs - nowMs).coerceAtLeast(0L)
    val canCollectNow = userPackage.status == "ACTIVE" &&
        profile.status == "ACTIVE" &&
        userPackage.collectedDays < userPackage.durationDays &&
        remainingCooldownMs == 0L

    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) userPackage.packageNameBn else userPackage.packageNameEn,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${formatBdtDecimals(userPackage.price)} • ${userPackage.durationDays} ${strings.daysUnit} • ${strings.dailyCollectLabel}: ${formatBdtDecimals(dailyAmount)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MenuBlue,
                    fontWeight = FontWeight.SemiBold
                )
            }
            StatusBadge(status = userPackage.status)
        }

        Spacer(modifier = Modifier.height(10.dp))

        val progress = if (userPackage.durationDays > 0) {
            userPackage.collectedDays.toFloat() / userPackage.durationDays.toFloat()
        } else 0f
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = EmeraldSuccess,
            trackColor = CardSurfaceElevated,
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "${strings.totalIncome}: ${formatBdtDecimals(userPackage.earnedAmount)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = EmeraldSuccess,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${strings.collectProgressLabel}: ${userPackage.collectedDays}/${userPackage.durationDays}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { onCollect(userPackage, dailyAmount) },
                enabled = canCollectNow && collectingPackageId == null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldSuccess,
                    contentColor = Color.White,
                    disabledContainerColor = EmeraldContainer,
                    disabledContentColor = EmeraldSuccess
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("collect_pkg_btn_${userPackage.id}")
            ) {
                if (collectingPackageId == userPackage.id) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = if (canCollectNow) Icons.Default.CardGiftcard else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (canCollectNow) Color.White else EmeraldSuccess,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canCollectNow) {
                            "${strings.dailyCollectBtn} (${formatBdt(dailyAmount)})"
                        } else if (remainingCooldownMs > 0L) {
                            "${strings.nextCollectIn} ${formatCooldown(remainingCooldownMs)}"
                        } else {
                            strings.collectedTodayBtn
                        },
                        color = if (canCollectNow) Color.White else EmeraldSuccess,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenWorkProof,
                enabled = userPackage.status == "ACTIVE" && profile.status == "ACTIVE",
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).testTag("submit_work_btn_${userPackage.id}")
            ) {
                Icon(Icons.Default.TaskAlt, null, tint = MenuBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.submitWorkProof, color = MenuBlue, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun SubmitWorkProofDialog(
    profile: UserProfile,
    userPackage: UserPackage,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val isBn = strings.language == AppLanguage.BN
    var taskTitle by remember { mutableStateOf("") }
    var workProof by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = { Text(strings.submitWorkProof) },
        text = {
            Column {
                Text(
                    text = "${if (isBn) userPackage.packageNameBn else userPackage.packageNameEn} • ${formatBdt(userPackage.rewardPerTask)}",
                    color = EmeraldSuccess,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    label = { Text(strings.taskTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = workProof,
                    onValueChange = { workProof = it },
                    label = { Text(strings.workProofLabel) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("task_proof_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (taskTitle.trim().length < 2 || workProof.trim().length < 5) {
                        Toast.makeText(context, strings.workProofLabel, Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onSubmit(taskTitle, workProof)
                },
                enabled = !isProcessing && profile.status == "ACTIVE",
                colors = ButtonDefaults.buttonColors(containerColor = MenuBlue, contentColor = Color.White)
            ) {
                if (isProcessing) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                else Text(strings.submitTaskBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun DailyCheckInDialog(
    profile: UserProfile,
    userPackages: List<UserPackage>,
    onCollectDaily: (UserPackage, (Result<Long>) -> Unit) -> Unit,
    onGoMyProducts: () -> Unit,
    onGoBrowseProducts: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val topFeedback = LocalTopFeedback.current
    val haptic = LocalHapticFeedback.current
    val isBn = strings.language == AppLanguage.BN
    var collectingId by remember { mutableStateOf<String?>(null) }
    var collectedAmount by remember { mutableStateOf<Long?>(null) }
    val nowMs = System.currentTimeMillis()

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp).testTag("daily_checkin_dialog")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AmberFabGold)
                ) {
                    Icon(Icons.Default.CardGiftcard, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = strings.dailyCheckinTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val activePkgs = userPackages.filter { it.status == "ACTIVE" }
            if (activePkgs.isEmpty()) {
                Text(
                    text = strings.noActiveProductsYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onGoBrowseProducts()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavActiveCrimson, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(strings.browseProducts, fontWeight = FontWeight.Bold)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    activePkgs.take(3).forEach { up ->
                        val dailyAmt = resolvedDailyCollectAmount(up.price, up.dailyCollectAmount)
                        val lastMs = up.lastCollectedAt?.toDate()?.time
                        val remMs = if (lastMs != null) (lastMs + 86_400_000L - nowMs).coerceAtLeast(0L) else 0L
                        val canCollect = profile.status == "ACTIVE" && up.collectedDays < up.durationDays && remMs == 0L

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DeepBlueContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = if (isBn) up.packageNameBn else up.packageNameEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${strings.dailyCollectLabel}: ${formatBdt(dailyAmt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Button(
                                    onClick = {
                                        collectingId = up.id
                                        onCollectDaily(up) { res ->
                                            collectingId = null
                                            if (res.isSuccess) {
                                                val amt = res.getOrDefault(dailyAmt)
                                                collectedAmount = amt
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                topFeedback("${strings.collectSuccessTitle} (+${formatBdt(amt)})", true)
                                            } else {
                                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                            }
                                        }
                                    },
                                    enabled = canCollect && collectingId == null,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (canCollect) strings.dailyCollectBtn else formatCooldown(remMs))
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onGoMyProducts()
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text(strings.navMyProducts)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(strings.cancel, color = TextMuted)
            }
        }
    }

    collectedAmount?.let { amt ->
        ActionSuccessDialog(
            title = strings.collectSuccessTitle,
            subtitle = if (isBn) "আজকের প্যাকেজ রিওয়ার্ড আপনার মূল ব্যালেন্সে যোগ হয়েছে।" else "Today's package reward has been added to your wallet balance.",
            amountText = "+${formatBdt(amt)}",
            onDismiss = {
                collectedAmount = null
                onDismiss()
            }
        )
    }
}
