package com.example.ui.user

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AdminUserMessage
import com.example.data.model.HomeBanner
import com.example.data.model.NoticeItem
import com.example.data.model.SponsoredAd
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
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.MetricStatCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.components.formatWalletBdt
import com.example.ui.components.formatWithdrawTimelineDetails
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepBlueContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalBrandPalette
import com.example.ui.theme.MenuBlue
import com.example.ui.theme.MenuGreen
import com.example.ui.theme.MenuOrange
import com.example.ui.theme.MenuPurple
import com.example.ui.theme.MenuTeal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PastelBlueCard
import com.example.ui.theme.PastelMintCard
import com.example.ui.theme.PastelPinkCard
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyCanvasMid
import com.example.ui.theme.SoftIceBlueCard
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow
import kotlinx.coroutines.delay

private val DashHeroBorderBrush = Brush.horizontalGradient(
    listOf(Color(0xFFEC0F65), Color(0xFFEC0F65), Color(0xFFC8004E))
)
private val DashWatchAdsBrush = Brush.linearGradient(
    listOf(Color(0xFFEC0F65), Color(0xFFC8004E))
)
private val DashCaptchaBrush = Brush.linearGradient(
    listOf(Color(0xFFEC0F65), Color(0xFFEC0F65))
)
private val DashRechargeBrush = Brush.linearGradient(
    listOf(Color(0xFFEC0F65), Color(0xFFC8004E))
)
private val DashReferralBrush = Brush.linearGradient(
    listOf(Color(0xFFEC0F65), Color(0xFFC8004E))
)

@Composable
fun UserDashboardScreen(
    profile: UserProfile,
    notices: List<NoticeItem>,
    transactions: List<TransactionEntry>,
    onGoDeposit: () -> Unit,
    onGoWithdraw: () -> Unit,
    onGoMyProducts: () -> Unit,
    onGoPackages: () -> Unit,
    onGoReferrals: () -> Unit,
    onViewAllTransactions: () -> Unit,
    onOpenHelpline: () -> Unit = {},
    onGoWatchAds: () -> Unit = {},
    onGoCaptcha: () -> Unit = {},
    onGoMobileRecharge: () -> Unit = {},
    onGoMyJobs: () -> Unit = {},
    onGoGmailSell: () -> Unit = {},
    onGoScratchCard: () -> Unit = {},
    onGoMyTeam: () -> Unit = {},
    onGoDailyMonthly: () -> Unit = {},
    onOpenHistoryCategory: (HistoryCategory) -> Unit = {},
    todayCaptchaDate: String = "",
    referralCommissionPercent: Long = DefaultCatalog.defaultConfig.referralCommissionPercent,
    gmailReward: Long = DefaultCatalog.defaultConfig.gmailReward,
    homeNoticeMessage: String = "",
    userMessages: List<AdminUserMessage> = emptyList(),
    onMarkMessageRead: (String) -> Unit = {},
    sponsoredAds: List<SponsoredAd> = emptyList(),
    watchedAdIds: Set<String> = emptySet(),
    homeBanners: List<HomeBanner> = emptyList(),
    activeJobsCount: Int = 0,
    pendingJobApprovalsCount: Int = 0
) {
    val strings = LocalStrings.current
    val brand = LocalBrandPalette.current
    val context = LocalContext.current
    val isBn = strings.language == AppLanguage.BN
    val topFeedback = LocalTopFeedback.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            if (homeBanners.isNotEmpty()) {
                item {
                    HomeThumbnailCarouselCard(
                        banners = homeBanners,
                        onOpenUrl = { url -> openExternalUrl(context, url) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .testTag("home_thumbnail_carousel")
                    )
                }
            }

            if (homeNoticeMessage.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFFF0F5),
                        border = BorderStroke(1.dp, Color(0xFFEC0F65).copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .testTag("dash_live_notice_ticker")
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
                                text = homeNoticeMessage.trim(),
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

            if (profile.status == "SUSPENDED") {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CrimsonContainer,
                        border = BorderStroke(1.dp, CrimsonError),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Icon(Icons.Default.Warning, null, tint = CrimsonError)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.accountSuspendedBanner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrimsonError
                            )
                        }
                    }
                }
            }

            // Hero White Card with Pastel 3-Tile Strip (mirrors screenshot summary card)
            item {
                val cardShape = RoundedCornerShape(18.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .shadow(7.dp, cardShape)
                        .clip(cardShape)
                        .background(Color.White)
                        .border(
                            width = 2.dp,
                            brush = DashHeroBorderBrush,
                            shape = cardShape
                        )
                        .padding(horizontal = 14.dp, vertical = 11.dp)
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
                            AppBrandLogoBadge(sizeDp = 38)
                            Spacer(modifier = Modifier.width(10.dp))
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
                                text = "${strings.appName} • ${profile.phone}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            }
                        }
                        StatusBadge(status = profile.status)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.totalBalance,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = formatWalletBdt(profile.balance, profile.balancePoisha),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        color = MenuBlue,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // 3 Pastel Tiles matching top of screenshot
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PastelMiniTile(
                            label = strings.totalIncome,
                            value = formatWalletBdt(profile.totalIncome, profile.totalIncomePoisha),
                            bgColor = PastelPinkCard,
                            valueColor = Color(0xFFC8004E),
                            modifier = Modifier.weight(1f)
                        )
                        PastelMiniTile(
                            label = strings.totalDeposit,
                            value = formatBdt(profile.totalDeposit),
                            bgColor = PastelBlueCard,
                            valueColor = MenuBlue,
                            modifier = Modifier.weight(1f)
                        )
                        PastelMiniTile(
                            label = strings.activePackages,
                            value = profile.activePackagesCount.toString(),
                            bgColor = PastelMintCard,
                            valueColor = MenuGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Dual Action Row: White "রিচার্জ" + Red "উত্তোলন" (exact screenshot match)
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)
                ) {
                    Surface(
                        onClick = onGoDeposit,
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 5.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("dash_deposit_btn")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)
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
                            .testTag("dash_withdraw_btn")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)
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

            // Official Telegram + Side Helpline Dual Card Row
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)
                ) {
                    Surface(
                        onClick = { openExternalUrl(context, DefaultCatalog.OFFICIAL_TELEGRAM_URL) },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        shadowElevation = 5.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dash_telegram_join_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TelegramBlue)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = strings.menuJoinTelegram,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.menuJoinTelegram,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.telegramChannelSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelegramBlue,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onOpenHelpline,
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        shadowElevation = 5.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dash_helpline_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MenuTeal)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SupportAgent,
                                    contentDescription = strings.menuHelpline,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.menuHelpline,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.helplineImoOnlyBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MenuTeal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Compact 2-Column Row 1: My Jobs + Watch Ads
            item {
                val activeQueue = remember(sponsoredAds, profile.userId) {
                    sponsoredAds.filter {
                        it.active && !it.isCompletedCampaign && (it.creatorRole == "ADMIN" || it.creatorUid != profile.userId)
                    }
                }
                val watchedInQueue = remember(activeQueue, watchedAdIds) {
                    activeQueue.count { it.id in watchedAdIds }
                }
                val remainingInQueue = (activeQueue.size - watchedInQueue).coerceAtLeast(0)
                val nextAdReward = activeQueue.firstOrNull { it.id !in watchedAdIds }?.rewardCoins
                    ?: DefaultCatalog.AD_WATCH_REWARD_COINS
                val myJobsCrimson = Color(0xFFEC0F65)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)
                ) {
                    val myJobsSubtitle = "$activeJobsCount ${strings.myJobs.menuMyJobs}"
                    CompactDashboardFeatureTile(
                        title = strings.myJobs.menuMyJobs,
                        subtitle = myJobsSubtitle,
                        icon = Icons.Default.WorkOutline,
                        iconBrush = DashCaptchaBrush,
                        accentColor = myJobsCrimson,
                        onClick = onGoMyJobs,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dash_my_jobs_card")
                    )

                    CompactDashboardFeatureTile(
                        title = strings.menuWatchAds,
                        subtitle = "+৳${formatCoinsAsBdt(nextAdReward)} • $remainingInQueue/${activeQueue.size}",
                        icon = Icons.Default.OndemandVideo,
                        iconBrush = DashWatchAdsBrush,
                        accentColor = RoyalPurple,
                        onClick = onGoWatchAds,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dash_watch_ads_card")
                    )
                }
            }

            // Compact 2-Column Row 2: Captcha Typing + Mobile Recharge
            item {
                val solvedToday = if (todayCaptchaDate.isNotEmpty() && profile.captchaLastDate == todayCaptchaDate) {
                    profile.captchaDailyCount.coerceAtLeast(0L)
                } else 0L

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)
                ) {
                    CompactDashboardFeatureTile(
                        title = strings.menuCaptchaTyping,
                        subtitle = "${profile.typingCoins} ${strings.coinsUnit} • $solvedToday",
                        icon = Icons.Default.Keyboard,
                        iconBrush = DashCaptchaBrush,
                        accentColor = Color(0xFFEC0F65),
                        onClick = onGoCaptcha,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dash_captcha_typing_card")
                    )

                    CompactDashboardFeatureTile(
                        title = strings.menuMobileRecharge,
                        subtitle = "৳${DefaultCatalog.MOBILE_RECHARGE_MIN}–৳${DefaultCatalog.MOBILE_RECHARGE_MAX}",
                        icon = Icons.Default.PhoneAndroid,
                        iconBrush = DashRechargeBrush,
                        accentColor = Color(0xFFEC0F65),
                        onClick = onGoMobileRecharge,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dash_mobile_recharge_card")
                    )
                }
            }

            // Gmail Sell Featured Card (Unlimited Gmail Sell synced with Website)
            item {
                Surface(
                    onClick = onGoGmailSell,
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.5.dp, Color(0xFFEC0F65).copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .testTag("dash_gmail_sell_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DashWatchAdsBrush)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mail,
                                    contentDescription = "Gmail Sell",
                                    tint = Color.White,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "জিমেইল সেল (আনলিমিটেড)" else "Gmail Sell (Unlimited)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isBn) "জিমেইল জমা দিয়ে আনলিমিটেড ইনকাম করুন" else "Submit Gmail accounts & earn unlimited",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFFFF0F5),
                            border = BorderStroke(1.dp, Color(0xFFEC0F65).copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "৳$gmailReward / টি",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = Color(0xFFC8004E),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = brand.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Website-Matched Gift Scratch Card Hero Entry
            item {
                Surface(
                    onClick = onGoScratchCard,
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent,
                    shadowElevation = 7.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(brand.primary, brand.primaryDark)))
                        .testTag("dash_scratch_card_gift")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                            ) {
                                Icon(Icons.Default.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(25.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "গিফট স্ক্র্যাচ কার্ড" else "Gift Scratch Card",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = if (isBn) "কার্ড কিনে ঘষে জিতুন ৳৫০ পর্যন্ত!" else "Buy & scratch cards to win up to ৳50!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White
                        ) {
                            Text(
                                text = if (isBn) "খেলুন" else "Play",
                                style = MaterialTheme.typography.labelMedium,
                                color = brand.primary,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Website-Matched Team System & Daily/Monthly Top Referrer Dual Row
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)
                ) {
                    Surface(
                        onClick = onGoMyTeam,
                        shape = RoundedCornerShape(18.dp),
                        color = SoftIceBlueCard,
                        border = BorderStroke(1.dp, Color(0xFFDCE6F7)),
                        shadowElevation = 4.dp,
                        modifier = Modifier.weight(1f).testTag("dash_my_team_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFEDE9FE))
                            ) {
                                Icon(Icons.Default.Groups, null, tint = Color(0xFF7C3AED), modifier = Modifier.size(21.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "টিম সিস্টেম" else "Team System",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "TEAM 1–4 • 5%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF7C3AED),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onGoDailyMonthly,
                        shape = RoundedCornerShape(18.dp),
                        color = SoftIceBlueCard,
                        border = BorderStroke(1.dp, Color(0xFFDCE6F7)),
                        shadowElevation = 4.dp,
                        modifier = Modifier.weight(1f).testTag("dash_daily_monthly_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(brand.primarySoft)
                            ) {
                                Icon(Icons.Default.EmojiEvents, null, tint = brand.primary, modifier = Modifier.size(21.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "সেরা রেফারার" else "Top Referrer",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isBn) "মাসিক ৳500 বোনাস" else "Win ৳500/mo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Referral Bonus / Refer & Earn Featured Card (App Blue/Indigo Palette)
            item {
                val referralCardShape = RoundedCornerShape(18.dp)
                Surface(
                    onClick = onGoReferrals,
                    shape = referralCardShape,
                    color = Color.White,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.5.dp, MenuBlue.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .testTag("dash_referral_bonus_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DashReferralBrush)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = strings.referralBonusBannerTitle,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.referralBonusBannerTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = strings.referralBonusBannerSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = DeepBlueContainer,
                            border = BorderStroke(1.dp, MenuBlue.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "+$referralCommissionPercent% • ${profile.referralCount} ${strings.personUnit}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MenuBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MenuBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Quick Actions Grid
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                    Text(
                        text = strings.quickActions,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuickActionButton(strings.navMyProducts, Icons.Default.ShoppingBag, MenuTeal, onGoMyProducts, Modifier.weight(1f))
                        QuickActionButton(strings.buyPackage, Icons.Default.Inventory2, MenuPurple, onGoPackages, Modifier.weight(1f))
                        QuickActionButton(strings.inviteFriends, Icons.Default.Share, MenuBlue, onGoReferrals, Modifier.weight(1f))
                        QuickActionButton(strings.withdrawNow, Icons.Default.ArrowUpward, MenuOrange, onGoWithdraw, Modifier.weight(1f))
                    }
                }
            }

            // Dedicated 4 Separate History Options Card (Withdraw, Deposit, Mobile Recharge, Work History)
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                    Text(
                        text = strings.historyCenterTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HistoryOptionTile(
                                label = strings.menuWithdrawHistory,
                                icon = Icons.Default.ArrowUpward,
                                accentColor = MenuOrange,
                                bgColor = Color(0xFFFDE4EE),
                                onClick = { onOpenHistoryCategory(HistoryCategory.WITHDRAW) },
                                modifier = Modifier.weight(1f).testTag("dash_hist_withdraw_btn")
                            )
                            HistoryOptionTile(
                                label = strings.menuDepositHistory,
                                icon = Icons.Default.ArrowDownward,
                                accentColor = MenuGreen,
                                bgColor = Color(0xFFFDE4EE),
                                onClick = { onOpenHistoryCategory(HistoryCategory.DEPOSIT) },
                                modifier = Modifier.weight(1f).testTag("dash_hist_deposit_btn")
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HistoryOptionTile(
                                label = strings.menuMobileRechargeHistory,
                                icon = Icons.Default.PhoneAndroid,
                                accentColor = Color(0xFFEC0F65),
                                bgColor = Color(0xFFFDE4EE),
                                onClick = { onOpenHistoryCategory(HistoryCategory.MOBILE_RECHARGE) },
                                modifier = Modifier.weight(1f).testTag("dash_hist_recharge_btn")
                            )
                            HistoryOptionTile(
                                label = strings.menuWorkHistory,
                                icon = Icons.Default.WorkHistory,
                                accentColor = MenuBlue,
                                bgColor = Color(0xFFFDE4EE),
                                onClick = { onOpenHistoryCategory(HistoryCategory.WORK) },
                                modifier = Modifier.weight(1f).testTag("dash_hist_work_btn")
                            )
                        }
                        HistoryOptionTile(
                            label = strings.menuWithdrawTimelineHistory,
                            icon = Icons.Default.Schedule,
                            accentColor = RoyalPurple,
                            bgColor = Color(0xFFFDE4EE),
                            onClick = { onOpenHistoryCategory(HistoryCategory.WITHDRAW_TIMELINE) },
                            modifier = Modifier.fillMaxWidth().testTag("dash_hist_withdraw_timeline_btn")
                        )
                    }
                }
            }

            // Additional Metric Tiles
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)
                ) {
                    if (isWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricStatCard(strings.totalWithdraw, formatBdt(profile.totalWithdraw), Icons.Default.ArrowUpward, MenuOrange, Modifier.weight(1f))
                            MetricStatCard(strings.referralCount, profile.referralCount.toString(), Icons.Default.GroupAdd, MenuBlue, Modifier.weight(1f))
                            MetricStatCard(strings.yourReferralCode, profile.referralCode, Icons.Default.Share, MenuPurple, Modifier.weight(1f))
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricStatCard(strings.totalWithdraw, formatBdt(profile.totalWithdraw), Icons.Default.ArrowUpward, MenuOrange, Modifier.weight(1f))
                            MetricStatCard(strings.referralCount, profile.referralCount.toString(), Icons.Default.GroupAdd, MenuBlue, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Direct Admin Messages Section for this User Account
            if (userMessages.isNotEmpty()) {
                item {
                    val unreadCount = remember(userMessages) { userMessages.count { !it.read } }
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp)
                            .testTag("dash_admin_messages_card")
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
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MenuPurple)
                                ) {
                                    Icon(Icons.Default.Mail, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.adminInboxTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (unreadCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFEC0F65)
                                ) {
                                    Text(
                                        text = "$unreadCount ${strings.unreadBadgeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            userMessages.take(4).forEach { msg ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (!msg.read) Color(0xFFFDE4EE) else Color.White,
                                    border = BorderStroke(
                                        width = if (!msg.read) 1.4.dp else 1.dp,
                                        color = if (!msg.read) Color(0xFFEC0F65).copy(alpha = 0.65f) else Color(0xFFF8BBD0)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = msg.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (!msg.read) MenuPurple else TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (!msg.read) {
                                                Surface(
                                                    onClick = {
                                                        onMarkMessageRead(msg.id)
                                                        topFeedback(strings.readBadgeLabel, true)
                                                    },
                                                    shape = RoundedCornerShape(50),
                                                    color = EmeraldSuccess
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.DoneAll,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = strings.markAsReadBtn,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            } else {
                                                HistoryCheckmarkBadge("COMPLETED")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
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
                                }
                            }
                        }
                    }
                }
            }

            // Notices Section
            item {
                AnimatedVisibility(visible = notices.isNotEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MenuBlue)
                            ) {
                                Icon(Icons.Default.Campaign, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.noticesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        notices.take(2).forEach { notice ->
                            Text(
                                text = if (isBn) notice.titleBn else notice.titleEn,
                                style = MaterialTheme.typography.titleSmall,
                                color = MenuBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isBn) notice.messageBn else notice.messageEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }

            // Recent Transactions Header
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)
                ) {
                    Text(
                        text = strings.recentTransactions,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        onClick = onViewAllTransactions,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier.testTag("view_all_transactions_btn")
                    ) {
                        Text(
                            text = strings.viewAll,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (transactions.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)
                        ) {
                            Icon(Icons.Default.ReceiptLong, null, tint = TextMuted, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(strings.noTransactionsYet, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                items(transactions.take(6), key = { it.id }) { tx ->
                    TransactionRowCard(tx = tx, modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp))
                }
            }
        }
    }
}

@Composable
private fun CompactDashboardFeatureTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBrush: Brush,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 5.dp,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBrush)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PastelMiniTile(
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
            .padding(vertical = 7.dp, horizontal = 5.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            color = valueColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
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
private fun HistoryOptionTile(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFFDE4EE),
        border = BorderStroke(1.dp, Color(0xFFF8BBD0)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(color)
            ) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun localizedTransactionTitle(rawTitle: String, isBn: Boolean): String {
    if (!isBn) return rawTitle
    return when {
        rawTitle.equals("Welcome Bonus", ignoreCase = true) -> "ওয়েলকাম বোনাস"
        rawTitle.startsWith("Daily Collect:") -> rawTitle.replaceFirst("Daily Collect:", "দৈনিক কালেক্ট:")
        rawTitle.startsWith("Mobile Recharge") -> rawTitle.replaceFirst("Mobile Recharge", "মোবাইল রিচার্জ")
        rawTitle.startsWith("Captcha") -> "ক্যাপচা কয়েন কনভার্ট"
        rawTitle.startsWith("Withdraw Request") -> "উত্তোলন রিকোয়েস্ট"
        rawTitle.startsWith("Deposit Request") -> "ডিপোজিট রিকোয়েস্ট"
        rawTitle.startsWith("Deposit Approved") -> "ডিপোজিট অনুমোদিত"
        rawTitle.startsWith("Package Purchase") -> "প্যাকেজ ক্রয়"
        rawTitle.startsWith("Purchased") -> rawTitle.replaceFirst("Purchased", "প্যাকেজ ক্রয়:")
        rawTitle.startsWith("Referral") -> "টিম রেফারেল কমিশন"
        else -> rawTitle
    }
}

@Composable
fun TransactionRowCard(tx: TransactionEntry, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    val isCredit = tx.parsedType in listOf(TransactionType.DEPOSIT, TransactionType.EARNING, TransactionType.REFERRAL)
    val amountColor = if (isCredit) EmeraldSuccess else AmberPending
    val prefix = if (isCredit) "+" else "-"
    val isCompleted = remember(tx.status) {
        tx.status.uppercase() in setOf("APPROVED", "COMPLETED", "VERIFIED", "ACTIVE")
    }
    val successMessage = when {
        tx.method.equals("ADMIN_CREDIT", ignoreCase = true) -> strings.historySuccessAdminCredit
        tx.method.equals("ADMIN_DEDUCT", ignoreCase = true) -> strings.historySuccessAdminDeduct
        tx.method.equals("WELCOME_BONUS", ignoreCase = true) -> strings.historySuccessWelcome
        tx.method.startsWith("RECHARGE_", ignoreCase = true) -> strings.historySuccessRecharge
        tx.parsedType == TransactionType.WITHDRAW -> strings.historySuccessWithdraw
        tx.parsedType == TransactionType.DEPOSIT -> strings.historySuccessDeposit
        else -> strings.historySuccessWork
    }
    val displayTitle = remember(tx.title, isBn) { localizedTransactionTitle(tx.title, isBn) }
    val isCashoutWithdraw = remember(tx.type, tx.method) {
        tx.parsedType == TransactionType.WITHDRAW &&
            !tx.method.startsWith("RECHARGE_", ignoreCase = true) &&
            !tx.method.equals("ADMIN_DEDUCT", ignoreCase = true)
    }
    val formattedTimestamp = remember(tx.id, tx.createdAt, isBn, isCashoutWithdraw) {
        if (isCashoutWithdraw) {
            val details = formatWithdrawTimelineDetails(tx.createdAt, isBn)
            "${details.relativeWhenText} • ${details.timeText} • ${details.dateText} (${details.dayOfWeekText})"
        } else {
            formatTimestamp(tx.createdAt)
        }
    }
    val formattedAmount = remember(prefix, tx.amount, tx.amountPoisha) { "$prefix${formatWalletBdt(tx.amount, tx.amountPoisha)}" }

    GlassCard(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tx.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formattedTimestamp,
                    style = if (isCashoutWithdraw) {
                        MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                    color = if (isCashoutWithdraw) MenuOrange else TextMuted,
                    fontWeight = if (isCashoutWithdraw) FontWeight.Medium else FontWeight.Normal
                )
                if (isCompleted) {
                    Spacer(modifier = Modifier.height(6.dp))
                    HistorySuccessMessageBanner(message = successMessage)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = amountColor,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                HistoryCheckmarkBadge(status = tx.status)
            }
        }
    }
}

@Composable
private fun HomeThumbnailCarouselCard(
    banners: List<HomeBanner>,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current

    if (banners.size == 1) {
        SmallThumbnailItemCard(
            banner = banners.first(),
            fallbackLabel = strings.adminThumbnailsTabTitle,
            onOpenUrl = onOpenUrl,
            modifier = modifier
                .fillMaxWidth()
                .height(104.dp)
        )
    } else {
        val pagerState = rememberPagerState(pageCount = { banners.size })

        LaunchedEffect(pagerState.settledPage, banners.size) {
            delay(4000L)
            if (banners.size > 1) {
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % banners.size)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
        ) {
            HorizontalPager(
                state = pagerState,
                pageSpacing = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) { page ->
                SmallThumbnailItemCard(
                    banner = banners[page],
                    fallbackLabel = strings.adminThumbnailsTabTitle,
                    onOpenUrl = onOpenUrl,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(banners.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (selected) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) Color.White else Color.White.copy(alpha = 0.45f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallThumbnailItemCard(
    banner: HomeBanner,
    fallbackLabel: String,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val decodedBitmap = remember(banner.imageBase64) {
        banner.imageBase64?.takeIf { it.isNotBlank() }?.let { raw ->
            try {
                val bytes = Base64.decode(raw, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }
    val clickTarget = banner.actionUrl?.takeIf { it.isNotBlank() }
    val cardShape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .shadow(5.dp, cardShape)
            .clip(cardShape)
            .background(Color.White)
            .border(1.5.dp, Color.White.copy(alpha = 0.92f), cardShape)
            .then(
                if (clickTarget != null) {
                    Modifier.clickable { onOpenUrl(clickTarget) }
                } else {
                    Modifier
                }
            )
    ) {
        when {
            decodedBitmap != null -> {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = banner.title.ifBlank { fallbackLabel },
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            }
            !banner.imageUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = banner.imageUrl,
                    contentDescription = banner.title.ifBlank { fallbackLabel },
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (banner.title.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = banner.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
