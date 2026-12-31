package com.example.ui.user

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.example.ui.components.LocalTopFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ReferralRecord
import com.example.data.model.TransactionEntry
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.data.repository.DefaultCatalog
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.AppBrandLogoBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.HistoryCheckmarkBadge
import com.example.ui.components.HistorySuccessMessageBanner
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.StatusBadge
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.components.openExternalUrl
import com.example.ui.components.shareFacebook
import com.example.ui.components.shareTelegram
import com.example.ui.components.shareText
import com.example.ui.components.shareWhatsApp
import com.example.ui.theme.BorderStroke as AppBorderStroke
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepBlueContainer
import com.example.ui.theme.DeepPurpleContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MenuBlue
import com.example.ui.theme.MenuGreen
import com.example.ui.theme.MenuOrange
import com.example.ui.theme.MenuPurple
import com.example.ui.theme.MenuRed
import com.example.ui.theme.MenuTeal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PastelBlueCard
import com.example.ui.theme.PastelMintCard
import com.example.ui.theme.PastelPinkCard
import com.example.ui.theme.SkyCanvasMid
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow

@Composable
fun ReferralScreen(
    profile: UserProfile,
    referrals: List<ReferralRecord>,
    commissionPercent: Long = DefaultCatalog.defaultConfig.referralCommissionPercent,
    referNoticeMessage: String = "",
    referralBaseUrl: String = DefaultCatalog.DEFAULT_REFERRAL_BASE_URL
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current
    val haptic = LocalHapticFeedback.current
    val uniqueReferralLink = remember(profile.referralCode, referralBaseUrl) {
        DefaultCatalog.buildReferralInviteUrl(profile.referralCode, referralBaseUrl)
    }
    val shareMessage = "${strings.appName} — ${strings.welcomeBonusBadge}\n" +
        "${strings.yourReferralCode}: ${profile.referralCode}\n" +
        "${strings.yourReferralLink}: $uniqueReferralLink"
    val totalReferralIncome = remember(referrals) {
        referrals.sumOf { it.commissionAmount.coerceAtLeast(0L) }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        if (referNoticeMessage.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFF0F5),
                    border = BorderStroke(1.dp, Color(0xFFEC0F65).copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .testTag("refer_notice_ticker")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = Color(0xFFEC0F65),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = referNoticeMessage.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC8004E),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f).basicMarquee(iterations = Int.MAX_VALUE)
                        )
                    }
                }
            }
        }
        // 1. Clean Hero Header Card matching screenshot layout in app Blue/Sky theme
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, AppBorderStroke),
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    // Top Pill Badge ("REFER & EARN" / "রেফার ও বোনাস")
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DeepBlueContainer,
                        border = BorderStroke(1.dp, MenuBlue.copy(alpha = 0.22f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CardGiftcard,
                                contentDescription = strings.referEarnPill,
                                tint = MenuBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.referEarnPill,
                                style = MaterialTheme.typography.labelLarge,
                                color = MenuBlue,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.referEarnHeadline,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.referEarnSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 420.dp)
                    )
                }
            }
        }

        // 2. Dual Stat Cards Side-by-Side (App Gradient Left Card + Clean White Right Card matching screenshot)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
            ) {
                // Left Card: Total Income (App Signature Blue Gradient, NOT pink)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    shadowElevation = 7.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(172.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(SkyCanvasMid, MenuBlue, VioletGlow)
                            )
                        )
                        .testTag("referral_income_card")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Subtle translucent corner accent circle matching screenshot
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .align(Alignment.TopEnd)
                                .offset(x = 24.dp, y = (-20).dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize().padding(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = strings.totalIncome,
                                    tint = Color.White,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.totalIncome,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatBdt(totalReferralIncome),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontSize = 24.sp
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Right Card: Total Referrals (Clean White Elevated Card)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, AppBorderStroke),
                    modifier = Modifier
                        .weight(1f)
                        .height(172.dp)
                        .testTag("referral_count_card")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize().padding(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(DeepBlueContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = strings.totalReferLabel,
                                tint = MenuBlue,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.totalReferLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = profile.referralCount.toString(),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontSize = 26.sp
                                ),
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.personUnit,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Unique Referral Link & Copy Card matching bottom white card of screenshot
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, AppBorderStroke),
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(20.dp)
                ) {
                    Text(
                        text = strings.uniqueReferralLinkTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Inner light bordered link box + Full-width App-Blue Copy Button
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, AppBorderStroke),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(14.dp)
                        ) {
                            Text(
                                text = uniqueReferralLink,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    copyToClipboard(context, "Referral Link", uniqueReferralLink, strings.copiedToast, showToast = false)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    topFeedback(strings.copiedToast, true)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MenuBlue,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("copy_referral_link_btn")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.copyBtnLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Invite Code quick-copy pill + Direct App Invite Link + Share Actions
                    Surface(
                        onClick = {
                            copyToClipboard(context, "Referral Code", profile.referralCode, strings.copiedToast, showToast = false)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            topFeedback(strings.copiedToast, true)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = DeepBlueContainer,
                        border = BorderStroke(1.dp, MenuBlue.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = strings.yourReferralCode,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile.referralCode,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                    color = MenuBlue,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Default.ContentCopy, null, tint = MenuBlue, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { shareText(context, strings.appName, shareMessage) },
                            border = BorderStroke(1.dp, MenuBlue.copy(alpha = 0.35f)),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("share_referral_btn")
                        ) {
                            Icon(Icons.Default.Share, null, tint = MenuBlue, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.shareLink, style = MaterialTheme.typography.labelSmall, color = MenuBlue)
                        }
                        OutlinedButton(
                            onClick = { shareWhatsApp(context, shareMessage) },
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("share_wa_btn")
                        ) {
                            Text(strings.shareWhatsApp, style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                        }
                        OutlinedButton(
                            onClick = { shareTelegram(context, uniqueReferralLink, shareMessage) },
                            border = BorderStroke(1.dp, TelegramBlue.copy(alpha = 0.35f)),
                            modifier = Modifier.weight(1f).height(44.dp).testTag("share_tg_btn")
                        ) {
                            Text(strings.shareTelegram, style = MaterialTheme.typography.labelSmall, color = TelegramBlue)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${strings.referralRuleNote} (${commissionPercent}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        item {
            Text(
                text = strings.registeredReferrals,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
            )
        }

        if (referrals.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Icon(Icons.Default.GroupAdd, null, tint = TextMuted, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(strings.noReferralsYet, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else {
            items(referrals, key = { it.id }) { ref ->
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ref.referredName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text(formatTimestamp(ref.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            if (ref.status.uppercase() in setOf("APPROVED", "COMPLETED", "VERIFIED")) {
                                Spacer(modifier = Modifier.height(6.dp))
                                HistorySuccessMessageBanner(message = strings.historySuccessWork)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatBdt(ref.commissionAmount), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"), color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            HistoryCheckmarkBadge(ref.status)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionHistoryScreen(
    transactions: List<TransactionEntry>,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    var selectedFilter by remember { mutableStateOf<TransactionType?>(null) }

    val filtered = remember(transactions, selectedFilter) {
        if (selectedFilter == null) transactions
        else transactions.filter { it.parsedType == selectedFilter }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
            ) {
                Text(strings.transactionHistoryTitle, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                Surface(
                    onClick = onBack,
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.22f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.navDashboard, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.navDashboard, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text(strings.filterAll) }
                    )
                }
                val filters = listOf(
                    TransactionType.DEPOSIT to strings.filterDeposit,
                    TransactionType.WITHDRAW to strings.filterWithdraw,
                    TransactionType.PACKAGE to strings.filterPackage,
                    TransactionType.EARNING to strings.filterEarning,
                    TransactionType.REFERRAL to strings.filterReferral
                )
                items(filters) { (type, label) ->
                    FilterChip(
                        selected = selectedFilter == type,
                        onClick = { selectedFilter = type },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                    Text(strings.noTransactionsYet, color = TextSecondary)
                }
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                TransactionRowCard(tx = tx, modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp))
            }
        }
    }
}

@Composable
fun ProfileSecurityScreen(
    profile: UserProfile,
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onGoDeposit: () -> Unit,
    onGoWithdraw: () -> Unit,
    onGoInviteLink: () -> Unit,
    onGoWithdrawHistory: () -> Unit,
    onGoWithdrawTimelineHistory: () -> Unit = {},
    onGoDepositHistory: () -> Unit,
    onGoMobileRechargeHistory: () -> Unit,
    onGoWorkHistory: () -> Unit,
    onShowTelegramPopup: () -> Unit,
    onOpenHelpline: () -> Unit = {},
    onGoWatchAds: () -> Unit = {},
    onGoCaptcha: () -> Unit = {},
    onGoMobileRecharge: () -> Unit = {},
    onUpdateProfile: (String, String, (Result<Unit>) -> Unit) -> Unit,
    onResetPin: (String, (Result<Unit>) -> Unit) -> Unit,
    onLogout: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current

    var showBankSetupDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        // Top Profile & 3-Pastel-Tiles Card (mirrors top edge of screenshot)
        item {
            val cardShape = RoundedCornerShape(22.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .shadow(8.dp, cardShape)
                    .clip(cardShape)
                    .background(Color.White)
                    .border(
                        width = 2.dp,
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFFEC0F65), Color(0xFFEC0F65), Color(0xFFC8004E))
                        ),
                        shape = cardShape
                    )
                    .padding(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        AppBrandLogoBadge(sizeDp = 44)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                VerifiedBadgeIcon()
                            }
                            Text(
                                text = "${profile.phone} • ${profile.email}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    StatusBadge(profile.status)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ProfilePastelTile(
                        label = strings.totalBalance,
                        value = com.example.ui.components.formatWalletBdt(profile.balance, profile.balancePoisha),
                        bgColor = PastelPinkCard,
                        valueColor = Color(0xFFC8004E),
                        modifier = Modifier.weight(1f)
                    )
                    ProfilePastelTile(
                        label = strings.totalIncome,
                        value = com.example.ui.components.formatWalletBdt(profile.totalIncome, profile.totalIncomePoisha),
                        bgColor = PastelBlueCard,
                        valueColor = MenuBlue,
                        modifier = Modifier.weight(1f)
                    )
                    ProfilePastelTile(
                        label = strings.activePackages,
                        value = profile.activePackagesCount.toString(),
                        bgColor = PastelMintCard,
                        valueColor = MenuGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Dual Action Row: White "রিচার্জ" + Red "উত্তোলন" (EXACT screenshot layout)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp)
            ) {
                Surface(
                    onClick = onGoDeposit,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 5.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("profile_recharge_btn")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = strings.depositNow,
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.depositNow,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    onClick = onGoWithdraw,
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonError,
                    shadowElevation = 5.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("profile_withdraw_btn")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Payments,
                            contentDescription = strings.withdrawNow,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.withdrawNow,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Exact Screenshot Menu Card Stack
        item {
            ProfileMenuActionCard(
                title = strings.menuWatchAds,
                icon = Icons.Default.OndemandVideo,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color.White,
                onClick = onGoWatchAds,
                testTag = "menu_watch_ads"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuCaptchaTyping,
                icon = Icons.Default.Keyboard,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color(0xFFFDE4EE),
                onClick = onGoCaptcha,
                testTag = "menu_captcha_typing"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuMobileRecharge,
                icon = Icons.Default.PhoneAndroid,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color.White,
                onClick = onGoMobileRecharge,
                testTag = "menu_mobile_recharge"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuInviteLink,
                icon = Icons.Default.PersonAddAlt1,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color(0xFFFDE4EE),
                onClick = onGoInviteLink,
                testTag = "menu_invite_link"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuBankSetup,
                icon = Icons.Default.AccountBalance,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color.White,
                onClick = { showBankSetupDialog = true },
                testTag = "menu_bank_setup"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuWithdrawHistory,
                icon = Icons.Default.ArrowUpward,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color(0xFFFDE4EE),
                onClick = onGoWithdrawHistory,
                testTag = "menu_withdraw_history"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuWithdrawTimelineHistory,
                icon = Icons.Default.Schedule,
                badgeColor = Color(0xFFC8004E),
                cardBg = Color.White,
                onClick = onGoWithdrawTimelineHistory,
                testTag = "menu_withdraw_timeline_history"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuDepositHistory,
                icon = Icons.Default.ArrowDownward,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color(0xFFFDE4EE),
                onClick = onGoDepositHistory,
                testTag = "menu_deposit_history"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuMobileRechargeHistory,
                icon = Icons.Default.PhoneAndroid,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color.White,
                onClick = onGoMobileRechargeHistory,
                testTag = "menu_mobile_recharge_history"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuWorkHistory,
                icon = Icons.Default.WorkHistory,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color(0xFFFDE4EE),
                onClick = onGoWorkHistory,
                testTag = "menu_work_history"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuAboutUs,
                icon = Icons.Default.Info,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color.White,
                onClick = { showAboutDialog = true },
                testTag = "menu_about_us"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuJoinTelegram,
                icon = Icons.AutoMirrored.Filled.Send,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color(0xFFFDE4EE),
                onClick = onShowTelegramPopup,
                testTag = "menu_join_telegram"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.menuHelpline,
                icon = Icons.Default.SupportAgent,
                badgeColor = Color(0xFFEC0F65),
                cardBg = Color.White,
                onClick = onOpenHelpline,
                testTag = "menu_helpline"
            )
        }
        item {
            ProfileMenuActionCard(
                title = strings.logout,
                icon = Icons.AutoMirrored.Filled.Logout,
                badgeColor = Color(0xFFC8004E),
                cardBg = Color(0xFFFDE4EE),
                textColor = Color(0xFFC8004E),
                onClick = onLogout,
                testTag = "profile_logout_btn"
            )
        }
    }

    // Bank & Profile Setup Dialog (Edit Name, Mobile, Wallet PIN, Language)
    if (showBankSetupDialog) {
        var name by remember(profile.name) { mutableStateOf(profile.name) }
        var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
        var newPin by remember { mutableStateOf("") }
        var isSaving by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSaving) showBankSetupDialog = false },
            title = { Text(strings.profileTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (currentLanguage == AppLanguage.BN) "ভাষা" else "Language",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        LanguageToggleChip(currentLanguage = currentLanguage, onToggle = onToggleLanguage)
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.fullName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { c -> c.isDigit() }.take(15) },
                        label = { Text(strings.mobileNumber) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("profile_phone_input")
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text("${strings.newPinLabel} (${if (currentLanguage == AppLanguage.BN) "ঐচ্ছিক" else "Optional"})") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        leadingIcon = { Icon(Icons.Default.LockReset, null) },
                        modifier = Modifier.fillMaxWidth().testTag("new_pin_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSaving = true
                        onUpdateProfile(name, phone) { res ->
                            if (res.isSuccess && newPin.length in 4..6) {
                                onResetPin(newPin) { pinRes ->
                                    isSaving = false
                                    showBankSetupDialog = false
                                    val msg = if (pinRes.isSuccess) strings.resetPinSuccess else pinRes.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg
                                    topFeedback(msg, pinRes.isSuccess)
                                }
                            } else {
                                isSaving = false
                                if (res.isSuccess) showBankSetupDialog = false
                                val msg = if (res.isSuccess) strings.profileUpdatedMsg else res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg
                                topFeedback(msg, res.isSuccess)
                            }
                        }
                    },
                    enabled = !isSaving && profile.status == "ACTIVE",
                    colors = ButtonDefaults.buttonColors(containerColor = MenuTeal, contentColor = Color.White),
                    modifier = Modifier.testTag("save_profile_btn")
                ) {
                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBankSetupDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // About Us Dialog with Direct Official Telegram Link
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text(strings.aboutUsTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.aboutUsBody, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Surface(
                        onClick = { openExternalUrl(context, DefaultCatalog.OFFICIAL_TELEGRAM_URL) },
                        shape = RoundedCornerShape(12.dp),
                        color = DeepBlueContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, null, tint = TelegramBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = DefaultCatalog.OFFICIAL_TELEGRAM_URL,
                                style = MaterialTheme.typography.labelMedium,
                                color = TelegramBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAboutDialog = false
                        openExternalUrl(context, DefaultCatalog.OFFICIAL_TELEGRAM_URL)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TelegramBlue, contentColor = Color.White)
                ) {
                    Text(strings.menuJoinTelegram)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text(strings.okBtn) }
            }
        )
    }
}

@Composable
private fun ProfilePastelTile(
    label: String,
    value: String,
    bgColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            color = valueColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileMenuActionCard(
    title: String,
    icon: ImageVector,
    badgeColor: Color,
    cardBg: Color,
    textColor: Color = TextPrimary,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(badgeColor)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = textColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
