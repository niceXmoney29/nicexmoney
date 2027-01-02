package com.example.ui.admin

import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DepositRequest
import com.example.data.model.GmailSubmission
import com.example.data.model.TaskSubmission
import com.example.data.model.TransactionEntry
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricStatCard
import com.example.ui.components.JobBriefcaseIcon
import com.example.ui.components.StatusBadge
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow

@Composable
fun AdminOverviewScreen(
    users: List<UserProfile>,
    deposits: List<DepositRequest>,
    withdrawals: List<WithdrawalRequest>,
    tasks: List<TaskSubmission>,
    transactions: List<TransactionEntry>,
    activeAdsCount: Int = 0,
    activeBannersCount: Int = 0,
    activeMicroJobsCount: Int = 0,
    pendingMicroJobReviewsCount: Int = 0,
    pendingGmailCount: Int = 0,
    onGoApprovals: () -> Unit,
    onGoManageAds: () -> Unit = {},
    onGoManageThumbnails: () -> Unit = {},
    onGoManageMyJobs: () -> Unit = {}
) {
    val strings = LocalStrings.current
    val activeUsers = users.count { it.status == "ACTIVE" }
    val approvedDepositsSum = deposits.filter { it.status == "APPROVED" }.sumOf { it.amount }
    val completedWithdrawSum = withdrawals.filter { it.status == "COMPLETED" }.sumOf { it.amount }
    val pendingDepositsCount = deposits.count { it.status == "PENDING" }
    val pendingWithdrawalsCount = withdrawals.count { it.status == "PENDING" }
    val pendingTasksCount = tasks.count { it.status == "PENDING" }
    val approvedIncomeSum = tasks.filter { it.status == "APPROVED" }.sumOf { it.rewardAmount }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                    if (isWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricStatCard(strings.totalUsers, users.size.toString(), Icons.Default.Group, VioletGlow, Modifier.weight(1f))
                            MetricStatCard(strings.activeUsers, activeUsers.toString(), Icons.Default.VerifiedUser, EmeraldSuccess, Modifier.weight(1f))
                            MetricStatCard(strings.totalDeposit, formatBdt(approvedDepositsSum), Icons.Default.ArrowDownward, ElectricBlue, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricStatCard(strings.totalWithdraw, formatBdt(completedWithdrawSum), Icons.Default.ArrowUpward, AmberPending, Modifier.weight(1f))
                            MetricStatCard(strings.pendingDeposits, pendingDepositsCount.toString(), Icons.Default.HourglassTop, AmberPending, Modifier.weight(1f))
                            MetricStatCard(strings.pendingWithdrawals, pendingWithdrawalsCount.toString(), Icons.Default.HourglassTop, CrimsonError, Modifier.weight(1f))
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricStatCard(strings.totalUsers, users.size.toString(), Icons.Default.Group, VioletGlow, Modifier.weight(1f))
                            MetricStatCard(strings.activeUsers, activeUsers.toString(), Icons.Default.VerifiedUser, EmeraldSuccess, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricStatCard(strings.totalDeposit, formatBdt(approvedDepositsSum), Icons.Default.ArrowDownward, ElectricBlue, Modifier.weight(1f))
                            MetricStatCard(strings.totalWithdraw, formatBdt(completedWithdrawSum), Icons.Default.ArrowUpward, AmberPending, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricStatCard(strings.pendingDeposits, pendingDepositsCount.toString(), Icons.Default.HourglassTop, AmberPending, Modifier.weight(1f))
                            MetricStatCard(strings.pendingWithdrawals, pendingWithdrawalsCount.toString(), Icons.Default.HourglassTop, CrimsonError, Modifier.weight(1f))
                        }
                    }
                }
            }

            if (pendingDepositsCount + pendingWithdrawalsCount + pendingTasksCount + pendingGmailCount > 0) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.pendingTaskReviews, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    "$pendingDepositsCount deposits • $pendingWithdrawalsCount withdrawals • $pendingTasksCount tasks • $pendingGmailCount gmail",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberPending
                                )
                            }
                            Button(
                                onClick = onGoApprovals,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = androidx.compose.ui.graphics.Color.White),
                                modifier = Modifier.testTag("admin_go_approvals_btn")
                            ) {
                                Text(strings.adminPayments)
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.OndemandVideo, contentDescription = null, tint = VioletGlow, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(strings.adminAdsTabTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (strings.language == AppLanguage.BN) {
                                        "$activeAdsCount টি অ্যাড লাইনে চালু আছে"
                                    } else {
                                        "$activeAdsCount active ads in queue"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (activeAdsCount > 0) EmeraldSuccess else AmberPending
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onGoManageAds,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = androidx.compose.ui.graphics.Color.White),
                            modifier = Modifier.testTag("admin_go_ads_btn")
                        ) {
                            Text(strings.adminPublishAdBtn, maxLines = 1)
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(strings.adminCreateThumbnailTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (strings.language == AppLanguage.BN) {
                                        "$activeBannersCount টি থাম্বনেইল হোম পেজে চালু"
                                    } else {
                                        "$activeBannersCount active home thumbnails"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (activeBannersCount > 0) EmeraldSuccess else AmberPending
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onGoManageThumbnails,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = androidx.compose.ui.graphics.Color.White),
                            modifier = Modifier.testTag("admin_go_thumbnails_btn")
                        ) {
                            Text(strings.adminThumbnailsTabTitle, maxLines = 1)
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(JobBriefcaseIcon, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(strings.myJobs.myJobsTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (strings.language == AppLanguage.BN) {
                                        "$activeMicroJobsCount টি জব চালু • $pendingMicroJobReviewsCount টি রিভিউ বাকি"
                                    } else {
                                        "$activeMicroJobsCount active jobs • $pendingMicroJobReviewsCount pending reviews"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (pendingMicroJobReviewsCount > 0) AmberPending else EmeraldSuccess
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onGoManageMyJobs,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = androidx.compose.ui.graphics.Color.White),
                            modifier = Modifier.testTag("admin_go_my_jobs_btn")
                        ) {
                            Text(strings.myJobs.adminMyJobsTabTitle, maxLines = 1)
                        }
                    }
                }
            }

            // Reports & Analytics Breakdown
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Analytics, null, tint = CyanAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.reportsAnalytics, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    val userRatio = if (users.isEmpty()) 0f else activeUsers.toFloat() / users.size.toFloat()
                    AnalyticsProgressRow(
                        label = "${strings.activeUsers} ($activeUsers/${users.size})",
                        progress = userRatio,
                        color = EmeraldSuccess
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val maxFlow = maxOf(approvedDepositsSum, completedWithdrawSum, approvedIncomeSum, 1L).toFloat()
                    AnalyticsProgressRow(
                        label = "${strings.totalDeposit}: ${formatBdt(approvedDepositsSum)}",
                        progress = approvedDepositsSum / maxFlow,
                        color = ElectricBlue
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AnalyticsProgressRow(
                        label = "${strings.totalWithdraw}: ${formatBdt(completedWithdrawSum)}",
                        progress = completedWithdrawSum / maxFlow,
                        color = AmberPending
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AnalyticsProgressRow(
                        label = "${strings.filterEarning}: ${formatBdt(approvedIncomeSum)}",
                        progress = approvedIncomeSum / maxFlow,
                        color = VioletGlow
                    )
                }
            }

            item {
                Text(
                    text = strings.allTransactions,
                    style = MaterialTheme.typography.titleMedium,
                    color = androidx.compose.ui.graphics.Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)
                )
            }

            items(transactions.take(15), key = { it.id }) { tx ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${tx.type} • ${tx.title}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${tx.description} • UID: ${tx.userId.take(8)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(formatTimestamp(tx.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(com.example.ui.components.formatWalletBdt(tx.amount, tx.amountPoisha), style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily), color = CyanAccent)
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusBadge(tx.status)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsProgressRow(label: String, progress: Float, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = color,
            trackColor = CardSurfaceElevated,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun AdminApprovalsScreen(
    deposits: List<DepositRequest>,
    withdrawals: List<WithdrawalRequest>,
    tasks: List<TaskSubmission>,
    gmailSubmissions: List<GmailSubmission> = emptyList(),
    onReviewDeposit: (DepositRequest, Boolean, String, (Result<Unit>) -> Unit) -> Unit,
    onReviewWithdrawal: (WithdrawalRequest, Boolean, String, (Result<Unit>) -> Unit) -> Unit,
    onReviewTask: (TaskSubmission, Boolean, String, (Result<Unit>) -> Unit) -> Unit,
    onReviewGmailSubmission: (GmailSubmission, Boolean, String, (Result<Unit>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(Unit)) },
    onDeleteGmailSubmission: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) },
    onDeleteDeposit: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) },
    onDeleteWithdrawal: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) },
    onDeleteTask: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) }
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var reviewTarget by remember { mutableStateOf<Any?>(null) }
    var deleteTarget by remember { mutableStateOf<Any?>(null) }
    var reviewActionApprove by remember { mutableStateOf(true) }
    var adminNote by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                SegmentedButton(selected = selectedSubTab == 0, onClick = { selectedSubTab = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 4)) {
                    Text("Dep (${deposits.count { it.status == "PENDING" }})", maxLines = 1)
                }
                SegmentedButton(selected = selectedSubTab == 1, onClick = { selectedSubTab = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 4)) {
                    Text("Wd (${withdrawals.count { it.status == "PENDING" }})", maxLines = 1)
                }
                SegmentedButton(selected = selectedSubTab == 2, onClick = { selectedSubTab = 2 }, shape = SegmentedButtonDefaults.itemShape(2, 4)) {
                    Text("Task (${tasks.count { it.status == "PENDING" }})", maxLines = 1)
                }
                SegmentedButton(selected = selectedSubTab == 3, onClick = { selectedSubTab = 3 }, shape = SegmentedButtonDefaults.itemShape(3, 4)) {
                    Text("Gmail (${gmailSubmissions.count { it.status == "PENDING" }})", maxLines = 1)
                }
            }
        }

        when (selectedSubTab) {
            0 -> {
                items(deposits, key = { it.id }) { dep ->
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${dep.userName} (${dep.userPhone})", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text("${dep.method} • From: ${dep.senderNumber}", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                                Text("TrxID: ${dep.transactionId}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily), color = VioletGlow)
                                if (dep.proofNote.isNotBlank()) {
                                    Text(dep.proofNote, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Text(formatTimestamp(dep.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatBdt(dep.amount), style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily), color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusBadge(dep.status)
                                IconButton(
                                    onClick = { deleteTarget = dep },
                                    modifier = Modifier.testTag("delete_dep_${dep.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete deposit", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (!dep.proofImageBase64.isNullOrBlank()) {
                            val bmp = remember(dep.proofImageBase64) {
                                try {
                                    val bytes = Base64.decode(dep.proofImageBase64, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                } catch (_: Exception) { null }
                            }
                            if (bmp != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Payment proof",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }

                        if (dep.status == "PENDING") {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        adminNote = ""
                                        reviewActionApprove = true
                                        reviewTarget = dep
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = androidx.compose.ui.graphics.Color.White),
                                    modifier = Modifier.weight(1f).height(44.dp).testTag("approve_dep_${dep.id}")
                                ) {
                                    Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.approve)
                                }
                                OutlinedButton(
                                    onClick = {
                                        adminNote = ""
                                        reviewActionApprove = false
                                        reviewTarget = dep
                                    },
                                    modifier = Modifier.weight(1f).height(44.dp).testTag("reject_dep_${dep.id}")
                                ) {
                                    Icon(Icons.Default.Close, null, tint = CrimsonError, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.reject, color = CrimsonError)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                items(withdrawals, key = { it.id }) { wd ->
                    val wdFee = Math.round(wd.amount * 0.10)
                    val wdNet = (wd.amount - wdFee).coerceAtLeast(0L)
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(wd.userName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text("${wd.method} • ${wd.accountNumber}", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily), color = CyanAccent)
                                Text(
                                    text = "কমিশন (১০%): -৳$wdFee • পাঠাতে হবে: ৳$wdNet",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(formatTimestamp(wd.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatBdt(wd.amount), style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily), color = AmberPending, fontWeight = FontWeight.Bold)
                                Text("পাঠান ৳$wdNet", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusBadge(wd.status)
                                IconButton(
                                    onClick = { deleteTarget = wd },
                                    modifier = Modifier.testTag("delete_wd_${wd.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete withdrawal", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (wd.status == "PENDING") {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        adminNote = ""
                                        reviewActionApprove = true
                                        reviewTarget = wd
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = androidx.compose.ui.graphics.Color.White),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Text(strings.complete)
                                }
                                OutlinedButton(
                                    onClick = {
                                        adminNote = ""
                                        reviewActionApprove = false
                                        reviewTarget = wd
                                    },
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Text(strings.reject, color = CrimsonError)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                items(tasks, key = { it.id }) { task ->
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${task.userName} • ${task.packageName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text(task.taskTitle, style = MaterialTheme.typography.bodyMedium, color = VioletGlow)
                                Text(task.workProof, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatBdt(task.rewardAmount), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), color = EmeraldSuccess)
                                Spacer(modifier = Modifier.height(4.dp))
                                StatusBadge(task.status)
                                IconButton(
                                    onClick = { deleteTarget = task },
                                    modifier = Modifier.testTag("delete_task_${task.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete task submission", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (task.status == "PENDING") {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        adminNote = ""
                                        reviewActionApprove = true
                                        reviewTarget = task
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = androidx.compose.ui.graphics.Color.White),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Icon(Icons.Default.TaskAlt, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.approve)
                                }
                                OutlinedButton(
                                    onClick = {
                                        adminNote = ""
                                        reviewActionApprove = false
                                        reviewTarget = task
                                    },
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Text(strings.reject, color = CrimsonError)
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                if (gmailSubmissions.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                            Text("কোনো জিমেইল জমা হয়নি।", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    items(gmailSubmissions, key = { it.id }) { sub ->
                        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Mail, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(sub.userName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = sub.email,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                            color = CyanAccent,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { copyToClipboard(context, "Gmail", sub.email, "Gmail copied!") }
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Gmail", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Pass: ${sub.password}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                            color = VioletGlow,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { copyToClipboard(context, "Password", sub.password, "Password copied!") }
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Password", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(formatTimestamp(sub.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(formatBdt(sub.rewardAmount), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    StatusBadge(sub.status)
                                    IconButton(
                                        onClick = { deleteTarget = sub },
                                        modifier = Modifier.testTag("delete_gmail_${sub.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Gmail", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            if (sub.status == "PENDING") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            adminNote = ""
                                            reviewActionApprove = true
                                            reviewTarget = sub
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = androidx.compose.ui.graphics.Color.White),
                                        modifier = Modifier.weight(1f).height(44.dp).testTag("approve_gmail_${sub.id}")
                                    ) {
                                        Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.approve)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            adminNote = ""
                                            reviewActionApprove = false
                                            reviewTarget = sub
                                        },
                                        modifier = Modifier.weight(1f).height(44.dp).testTag("reject_gmail_${sub.id}")
                                    ) {
                                        Text(strings.reject, color = CrimsonError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reviewTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { reviewTarget = null },
            title = { Text(if (reviewActionApprove) strings.approve else strings.reject) },
            text = {
                OutlinedTextField(
                    value = adminNote,
                    onValueChange = { adminNote = it },
                    label = { Text(strings.adminNoteOptional) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val onResult: (Result<Unit>) -> Unit = { res ->
                            reviewTarget = null
                            val msg = if (res.isSuccess) "Updated successfully" else res.exceptionOrNull()?.localizedMessage ?: "Failed"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                        when (target) {
                            is DepositRequest -> onReviewDeposit(target, reviewActionApprove, adminNote, onResult)
                            is WithdrawalRequest -> onReviewWithdrawal(target, reviewActionApprove, adminNote, onResult)
                            is TaskSubmission -> onReviewTask(target, reviewActionApprove, adminNote, onResult)
                            is GmailSubmission -> onReviewGmailSubmission(target, reviewActionApprove, adminNote, onResult)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (reviewActionApprove) EmeraldSuccess else CrimsonError)
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    deleteTarget?.let { target ->
        val (title, body) = when (target) {
            is DepositRequest -> "ডিপোজিট রেকর্ড মুছবেন?" to "${target.userName} এর ৳${target.amount} ডিপোজিট রিকোয়েস্ট ও সংশ্লিষ্ট হিস্ট্রি স্থায়ীভাবে মুছে ফেলা হবে।"
            is WithdrawalRequest -> "উত্তোলন রেকর্ড মুছবেন?" to "${target.userName} এর ৳${target.amount} উত্তোলন রিকোয়েস্ট ও সংশ্লিষ্ট হিস্ট্রি স্থায়ীভাবে মুছে ফেলা হবে।"
            is TaskSubmission -> "টাস্ক সাবমিশন মুছবেন?" to "${target.userName} এর ${target.taskTitle} সাবমিশন স্থায়ীভাবে মুছে ফেলা হবে।"
            is GmailSubmission -> "জিমেইল রেকর্ড মুছবেন?" to "${target.email} রেকর্ডটি স্থায়ীভাবে মুছে ফেলা হবে।"
            else -> "মুছে ফেলবেন?" to "এই রেকর্ডটি স্থায়ীভাবে মুছে ফেলা হবে।"
        }
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(title, color = CrimsonError, fontWeight = FontWeight.Bold) },
            text = { Text(body) },
            confirmButton = {
                Button(
                    onClick = {
                        val onResult: (Result<Unit>) -> Unit = { res ->
                            deleteTarget = null
                            val msg = if (res.isSuccess) "সফলভাবে মুছে ফেলা হয়েছে" else res.exceptionOrNull()?.localizedMessage ?: "Failed"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                        when (target) {
                            is DepositRequest -> onDeleteDeposit(target.id, onResult)
                            is WithdrawalRequest -> onDeleteWithdrawal(target.id, onResult)
                            is TaskSubmission -> onDeleteTask(target.id, onResult)
                            is GmailSubmission -> onDeleteGmailSubmission(target.id, onResult)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) {
                    Text("হ্যাঁ, মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(strings.cancel) }
            }
        )
    }
}
