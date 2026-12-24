package com.example.ui.user

import android.graphics.Paint
import android.graphics.Typeface
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.data.repository.DefaultCatalog
import com.example.i18n.LocalStrings
import com.example.ui.components.ActionSuccessDialog
import com.example.ui.components.LocalTopFeedback
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale
import kotlin.random.Random

private data class CaptchaCharSpec(
    val char: Char,
    val angleDeg: Float,
    val yOffsetFactor: Float
)

private data class CaptchaChallenge(
    val code: String,
    val glyphs: List<CaptchaCharSpec>,
    val seed: Int
)

private const val CAPTCHA_CHARSET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

private fun generateCaptchaChallenge(seed: Int): CaptchaChallenge {
    val rnd = Random(System.nanoTime() + seed * 7919L)
    val glyphs = List(6) {
        val ch = CAPTCHA_CHARSET[rnd.nextInt(CAPTCHA_CHARSET.length)]
        val angle = rnd.nextFloat() * 20f - 10f
        val yOffset = rnd.nextFloat() * 0.14f - 0.07f
        CaptchaCharSpec(ch, angle, yOffset)
    }
    val code = glyphs.joinToString("") { it.char.toString() }
    return CaptchaChallenge(code = code, glyphs = glyphs, seed = seed)
}

@Composable
fun CaptchaTypingScreen(
    profile: UserProfile,
    todayDate: String,
    onBack: () -> Unit,
    onSubmitSolve: ((Result<Long>) -> Unit) -> Unit,
    onClaimDailyBonus: ((Result<Long>) -> Unit) -> Unit,
    onConvertCoins: ((Result<Long>) -> Unit) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current
    val haptic = LocalHapticFeedback.current
    val numberFmt = remember { NumberFormat.getNumberInstance(Locale.US) }

    var challengeSeed by remember { mutableIntStateOf(1) }
    var challenge by remember(challengeSeed) { mutableStateOf(generateCaptchaChallenge(challengeSeed)) }
    var typedInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }

    var optimisticFloorCoins by remember(profile.userId) { mutableLongStateOf(0L) }
    var optimisticFloorTodayCount by remember(profile.userId, todayDate) { mutableLongStateOf(0L) }
    var optimisticBonusDate by remember(profile.userId) { mutableStateOf<String?>(null) }
    var isClaimingBonus by remember { mutableStateOf(false) }
    var isConverting by remember { mutableStateOf(false) }

    var successDialogData by remember { mutableStateOf<Triple<String, String, String?>?>(null) }

    val rawTodayCount = if (profile.captchaLastDate == todayDate) {
        profile.captchaDailyCount.coerceAtLeast(0L)
    } else {
        0L
    }
    val todayCount = maxOf(rawTodayCount, optimisticFloorTodayCount)
    val displayedCoins = maxOf(profile.typingCoins.coerceAtLeast(0L), optimisticFloorCoins)
    val bonusClaimedToday = profile.captchaLastBonusDate == todayDate || optimisticBonusDate == todayDate
    val isActiveAccount = profile.status == "ACTIVE"

    val submitCurrentCaptcha: () -> Unit = submit@{
        if (!isActiveAccount) return@submit
        val normalized = typedInput.trim().uppercase()
        if (normalized != challenge.code) {
            inputError = strings.captchaWrongInput
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            topFeedback(strings.captchaWrongInput, false)
            return@submit
        }
        // Zero-latency instant UI transition + top checkmark pill + optimistic coin increment
        inputError = null
        typedInput = ""
        challengeSeed++
        optimisticFloorCoins = maxOf(optimisticFloorCoins, profile.typingCoins.coerceAtLeast(0L)) +
            DefaultCatalog.CAPTCHA_REWARD_COINS
        optimisticFloorTodayCount = maxOf(optimisticFloorTodayCount, rawTodayCount) + 1L
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        topFeedback(strings.captchaCoinAddedToast, true)

        onSubmitSolve { result ->
            result.onFailure { err ->
                optimisticFloorCoins = (optimisticFloorCoins - DefaultCatalog.CAPTCHA_REWARD_COINS)
                    .coerceAtLeast(profile.typingCoins.coerceAtLeast(0L))
                optimisticFloorTodayCount = (optimisticFloorTodayCount - 1L)
                    .coerceAtLeast(rawTodayCount)
                val msg = err.localizedMessage ?: strings.actionFailedMsg
                topFeedback(msg, false)
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        // Compact Back Row
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp)
            ) {
                Surface(
                    onClick = onBack,
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.24f),
                    modifier = Modifier.testTag("captcha_back_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backToHome,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.backToHome,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = strings.menuCaptchaTyping,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Top Gold Gradient Banner: TOTAL TYPING COINS + Convert (1000=৳1)
        item {
            val bannerShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .shadow(8.dp, bannerShape)
                    .clip(bannerShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFEA1E63), Color(0xFFC6004F))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = strings.typingCoinsLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = strings.typingCoinsLabel,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = numberFmt.format(displayedCoins),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.testTag("typing_coins_value")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isConverting || !isActiveAccount) return@Button
                            if (displayedCoins < DefaultCatalog.COINS_PER_BDT) {
                                topFeedback(strings.needMoreCoinsToast, false)
                                return@Button
                            }
                            isConverting = true
                            onConvertCoins { result ->
                                isConverting = false
                                result.onSuccess { bdtAdded ->
                                    optimisticFloorCoins = 0L
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    topFeedback("${strings.coinConvertSuccessTitle} (+৳$bdtAdded)", true)
                                    successDialogData = Triple(
                                        strings.coinConvertSuccessTitle,
                                        strings.coinConvertSuccessSubtitle,
                                        "+৳$bdtAdded"
                                    )
                                }.onFailure { err ->
                                    topFeedback(err.localizedMessage ?: strings.actionFailedMsg, false)
                                }
                            }
                        },
                        enabled = !isConverting && isActiveAccount,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFFD10053)
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("captcha_convert_btn")
                    ) {
                        if (isConverting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Autorenew,
                                contentDescription = strings.convertCoinsBtn,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.convertCoinsBtn,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Main White Type & Earn Card (matches Screenshot_20261209_095010)
        item {
            val cardShape = RoundedCornerShape(22.dp)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .shadow(10.dp, cardShape)
                    .clip(cardShape)
                    .background(Color.White)
                    .padding(horizontal = 18.dp, vertical = 20.dp)
            ) {
                // Header: Keyboard Icon + Type & Earn
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = strings.captchaTitle,
                        tint = Color(0xFFD10053),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.captchaTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFD10053),
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = strings.captchaSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Dark Geometric Hex-Grid Captcha Display Box + Corner Refresh
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 310.dp)
                        .height(112.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFC6004F))
                        .border(1.5.dp, Color(0xFFF8C6DA), RoundedCornerShape(14.dp))
                        .testTag("captcha_canvas_box")
                ) {
                    CaptchaCanvas(
                        challenge = challenge,
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = {
                            challengeSeed++
                            typedInput = ""
                            inputError = null
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(48.dp)
                            .testTag("captcha_refresh_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Captcha",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Rounded Centered Input Box
                OutlinedTextField(
                    value = typedInput,
                    onValueChange = { value ->
                        typedInput = value.filter { it.isLetterOrDigit() }.take(8)
                        inputError = null
                    },
                    placeholder = {
                        Text(
                            text = strings.captchaInputHint,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = TextPrimary,
                        letterSpacing = 2.sp
                    ),
                    singleLine = true,
                    isError = inputError != null,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFD10053),
                        unfocusedBorderColor = Color(0xFFE2E8F0),
                        focusedContainerColor = Color(0xFFFAFAFC),
                        unfocusedContainerColor = Color(0xFFFAFAFC)
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitCurrentCaptcha() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("captcha_input_field")
                )

                if (inputError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = inputError.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonError,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Amber Daily Progress Pill: "আজকের সম্পন্ন: X / 20"
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFEE9F2),
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("captcha_progress_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = Color(0xFFD10053),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${strings.captchaTodayProgress}: $todayCount • ${strings.captchaUnlimitedLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFD10053),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Action Row: SUBMIT & GET 100 COINS + Daily Bonus
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = submitCurrentCaptcha,
                        enabled = isActiveAccount,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD10053),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFD10053).copy(alpha = 0.45f),
                            disabledContentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.65f)
                            .height(62.dp)
                            .testTag("captcha_submit_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.captchaSubmitBtn,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isClaimingBonus || !isActiveAccount || bonusClaimedToday) return@Button
                            isClaimingBonus = true
                            onClaimDailyBonus { result ->
                                isClaimingBonus = false
                                result.onSuccess { bonusCoins ->
                                    optimisticBonusDate = todayDate
                                    optimisticFloorCoins = maxOf(optimisticFloorCoins, profile.typingCoins.coerceAtLeast(0L)) + bonusCoins
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    topFeedback("${strings.captchaBonusSuccessTitle} (+$bonusCoins)", true)
                                    successDialogData = Triple(
                                        strings.captchaBonusSuccessTitle,
                                        strings.captchaBonusSuccessSubtitle,
                                        "+$bonusCoins ${strings.coinsUnit}"
                                    )
                                }.onFailure { err ->
                                    topFeedback(err.localizedMessage ?: strings.actionFailedMsg, false)
                                }
                            }
                        },
                        enabled = !isClaimingBonus && isActiveAccount && !bonusClaimedToday,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFEE9F2),
                            contentColor = Color(0xFFD10053),
                            disabledContainerColor = Color(0xFFF8F9FB),
                            disabledContentColor = TextSecondary
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 5.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp)
                            .testTag("captcha_bonus_btn")
                    ) {
                        if (isClaimingBonus) {
                            CircularProgressIndicator(
                                color = Color(0xFF1E293B),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (bonusClaimedToday) strings.captchaBonusClaimedBtn else strings.captchaDailyBonusBtn,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    successDialogData?.let { (title, subtitle, amountLabel) ->
        ActionSuccessDialog(
            title = title,
            subtitle = subtitle,
            amountText = amountLabel,
            onDismiss = { successDialogData = null }
        )
    }
}

@Composable
private fun CaptchaCanvas(
    challenge: CaptchaChallenge,
    modifier: Modifier = Modifier
) {
    val gridColor = Color(0xFFEA1E63).copy(alpha = 0.55f)
    val noiseColor = Color(0xFFFEE9F2).copy(alpha = 0.25f)
    val shadowArgb = remember { Color(0xFF9D174D).toArgb() }
    val yellowArgb = remember { Color.White.toArgb() }
    val captchaTypeface = remember { Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD_ITALIC) }
    val shadowPaint = remember(captchaTypeface, shadowArgb) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = shadowArgb
            typeface = captchaTypeface
            textSkewX = -0.22f
            textAlign = Paint.Align.CENTER
        }
    }
    val mainPaint = remember(captchaTypeface, yellowArgb) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = yellowArgb
            typeface = captchaTypeface
            textSkewX = -0.22f
            textAlign = Paint.Align.CENTER
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Geometric isometric/hex-like grid pattern
        val stepX = w / 6f
        val stepY = h / 3f
        var x = 0f
        while (x <= w + stepX) {
            drawLine(
                color = gridColor,
                start = Offset(x, 0f),
                end = Offset(x - stepX * 0.6f, h),
                strokeWidth = 2f
            )
            drawLine(
                color = gridColor,
                start = Offset(x - stepX * 0.6f, 0f),
                end = Offset(x, h),
                strokeWidth = 2f
            )
            x += stepX
        }
        var y = stepY
        while (y < h) {
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 2f
            )
            y += stepY
        }

        // Faint subtle noise strokes
        drawLine(
            color = noiseColor,
            start = Offset(w * 0.08f, h * 0.72f),
            end = Offset(w * 0.92f, h * 0.28f),
            strokeWidth = 2.5f
        )

        val glyphSize = h * 0.44f
        shadowPaint.textSize = glyphSize
        mainPaint.textSize = glyphSize

        val count = challenge.glyphs.size
        val horizontalMargin = w * 0.14f
        val usableWidth = w - (horizontalMargin * 2f)
        val slotW = usableWidth / (count - 1).coerceAtLeast(1)
        val baselineY = (h * 0.65f)

        val native = drawContext.canvas.nativeCanvas
        challenge.glyphs.forEachIndexed { idx, glyph ->
            val cx = horizontalMargin + idx * slotW
            val cy = baselineY + (glyph.yOffsetFactor * h)
            native.save()
            native.rotate(glyph.angleDeg, cx, cy - h * 0.14f)
            native.drawText(glyph.char.toString(), cx + 5f, cy + 5f, shadowPaint)
            native.drawText(glyph.char.toString(), cx, cy, mainPaint)
            native.restore()
        }
    }
}
