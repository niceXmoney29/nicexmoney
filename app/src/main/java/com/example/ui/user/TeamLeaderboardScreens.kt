package com.example.ui.user

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ReferralRecord
import com.example.data.model.UserProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.LocalTopFeedback
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalBrandPalette
import com.example.ui.theme.SoftIceBlueCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Calendar

private data class TeamTier(val id: String, val name: String, val target: Int, val pct: Int)

private val TEAM_TIERS = listOf(
    TeamTier("team_1", "TEAM 1", 10, 1),
    TeamTier("team_2", "TEAM 2", 25, 2),
    TeamTier("team_3", "TEAM 3", 50, 3),
    TeamTier("team_4", "TEAM 4", 100, 5)
)

@Composable
fun MyTeamSystemScreen(
    profile: UserProfile,
    referrals: List<ReferralRecord>,
    depositCommissionPercent: Long,
    onBack: () -> Unit,
    onGoReferralShare: () -> Unit
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    val brand = LocalBrandPalette.current
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current
    val prefs = remember(context) { context.getSharedPreferences("nx_team_prefs", Context.MODE_PRIVATE) }
    var activeTeamId by remember(profile.userId) { mutableStateOf(prefs.getString("active_${profile.userId}", null)) }

    val totalRefs = maxOf(profile.referralCount.toInt(), referrals.size)
    val totalComm = remember(referrals) { referrals.sumOf { it.commissionAmount.coerceAtLeast(0L) } }
    val activeTeam = TEAM_TIERS.firstOrNull { it.id == activeTeamId && totalRefs >= it.target }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                Surface(
                    onClick = onBack,
                    shape = RoundedCornerShape(50),
                    color = SoftIceBlueCard,
                    border = BorderStroke(1.dp, Color(0xFFD5E1F5)),
                    modifier = Modifier.testTag("team_back_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "হোমে ফিরে যান" else "Back to Home",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Active Team Hero Card (exact match to screenshot!)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SoftIceBlueCard,
                border = BorderStroke(1.dp, Color(0xFFDCE6F7)),
                shadowElevation = 5.dp,
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(22.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEDE9FE))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = Color(0xFF7C3AED),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = activeTeam?.name ?: if (isBn) "কোনো টিমে নেই" else "No Active Team",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color(0xFF7C3AED),
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (activeTeam != null) {
                            if (isBn) "অ্যাক্টিভ টিম • ⚡ ${activeTeam.pct}% বোনাস" else "Active Team • ⚡ ${activeTeam.pct}% Bonus"
                        } else {
                            if (isBn) "অ্যাক্টিভ টিম" else "Active Team"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Stats Row
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, brand.primaryBorder.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(Icons.Default.Groups, null, tint = brand.primary, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = totalRefs.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isBn) "মোট রেফারেল" else "Total Referrals",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(Icons.Default.AccountBalanceWallet, null, tint = EmeraldSuccess, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "৳$totalComm",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = EmeraldSuccess
                        )
                        Text(
                            text = if (isBn) "টিম কমিশন আয়" else "Team Commission",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Info note
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = brand.primarySoft,
                border = BorderStroke(1.dp, brand.primaryBorder),
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            ) {
                Text(
                    text = if (isBn) {
                        "আপনার রেফারে কেউ ডিপোজিট করলে অটোমেটিক $depositCommissionPercent% বোনাস পাবেন। রেফার টার্গেট পূরণ করে TEAM আনলক করুন!"
                    } else {
                        "Get an automatic $depositCommissionPercent% bonus when your referral deposits. Hit targets to unlock TEAM tiers!"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = brand.primaryDark,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).padding(top = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(50))
                        .background(brand.primary)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBn) "টিমসমূহ আনলক করুন" else "Unlock Teams",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        items(TEAM_TIERS, key = { it.id }) { tier ->
            val unlocked = totalRefs >= tier.target
            val isActive = activeTeam?.id == tier.id
            val progress = (totalRefs.toFloat() / tier.target.toFloat()).coerceIn(0f, 1f)
            val need = (tier.target - totalRefs).coerceAtLeast(0)

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SoftIceBlueCard,
                border = BorderStroke(1.5.dp, if (isActive) EmeraldSuccess else Color(0xFFDCE6F7)),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (unlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (unlocked) EmeraldSuccess else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tier.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = if (unlocked) TextPrimary else TextSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = brand.primarySoft
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.Bolt, null, tint = brand.primary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${tier.pct}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = brand.primary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isBn) "রেফার: $totalRefs" else "Referrals: $totalRefs",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = brand.primary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (isBn) "টার্গেট: ${tier.target}" else "Target: ${tier.target}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                color = brand.primary,
                                trackColor = Color(0xFFE5E7EB),
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (unlocked) Color(0xFFDCFCE7) else Color(0xFFE8EDF5),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (unlocked) {
                                if (isBn) "অভিনন্দন! ${tier.name} আনলক হয়েছে" else "Unlocked ${tier.name}!"
                            } else {
                                if (isBn) "আরও $need জন রেফার প্রয়োজন" else "Need $need more referrals"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (unlocked) EmeraldSuccess else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (unlocked) {
                                activeTeamId = tier.id
                                prefs.edit().putString("active_${profile.userId}", tier.id).apply()
                                topFeedback(
                                    if (isBn) "${tier.name} অ্যাক্টিভ হয়েছে!" else "${tier.name} activated!",
                                    true
                                )
                            }
                        },
                        enabled = unlocked && !isActive,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isActive) EmeraldSuccess else brand.primary,
                            disabledContainerColor = if (isActive) EmeraldSuccess else Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(
                            text = when {
                                isActive -> if (isBn) "✓ অ্যাক্টিভ টিম" else "✓ Active Team"
                                unlocked -> if (isBn) "${tier.name} এ যুক্ত হন" else "Join ${tier.name}"
                                else -> if (isBn) "লক করা আছে" else "Locked"
                            },
                            color = if (isActive || unlocked) Color.White else TextMuted,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = onGoReferralShare,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = brand.primary, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).height(50.dp)
            ) {
                Text(
                    text = if (isBn) "আমার রেফারেল লিংক শেয়ার করুন" else "Share My Referral Link",
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun DailyMonthlyLeaderboardScreen(
    profile: UserProfile,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    val brand = LocalBrandPalette.current
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            tick = System.currentTimeMillis()
        }
    }

    val (days, hours, mins, secs) = remember(tick) {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, 1)
        }
        val diff = (next.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
        listOf(
            (diff / 86_400_000L),
            (diff % 86_400_000L) / 3_600_000L,
            (diff % 3_600_000L) / 60_000L,
            (diff % 60_000L) / 1000L
        )
    }

    val myRefs = profile.referralCount.toInt()
    val s1Name = if (myRefs > 0) profile.name.ifBlank { "আপনি" } else if (isBn) "খালি আছে" else "Empty"
    val s1Count = myRefs

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                Surface(
                    onClick = onBack,
                    shape = RoundedCornerShape(50),
                    color = SoftIceBlueCard,
                    border = BorderStroke(1.dp, Color(0xFFD5E1F5)),
                    modifier = Modifier.testTag("dm_back_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "হোমে ফিরে যান" else "Back to Home",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Hero Gradient Countdown Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .shadow(10.dp, RoundedCornerShape(24.dp), ambientColor = brand.primaryGlow, spotColor = brand.primaryGlow)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(brand.primary, brand.primaryDark)))
                    .padding(22.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.EmojiEvents, null, tint = Color(0xFFFDE047), modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isBn) "মাসের সেরা রেফারার" else "Monthly Top Referrer",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isBn) "প্রতি মাসে সেরা ৩ জন পাবেন ৳500, ৳200 ও ৳100!" else "Top 3 win ৳500, ৳200 & ৳100 every month!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CountdownBox(days.toString().padStart(2, '0'), if (isBn) "দিন" else "Days", Modifier.weight(1f))
                        CountdownBox(hours.toString().padStart(2, '0'), if (isBn) "ঘণ্টা" else "Hours", Modifier.weight(1f))
                        CountdownBox(mins.toString().padStart(2, '0'), if (isBn) "মিনিট" else "Min", Modifier.weight(1f))
                        CountdownBox(secs.toString().padStart(2, '0'), if (isBn) "সেকেন্ড" else "Sec", Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isBn) {
                            "মাসের ১ তারিখে বোনাস নিজে থেকেই বিজয়ীর ব্যালেন্সে চলে যাবে।"
                        } else {
                            "Rewards are credited automatically on the 1st of each month."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Podium
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SoftIceBlueCard,
                border = BorderStroke(1.dp, Color(0xFFDCE6F7)),
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(18.dp)
                ) {
                    PodiumColumn(
                        rank = if (isBn) "২য়" else "2nd",
                        name = if (isBn) "খালি আছে" else "Empty",
                        count = 0,
                        prize = "৳200",
                        pillarHeight = 104.dp,
                        pillarColor = Color(0xFF94A3B8),
                        isBn = isBn,
                        modifier = Modifier.weight(1f)
                    )
                    PodiumColumn(
                        rank = if (isBn) "১ম" else "1st",
                        name = s1Name,
                        count = s1Count,
                        prize = "৳500",
                        pillarHeight = 138.dp,
                        pillarColor = brand.primary,
                        isBn = isBn,
                        modifier = Modifier.weight(1.1f)
                    )
                    PodiumColumn(
                        rank = if (isBn) "৩য়" else "3rd",
                        name = if (isBn) "খালি আছে" else "Empty",
                        count = 0,
                        prize = "৳100",
                        pillarHeight = 90.dp,
                        pillarColor = Color(0xFFD97706),
                        isBn = isBn,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownBox(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.2f),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Black)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f))
        }
    }
}

@Composable
private fun PodiumColumn(
    rank: String,
    name: String,
    count: Int,
    prize: String,
    pillarHeight: androidx.compose.ui.unit.Dp,
    pillarColor: Color,
    isBn: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(2.dp, pillarColor, CircleShape)
        ) {
            Text(
                text = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                fontWeight = FontWeight.Black,
                color = pillarColor
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
            color = pillarColor,
            modifier = Modifier.fillMaxWidth().height(pillarHeight)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(6.dp)
            ) {
                Text(rank, color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                Text(count.toString(), color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                Text(if (isBn) "রেফার" else "Ref", color = Color.White.copy(alpha = 0.9f), fontSize = 10.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.25f)) {
                    Text(prize, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
        }
    }
}
