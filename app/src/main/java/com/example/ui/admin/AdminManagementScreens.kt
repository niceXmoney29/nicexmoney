package com.example.ui.admin

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.data.model.AdminUserMessage
import com.example.data.model.AppConfig
import com.example.data.model.EarningPackage
import com.example.ui.user.formatCoinsAsBdt
import com.example.data.model.HomeBanner
import com.example.data.model.MicroJob
import com.example.data.model.MicroJobSubmission
import com.example.data.model.NoticeItem
import com.example.data.model.ReferralRecord
import com.example.data.model.SponsoredAd
import com.example.data.model.UserProfile
import com.example.data.repository.DefaultCatalog
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.HistoryCheckmarkBadge
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MenuBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow

@Composable
fun AdminUsersAndReferralsScreen(
    users: List<UserProfile>,
    referrals: List<ReferralRecord>,
    userMessages: List<AdminUserMessage> = emptyList(),
    onToggleUserStatus: (UserProfile, (Result<Unit>) -> Unit) -> Unit,
    onVerifyReferral: (ReferralRecord, Long, (Result<Unit>) -> Unit) -> Unit,
    onSendMessageToUser: (UserProfile, String, String, (Result<Unit>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(Unit)) },
    onSendMessageToAllUsers: (List<UserProfile>, String, String, (Result<Int>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(0)) },
    onDeleteUserMessage: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) },
    onInspectUser: (UserProfile) -> Unit = {},
    onAdjustUserBalance: (UserProfile, Boolean, Long, String, (Result<Long>) -> Unit) -> Unit = { _, _, _, _, cb -> cb(Result.success(0L)) },
    onDeleteUser: (UserProfile, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) }
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var referralTarget by remember { mutableStateOf<ReferralRecord?>(null) }
    var messageTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var balanceTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var deleteTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var deletingUserId by remember { mutableStateOf<String?>(null) }
    var showBroadcastMessageDialog by remember { mutableStateOf(false) }

    val filteredUsers = remember(users, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) users
        else users.filter {
            it.name.lowercase().contains(q) ||
                it.phone.lowercase().contains(q) ||
                it.email.lowercase().contains(q)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(strings.searchUsersHint) },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_user_search")
                )
                if (users.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { showBroadcastMessageDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MenuBlue, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_message_all_users_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${strings.sendAllUsersMessageBtn} (${users.size})", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(filteredUsers, key = { it.userId }) { user ->
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("${user.phone} • ${user.email}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(
                            "Bal: ${com.example.ui.components.formatWalletBdt(user.balance, user.balancePoisha)} • Dep: ${formatBdt(user.totalDeposit)} • Wd: ${formatBdt(user.totalWithdraw)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = CyanAccent
                        )
                        Text(
                            "Ref: ${user.referralCount} • Pkg: ${user.activePackagesCount} • Coins: ${user.typingCoins}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = TextSecondary
                        )
                    }
                    StatusBadge(user.status)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { onInspectUser(user) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("inspect_user_${user.userId}")
                    ) {
                        Icon(Icons.Default.Visibility, null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.enterUserAppBtn, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Button(
                        onClick = { balanceTargetUser = user },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("adjust_balance_${user.userId}")
                    ) {
                        Icon(Icons.Default.Payments, null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.adminAdjustBalanceBtn, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { messageTargetUser = user },
                        colors = ButtonDefaults.buttonColors(containerColor = MenuBlue, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("message_user_${user.userId}")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.sendUserMessageBtn, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onToggleUserStatus(user) { res ->
                                val msg = if (res.isSuccess) "User status updated" else res.exceptionOrNull()?.localizedMessage ?: "Failed"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("toggle_user_${user.userId}")
                    ) {
                        Text(
                            text = if (user.status == "ACTIVE") strings.suspend else strings.activate,
                            color = if (user.status == "ACTIVE") CrimsonError else EmeraldSuccess,
                            maxLines = 1
                        )
                    }
                    if (user.role != "ADMIN") {
                        IconButton(
                            onClick = { deleteTargetUser = user },
                            enabled = deletingUserId != user.userId,
                            modifier = Modifier.testTag("delete_user_${user.userId}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete User",
                                tint = CrimsonError
                            )
                        }
                    }
                }
            }
        }

        if (userMessages.isNotEmpty()) {
            item {
                Text(
                    text = strings.sentMessagesHistoryTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                )
            }
            items(userMessages.take(20), key = { "adm_msg_${it.id}" }) { msg ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${msg.userName} • ${msg.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = msg.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatTimestamp(msg.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (msg.read) {
                                HistoryCheckmarkBadge("COMPLETED")
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MenuBlue.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = strings.unreadBadgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MenuBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    onDeleteUserMessage(msg.id) { res ->
                                        if (res.isSuccess) topFeedback(strings.statusCompleted, true)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Message", tint = CrimsonError)
                            }
                        }
                    }
                }
            }
        }

        if (referrals.isNotEmpty()) {
            item {
                Text(
                    text = strings.referralManagement,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                )
            }
            items(referrals, key = { it.id }) { ref ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Code: ${ref.referrerCode} -> ${ref.referredName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Bonus: ${formatBdt(ref.commissionAmount)}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                        }
                        if (ref.status == "PENDING") {
                            Button(
                                onClick = { referralTarget = ref },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)
                            ) {
                                Text(strings.verifyCommission)
                            }
                        } else {
                            StatusBadge(ref.status)
                        }
                    }
                }
            }
        }
    }

    messageTargetUser?.let { target ->
        var msgTitle by remember(target.userId) { mutableStateOf("") }
        var msgBody by remember(target.userId) { mutableStateOf("") }
        var isSending by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSending) messageTargetUser = null },
            title = { Text("${strings.sendMessageDialogTitle} • ${target.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${target.phone} • ${target.email}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    OutlinedTextField(
                        value = msgTitle,
                        onValueChange = { msgTitle = it.take(150) },
                        label = { Text(strings.messageTitleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_msg_title_input")
                    )
                    OutlinedTextField(
                        value = msgBody,
                        onValueChange = { msgBody = it.take(1000) },
                        label = { Text(strings.messageBodyLabel) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("admin_msg_body_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSending && msgTitle.isNotBlank() && msgBody.isNotBlank(),
                    onClick = {
                        isSending = true
                        onSendMessageToUser(target, msgTitle, msgBody) { res ->
                            isSending = false
                            if (res.isSuccess) {
                                messageTargetUser = null
                                topFeedback(strings.messageSentSuccess, true)
                            } else {
                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MenuBlue, contentColor = Color.White),
                    modifier = Modifier.testTag("admin_send_msg_confirm")
                ) { Text(strings.sendUserMessageBtn) }
            },
            dismissButton = {
                TextButton(enabled = !isSending, onClick = { messageTargetUser = null }) { Text(strings.cancel) }
            }
        )
    }

    if (showBroadcastMessageDialog) {
        var msgTitle by remember { mutableStateOf("") }
        var msgBody by remember { mutableStateOf("") }
        var isSending by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSending) showBroadcastMessageDialog = false },
            title = { Text("${strings.sendAllUsersMessageBtn} (${users.size})", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = msgTitle,
                        onValueChange = { msgTitle = it.take(150) },
                        label = { Text(strings.messageTitleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_broadcast_title_input")
                    )
                    OutlinedTextField(
                        value = msgBody,
                        onValueChange = { msgBody = it.take(1000) },
                        label = { Text(strings.messageBodyLabel) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("admin_broadcast_body_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSending && msgTitle.isNotBlank() && msgBody.isNotBlank(),
                    onClick = {
                        isSending = true
                        onSendMessageToAllUsers(users, msgTitle, msgBody) { res ->
                            isSending = false
                            if (res.isSuccess) {
                                showBroadcastMessageDialog = false
                                val count = res.getOrDefault(users.size)
                                topFeedback("${strings.messageSentSuccess} ($count)", true)
                            } else {
                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MenuBlue, contentColor = Color.White),
                    modifier = Modifier.testTag("admin_send_broadcast_confirm")
                ) { Text(strings.sendUserMessageBtn) }
            },
            dismissButton = {
                TextButton(enabled = !isSending, onClick = { showBroadcastMessageDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    deleteTargetUser?.let { target ->
        AlertDialog(
            onDismissRequest = { if (deletingUserId == null) deleteTargetUser = null },
            title = { Text("ইউজার ডিলিট করবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text("\"${target.name.ifBlank { "User" }}\" (${target.email.ifBlank { target.phone.ifBlank { target.userId } }}) অ্যাকাউন্টটি অ্যাডমিন প্যানেলের তালিকা ও ডাটাবেস থেকে স্থায়ীভাবে মুছে ফেলা হবে।")
            },
            confirmButton = {
                TextButton(
                    enabled = deletingUserId == null,
                    onClick = {
                        deletingUserId = target.userId
                        onDeleteUser(target) { res ->
                            deletingUserId = null
                            deleteTargetUser = null
                            if (res.isSuccess) {
                                topFeedback("ইউজার সফলভাবে ডিলিট হয়েছে!", true)
                            } else {
                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                            }
                        }
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("ডিলিট করুন", color = CrimsonError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = deletingUserId == null,
                    onClick = { deleteTargetUser = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }

    referralTarget?.let { ref ->
        var amountStr by remember { mutableStateOf("50") }
        AlertDialog(
            onDismissRequest = { referralTarget = null },
            title = { Text(strings.verifyCommission) },
            text = {
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("Commission Amount (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            onVerifyReferral(ref, amt) { res ->
                                referralTarget = null
                                val msg = if (res.isSuccess) "Commission credited!" else res.exceptionOrNull()?.localizedMessage ?: "Failed"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { referralTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    balanceTargetUser?.let { target ->
        AdminBalanceAdjustDialog(
            user = target,
            onDismiss = { balanceTargetUser = null },
            onConfirm = { isCredit, amount, note, cb ->
                onAdjustUserBalance(target, isCredit, amount, note, cb)
            }
        )
    }
}

@Composable
fun AdminPackagesScreen(
    packages: List<EarningPackage>,
    microJobs: List<MicroJob> = emptyList(),
    microJobSubmissions: List<MicroJobSubmission> = emptyList(),
    initialSubTab: Int = 0,
    subTabNavTick: Int = 0,
    onSeedDefaults: ((Result<Unit>) -> Unit) -> Unit,
    onSavePackage: (EarningPackage, Boolean, (Result<Unit>) -> Unit) -> Unit,
    onSaveMicroJob: (MicroJob, Boolean, (Result<Unit>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(Unit)) },
    onDeleteMicroJob: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) },
    onSeedStarterMicroJobs: ((Result<Unit>) -> Unit) -> Unit = { cb -> cb(Result.success(Unit)) },
    onReviewMicroJobCampaign: (MicroJob, Boolean, String, (Result<Unit>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(Unit)) },
    onReviewMicroJobSubmission: (MicroJobSubmission, Boolean, String, (Result<Unit>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(Unit)) }
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    var selectedSubTab by remember(subTabNavTick, initialSubTab) { mutableIntStateOf(initialSubTab) }
    var editingPkg by remember { mutableStateOf<EarningPackage?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    val pendingMyJobsCount = remember(microJobs, microJobSubmissions) {
        microJobSubmissions.count { it.status == "PENDING" } +
            microJobs.count { it.creatorRole == "USER" && it.status == "PENDING" }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 860.dp)
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
        ) {
            SegmentedButton(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                modifier = Modifier.testTag("admin_subtab_packages")
            ) {
                Text("${strings.adminPackages} (${packages.size})", maxLines = 1)
            }
            SegmentedButton(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                modifier = Modifier.testTag("admin_subtab_my_jobs")
            ) {
                Text(
                    text = if (pendingMyJobsCount > 0) {
                        "${strings.myJobs.adminMyJobsTabTitle} ($pendingMyJobsCount)"
                    } else {
                        "${strings.myJobs.adminMyJobsTabTitle} (${microJobs.size})"
                    },
                    maxLines = 1
                )
            }
        }

        if (selectedSubTab == 1) {
            AdminMyJobsManagerTab(
                microJobs = microJobs,
                submissions = microJobSubmissions,
                onSaveJob = onSaveMicroJob,
                onDeleteJob = onDeleteMicroJob,
                onSeedStarterJobs = onSeedStarterMicroJobs,
                onReviewCampaign = onReviewMicroJobCampaign,
                onReviewSubmission = onReviewMicroJobSubmission
            )
        } else {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
            ) {
                Button(
                    onClick = {
                        isCreatingNew = true
                        editingPkg = EarningPackage(sortOrder = (packages.size + 1).toLong())
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = androidx.compose.ui.graphics.Color.White),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.createPackage)
                }
                if (packages.size < 10) {
                    OutlinedButton(
                        onClick = {
                            onSeedDefaults { res ->
                                val msg = if (res.isSuccess) "10 official packages published!" else res.exceptionOrNull()?.localizedMessage ?: "Failed"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = androidx.compose.ui.graphics.Color.White, contentColor = RoyalPurple),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(strings.seedDefaultPackages)
                    }
                }
            }
        }

        items(packages, key = { it.id }) { pkg ->
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${pkg.nameEn} / ${pkg.nameBn}", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("${formatBdt(pkg.price)} • ${pkg.durationDays}d • Collect ${formatBdt(com.example.data.model.resolvedDailyCollectAmount(pkg.price, pkg.dailyCollectAmount))}/day", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = pkg.active,
                            onCheckedChange = { checked ->
                                onSavePackage(pkg.copy(active = checked), false) { }
                            }
                        )
                        IconButton(onClick = {
                            isCreatingNew = false
                            editingPkg = pkg
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Package", tint = VioletGlow)
                        }
                    }
                }
            }
        }
    }
        }
    }

    editingPkg?.let { pkg ->
        var nameBn by remember(pkg) { mutableStateOf(pkg.nameBn) }
        var nameEn by remember(pkg) { mutableStateOf(pkg.nameEn) }
        var descBn by remember(pkg) { mutableStateOf(pkg.descriptionBn) }
        var descEn by remember(pkg) { mutableStateOf(pkg.descriptionEn) }
        var workBn by remember(pkg) { mutableStateOf(pkg.workDetailsBn) }
        var workEn by remember(pkg) { mutableStateOf(pkg.workDetailsEn) }
        var priceStr by remember(pkg) { mutableStateOf(if (pkg.price > 0) pkg.price.toString() else "500") }
        var daysStr by remember(pkg) { mutableStateOf(pkg.durationDays.toString()) }
        var rewardStr by remember(pkg) { mutableStateOf(pkg.rewardPerTask.toString()) }
        var dailyCollectStr by remember(pkg) {
            mutableStateOf(
                com.example.data.model.resolvedDailyCollectAmount(pkg.price, pkg.dailyCollectAmount).toString()
            )
        }

        AlertDialog(
            onDismissRequest = { editingPkg = null },
            title = { Text(if (isCreatingNew) strings.createPackage else "Edit Package") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Name (EN)") }, singleLine = true)
                    OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text("Name (BN)") }, singleLine = true)
                    OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Description (EN)") })
                    OutlinedTextField(value = descBn, onValueChange = { descBn = it }, label = { Text("Description (BN)") })
                    OutlinedTextField(value = workEn, onValueChange = { workEn = it }, label = { Text("Work Details (EN)") })
                    OutlinedTextField(value = workBn, onValueChange = { workBn = it }, label = { Text("Work Details (BN)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = priceStr, onValueChange = { priceStr = it.filter { c -> c.isDigit() } }, label = { Text("Price") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = daysStr, onValueChange = { daysStr = it.filter { c -> c.isDigit() } }, label = { Text("Days") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = dailyCollectStr, onValueChange = { dailyCollectStr = it.filter { c -> c.isDigit() } }, label = { Text("Daily Collect") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = rewardStr, onValueChange = { rewardStr = it.filter { c -> c.isDigit() } }, label = { Text("Task Reward") }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedPrice = priceStr.toLongOrNull() ?: 500L
                        val updated = pkg.copy(
                            nameBn = nameBn.ifBlank { nameEn },
                            nameEn = nameEn.ifBlank { nameBn },
                            descriptionBn = descBn.ifBlank { descEn },
                            descriptionEn = descEn.ifBlank { descBn },
                            workDetailsBn = workBn.ifBlank { workEn },
                            workDetailsEn = workEn.ifBlank { workBn },
                            price = parsedPrice,
                            durationDays = daysStr.toLongOrNull() ?: 30L,
                            rewardPerTask = rewardStr.toLongOrNull() ?: 15L,
                            dailyCollectAmount = dailyCollectStr.toLongOrNull()
                                ?: com.example.data.model.resolvedDailyCollectAmount(parsedPrice, 0L)
                        )
                        onSavePackage(updated, isCreatingNew) { res ->
                            editingPkg = null
                            val msg = if (res.isSuccess) "Package saved" else res.exceptionOrNull()?.localizedMessage ?: "Failed"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = Color.White)
                ) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(onClick = { editingPkg = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
fun AdminSettingsAndNoticesScreen(
    appConfig: AppConfig,
    notices: List<NoticeItem>,
    ads: List<SponsoredAd> = emptyList(),
    banners: List<HomeBanner> = emptyList(),
    initialSubTab: Int = 0,
    subTabNavTick: Int = 0,
    onUpdateConfig: (AppConfig, (Result<Unit>) -> Unit) -> Unit,
    onPublishNotice: (String, String, String, String, (Result<Unit>) -> Unit) -> Unit,
    onToggleNotice: (NoticeItem, (Result<Unit>) -> Unit) -> Unit,
    onDeleteNotice: (String, (Result<Unit>) -> Unit) -> Unit,
    onSaveAd: (SponsoredAd, Boolean, (Result<Unit>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(Unit)) },
    onDeleteAd: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) },
    onSeedStarterAds: ((Result<Unit>) -> Unit) -> Unit = { cb -> cb(Result.success(Unit)) },
    onSaveBanner: (HomeBanner, Boolean, (Result<Unit>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(Unit)) },
    onDeleteBanner: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) }
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current

    var selectedSubTab by remember(subTabNavTick, initialSubTab) { mutableIntStateOf(initialSubTab) }

    var bkashNum by remember(appConfig.bkashNumber) { mutableStateOf(appConfig.bkashNumber) }
    var nagadNum by remember(appConfig.nagadNumber) { mutableStateOf(appConfig.nagadNumber) }
    var minDep by remember(appConfig.minDeposit) { mutableStateOf(appConfig.minDeposit.toString()) }
    var minWd by remember(appConfig.minWithdraw) { mutableStateOf(appConfig.minWithdraw.toString()) }
    var webHeroBadge by remember(appConfig.webHeroBadge) { mutableStateOf(appConfig.webHeroBadge) }
    var webHeroTitle by remember(appConfig.webHeroTitle) { mutableStateOf(appConfig.webHeroTitle) }
    var webHeroSubtitle by remember(appConfig.webHeroSubtitle) { mutableStateOf(appConfig.webHeroSubtitle) }
    var webTickerMessage by remember(appConfig.webTickerMessage) { mutableStateOf(appConfig.webTickerMessage) }
    var referNoticeMessage by remember(appConfig.referNoticeMessage) { mutableStateOf(appConfig.referNoticeMessage) }
    var gmailNoticeMessage by remember(appConfig.gmailNoticeMessage) { mutableStateOf(appConfig.gmailNoticeMessage) }
    var gmailRewardStr by remember(appConfig.gmailReward) { mutableStateOf(appConfig.gmailReward.toString()) }
    var gmailReportTime by remember(appConfig.gmailReportTime) { mutableStateOf(appConfig.gmailReportTime) }
    var gmailInstruction by remember(appConfig.gmailInstruction) { mutableStateOf(appConfig.gmailInstruction) }
    var webVersion by remember(appConfig.webVersion) { mutableStateOf(appConfig.webVersion) }
    var popupTitle by remember(appConfig.popupTitle) { mutableStateOf(appConfig.popupTitle) }
    var popupMessage by remember(appConfig.popupMessage) { mutableStateOf(appConfig.popupMessage) }
    var telegramUrl by remember(appConfig.telegramUrl) { mutableStateOf(appConfig.telegramUrl) }
    var whatsappUrl by remember(appConfig.whatsappUrl) { mutableStateOf(appConfig.whatsappUrl) }
    var youtubeUrl by remember(appConfig.youtubeUrl) { mutableStateOf(appConfig.youtubeUrl) }
    var helplineNumber by remember(appConfig.helplineNumber) { mutableStateOf(appConfig.helplineNumber) }
    var referralBaseUrl by remember(appConfig.referralBaseUrl) { mutableStateOf(appConfig.referralBaseUrl) }
    var websiteUrl by remember(appConfig.websiteUrl) { mutableStateOf(appConfig.websiteUrl) }
    var appDownloadUrl by remember(appConfig.appDownloadUrl) { mutableStateOf(appConfig.appDownloadUrl) }
    var maintenanceMode by remember(appConfig.maintenanceMode) { mutableStateOf(appConfig.maintenanceMode) }
    var maintenanceMessage by remember(appConfig.maintenanceMessage) { mutableStateOf(appConfig.maintenanceMessage) }
    var enableMyJobs by remember(appConfig.enableMyJobs) { mutableStateOf(appConfig.enableMyJobs) }
    var enableWatchAds by remember(appConfig.enableWatchAds) { mutableStateOf(appConfig.enableWatchAds) }
    var enableCaptcha by remember(appConfig.enableCaptcha) { mutableStateOf(appConfig.enableCaptcha) }
    var enablePackages by remember(appConfig.enablePackages) { mutableStateOf(appConfig.enablePackages) }
    var enableGmailSell by remember(appConfig.enableGmailSell) { mutableStateOf(appConfig.enableGmailSell) }
    var enableSpin by remember(appConfig.enableSpin) { mutableStateOf(appConfig.enableSpin) }
    var enableTeam by remember(appConfig.enableTeam) { mutableStateOf(appConfig.enableTeam) }
    var enableDailyMonthly by remember(appConfig.enableDailyMonthly) { mutableStateOf(appConfig.enableDailyMonthly) }
    var enableJobPost by remember(appConfig.enableJobPost) { mutableStateOf(appConfig.enableJobPost) }
    var enableRecharge by remember(appConfig.enableRecharge) { mutableStateOf(appConfig.enableRecharge) }
    var enableWithdraw by remember(appConfig.enableWithdraw) { mutableStateOf(appConfig.enableWithdraw) }
    var enableDeposit by remember(appConfig.enableDeposit) { mutableStateOf(appConfig.enableDeposit) }
    var enableRefer by remember(appConfig.enableRefer) { mutableStateOf(appConfig.enableRefer) }
    var enableDailyGift by remember(appConfig.enableDailyGift) { mutableStateOf(appConfig.enableDailyGift) }
    var gmailDailyLimitStr by remember(appConfig.gmailDailyLimit) { mutableStateOf(appConfig.gmailDailyLimit.toString()) }
    var themePrimaryColor by remember(appConfig.themePrimaryColor) { mutableStateOf(appConfig.themePrimaryColor.ifBlank { "#EC0F65" }) }

    var titleBn by remember { mutableStateOf("") }
    var titleEn by remember { mutableStateOf("") }
    var msgBn by remember { mutableStateOf("") }
    var msgEn by remember { mutableStateOf("") }

    var adTitle by remember { mutableStateOf("") }
    var adDesc by remember { mutableStateOf("") }
    var adRewardStr by remember { mutableStateOf("200") }
    var adDurationStr by remember { mutableStateOf("10") }
    var adTargetViewsStr by remember { mutableStateOf("200") }
    var adLinkStr by remember { mutableStateOf("") }
    var isPublishingAd by remember { mutableStateOf(false) }
    var editingAd by remember { mutableStateOf<SponsoredAd?>(null) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 860.dp)
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
        ) {
            SegmentedButton(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 3),
                modifier = Modifier.testTag("admin_subtab_settings")
            ) {
                Text(strings.adminSettingsNoticesTabTitle, maxLines = 1)
            }
            SegmentedButton(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 3),
                modifier = Modifier.testTag("admin_subtab_ads")
            ) {
                Text("${strings.adminAdsTabTitle} (${ads.size})", maxLines = 1)
            }
            SegmentedButton(
                selected = selectedSubTab == 2,
                onClick = { selectedSubTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(2, 3),
                modifier = Modifier.testTag("admin_subtab_thumbnails")
            ) {
                Text("${strings.adminThumbnailsTabTitle} (${banners.size})", maxLines = 1)
            }
        }

        if (selectedSubTab == 2) {
            AdminThumbnailsManagerTab(
                banners = banners,
                onSaveBanner = onSaveBanner,
                onDeleteBanner = onDeleteBanner
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                if (selectedSubTab == 0) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                    Text(strings.updatePaymentSettings, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(value = bkashNum, onValueChange = { bkashNum = it }, label = { Text("bKash Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = nagadNum, onValueChange = { nagadNum = it }, label = { Text("Nagad Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = minDep, onValueChange = { minDep = it.filter { c -> c.isDigit() } }, label = { Text("Min Deposit") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minWd, onValueChange = { minWd = it.filter { c -> c.isDigit() } }, label = { Text("Min Withdraw") }, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onUpdateConfig(
                                appConfig.copy(
                                    bkashNumber = bkashNum,
                                    nagadNumber = nagadNum,
                                    minDeposit = minDep.toLongOrNull() ?: 500L,
                                    minWithdraw = minWd.toLongOrNull() ?: 100L,
                                    webHeroBadge = webHeroBadge,
                                    webHeroTitle = webHeroTitle,
                                    webHeroSubtitle = webHeroSubtitle,
                                    webTickerMessage = webTickerMessage,
                                    referNoticeMessage = referNoticeMessage,
                                    gmailNoticeMessage = gmailNoticeMessage,
                                    gmailReward = gmailRewardStr.toLongOrNull() ?: 15L,
                                    gmailReportTime = gmailReportTime.ifBlank { "20-24 ঘন্টা" },
                                    gmailInstruction = gmailInstruction,
                                    webVersion = webVersion,
                                    popupTitle = popupTitle,
                                    popupMessage = popupMessage,
                                    telegramUrl = telegramUrl,
                                    whatsappUrl = whatsappUrl,
                                    youtubeUrl = youtubeUrl,
                                    helplineNumber = helplineNumber,
                                    referralBaseUrl = referralBaseUrl.trim().trimEnd('/'),
                                    websiteUrl = websiteUrl.trim(),
                                    appDownloadUrl = appDownloadUrl.trim(),
                                    maintenanceMode = maintenanceMode,
                                    maintenanceMessage = maintenanceMessage,
                                    enableMyJobs = enableMyJobs,
                                    enableWatchAds = enableWatchAds,
                                    enableCaptcha = enableCaptcha,
                                    enablePackages = enablePackages,
                                    enableGmailSell = enableGmailSell,
                                    enableSpin = enableSpin,
                                    enableTeam = enableTeam,
                                    enableDailyMonthly = enableDailyMonthly,
                                    enableJobPost = enableJobPost,
                                    enableRecharge = enableRecharge,
                                    enableWithdraw = enableWithdraw,
                                    enableDeposit = enableDeposit,
                                    enableRefer = enableRefer,
                                    enableDailyGift = enableDailyGift,
                                    gmailDailyLimit = gmailDailyLimitStr.toLongOrNull()?.coerceIn(1L, 100000L) ?: 1000L,
                                    themePrimaryColor = themePrimaryColor.trim().ifBlank { "#EC0F65" }
                                )
                            ) { res ->
                                val msg = if (res.isSuccess) "Settings updated" else res.exceptionOrNull()?.localizedMessage ?: "Failed"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(strings.saveChanges)
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                    Text("🌐 ওয়েবসাইট লাইভ আপডেট", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("এখান থেকে পরিবর্তন সেভ করলে আপনার ওয়েবসাইটে সাথে সাথে আপডেট হয়ে যাবে।", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(value = webHeroBadge, onValueChange = { webHeroBadge = it }, label = { Text("Hero Badge (উপরের ব্যাজ)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = webHeroTitle, onValueChange = { webHeroTitle = it }, label = { Text("Hero Title (প্রধান শিরোনাম)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = webHeroSubtitle, onValueChange = { webHeroSubtitle = it }, label = { Text("Hero Subtitle (বর্ণনা)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = webTickerMessage, onValueChange = { webTickerMessage = it }, label = { Text("১. হোম লাইভ নোটিশ (খালি থাকলে বন্ধ)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = referNoticeMessage, onValueChange = { referNoticeMessage = it }, label = { Text("২. রেফার লাইভ নোটিশ (খালি থাকলে বন্ধ)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = gmailNoticeMessage, onValueChange = { gmailNoticeMessage = it }, label = { Text("৩. জিমেইল সেল লাইভ নোটিশ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = gmailRewardStr, onValueChange = { gmailRewardStr = it.filter { c -> c.isDigit() } }, label = { Text("প্রতি জিমেইল (৳)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = gmailReportTime, onValueChange = { gmailReportTime = it }, label = { Text("রিপোর্ট টাইম") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = gmailInstruction, onValueChange = { gmailInstruction = it }, label = { Text("জিমেইল লগআউট নির্দেশনা") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(value = webVersion, onValueChange = { webVersion = it }, label = { Text("ভার্সন (v1.0.0)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = helplineNumber, onValueChange = { helplineNumber = it }, label = { Text("imo হেল্প নম্বর") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = telegramUrl, onValueChange = { telegramUrl = it }, label = { Text("টেলিগ্রাম লিংক") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = whatsappUrl, onValueChange = { whatsappUrl = it }, label = { Text("হোয়াটসঅ্যাপ লিংক") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = youtubeUrl, onValueChange = { youtubeUrl = it }, label = { Text("ইউটিউব লিংক") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("🔗 রেফারেল, ওয়েবসাইট ও APK লিংক কন্ট্রোল", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = referralBaseUrl,
                        onValueChange = { referralBaseUrl = it },
                        label = { Text("রেফারেল লিংক (বেস URL — শেষে /?ref=কোড অটো বসবে)") },
                        placeholder = { Text("https://nicexmoney.nicex.workers.dev") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_referral_base_url_input")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val refPreview = DefaultCatalog.buildReferralInviteUrl("TAMIM12345", referralBaseUrl)
                    Text(
                        text = "প্রিভিউ: $refPreview",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF047857),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = websiteUrl,
                        onValueChange = { websiteUrl = it },
                        label = { Text("ওয়েবসাইট লিংক (Website URL)") },
                        placeholder = { Text("https://nicexmoney.nicex.workers.dev") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_website_url_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = appDownloadUrl,
                        onValueChange = { appDownloadUrl = it },
                        label = { Text("Android অ্যাপ ডাউনলোড লিংক (APK URL)") },
                        placeholder = { Text("https://github.com/.../app-debug.apk") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_apk_download_url_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = popupTitle, onValueChange = { popupTitle = it }, label = { Text("টেলিগ্রাম পপআপ শিরোনাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = popupMessage, onValueChange = { popupMessage = it }, label = { Text("টেলিগ্রাম পপআপ মেসেজ") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("মেইনটেন্যান্স মোড (আপডেট স্ক্রিন)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                    }
                    if (maintenanceMode) {
                        OutlinedTextField(value = maintenanceMessage, onValueChange = { maintenanceMessage = it }, label = { Text("মেইনটেন্যান্স মেসেজ") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("মাই জবস চালু রাখুন", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableMyJobs, onCheckedChange = { enableMyJobs = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("অ্যাড দেখা চালু রাখুন", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableWatchAds, onCheckedChange = { enableWatchAds = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("ক্যাপচা টাইপিং চালু রাখুন", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableCaptcha, onCheckedChange = { enableCaptcha = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("প্যাকেজ সমূহ চালু রাখুন", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enablePackages, onCheckedChange = { enablePackages = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("জিমেইল সেল চালু রাখুন", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableGmailSell, onCheckedChange = { enableGmailSell = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("স্ক্র্যাচ কার্ড / গিফট চালু রাখুন", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableDailyGift, onCheckedChange = { enableDailyGift = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("টিম সিস্টেম চালু রাখুন", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableTeam, onCheckedChange = { enableTeam = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("ডেইলি ও মান্থলি লিডারবোর্ড", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableDailyMonthly, onCheckedChange = { enableDailyMonthly = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("জব পোস্ট চালু রাখুন", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableJobPost, onCheckedChange = { enableJobPost = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("মোবাইল রিচার্জ চালু রাখুন", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableRecharge, onCheckedChange = { enableRecharge = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("উত্তোলন (Withdraw) চালু", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableWithdraw, onCheckedChange = { enableWithdraw = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("ডিপোজিট (Deposit) চালু", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableDeposit, onCheckedChange = { enableDeposit = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("রেফার অপশন চালু রাখুন", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableRefer, onCheckedChange = { enableRefer = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("স্পিন হুইল চালু রাখুন", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(checked = enableSpin, onCheckedChange = { enableSpin = it })
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = gmailDailyLimitStr,
                        onValueChange = { gmailDailyLimitStr = it.filter { c -> c.isDigit() } },
                        label = { Text("জিমেইল দৈনিক লিমিট") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("🎨 লাইভ থিম কালার (অ্যাপ + ওয়েবসাইট)", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("#EC0F65", "#7C3AED", "#0EA5E9", "#059669", "#EA580C").forEach { hex ->
                            val swatchColor = Color(android.graphics.Color.parseColor(hex))
                            val selected = themePrimaryColor.equals(hex, ignoreCase = true)
                            Surface(
                                onClick = { themePrimaryColor = hex },
                                shape = CircleShape,
                                color = swatchColor,
                                border = BorderStroke(if (selected) 3.dp else 1.dp, if (selected) TextPrimary else Color.White),
                                shadowElevation = if (selected) 6.dp else 2.dp,
                                modifier = Modifier.size(48.dp)
                            ) {}
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = themePrimaryColor,
                        onValueChange = { themePrimaryColor = it.take(7) },
                        label = { Text("Theme Hex (#EC0F65)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onUpdateConfig(
                                appConfig.copy(
                                    bkashNumber = bkashNum,
                                    nagadNumber = nagadNum,
                                    minDeposit = minDep.toLongOrNull() ?: 500L,
                                    minWithdraw = minWd.toLongOrNull() ?: 100L,
                                    webHeroBadge = webHeroBadge,
                                    webHeroTitle = webHeroTitle,
                                    webHeroSubtitle = webHeroSubtitle,
                                    webTickerMessage = webTickerMessage,
                                    referNoticeMessage = referNoticeMessage,
                                    gmailNoticeMessage = gmailNoticeMessage,
                                    gmailReward = gmailRewardStr.toLongOrNull() ?: 15L,
                                    gmailReportTime = gmailReportTime.ifBlank { "20-24 ঘন্টা" },
                                    gmailInstruction = gmailInstruction,
                                    webVersion = webVersion,
                                    popupTitle = popupTitle,
                                    popupMessage = popupMessage,
                                    telegramUrl = telegramUrl,
                                    whatsappUrl = whatsappUrl,
                                    youtubeUrl = youtubeUrl,
                                    helplineNumber = helplineNumber,
                                    referralBaseUrl = referralBaseUrl.trim().trimEnd('/'),
                                    websiteUrl = websiteUrl.trim(),
                                    appDownloadUrl = appDownloadUrl.trim(),
                                    maintenanceMode = maintenanceMode,
                                    maintenanceMessage = maintenanceMessage,
                                    enableMyJobs = enableMyJobs,
                                    enableWatchAds = enableWatchAds,
                                    enableCaptcha = enableCaptcha,
                                    enablePackages = enablePackages,
                                    enableGmailSell = enableGmailSell,
                                    enableSpin = enableSpin,
                                    enableTeam = enableTeam,
                                    enableDailyMonthly = enableDailyMonthly,
                                    enableJobPost = enableJobPost,
                                    enableRecharge = enableRecharge,
                                    enableWithdraw = enableWithdraw,
                                    enableDeposit = enableDeposit,
                                    enableRefer = enableRefer,
                                    enableDailyGift = enableDailyGift,
                                    gmailDailyLimit = gmailDailyLimitStr.toLongOrNull()?.coerceIn(1L, 100000L) ?: 1000L,
                                    themePrimaryColor = themePrimaryColor.trim().ifBlank { "#EC0F65" }
                                )
                            ) { res ->
                                val msg = if (res.isSuccess) "ওয়েবসাইট লাইভ আপডেট প্রকাশ হয়েছে!" else res.exceptionOrNull()?.localizedMessage ?: "Failed"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_publish_web_update_btn")
                    ) {
                        Text("🚀 ওয়েবসাইটে লাইভ আপডেট প্রকাশ করুন")
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                    Text(strings.createNotice, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (EN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text("Title (BN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = msgEn, onValueChange = { msgEn = it }, label = { Text("Message (EN)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = msgBn, onValueChange = { msgBn = it }, label = { Text("Message (BN)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (titleEn.isNotBlank() && msgEn.isNotBlank()) {
                                onPublishNotice(titleBn.ifBlank { titleEn }, titleEn, msgBn.ifBlank { msgEn }, msgEn) { res ->
                                    if (res.isSuccess) {
                                        titleBn = ""; titleEn = ""; msgBn = ""; msgEn = ""
                                        Toast.makeText(context, "Notice published!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(strings.publishNotice)
                    }
                }
            }

            items(notices, key = { it.id }) { notice ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(notice.titleEn, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(notice.messageEn, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = notice.active, onCheckedChange = { onToggleNotice(notice) { } })
                            IconButton(onClick = { onDeleteNotice(notice.id) { } }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Notice", tint = CrimsonError)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.OndemandVideo, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.adminCreateAdTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = adTitle,
                        onValueChange = { adTitle = it.take(120) },
                        label = { Text(strings.adminAdTitleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_ad_title_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = adDesc,
                        onValueChange = { adDesc = it.take(400) },
                        label = { Text(strings.adminAdDescLabel) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("admin_ad_desc_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = adRewardStr,
                            onValueChange = { adRewardStr = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text(strings.adminAdRewardLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_ad_reward_input")
                        )
                        OutlinedTextField(
                            value = adDurationStr,
                            onValueChange = { adDurationStr = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text(strings.adminAdDurationLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_ad_duration_input")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = adTargetViewsStr,
                            onValueChange = { adTargetViewsStr = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text(strings.watchAds.postAdTargetViewsLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_ad_target_views_input")
                        )
                        OutlinedTextField(
                            value = adLinkStr,
                            onValueChange = { adLinkStr = it.take(500) },
                            label = { Text(strings.adminAdLinkLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f).testTag("admin_ad_link_input")
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        enabled = !isPublishingAd && adTitle.isNotBlank() && adDesc.isNotBlank(),
                        onClick = {
                            isPublishingAd = true
                            val nextOrder = (ads.maxOfOrNull { it.sortOrder } ?: 0L) + 1L
                            val safeTarget = (adTargetViewsStr.toLongOrNull() ?: 200L).coerceIn(1L, 100_000L)
                            val newAd = SponsoredAd(
                                title = adTitle.trim(),
                                description = adDesc.trim(),
                                rewardCoins = (((adRewardStr.toLongOrNull() ?: 200L).coerceIn(10L, 2000L) / 10L) * 10L).coerceIn(10L, 2000L),
                                durationSeconds = (adDurationStr.toLongOrNull() ?: 10L).coerceIn(5L, 60L),
                                actionUrl = adLinkStr.trim().takeIf { it.isNotEmpty() },
                                targetViews = safeTarget,
                                completedViews = 0L,
                                status = "ACTIVE",
                                creatorRole = "ADMIN",
                                sortOrder = nextOrder,
                                active = true
                            )
                            onSaveAd(newAd, true) { res ->
                                isPublishingAd = false
                                if (res.isSuccess) {
                                    adTitle = ""
                                    adDesc = ""
                                    adRewardStr = "200"
                                    adDurationStr = "10"
                                    adTargetViewsStr = "200"
                                    adLinkStr = ""
                                    topFeedback(strings.adminAdPublishedToast, true)
                                } else {
                                    topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_publish_ad_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.adminPublishAdBtn, fontWeight = FontWeight.Bold)
                    }

                    if (ads.size < 5) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            enabled = !isPublishingAd,
                            onClick = {
                                isPublishingAd = true
                                onSeedStarterAds { res ->
                                    isPublishingAd = false
                                    if (res.isSuccess) {
                                        topFeedback(strings.adminAdPublishedToast, true)
                                    } else {
                                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                    }
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalPurple),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_seed_ads_btn")
                        ) {
                            Text(strings.adminSeedAdsBtn, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "${strings.watchAdsListTitle} (${ads.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                )
            }

            if (ads.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                        Text(
                            text = if (strings.language == AppLanguage.BN) {
                                "এখনো কোনো অ্যাড পাবলিশ করা হয়নি। উপরের ফর্ম দিয়ে নতুন অ্যাড দিন অথবা ডিফল্ট ৫টি অ্যাড যুক্ত করুন।"
                            } else {
                                "No ads published yet. Use the form above or add the 5 starter ads."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            items(ads, key = { "adm_ad_${it.id}" }) { ad ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (ad.active) EmeraldSuccess.copy(alpha = 0.14f) else CrimsonError.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "#${ad.sortOrder}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (ad.active) EmeraldSuccess else CrimsonError,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = ad.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(ad.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "+৳${formatCoinsAsBdt(ad.rewardCoins)} • ${ad.durationSeconds}s" +
                                    if (!ad.actionUrl.isNullOrBlank()) " • ${ad.actionUrl}" else "",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = CyanAccent
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${ad.safeCompletedViews}/${ad.safeTargetViews} views • ${ad.creatorRole}" +
                                    (ad.creatorName.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: "") +
                                    " • ${ad.status}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ad.isCompletedCampaign) EmeraldSuccess else TextSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = ad.active,
                                onCheckedChange = { checked ->
                                    onSaveAd(ad.copy(active = checked), false) { res ->
                                        if (res.isFailure) {
                                            topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("admin_toggle_ad_${ad.id}")
                            )
                            IconButton(onClick = { editingAd = ad }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Ad", tint = VioletGlow)
                            }
                            IconButton(
                                onClick = {
                                    onDeleteAd(ad.id) { res ->
                                        if (res.isSuccess) {
                                            topFeedback(strings.statusCompleted, true)
                                        } else {
                                            topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("admin_delete_ad_${ad.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Ad", tint = CrimsonError)
                            }
                        }
                    }
                }
            }
        }
            }
        }
    }

    editingAd?.let { ad ->
        var editTitle by remember(ad) { mutableStateOf(ad.title) }
        var editDesc by remember(ad) { mutableStateOf(ad.description) }
        var editReward by remember(ad) { mutableStateOf(ad.rewardCoins.toString()) }
        var editDuration by remember(ad) { mutableStateOf(ad.durationSeconds.toString()) }
        var editTargetViews by remember(ad) { mutableStateOf(ad.safeTargetViews.toString()) }
        var editOrder by remember(ad) { mutableStateOf(ad.sortOrder.toString()) }
        var editLink by remember(ad) { mutableStateOf(ad.actionUrl.orEmpty()) }
        var isSavingEdit by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSavingEdit) editingAd = null },
            title = { Text(strings.adminAdsTabTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it.take(120) },
                        label = { Text(strings.adminAdTitleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDesc,
                        onValueChange = { editDesc = it.take(400) },
                        label = { Text(strings.adminAdDescLabel) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editReward,
                            onValueChange = { editReward = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text(strings.adminAdRewardLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editDuration,
                            onValueChange = { editDuration = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text(strings.adminAdDurationLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editTargetViews,
                            onValueChange = { editTargetViews = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text(strings.watchAds.postAdTargetViewsLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editOrder,
                            onValueChange = { editOrder = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text("#") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedTextField(
                        value = editLink,
                        onValueChange = { editLink = it.take(500) },
                        label = { Text(strings.adminAdLinkLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSavingEdit && editTitle.isNotBlank() && editDesc.isNotBlank(),
                    onClick = {
                        isSavingEdit = true
                        val safeTarget = (editTargetViews.toLongOrNull() ?: ad.safeTargetViews).coerceIn(1L, 100_000L)
                        val updated = ad.copy(
                            title = editTitle.trim(),
                            description = editDesc.trim(),
                            rewardCoins = (((editReward.toLongOrNull() ?: ad.rewardCoins).coerceIn(10L, 2000L) / 10L) * 10L).coerceIn(10L, 2000L),
                            durationSeconds = (editDuration.toLongOrNull() ?: ad.durationSeconds).coerceIn(5L, 60L),
                            targetViews = safeTarget,
                            sortOrder = (editOrder.toLongOrNull() ?: ad.sortOrder).coerceIn(0L, 10000L),
                            actionUrl = editLink.trim().takeIf { it.isNotEmpty() }
                        )
                        onSaveAd(updated, false) { res ->
                            isSavingEdit = false
                            if (res.isSuccess) {
                                editingAd = null
                                topFeedback(strings.statusCompleted, true)
                            } else {
                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = Color.White)
                ) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(enabled = !isSavingEdit, onClick = { editingAd = null }) { Text(strings.cancel) }
            }
        )
    }
}
