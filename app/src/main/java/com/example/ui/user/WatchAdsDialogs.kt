package com.example.ui.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdWatchClaim
import com.example.data.model.SponsoredAd
import com.example.data.model.UserProfile
import com.example.i18n.LocalStrings
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.components.formatWalletBdt
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

private val AdsCrimson = Color(0xFF15803D)

internal fun formatCoinsAsBdt(coins: Long): String =
    String.format(Locale.US, "%.2f", coins.coerceAtLeast(0L) / 1000.0)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostSponsoredAdDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onGoDeposit: () -> Unit,
    onPostNewAd: (
        user: UserProfile,
        title: String,
        description: String,
        actionUrl: String,
        durationSeconds: Long,
        rewardCoins: Long,
        targetViews: Long,
        onDone: (Result<String>) -> Unit
    ) -> Unit
) {
    val strings = LocalStrings.current
    val wStr = strings.watchAds
    val topFeedback = LocalTopFeedback.current

    var adTitle by remember { mutableStateOf("") }
    var adUrl by remember { mutableStateOf("") }
    var selectedRewardCoins by remember { mutableLongStateOf(600L) }
    var durationStr by remember { mutableStateOf("30") }
    var targetViewsStr by remember { mutableStateOf("50") }
    var isSubmitting by remember { mutableStateOf(false) }

    val rewardPresets = remember { listOf(100L, 200L, 500L, 600L, 1000L, 2000L) }
    val durationPresets = remember { listOf(10L, 15L, 30L, 60L) }
    val parsedDuration = (durationStr.toLongOrNull() ?: 30L).coerceIn(5L, 60L)
    val parsedViews = (targetViewsStr.toLongOrNull() ?: 0L).coerceAtLeast(0L)
    val isBudgetWholeBdt = parsedViews > 0L && (selectedRewardCoins * parsedViews) % 1000L == 0L
    val totalBudget = if (isBudgetWholeBdt) (selectedRewardCoins * parsedViews) / 1000L else 0L
    val cleanUrl = adUrl.trim()
    val hasValidUrl = cleanUrl.length >= 8 && (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://"))
    val hasEnoughBalance = totalBudget > 0L && profile.balance >= totalBudget

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = AdsCrimson)
                Text(wStr.postAdDialogTitle, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = adTitle,
                    onValueChange = { adTitle = it.take(120) },
                    label = { Text(wStr.postAdTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("post_ad_title_input")
                )

                OutlinedTextField(
                    value = adUrl,
                    onValueChange = { adUrl = it.take(500) },
                    label = { Text(wStr.postAdUrlLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("post_ad_url_input")
                )

                Text(
                    text = wStr.postAdRewardRateLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rewardPresets.forEach { coins ->
                        val selected = selectedRewardCoins == coins
                        FilterChip(
                            selected = selected,
                            onClick = { selectedRewardCoins = coins },
                            label = {
                                Text(
                                    text = "৳${formatCoinsAsBdt(coins)}",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdsCrimson,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text(
                    text = wStr.postAdDurationLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    durationPresets.forEach { sec ->
                        val isSel = parsedDuration == sec
                        FilterChip(
                            selected = isSel,
                            onClick = { durationStr = sec.toString() },
                            label = { Text("${sec}${wStr.secShortSuffix}", fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdsCrimson,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = targetViewsStr,
                        onValueChange = { targetViewsStr = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text(wStr.postAdTargetViewsLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("post_ad_views_input")
                    )
                    OutlinedTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text(strings.adminAdDurationLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("post_ad_duration_input")
                    )
                }

                if (!isBudgetWholeBdt && parsedViews > 0L) {
                    Text(
                        text = wStr.postAdValidStepHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonError
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasEnoughBalance) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                    border = BorderStroke(1.dp, if (hasEnoughBalance) AdsCrimson.copy(alpha = 0.25f) else CrimsonError.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(wStr.postAdBudgetLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Text(
                                text = if (totalBudget > 0L) formatBdt(totalBudget) else "--",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = AdsCrimson
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(wStr.currentBalanceShort, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = formatWalletBdt(profile.balance, profile.balancePoisha),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (hasEnoughBalance) EmeraldSuccess else CrimsonError
                            )
                        }
                        if (totalBudget > 0L && profile.balance < totalBudget) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = wStr.postAdInsufficientBalanceMsg,
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonError
                            )
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onGoDeposit()
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AdsCrimson),
                                border = BorderStroke(1.dp, AdsCrimson),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(strings.myJobs.postJobGoDepositBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting && adTitle.trim().length >= 2 && hasValidUrl && isBudgetWholeBdt && hasEnoughBalance,
                onClick = {
                    isSubmitting = true
                    onPostNewAd(
                        profile,
                        adTitle.trim(),
                        adTitle.trim(),
                        cleanUrl,
                        parsedDuration,
                        selectedRewardCoins,
                        parsedViews
                    ) { result ->
                        isSubmitting = false
                        result.onSuccess {
                            topFeedback(wStr.postAdSuccessToast, true)
                            onDismiss()
                        }.onFailure { err ->
                            topFeedback(err.localizedMessage ?: strings.actionFailedMsg, false)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AdsCrimson, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("post_ad_confirm_btn")
            ) {
                Text(wStr.postAdConfirmBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(strings.cancel) }
        }
    )
}

@Composable
fun MyPostedAdsDialog(
    myActiveAds: List<SponsoredAd>,
    onDismiss: () -> Unit,
    onDeleteAd: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) }
) {
    val strings = LocalStrings.current
    val wStr = strings.watchAds
    var confirmDeleteAd by remember { mutableStateOf<SponsoredAd?>(null) }
    var deletingAdId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = AdsCrimson)
                    Text(wStr.myAdsDialogTitle, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = strings.cancel)
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFECFDF5),
                    border = BorderStroke(1.dp, AdsCrimson.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = wStr.myAdsActiveNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = AdsCrimson,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (myActiveAds.isEmpty()) {
                    Text(
                        text = wStr.noActiveMyAdsBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    myActiveAds.forEach { ad ->
                        val progress = (ad.safeCompletedViews.toFloat() / ad.safeTargetViews.toFloat()).coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth().testTag("my_active_ad_${ad.id}")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = ad.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    StatusBadge(ad.status)
                                    IconButton(
                                        onClick = { confirmDeleteAd = ad },
                                        enabled = deletingAdId != ad.id,
                                        modifier = Modifier.testTag("delete_my_ad_${ad.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete Ad",
                                            tint = Color(0xFF166534)
                                        )
                                    }
                                }
                                Text(
                                    text = "${ad.durationSeconds} ${wStr.secShortSuffix} • ৳${formatCoinsAsBdt(ad.rewardCoins)} • ${wStr.targetLabel} ${ad.safeTargetViews}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = AdsCrimson,
                                    trackColor = Color(0xFFE2E8F0),
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${wStr.doneLabel} ${ad.safeCompletedViews}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AdsCrimson,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${wStr.remainingLabel} ${ad.remainingViews}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF166534),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(strings.okBtn, fontWeight = FontWeight.Bold, color = AdsCrimson)
            }
        }
    )

    confirmDeleteAd?.let { ad ->
        AlertDialog(
            onDismissRequest = { if (deletingAdId == null) confirmDeleteAd = null },
            title = { Text("Delete Ad?", fontWeight = FontWeight.Bold) },
            text = { Text("Delete \"${ad.title}\" permanently? Users will no longer see this ad.") },
            confirmButton = {
                TextButton(
                    enabled = deletingAdId == null,
                    onClick = {
                        deletingAdId = ad.id
                        onDeleteAd(ad.id) {
                            deletingAdId = null
                            confirmDeleteAd = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete", color = Color(0xFF166534), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = deletingAdId == null,
                    onClick = { confirmDeleteAd = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
fun AdWatchHistoryDialog(
    claims: List<AdWatchClaim>,
    completedPostedAds: List<SponsoredAd>,
    onDismiss: () -> Unit,
    onDeleteAd: (String, (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) }
) {
    val strings = LocalStrings.current
    val wStr = strings.watchAds
    var selectedTab by remember { mutableIntStateOf(0) }
    var confirmDeleteAd by remember { mutableStateOf<SponsoredAd?>(null) }
    var deletingAdId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.History, contentDescription = null, tint = AdsCrimson)
                Text(wStr.historyDialogTitle, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = AdsCrimson,
                            activeContentColor = Color.White
                        )
                    ) {
                        Text("${wStr.tabWatchedHistory} (${claims.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = AdsCrimson,
                            activeContentColor = Color.White
                        )
                    ) {
                        Text("${wStr.tabCompletedCampaigns} (${completedPostedAds.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                HorizontalDivider(color = Color(0xFFE2E8F0))

                if (selectedTab == 0) {
                    if (claims.isEmpty()) {
                        Text(wStr.noWatchedHistoryBody, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        claims.forEach { claim ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFFDCFCE7))
                                        ) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldSuccess,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = claim.adTitle.ifBlank { strings.menuWatchAds },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formatTimestamp(claim.createdAt).ifBlank { claim.watchDate },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                        }
                                    }
                                    Text(
                                        text = "+৳${formatCoinsAsBdt(claim.rewardCoins)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (completedPostedAds.isEmpty()) {
                        Text(wStr.noCompletedCampaignsBody, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        completedPostedAds.forEach { ad ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = ad.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Default.Schedule, contentDescription = null, tint = TextMuted, modifier = Modifier.size(13.dp))
                                            Text(
                                                text = "${ad.safeCompletedViews}/${ad.safeTargetViews} • ৳${ad.totalBudget}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    StatusBadge("COMPLETED")
                                    IconButton(
                                        onClick = { confirmDeleteAd = ad },
                                        enabled = deletingAdId != ad.id,
                                        modifier = Modifier.testTag("delete_completed_ad_${ad.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete Ad",
                                            tint = Color(0xFF166534)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(strings.okBtn, fontWeight = FontWeight.Bold, color = AdsCrimson)
            }
        }
    )

    confirmDeleteAd?.let { ad ->
        AlertDialog(
            onDismissRequest = { if (deletingAdId == null) confirmDeleteAd = null },
            title = { Text("Delete Ad?", fontWeight = FontWeight.Bold) },
            text = { Text("Delete \"${ad.title}\" permanently from your history?") },
            confirmButton = {
                TextButton(
                    enabled = deletingAdId == null,
                    onClick = {
                        deletingAdId = ad.id
                        onDeleteAd(ad.id) {
                            deletingAdId = null
                            confirmDeleteAd = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete", color = Color(0xFF166534), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = deletingAdId == null,
                    onClick = { confirmDeleteAd = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
