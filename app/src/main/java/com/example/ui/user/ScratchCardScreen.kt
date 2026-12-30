package com.example.ui.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScratchPlay
import com.example.data.model.UserProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.formatTimestamp
import com.example.ui.components.formatWalletBdt
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalBrandPalette
import com.example.ui.theme.SoftIceBlueCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.random.Random

private const val SCRATCH_CARD_COST_BDT = 10L
private val VALID_SCRATCH_WEIGHTS = listOf(
    1L to 22,
    2L to 22,
    5L to 20,
    8L to 12,
    10L to 10,
    15L to 6,
    20L to 4,
    25L to 3,
    50L to 1
)

private fun pickWeightedScratchPrize(): Long {
    val totalWeight = VALID_SCRATCH_WEIGHTS.sumOf { it.second }
    var roll = Random.nextInt(totalWeight)
    for ((prize, weight) in VALID_SCRATCH_WEIGHTS) {
        roll -= weight
        if (roll < 0) return prize
    }
    return 5L
}

private data class ScratchStrokePoint(val start: Offset, val end: Offset)

@Composable
fun ScratchCardScreen(
    profile: UserProfile,
    scratchPlays: List<ScratchPlay>,
    onBack: () -> Unit,
    onGoDeposit: () -> Unit,
    onBuyCards: (qty: Int, onDone: (Result<Unit>) -> Unit) -> Unit,
    onClaimCard: (userName: String, prizeAmount: Long, onDone: (Result<Long>) -> Unit) -> Unit
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    val brand = LocalBrandPalette.current
    val haptic = LocalHapticFeedback.current
    val topFeedback = LocalTopFeedback.current

    val credits = profile.scratchCredits.coerceAtLeast(0L)
    var showBuyDialog by remember { mutableStateOf(false) }
    var pendingPrize by remember { mutableStateOf<Long?>(null) }
    var claimedPrize by remember { mutableStateOf<Long?>(null) }
    var isClaiming by remember { mutableStateOf(false) }
    var scratchSeed by remember { mutableIntStateOf(0) }
    val scratchStrokes = remember(scratchSeed) { mutableStateListOf<ScratchStrokePoint>() }
    val hitCells = remember(scratchSeed) { mutableSetOf<Int>() }

    LaunchedEffect(credits) {
        if (credits > 0L && pendingPrize == null && claimedPrize == null) {
            pendingPrize = pickWeightedScratchPrize()
        }
    }

    val activePrize = claimedPrize ?: pendingPrize ?: 5L

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        // Back Pill Row
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            ) {
                Surface(
                    onClick = onBack,
                    shape = RoundedCornerShape(50),
                    color = SoftIceBlueCard,
                    border = BorderStroke(1.dp, Color(0xFFD5E1F5)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("scratch_back_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backToHome,
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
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

        // Vibrant Magenta Balance Card with white pill "কার্ড কিনুন" button (exact screenshot match)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = brand.primaryGlow, spotColor = brand.primaryGlow)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(brand.primary, brand.primaryDark)))
            ) {
                // Soft translucent decorative circles
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 34.dp, y = (-36).dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                )
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = (-18).dp, y = 32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBn) "বর্তমান ব্যালেন্স" else "Current Balance",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.92f),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatWalletBdt(profile.balance, profile.balancePoisha),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Surface(
                        onClick = { showBuyDialog = true },
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        shadowElevation = 6.dp,
                        modifier = Modifier.testTag("scratch_buy_pill_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddShoppingCart,
                                contentDescription = null,
                                tint = brand.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBn) "কার্ড কিনুন" else "Buy Card",
                                style = MaterialTheme.typography.labelLarge,
                                color = brand.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // Soft #EDF3FC "আপনার স্ক্র্যাচ কার্ডসমূহ" Card (exact screenshot match)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SoftIceBlueCard,
                border = BorderStroke(1.dp, Color(0xFFDCE6F7)),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = brand.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isBn) "আপনার স্ক্র্যাচ কার্ডসমূহ" else "Your Scratch Cards",
                                style = MaterialTheme.typography.titleMedium,
                                color = brand.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        if (credits > 0L) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = brand.primarySoft,
                                border = BorderStroke(1.dp, brand.primaryBorder)
                            ) {
                                Text(
                                    text = if (isBn) "অব্যবহৃত: $credits টি" else "$credits Left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.primaryDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    val claimNow: () -> Unit = {
                        if (!isClaiming && credits >= 1L && claimedPrize == null) {
                            isClaiming = true
                            val prizeToClaim = pendingPrize ?: pickWeightedScratchPrize()
                            onClaimCard(profile.name, prizeToClaim) { res ->
                                isClaiming = false
                                if (res.isSuccess) {
                                    val won = res.getOrDefault(prizeToClaim)
                                    claimedPrize = won
                                    pendingPrize = null
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    topFeedback(
                                        if (isBn) "অভিনন্দন! আপনি ৳$won জিতেছেন!" else "Congratulations! You won ৳$won!",
                                        true
                                    )
                                } else {
                                    topFeedback(
                                        res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg,
                                        false
                                    )
                                }
                            }
                        }
                    }

                    when {
                        claimedPrize != null -> {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                border = BorderStroke(2.dp, EmeraldSuccess.copy(alpha = 0.55f)),
                                shadowElevation = 6.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    Text(
                                        text = if (isBn) "অভিনন্দন! আপনি জিতেছেন" else "Congratulations! You Won",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "+৳${claimedPrize}.00",
                                        style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.Black
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    if (credits > 0L) {
                                        Button(
                                            onClick = {
                                                claimedPrize = null
                                                pendingPrize = pickWeightedScratchPrize()
                                                scratchSeed++
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = brand.primary, contentColor = Color.White),
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("scratch_next_card_btn")
                                        ) {
                                            Text(
                                                text = if (isBn) "আরেকটি কার্ড ঘষুন ($credits টি বাকি)" else "Scratch Next Card ($credits left)",
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                claimedPrize = null
                                                showBuyDialog = true
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = brand.primary, contentColor = Color.White),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Text(
                                                text = if (isBn) "আরও কার্ড কিনুন" else "Buy More Cards",
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        credits > 0L -> {
                            // Interactive Scratch Foil Card using Compose Canvas BlendMode.Clear
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(196.dp)
                                    .shadow(8.dp, RoundedCornerShape(20.dp))
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.White)
                                    .border(2.dp, brand.primaryBorder, RoundedCornerShape(20.dp))
                            ) {
                                // Underneath Revealed Prize Layer
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxSize().padding(16.dp)
                                ) {
                                    Text(
                                        text = if (isBn) "আপনার পুরস্কার" else "YOUR PRIZE",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "+৳$activePrize.00",
                                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.Black
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isBn) "ঘষে সম্পূর্ণ কার্ড খুলুন" else "Keep scratching to claim",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }

                                // Top Scratchable Foil Layer
                                val foilColorA = brand.primary
                                val foilColorB = brand.primary.copy(alpha = 0.85f)
                                val foilColorC = brand.primaryDark
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                        .pointerInput(scratchSeed, isClaiming) {
                                            if (isClaiming) return@pointerInput
                                            var lastPos: Offset? = null
                                            detectDragGestures(
                                                onDragStart = { start -> lastPos = start },
                                                onDragEnd = { lastPos = null },
                                                onDragCancel = { lastPos = null },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    val cur = change.position
                                                    val prev = lastPos ?: cur
                                                    scratchStrokes.add(ScratchStrokePoint(prev, cur))
                                                    lastPos = cur

                                                    val col = ((cur.x / size.width.coerceAtLeast(1)) * 10).toInt().coerceIn(0, 9)
                                                    val row = ((cur.y / size.height.coerceAtLeast(1)) * 6).toInt().coerceIn(0, 5)
                                                    hitCells.add(row * 10 + col)
                                                    if (hitCells.size >= 24 && !isClaiming) {
                                                        claimNow()
                                                    }
                                                }
                                            )
                                        }
                                        .testTag("scratch_foil_canvas")
                                ) {
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            listOf(foilColorA, foilColorB, foilColorC)
                                        )
                                    )
                                    // Subtle shimmer diagonal stripes
                                    for (i in 0..8) {
                                        val startX = i * (size.width / 6f) - 40f
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.14f),
                                            start = Offset(startX, 0f),
                                            end = Offset(startX + 90f, size.height),
                                            strokeWidth = 18f
                                        )
                                    }
                                    scratchStrokes.forEach { s ->
                                        drawLine(
                                            color = Color.Transparent,
                                            start = s.start,
                                            end = s.end,
                                            strokeWidth = 64f,
                                            cap = StrokeCap.Round,
                                            blendMode = BlendMode.Clear
                                        )
                                    }
                                }

                                // Hint text overlay when barely scratched
                                if (scratchStrokes.size < 4 && !isClaiming) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CardGiftcard,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (isBn) "আঙুল দিয়ে ঘষে পুরস্কার দেখুন!" else "Scratch here to reveal prize!",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedButton(
                                onClick = claimNow,
                                enabled = !isClaiming,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, brand.primary),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("scratch_reveal_btn")
                            ) {
                                if (isClaiming) {
                                    CircularProgressIndicator(color = brand.primary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                } else {
                                    Text(
                                        text = if (isBn) "পুরস্কার দেখুন" else "Reveal Prize",
                                        color = brand.primary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        else -> {
                            // Empty Box-Heart State (exact match to screenshot!)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFFE3EAF6))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (isBn) {
                                    "আপনার কাছে কোনো অব্যবহৃত কার্ড নেই!"
                                } else {
                                    "You have no unused scratch cards!"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            Box(
                                modifier = Modifier
                                    .shadow(8.dp, RoundedCornerShape(14.dp), ambientColor = brand.primaryGlow, spotColor = brand.primaryGlow)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(brand.primaryDark)
                                    .padding(bottom = 3.dp)
                            ) {
                                Button(
                                    onClick = { showBuyDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = brand.primary, contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 12.dp),
                                    modifier = Modifier.height(48.dp).testTag("scratch_buy_now_btn")
                                ) {
                                    Text(
                                        text = if (isBn) "এখনই কিনুন" else "Buy Now",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // Soft #EDF3FC "গ্লোবাল উইনার লিস্ট" Card backed by real Firestore scratch_plays
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SoftIceBlueCard,
                border = BorderStroke(1.dp, Color(0xFFDCE6F7)),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = Color(0xFF1D5BF5),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "গ্লোবাল উইনার লিস্ট" else "Global Winner List",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    if (scratchPlays.isEmpty()) {
                        Text(
                            text = if (isBn) {
                                "এখনো কোনো উইনার নেই — প্রথম কার্ড কিনে ঘষে জিতে নিন!"
                            } else {
                                "No winners yet — buy a scratch card and be the first!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)
                        )
                    }
                }
            }
        }

        items(scratchPlays.take(30), key = { it.id }) { play ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SoftIceBlueCard,
                border = BorderStroke(1.dp, Color(0xFFE0E8F6)),
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(brand.primarySoft)
                                .border(2.dp, brand.primaryBorder, CircleShape)
                        ) {
                            Text(
                                text = play.userName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U",
                                style = MaterialTheme.typography.titleMedium,
                                color = brand.primary,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = play.userName.ifBlank { "Member" },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatTimestamp(play.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldSuccess
                    ) {
                        Text(
                            text = "+ ৳${play.prizeAmount}.00",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 13.sp
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }

    if (showBuyDialog) {
        BuyScratchCardsDialog(
            balance = profile.balance,
            isBn = isBn,
            onDismiss = { showBuyDialog = false },
            onGoDeposit = {
                showBuyDialog = false
                onGoDeposit()
            },
            onConfirmBuy = { qty, done ->
                onBuyCards(qty) { res ->
                    done(res)
                    if (res.isSuccess) {
                        showBuyDialog = false
                        claimedPrize = null
                        if (pendingPrize == null) pendingPrize = pickWeightedScratchPrize()
                        scratchSeed++
                        topFeedback(
                            if (isBn) "${qty}টি স্ক্র্যাচ কার্ড কেনা হয়েছে! এখন ঘষে জিতে নিন।" else "$qty scratch card(s) added! Scratch now.",
                            true
                        )
                    } else {
                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                    }
                }
            }
        )
    }
}

@Composable
private fun BuyScratchCardsDialog(
    balance: Long,
    isBn: Boolean,
    onDismiss: () -> Unit,
    onGoDeposit: () -> Unit,
    onConfirmBuy: (qty: Int, onDone: (Result<Unit>) -> Unit) -> Unit
) {
    val brand = LocalBrandPalette.current
    var qty by remember { mutableIntStateOf(1) }
    var isBuying by remember { mutableStateOf(false) }
    val totalCost = qty * SCRATCH_CARD_COST_BDT
    val canAfford = balance >= totalCost

    AlertDialog(
        onDismissRequest = { if (!isBuying) onDismiss() },
        title = {
            Text(
                text = if (isBn) "স্ক্র্যাচ কার্ড কিনুন" else "Buy Scratch Cards",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isBn) {
                        "বর্তমান ব্যালেন্স: ৳$balance • প্রতি কার্ড ৳$SCRATCH_CARD_COST_BDT"
                    } else {
                        "Balance: ৳$balance • ৳$SCRATCH_CARD_COST_BDT per card"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                // Preset Quantities (1, 2, 5, 10)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(1, 2, 5, 10).forEach { preset ->
                        val selected = qty == preset
                        Surface(
                            onClick = { qty = preset },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) brand.primarySoft else Color(0xFFF1F5F9),
                            border = BorderStroke(1.5.dp, if (selected) brand.primary else Color(0xFFCBD5E1)),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$preset",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) brand.primary else TextPrimary
                                )
                                Text(
                                    text = "৳${preset * SCRATCH_CARD_COST_BDT}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }

                // Stepper (- / qty / +)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = { if (qty > 1) qty-- },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF1F5F9))
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease")
                    }
                    Text(
                        text = if (isBn) "$qty টি কার্ড" else "$qty Card(s)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    IconButton(
                        onClick = { if (qty < 50) qty++ },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(brand.primarySoft)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase", tint = brand.primary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftIceBlueCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = if (isBn) "মোট খরচ" else "Total Cost",
                            fontWeight = FontWeight.Bold,
                            color = TextSecondary
                        )
                        Text(
                            text = "৳$totalCost",
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            color = brand.primary,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                if (!canAfford) {
                    Text(
                        text = if (isBn) "পর্যাপ্ত ব্যালেন্স নেই! আগে ডিপোজিট করুন।" else "Insufficient balance! Please deposit first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.primaryDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBuying) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        },
        confirmButton = {
            if (!canAfford) {
                Button(
                    onClick = onGoDeposit,
                    colors = ButtonDefaults.buttonColors(containerColor = brand.primary, contentColor = Color.White)
                ) {
                    Text(if (isBn) "ডিপোজিট করুন" else "Deposit Now", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = {
                        isBuying = true
                        onConfirmBuy(qty) { isBuying = false }
                    },
                    enabled = !isBuying,
                    colors = ButtonDefaults.buttonColors(containerColor = brand.primary, contentColor = Color.White),
                    modifier = Modifier.testTag("scratch_confirm_buy_btn")
                ) {
                    if (isBuying) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text(if (isBn) "৳$totalCost দিয়ে কিনুন" else "Buy for ৳$totalCost", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    )
}
