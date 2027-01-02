package com.example.ui.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DepositRequest
import com.example.data.model.TaskSubmission
import com.example.data.model.TransactionEntry
import com.example.data.model.TransactionType
import com.example.data.model.WithdrawalRequest
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.HistoryCheckmarkBadge
import com.example.ui.components.HistorySuccessMessageBanner
import com.example.ui.components.JobBriefcaseIcon
import com.example.ui.components.PaymentMethodLogoBadge
import com.example.ui.components.WithdrawTimelineDetailCard
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberPending
import com.example.ui.theme.BkashPink
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MenuBlue
import com.example.ui.theme.MenuGreen
import com.example.ui.theme.MenuOrange
import com.example.ui.theme.MenuPurple
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class HistoryCategory {
    WITHDRAW,
    WITHDRAW_TIMELINE,
    DEPOSIT,
    MOBILE_RECHARGE,
    WORK
}

private fun operatorDisplayName(methodCode: String, isBn: Boolean): String = when (methodCode) {
    "RECHARGE_GP" -> if (isBn) "গ্রামীণফোন" else "Grameenphone"
    "RECHARGE_BL" -> if (isBn) "বাংলালিংক" else "Banglalink"
    "RECHARGE_ROBI" -> if (isBn) "রবি" else "Robi"
    "RECHARGE_CIRKLE" -> if (isBn) "সার্কেল" else "Cirkle"
    "RECHARGE_AIRTEL" -> if (isBn) "এয়ারটেল" else "Airtel"
    "RECHARGE_TELETALK" -> if (isBn) "টেলিটক" else "Teletalk"
    else -> methodCode
}

@Composable
fun CategoryHistoryScreen(
    initialCategory: HistoryCategory,
    selectionTick: Int,
    deposits: List<DepositRequest>,
    withdrawals: List<WithdrawalRequest>,
    taskSubmissions: List<TaskSubmission>,
    transactions: List<TransactionEntry>,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    var activeCategory by remember(initialCategory, selectionTick) {
        mutableStateOf(initialCategory)
    }

    val withdrawOnly = remember(withdrawals) {
        withdrawals.filter { !it.method.startsWith("RECHARGE_") }
    }
    val mobileRechargeOnly = remember(withdrawals) {
        withdrawals.filter { it.method.startsWith("RECHARGE_") }
    }
    val workTransactions = remember(transactions) {
        transactions.filter {
            it.parsedType == TransactionType.EARNING || it.parsedType == TransactionType.PACKAGE
        }
    }

    val categoryMeta = when (activeCategory) {
        HistoryCategory.WITHDRAW -> HistoryCategoryMeta(
            title = strings.menuWithdrawHistory,
            icon = Icons.Default.ArrowUpward,
            gradient = listOf(Color(0xFFEC0F65), Color(0xFFC8004E)),
            accent = Color(0xFFEC0F65),
            count = withdrawOnly.size,
            totalBdt = withdrawOnly.sumOf { it.amount }
        )
        HistoryCategory.WITHDRAW_TIMELINE -> HistoryCategoryMeta(
            title = strings.menuWithdrawTimelineHistory,
            icon = Icons.Default.Schedule,
            gradient = listOf(Color(0xFFEC0F65), Color(0xFFC8004E)),
            accent = Color(0xFFEC0F65),
            count = withdrawOnly.size,
            totalBdt = withdrawOnly.sumOf { it.amount }
        )
        HistoryCategory.DEPOSIT -> HistoryCategoryMeta(
            title = strings.menuDepositHistory,
            icon = Icons.Default.ArrowDownward,
            gradient = listOf(Color(0xFFEC0F65), Color(0xFFEC0F65)),
            accent = Color(0xFFEC0F65),
            count = deposits.size,
            totalBdt = deposits.sumOf { it.amount }
        )
        HistoryCategory.MOBILE_RECHARGE -> HistoryCategoryMeta(
            title = strings.menuMobileRechargeHistory,
            icon = Icons.Default.PhoneAndroid,
            gradient = listOf(Color(0xFFEC0F65), Color(0xFFC8004E)),
            accent = Color(0xFFEC0F65),
            count = mobileRechargeOnly.size,
            totalBdt = mobileRechargeOnly.sumOf { it.amount }
        )
        HistoryCategory.WORK -> HistoryCategoryMeta(
            title = strings.menuWorkHistory,
            icon = JobBriefcaseIcon,
            gradient = listOf(Color(0xFFEC0F65), Color(0xFFEC0F65)),
            accent = Color(0xFFEC0F65),
            count = taskSubmissions.size + workTransactions.size,
            totalBdt = taskSubmissions.filter { it.status == "APPROVED" }.sumOf { it.rewardAmount } +
                workTransactions.filter { it.parsedType == TransactionType.EARNING }.sumOf { it.amount },
            totalPoisha = taskSubmissions.filter { it.status == "APPROVED" }.sumOf { it.rewardAmount * 100L } +
                workTransactions.filter { it.parsedType == TransactionType.EARNING }.sumOf { it.totalAmountPoisha }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        // Header Bar with Back Pill
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
            ) {
                Surface(
                    onClick = onBack,
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    shadowElevation = 3.dp,
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp).testTag("history_back_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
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
                    text = categoryMeta.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Summary Gradient Hero Card
        item {
            val shape = RoundedCornerShape(20.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .shadow(8.dp, shape)
                    .clip(shape)
                    .background(Brush.linearGradient(categoryMeta.gradient))
                    .padding(18.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.22f))
                        ) {
                            Icon(
                                imageVector = categoryMeta.icon,
                                contentDescription = categoryMeta.title,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = categoryMeta.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${strings.totalRecordsLabel}: ${categoryMeta.count}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = com.example.ui.components.formatTotalPoishaAsBdt(categoryMeta.totalPoisha),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // 4 Separate Category Option Pills
        item {
            val categoryOptions = listOf(
                Triple(HistoryCategory.WITHDRAW, strings.menuWithdrawHistory, Icons.Default.ArrowUpward),
                Triple(HistoryCategory.WITHDRAW_TIMELINE, strings.menuWithdrawTimelineHistory, Icons.Default.Schedule),
                Triple(HistoryCategory.DEPOSIT, strings.menuDepositHistory, Icons.Default.ArrowDownward),
                Triple(HistoryCategory.MOBILE_RECHARGE, strings.menuMobileRechargeHistory, Icons.Default.PhoneAndroid),
                Triple(HistoryCategory.WORK, strings.menuWorkHistory, JobBriefcaseIcon)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
            ) {
                items(categoryOptions) { (cat, label, icon) ->
                    val isSelected = activeCategory == cat
                    Surface(
                        onClick = { activeCategory = cat },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.4f)
                        ),
                        shadowElevation = if (isSelected) 5.dp else 0.dp,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 46.dp)
                            .testTag("history_tab_${cat.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (isSelected) categoryMeta.accent else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) TextPrimary else Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        when (activeCategory) {
            HistoryCategory.WITHDRAW -> {
                if (withdrawOnly.isEmpty()) {
                    item {
                        EmptyHistoryStateCard(
                            icon = Icons.Default.Payments,
                            message = strings.noWithdrawalsYet,
                            accent = MenuOrange,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                        )
                    }
                } else {
                    items(withdrawOnly, key = { it.id }) { wd ->
                        WithdrawTimelineDetailCard(
                            wd = wd,
                            accentColor = MenuOrange,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                        )
                    }
                }
            }

            HistoryCategory.WITHDRAW_TIMELINE -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = RoyalPurple,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.withdrawTimelineHeroTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (withdrawOnly.isEmpty()) {
                    item {
                        EmptyHistoryStateCard(
                            icon = Icons.Default.Schedule,
                            message = strings.noWithdrawalsYet,
                            accent = RoyalPurple,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                        )
                    }
                } else {
                    items(withdrawOnly, key = { "wd_timeline_${it.id}" }) { wd ->
                        WithdrawTimelineDetailCard(
                            wd = wd,
                            accentColor = RoyalPurple,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                        )
                    }
                }
            }

            HistoryCategory.DEPOSIT -> {
                if (deposits.isEmpty()) {
                    item {
                        EmptyHistoryStateCard(
                            icon = Icons.Default.AccountBalanceWallet,
                            message = strings.noDepositsYet,
                            accent = MenuGreen,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                        )
                    }
                } else {
                    items(deposits, key = { it.id }) { dep ->
                        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    PaymentMethodLogoBadge(method = dep.method, sizeDp = 42)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        val methodLabel = if (dep.method == "BKASH") strings.bkash else strings.nagad
                                        Text(
                                            text = "$methodLabel • ${dep.senderNumber}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "TrxID: ${dep.transactionId}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MenuBlue
                                        )
                                        if (dep.proofNote.isNotBlank()) {
                                            Text(
                                                text = dep.proofNote,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!dep.adminNote.isNullOrBlank()) {
                                            Text(
                                                text = "${strings.adminNotePrefix} ${dep.adminNote}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MenuPurple
                                            )
                                        }
                                        Text(
                                            text = formatTimestamp(dep.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                        if (dep.status.uppercase() in setOf("APPROVED", "COMPLETED", "VERIFIED")) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            HistorySuccessMessageBanner(message = strings.historySuccessDeposit)
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "+${formatBdt(dep.amount)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    HistoryCheckmarkBadge(dep.status)
                                }
                            }
                        }
                    }
                }
            }

            HistoryCategory.MOBILE_RECHARGE -> {
                if (mobileRechargeOnly.isEmpty()) {
                    item {
                        EmptyHistoryStateCard(
                            icon = Icons.Default.PhoneAndroid,
                            message = strings.noRechargeOrdersYet,
                            accent = Color(0xFFEC0F65),
                            modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                        )
                    }
                } else {
                    items(mobileRechargeOnly, key = { it.id }) { order ->
                        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(Color(0xFFEC0F65).copy(alpha = 0.14f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PhoneAndroid,
                                            contentDescription = null,
                                            tint = Color(0xFFEC0F65),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${operatorDisplayName(order.method, isBn)} • ${order.accountNumber}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (!order.adminNote.isNullOrBlank()) {
                                            Text(
                                                text = "${strings.adminNotePrefix} ${order.adminNote}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFEC0F65)
                                            )
                                        }
                                        Text(
                                            text = formatTimestamp(order.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                        if (order.status.uppercase() in setOf("APPROVED", "COMPLETED", "VERIFIED")) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            HistorySuccessMessageBanner(message = strings.historySuccessRecharge)
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatBdt(order.amount),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = AmberPending,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    HistoryCheckmarkBadge(order.status)
                                }
                            }
                        }
                    }
                }
            }

            HistoryCategory.WORK -> {
                if (taskSubmissions.isEmpty() && workTransactions.isEmpty()) {
                    item {
                        EmptyHistoryStateCard(
                            icon = JobBriefcaseIcon,
                            message = strings.noWorkHistoryYet,
                            accent = MenuBlue,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                        )
                    }
                } else {
                    if (taskSubmissions.isNotEmpty()) {
                        item {
                            Text(
                                text = strings.taskSubmissionsSectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                            )
                        }
                        items(taskSubmissions, key = { "task_${it.id}" }) { task ->
                            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(MenuBlue.copy(alpha = 0.14f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AssignmentTurnedIn,
                                                contentDescription = null,
                                                tint = MenuBlue,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.taskTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${task.packageName} • ${task.workProof}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!task.adminNote.isNullOrBlank()) {
                                                Text(
                                                    text = "${strings.adminNotePrefix} ${task.adminNote}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MenuPurple
                                                )
                                            }
                                            Text(
                                                text = formatTimestamp(task.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                            if (task.status.uppercase() in setOf("APPROVED", "COMPLETED", "VERIFIED")) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                HistorySuccessMessageBanner(message = strings.historySuccessWork)
                                            }
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "+${formatBdt(task.rewardAmount)}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                            color = EmeraldSuccess,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        HistoryCheckmarkBadge(task.status)
                                    }
                                }
                            }
                        }
                    }

                    if (workTransactions.isNotEmpty()) {
                        item {
                            Text(
                                text = strings.workLogsSectionTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                            )
                        }
                        items(workTransactions, key = { "worktx_${it.id}" }) { tx ->
                            TransactionRowCard(
                                tx = tx,
                                modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class HistoryCategoryMeta(
    val title: String,
    val icon: ImageVector,
    val gradient: List<Color>,
    val accent: Color,
    val count: Int,
    val totalBdt: Long,
    val totalPoisha: Long = totalBdt * 100L
)

@Composable
private fun EmptyHistoryStateCard(
    icon: ImageVector,
    message: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.12f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
