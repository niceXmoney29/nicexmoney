package com.example.ui.user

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppConfig
import com.example.data.model.GmailSubmission
import com.example.data.model.UserProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.StatusBadge
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.LocalBrandPalette
import com.example.ui.theme.MenuBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SoftIceBlueCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.security.SecureRandom

private val GmailFirstNames = listOf(
    "aaron", "lucas", "mason", "ethan", "logan", "jacob", "caleb", "noah",
    "liam", "owen", "wyatt", "henry", "leo", "jack", "eli", "adam",
    "maya", "zara", "nora", "mila", "aria", "chloe", "ella", "ruby",
    "david", "daniel", "james", "ryan", "kevin", "jason", "brian", "alex"
)

private val GmailLastNames = listOf(
    "walton", "carter", "brooks", "foster", "parker", "turner", "reed", "hayes",
    "myers", "ford", "cole", "mills", "bennett", "price", "grant", "ross",
    "wright", "blake", "ward", "bell", "cook", "hill", "king", "young"
)

private const val PASS_UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"
private const val PASS_LOWER = "abcdefghjkmnpqrstuvwxyz"
private const val PASS_DIGITS = "23456789"
private val GmailSecureRandom = SecureRandom()

private fun generateGmailPair(): Pair<String, String> {
    val first = GmailFirstNames[GmailSecureRandom.nextInt(GmailFirstNames.size)]
    val last = GmailLastNames[GmailSecureRandom.nextInt(GmailLastNames.size)]
    val num = 10000 + GmailSecureRandom.nextInt(89999)
    val email = "$first$num$last@gmail.com"

    val allChars = PASS_UPPER + PASS_LOWER + PASS_DIGITS
    val chars = CharArray(10)
    chars[0] = PASS_UPPER[GmailSecureRandom.nextInt(PASS_UPPER.length)]
    chars[1] = PASS_UPPER[GmailSecureRandom.nextInt(PASS_UPPER.length)]
    chars[2] = PASS_UPPER[GmailSecureRandom.nextInt(PASS_UPPER.length)]
    chars[3] = PASS_UPPER[GmailSecureRandom.nextInt(PASS_UPPER.length)]
    chars[4] = PASS_LOWER[GmailSecureRandom.nextInt(PASS_LOWER.length)]
    chars[5] = PASS_LOWER[GmailSecureRandom.nextInt(PASS_LOWER.length)]
    chars[6] = PASS_LOWER[GmailSecureRandom.nextInt(PASS_LOWER.length)]
    chars[7] = PASS_UPPER[GmailSecureRandom.nextInt(PASS_UPPER.length)]
    chars[8] = PASS_UPPER[GmailSecureRandom.nextInt(PASS_UPPER.length)]
    chars[9] = PASS_DIGITS[GmailSecureRandom.nextInt(PASS_DIGITS.length)]
    // Lightly mix middle characters so passwords look natural and strong
    for (i in 0 until 2) {
        val pos = 2 + GmailSecureRandom.nextInt(6)
        chars[pos] = allChars[GmailSecureRandom.nextInt(allChars.length)]
    }
    return email to String(chars)
}

@Composable
fun GmailSellScreen(
    profile: UserProfile,
    appConfig: AppConfig,
    submissions: List<GmailSubmission>,
    onBack: () -> Unit,
    onSubmitGmail: (
        user: UserProfile,
        email: String,
        password: String,
        rewardAmount: Long,
        onDone: (Result<Unit>) -> Unit
    ) -> Unit
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val topFeedback = LocalTopFeedback.current

    var currentPair by remember { mutableStateOf(generateGmailPair()) }
    var isSubmitting by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    val brand = LocalBrandPalette.current
    val primaryPink = brand.primary
    val deepPink = brand.primaryDark
    val softBlushBg = brand.primarySoft
    val orangeBg = Color(0xFFFFF4E6)
    val orangeBorder = Color(0xFFFFB74D)
    val orangeText = Color(0xFFC2410C)

    val rateAmount = appConfig.gmailReward.coerceAtLeast(0L)
    val dailyLimit = appConfig.gmailDailyLimit.coerceAtLeast(1L)
    val reportTime = appConfig.gmailReportTime.ifBlank { "20-24 ঘন্টা" }
    val instructionText = appConfig.gmailInstruction.ifBlank {
        "জিমেইল জমা দেওয়ার পর অবশ্যই আপনার মোবাইল থেকে জিমেইল অ্যাকাউন্টটি লগআউট করে দিন। লগআউট না করলে অ্যাকাউন্টটি রিজেক্ট হতে পারে।"
    }
    val tickerText = appConfig.gmailNoticeMessage.trim()
    val pendingCount = remember(submissions) { submissions.count { it.status == "PENDING" } }
    val approvedCount = remember(submissions) { submissions.count { it.status == "APPROVED" } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFF5F8), Color(0xFFF3F6FC), Color(0xFFEAF1FF))
                )
            )
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Header Row: Back + Title + Rate Chip
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFF8BBD0)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.testTag("gmail_back_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backToHome,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.backToHome,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = primaryPink,
                        shadowElevation = 3.dp
                    ) {
                        Text(
                            text = if (isBn) "প্রতি জিমেইল: ৳$rateAmount" else "Per Gmail: ৳$rateAmount",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Website-Matched Gmail Sell Tutorial Card (with Play button opening youtubeUrl)
            item {
                Surface(
                    onClick = {
                        val url = appConfig.youtubeUrl.trim().ifBlank { "https://www.youtube.com/" }
                        openExternalUrl(context, url)
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F5)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).testTag("gmail_tutorial_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFFFECEF))
                        ) {
                            Text(
                                text = "M",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFFEA4335),
                                fontWeight = FontWeight.Black
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "জিমেইল সেল টিউটোরিয়াল" else "Gmail Sell Tutorial",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isBn) "কীভাবে সঠিকভাবে জিমেইল জমা দেবেন দেখুন" else "Watch how to submit Gmail properly",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(primaryPink)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Watch tutorial",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Website-Matched Vibrant Magenta Hero Card (রেট, লিমিট, জমা)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(primaryPink, deepPink)))
                        .padding(18.dp)
                ) {
                    Column {
                        Text(
                            text = if (isBn) "আনলিমিটেড জিমেইল সেল" else "Unlimited Gmail Sell",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isBn) {
                                "পেন্ডিং: $pendingCount টি • অ্যাপ্রুভড: $approvedCount টি"
                            } else {
                                "Pending: $pendingCount • Approved: $approvedCount"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                Triple(if (isBn) "রেট" else "Rate", "৳$rateAmount", Modifier.weight(1f)),
                                Triple(if (isBn) "লিমিট" else "Limit", dailyLimit.toString(), Modifier.weight(1f)),
                                Triple(if (isBn) "জমা" else "Sent", submissions.size.toString(), Modifier.weight(1f))
                            ).forEach { (lbl, valTxt, mod) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.18f),
                                    modifier = mod
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                    ) {
                                        Text(
                                            text = valTxt,
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                            color = Color.White,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Soft #EFF4FF "⚡ দ্রুত জমা দিন" Header Strip
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftIceBlueCard,
                    border = BorderStroke(1.dp, Color(0xFFD5E1F5)),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = primaryPink,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "দ্রুত জমা দিন" else "Quick Submit",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Live Running Notice Ticker (Admin controllable)
            if (tickerText.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = softBlushBg,
                        border = BorderStroke(1.dp, primaryPink.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .testTag("gmail_notice_ticker")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = null,
                                tint = primaryPink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tickerText,
                                style = MaterialTheme.typography.bodySmall,
                                color = deepPink,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.weight(1f).basicMarquee(iterations = Int.MAX_VALUE)
                            )
                        }
                    }
                }
            }

            // Orange Logout Instruction Notice Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = orangeBg,
                    border = BorderStroke(1.dp, orangeBorder),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = orangeText,
                            modifier = Modifier.size(20.dp).padding(top = 1.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "জরুরি নির্দেশনা" else "Important Notice",
                                style = MaterialTheme.typography.labelLarge,
                                color = orangeText,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = instructionText,
                                style = MaterialTheme.typography.bodySmall,
                                color = orangeText.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }

            // Disabled Banner if Admin turned off Gmail Sell
            if (!appConfig.enableGmailSell) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFEBEE),
                        border = BorderStroke(1.dp, Color(0xFFEF9A9A)),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                    ) {
                        Text(
                            text = if (isBn) {
                                "অ্যাডমিন সাময়িকভাবে জিমেইল সেল বন্ধ রেখেছেন। কিছুক্ষণ পর আবার চেষ্টা করুন।"
                            } else {
                                "Gmail Sell is temporarily paused by admin. Please check back soon."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFC62828),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(16.dp)
                        )
                    }
                }
            }

            // Main Generated Credentials Card (Gmail + Password with Copy Buttons)
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                ) {
                    GmailCopyFieldCard(
                        label = if (isBn) "জিমেইল ঠিকানা" else "Gmail Address",
                        value = currentPair.first,
                        copyLabel = if (isBn) "কপি" else "Copy",
                        onCopy = {
                            copyToClipboard(
                                context,
                                "Gmail",
                                currentPair.first,
                                if (isBn) "জিমেইল কপি হয়েছে!" else "Gmail copied!",
                                showToast = false
                            )
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            topFeedback(if (isBn) "জিমেইল কপি হয়েছে!" else "Gmail copied!", true)
                        },
                        buttonTestTag = "gmail_copy_email_btn"
                    )

                    GmailCopyFieldCard(
                        label = if (isBn) "পাসওয়ার্ড" else "Password",
                        value = currentPair.second,
                        copyLabel = if (isBn) "কপি" else "Copy",
                        onCopy = {
                            copyToClipboard(
                                context,
                                "Password",
                                currentPair.second,
                                if (isBn) "পাসওয়ার্ড কপি হয়েছে!" else "Password copied!",
                                showToast = false
                            )
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            topFeedback(if (isBn) "পাসওয়ার্ড কপি হয়েছে!" else "Password copied!", true)
                        },
                        buttonTestTag = "gmail_copy_password_btn"
                    )
                }
            }

            // Dashed Report Time Card (matching screenshot)
            item {
                val dashColor = Color(0xFFF48FB1)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(softBlushBg)
                        .drawBehind {
                            drawRoundRect(
                                color = dashColor,
                                style = Stroke(
                                    width = 3f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                ),
                                cornerRadius = CornerRadius(16.dp.toPx())
                            )
                        }
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MenuBlue)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "রিপোর্ট টাইম: $reportTime" else "Report Time: $reportTime",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isBn) {
                                    "এই সময়ের মধ্যে আপনার একাউন্ট চেক করে ব্যালেন্স যোগ করা হবে।"
                                } else {
                                    "Your account will be checked and credited within this time."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Action Buttons: Skip ("বাদ দিন") + Submit ("জমা দিন")
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            currentPair = generateGmailPair()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, Color(0xFFCBD5E1)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("gmail_skip_btn")
                    ) {
                        Text(
                            text = if (isBn) "বাদ দিন" else "Skip",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Button(
                        onClick = {
                            if (!appConfig.enableGmailSell) {
                                topFeedback(
                                    if (isBn) "জিমেইল সেল এখন বন্ধ আছে" else "Gmail Sell is currently disabled",
                                    false
                                )
                                return@Button
                            }
                            isSubmitting = true
                            val submittingEmail = currentPair.first
                            val submittingPass = currentPair.second
                            onSubmitGmail(profile, submittingEmail, submittingPass, rateAmount) { res ->
                                isSubmitting = false
                                if (res.isSuccess) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    topFeedback(
                                        if (isBn) "জিমেইল সফলভাবে জমা হয়েছে! নতুন জিমেইল তৈরি হলো।" else "Gmail submitted! Ready for next one.",
                                        true
                                    )
                                    currentPair = generateGmailPair()
                                } else {
                                    topFeedback(
                                        res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg,
                                        false
                                    )
                                }
                            }
                        },
                        enabled = !isSubmitting && appConfig.enableGmailSell,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryPink,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("gmail_submit_btn")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = if (isBn) "জমা দিন" else "Submit",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // History Button ("জিমেইল হিস্ট্রি দেখুন")
            item {
                Surface(
                    onClick = { showHistoryDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .height(50.dp)
                        .testTag("gmail_history_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) {
                                "জিমেইল হিস্ট্রি দেখুন (${submissions.size})"
                            } else {
                                "View Gmail History (${submissions.size})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Footer reminder
            item {
                Text(
                    text = if (isBn) {
                        "জিমেইল জমা দেওয়ার আগে ভালো করে মিলিয়ে নিন। ভুল পাসওয়ার্ড বা লগআউট না করলে রিজেক্ট হবে।"
                    } else {
                        "Double-check before submitting. Wrong passwords or accounts not logged out will be rejected."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = {
                Text(
                    text = if (isBn) "জিমেইল জমার হিস্ট্রি" else "Gmail Submission History",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (submissions.isEmpty()) {
                    Text(
                        text = if (isBn) "এখনো কোনো জিমেইল জমা দেননি।" else "No Gmail submissions yet.",
                        color = TextSecondary
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        submissions.take(20).forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = item.email,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        StatusBadge(item.status)
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${formatBdt(item.rewardAmount)} • ${formatTimestamp(item.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    if (!item.adminNote.isNullOrBlank()) {
                                        Text(
                                            text = item.adminNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = primaryPink
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text(strings.okBtn)
                }
            }
        )
    }
}

@Composable
private fun GmailCopyFieldCard(
    label: String,
    value: String,
    copyLabel: String,
    onCopy: () -> Unit,
    buttonTestTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 17.sp
                ),
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                onClick = onCopy,
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFE8ECF2),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(buttonTestTag)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = copyLabel,
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = copyLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
