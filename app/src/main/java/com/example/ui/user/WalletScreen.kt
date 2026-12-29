package com.example.ui.user

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppConfig
import com.example.data.model.DepositRequest
import com.example.data.model.PaymentMethod
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.ActionSuccessDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.HistoryCheckmarkBadge
import com.example.ui.components.HistorySuccessMessageBanner
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.PaymentMethodLogoBadge
import com.example.ui.components.WithdrawTimelineDetailCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberPending
import com.example.ui.theme.BkashPink
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MenuBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val EmeraldDarkTop = Color(0xFFEC0F65)
private val EmeraldDarkBottom = Color(0xFFC8004E)
private val EmeraldMintBright = Color(0xFFFFFFFF)
private val MintSelectionBorder = Color(0xFFEC0F65)
private val SkyInputIconBlue = Color(0xFFEC0F65)
private val WalletSheetBg = Color(0xFFF8F9FB)

private fun encodeImageUriCompact(context: Context, uri: Uri): String? {
    return try {
        val stream = context.contentResolver.openInputStream(uri) ?: return null
        val original = BitmapFactory.decodeStream(stream)
        stream.close()
        if (original == null) return null
        val maxDim = 480
        val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val w = (original.width * ratio).toInt().coerceAtLeast(1)
        val h = (original.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(original, w, h, true)
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 55, baos)
        val bytes = baos.toByteArray()
        if (bytes.size > 85000) null else Base64.encodeToString(bytes, Base64.NO_WRAP)
    } catch (_: Exception) {
        null
    }
}

private val DhakaClockZone: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")
private val DhakaClockFormatter: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("hh:mm:ss a", Locale.US).apply { timeZone = DhakaClockZone }
}

private fun currentDhakaClockString(): String =
    requireNotNull(DhakaClockFormatter.get()).format(Date())

@Composable
private fun LiveDhakaClockLine(prefix: String) {
    var liveTimeText by remember { mutableStateOf(currentDhakaClockString()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            liveTimeText = currentDhakaClockString()
        }
    }
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White.copy(alpha = 0.92f))) {
                append("$prefix ")
            }
            withStyle(SpanStyle(color = EmeraldMintBright, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")) {
                append(liveTimeText)
            }
        },
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center
    )
}

@Composable
fun WalletScreen(
    initialTab: Int,
    tabSelectionTick: Int = 0,
    profile: UserProfile,
    appConfig: AppConfig,
    deposits: List<DepositRequest>,
    withdrawals: List<WithdrawalRequest>,
    onBack: (() -> Unit)? = null,
    onSubmitDeposit: (
        user: UserProfile,
        method: PaymentMethod,
        paymentNumber: String,
        senderNumber: String,
        amount: Long,
        transactionId: String,
        proofNote: String,
        proofImageBase64: String?,
        onDone: (Result<Unit>) -> Unit
    ) -> Unit,
    onSubmitWithdraw: (
        user: UserProfile,
        method: PaymentMethod,
        accountNumber: String,
        amount: Long,
        pin: String,
        onDone: (Result<Unit>) -> Unit
    ) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val numberFmt = remember { NumberFormat.getNumberInstance(Locale.US) }

    var selectedTab by remember { mutableIntStateOf(initialTab) }
    LaunchedEffect(initialTab, tabSelectionTick) { selectedTab = initialTab }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.BKASH) }

    // Per-method saved E-Wallet bindings stored locally
    val ewalletPrefs = remember(context, profile.userId) {
        context.getSharedPreferences("ewallet_links_${profile.userId}", Context.MODE_PRIVATE)
    }
    var linkedBkash by remember(ewalletPrefs) {
        mutableStateOf(ewalletPrefs.getString(PaymentMethod.BKASH.name, "") ?: "")
    }
    var linkedNagad by remember(ewalletPrefs) {
        mutableStateOf(ewalletPrefs.getString(PaymentMethod.NAGAD.name, "") ?: "")
    }
    val activeLinkedNumber = if (selectedMethod == PaymentMethod.BKASH) linkedBkash else linkedNagad
    var showAddEwalletDialog by remember { mutableStateOf(false) }

    val paymentNumber = if (selectedMethod == PaymentMethod.BKASH) appConfig.bkashNumber else appConfig.nagadNumber

    var depAmount by remember { mutableStateOf("") }
    var senderNumber by remember { mutableStateOf(profile.phone) }
    var trxId by remember { mutableStateOf("") }
    var proofBase64 by remember { mutableStateOf<String?>(null) }

    var wdAmount by remember { mutableStateOf("") }
    var wdPin by remember { mutableStateOf("") }
    var showWdPin by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var successDialogData by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val cashoutWithdrawals = remember(withdrawals) {
        withdrawals.filter { !it.method.startsWith("RECHARGE_") }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeImageUriCompact(context, uri)
                }
                if (encoded != null) {
                    proofBase64 = encoded
                } else {
                    Toast.makeText(context, "Image too large; please use Transaction ID", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val availableBalance = profile.balance.coerceAtLeast(0L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WalletSheetBg)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Emerald Curved Arch Bar (mirrors screenshot top strip) + Compact Navigation Switcher
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                            .background(Brush.horizontalGradient(listOf(EmeraldDarkTop, EmeraldDarkBottom)))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 600.dp)
                            .align(Alignment.CenterHorizontally)
                    ) {
                        if (onBack != null) {
                            Surface(
                                onClick = onBack,
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                shadowElevation = 2.dp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = strings.backToHome,
                                        tint = TextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = strings.backToHome,
                                        color = TextPrimary,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        // Compact Tab Toggle: Deposit / Withdraw
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            shadowElevation = 2.dp
                        ) {
                            Row(modifier = Modifier.padding(4.dp)) {
                                WalletMiniTabPill(
                                    label = strings.depositTab,
                                    selected = selectedTab == 0,
                                    activeColor = EmeraldDarkTop,
                                    onClick = { selectedTab = 0 },
                                    modifier = Modifier.testTag("wallet_tab_deposit")
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                WalletMiniTabPill(
                                    label = strings.withdrawTab,
                                    selected = selectedTab == 1,
                                    activeColor = EmeraldDarkTop,
                                    onClick = { selectedTab = 1 },
                                    modifier = Modifier.testTag("wallet_tab_withdraw")
                                )
                            }
                        }
                    }
                }
            }

            // Centered Heading + Subtitle ("উত্তোলন মেথড" / "ডিপোজিট মেথড" & "আপনার ওয়ালেট নির্বাচন করুন")
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = if (selectedTab == 0) strings.depositMethodTitle else strings.withdrawMethodTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color(0xFF1E293B),
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.selectYourWallet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Square Logo Selector Cards (bKash & Nagad) with glowing mint border + check badge
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    PaymentLogoTile(
                        method = PaymentMethod.BKASH,
                        selected = selectedMethod == PaymentMethod.BKASH,
                        onClick = { selectedMethod = PaymentMethod.BKASH },
                        modifier = Modifier.testTag("method_bkash")
                    )
                    PaymentLogoTile(
                        method = PaymentMethod.NAGAD,
                        selected = selectedMethod == PaymentMethod.NAGAD,
                        onClick = { selectedMethod = PaymentMethod.NAGAD },
                        modifier = Modifier.testTag("method_nagad")
                    )
                }
            }

            // Dark Emerald Hero Balance Card ("প্রধান ওয়ালেট ব্যালেন্স" + ৳ X.XX + Schedule + Live Clock)
            item {
                val cardShape = RoundedCornerShape(18.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .widthIn(max = 580.dp)
                        .shadow(9.dp, cardShape)
                        .clip(cardShape)
                        .background(
                            Brush.linearGradient(
                                listOf(EmeraldDarkTop, EmeraldDarkBottom)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.mainWalletBalance,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFDE4EE),
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "৳ ${numberFmt.format(availableBalance)}.00",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 28.sp
                            ),
                            color = EmeraldMintBright,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("wallet_hero_balance")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (selectedTab == 0) strings.depositScheduleLine else strings.withdrawScheduleLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LiveDhakaClockLine(prefix = strings.liveTimeLabel)
                    }
                }
            }

            if (selectedTab == 1) {
                // WITHDRAW: E-Wallet Status Heading + Card with "+ ই-ওয়ালেট যোগ করুন"
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 580.dp)
                    ) {
                        Text(
                            text = if (activeLinkedNumber.isBlank()) strings.noAccountFound else strings.connectedEwalletTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF1E293B),
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            shadowElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 18.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (activeLinkedNumber.isBlank()) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    } else {
                                        PaymentMethodLogoBadge(method = selectedMethod.name, sizeDp = 28)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (activeLinkedNumber.isBlank()) {
                                            strings.noMethodAccountLinked
                                        } else {
                                            "${if (selectedMethod == PaymentMethod.BKASH) strings.bkash else strings.nagad}: $activeLinkedNumber"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (activeLinkedNumber.isBlank()) TextSecondary else EmeraldDarkTop,
                                        fontWeight = if (activeLinkedNumber.isBlank()) FontWeight.Medium else FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = { showAddEwalletDialog = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldDarkTop,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("add_ewallet_btn")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldMintBright)
                                    ) {
                                        Icon(
                                            imageVector = if (activeLinkedNumber.isBlank()) Icons.Default.Add else Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = EmeraldDarkBottom,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (activeLinkedNumber.isBlank()) strings.addEwalletBtn else strings.changeEwalletBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // WITHDRAW: Form Inputs Card (matches sky-blue icon badges inside rounded white capsules)
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 580.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            val isBnLang = strings.language == AppLanguage.BN
                            val presetAmounts = remember { listOf(100L, 200L, 500L, 1000L, 2000L, 5000L) }
                            val parsedWdAmt = wdAmount.toLongOrNull() ?: 0L
                            val feeAmount = if (parsedWdAmt > 0L) Math.round(parsedWdAmt * 0.10) else 0L
                            val netPayout = (parsedWdAmt - feeAmount).coerceAtLeast(0L)

                            Text(
                                text = if (isBnLang) "দ্রুত পরিমাণ নির্বাচন করুন" else "Quick Select Amount",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                presetAmounts.chunked(3).forEach { rowItems ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        rowItems.forEach { preset ->
                                            val isSelected = parsedWdAmt == preset
                                            Surface(
                                                onClick = {
                                                    wdAmount = preset.toString()
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) EmeraldDarkTop else Color(0xFFF8FAFC),
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) EmeraldDarkTop else Color(0xFFE2E8F0)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("wd_preset_$preset")
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                    Text(
                                                        text = "৳${numberFmt.format(preset)}",
                                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                        color = if (isSelected) Color.White else TextPrimary,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            val amountHint = String.format(
                                Locale.US,
                                strings.amountFromToTemplate,
                                numberFmt.format(appConfig.minWithdraw),
                                "500,000"
                            )
                            SkyIconInputField(
                                value = wdAmount,
                                onValueChange = { wdAmount = it.filter { c -> c.isDigit() }.take(7) },
                                placeholder = amountHint,
                                leadingIcon = Icons.Default.Payments,
                                keyboardType = KeyboardType.Number,
                                fieldTestTag = "withdraw_amount_input"
                            )

                            // Live 10% Commission Breakdown Card
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFFFF0F5),
                                border = BorderStroke(1.dp, Color(0xFFF48FB1)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("withdraw_commission_breakdown")
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isBnLang) "উত্তোলনের পরিমাণ" else "Requested Amount",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "৳${numberFmt.format(parsedWdAmt)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isBnLang) "কমিশন / চার্জ (১০%)" else "Commission / Fee (10%)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CrimsonError
                                        )
                                        Text(
                                            text = "-৳${numberFmt.format(feeAmount)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = CrimsonError,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(Color(0xFFF8BBD0))
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (isBnLang) "আপনি পাবেন" else "You Will Receive",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = EmeraldDarkBottom,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "৳${numberFmt.format(netPayout)}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                            color = EmeraldDarkBottom,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }

                            SkyIconInputField(
                                value = wdPin,
                                onValueChange = { wdPin = it.filter { c -> c.isDigit() }.take(6) },
                                placeholder = strings.withdrawPasswordHint,
                                leadingIcon = Icons.Default.Lock,
                                keyboardType = KeyboardType.NumberPassword,
                                isPassword = true,
                                passwordVisible = showWdPin,
                                onTogglePassword = { showWdPin = !showWdPin },
                                fieldTestTag = "withdraw_pin_input"
                            )
                        }
                    }
                }

                // WITHDRAW: Vibrant Crimson Bottom Submit Button
                item {
                    Button(
                        onClick = {
                            if (activeLinkedNumber.length < 6) {
                                Toast.makeText(context, strings.noMethodAccountLinked, Toast.LENGTH_SHORT).show()
                                showAddEwalletDialog = true
                                return@Button
                            }
                            val amt = wdAmount.toLongOrNull() ?: 0L
                            if (amt < appConfig.minWithdraw || amt > availableBalance || wdPin.length < 4) {
                                Toast.makeText(
                                    context,
                                    if (strings.language == AppLanguage.BN) {
                                        "সঠিক পরিমাণ (সর্বনিম্ন ৳${appConfig.minWithdraw}) এবং ওয়ালেট পিন লিখুন"
                                    } else {
                                        "Check amount (Min ৳${appConfig.minWithdraw}) & Wallet PIN"
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            isSubmitting = true
                            onSubmitWithdraw(profile, selectedMethod, activeLinkedNumber, amt, wdPin) { res ->
                                isSubmitting = false
                                if (res.isSuccess) {
                                    val fee = Math.round(amt * 0.10)
                                    val net = (amt - fee).coerceAtLeast(0L)
                                    wdAmount = ""
                                    wdPin = ""
                                    val methodLabel = if (selectedMethod == PaymentMethod.BKASH) strings.bkash else strings.nagad
                                    val receiveLabel = if (strings.language == AppLanguage.BN) "পাবেন" else "Receive"
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    topFeedback("${strings.withdrawSuccessTitle} • ${formatBdt(amt)} → $receiveLabel ৳$net", true)
                                    successDialogData = Triple(
                                        strings.withdrawSuccessTitle,
                                        strings.withdrawSuccessSubtitle,
                                        "$methodLabel • ${formatBdt(amt)} → $receiveLabel ৳$net"
                                    )
                                } else {
                                    topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                }
                            }
                        },
                        enabled = !isSubmitting && profile.status == "ACTIVE",
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 580.dp)
                            .height(54.dp)
                            .testTag("submit_withdraw_btn")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = strings.submitWithdrawBtn,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Withdraw History Section
                item {
                    Text(
                        text = strings.withdrawHistory,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                            .widthIn(max = 580.dp)
                    )
                }
                items(cashoutWithdrawals, key = { it.id }) { wd ->
                    WithdrawTimelineDetailCard(
                        wd = wd,
                        accentColor = AmberPending,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 580.dp)
                    )
                }
            } else {
                // DEPOSIT: Official Send Money Card mirroring the same emerald aesthetic
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 580.dp)
                    ) {
                        Text(
                            text = strings.officialPaymentNumber,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF1E293B),
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            shadowElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    PaymentMethodLogoBadge(method = selectedMethod.name, sizeDp = 34)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = paymentNumber,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (selectedMethod == PaymentMethod.BKASH) BkashPink else NagadOrange,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = strings.depositCopyPrompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        copyToClipboard(context, "Payment Number", paymentNumber, strings.copiedToast, showToast = false)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        topFeedback(strings.copiedToast, true)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldDarkTop,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("copy_payment_number_btn")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldMintBright)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            tint = EmeraldDarkBottom,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.copyNumber,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // DEPOSIT: Inputs Card with Sky-Blue Icon Badges
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 580.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            val depAmountHint = String.format(
                                Locale.US,
                                strings.amountFromToTemplate,
                                numberFmt.format(appConfig.minDeposit),
                                numberFmt.format(appConfig.maxDeposit)
                            )
                            SkyIconInputField(
                                value = depAmount,
                                onValueChange = { depAmount = it.filter { c -> c.isDigit() }.take(7) },
                                placeholder = depAmountHint,
                                leadingIcon = Icons.Default.Payments,
                                keyboardType = KeyboardType.Number,
                                fieldTestTag = "deposit_amount_input"
                            )
                            SkyIconInputField(
                                value = senderNumber,
                                onValueChange = { senderNumber = it.filter { c -> c.isDigit() }.take(15) },
                                placeholder = strings.senderNumberLabel,
                                leadingIcon = Icons.Default.PhoneAndroid,
                                keyboardType = KeyboardType.Phone,
                                fieldTestTag = "deposit_sender_input"
                            )
                            SkyIconInputField(
                                value = trxId,
                                onValueChange = { trxId = it.trim().uppercase().take(40) },
                                placeholder = strings.transactionIdLabel,
                                leadingIcon = Icons.Default.ReceiptLong,
                                keyboardType = KeyboardType.Text,
                                fieldTestTag = "deposit_trx_input"
                            )

                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("attach_proof_btn")
                            ) {
                                Icon(
                                    imageVector = if (proofBase64 != null) Icons.Default.CheckCircle else Icons.Default.AttachFile,
                                    contentDescription = null,
                                    tint = if (proofBase64 != null) EmeraldSuccess else SkyInputIconBlue
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (proofBase64 != null) strings.screenshotAttached else strings.attachScreenshot,
                                    color = TextPrimary
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AmberContainer,
                                border = BorderStroke(1.dp, AmberPending.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                                    Icon(Icons.Default.Security, null, tint = AmberPending, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.depositVerificationNotice, style = MaterialTheme.typography.bodySmall, color = AmberPending)
                                }
                            }
                        }
                    }
                }

                // DEPOSIT: Crimson Bottom Submit Button
                item {
                    Button(
                        onClick = {
                            val amt = depAmount.toLongOrNull() ?: 0L
                            if (amt < appConfig.minDeposit || amt > appConfig.maxDeposit || trxId.length < 4 || senderNumber.length < 6) {
                                Toast.makeText(
                                    context,
                                    if (strings.language == AppLanguage.BN) {
                                        "সঠিক পরিমাণ (৳${appConfig.minDeposit}–৳${appConfig.maxDeposit}), নম্বর ও TrxID লিখুন"
                                    } else {
                                        "Please check amount, sender number & TrxID"
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            isSubmitting = true
                            onSubmitDeposit(
                                profile, selectedMethod, paymentNumber, senderNumber, amt, trxId, "", proofBase64
                            ) { res ->
                                isSubmitting = false
                                if (res.isSuccess) {
                                    depAmount = ""
                                    trxId = ""
                                    proofBase64 = null
                                    val methodLabel = if (selectedMethod == PaymentMethod.BKASH) strings.bkash else strings.nagad
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    topFeedback("${strings.depositSuccessTitle} • ${formatBdt(amt)}", true)
                                    successDialogData = Triple(
                                        strings.depositSuccessTitle,
                                        strings.depositSuccessSubtitle,
                                        "$methodLabel • ${formatBdt(amt)}"
                                    )
                                } else {
                                    topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                }
                            }
                        },
                        enabled = !isSubmitting && profile.status == "ACTIVE",
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 580.dp)
                            .height(54.dp)
                            .testTag("submit_deposit_btn")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(
                                text = strings.submitDepositBtn,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Deposit History Section
                item {
                    Text(
                        text = strings.depositHistory,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                            .widthIn(max = 580.dp)
                    )
                }
                items(deposits, key = { it.id }) { dep ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .widthIn(max = 580.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val methodLabel = if (dep.method == "BKASH") strings.bkash else strings.nagad
                                val senderPrefix = if (strings.language == AppLanguage.BN) "প্রেরক:" else "From:"
                                Text("$methodLabel • TrxID: ${dep.transactionId}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text("$senderPrefix ${dep.senderNumber}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                if (!dep.adminNote.isNullOrBlank()) {
                                    Text("${strings.adminNotePrefix} ${dep.adminNote}", style = MaterialTheme.typography.labelSmall, color = MenuBlue)
                                }
                                Text(formatTimestamp(dep.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                if (dep.status.uppercase() in setOf("APPROVED", "COMPLETED", "VERIFIED")) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    HistorySuccessMessageBanner(message = strings.historySuccessDeposit)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatBdt(dep.amount), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                HistoryCheckmarkBadge(dep.status)
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Link E-Wallet Dialog
    if (showAddEwalletDialog) {
        var draftAccount by remember(selectedMethod, activeLinkedNumber) {
            mutableStateOf(activeLinkedNumber.ifBlank { profile.phone })
        }
        val methodTitle = if (selectedMethod == PaymentMethod.BKASH) strings.bkash else strings.nagad
        AlertDialog(
            onDismissRequest = { showAddEwalletDialog = false },
            title = { Text("${strings.ewalletDialogTitle} ($methodTitle)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.withdrawAccountLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = draftAccount,
                        onValueChange = { draftAccount = it.filter { c -> c.isDigit() }.take(15) },
                        label = { Text(strings.withdrawAccountLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("ewallet_number_dialog_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = draftAccount.trim()
                        if (cleaned.length < 6) {
                            Toast.makeText(context, strings.mobileHint, Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        ewalletPrefs.edit().putString(selectedMethod.name, cleaned).apply()
                        if (selectedMethod == PaymentMethod.BKASH) {
                            linkedBkash = cleaned
                        } else {
                            linkedNagad = cleaned
                        }
                        showAddEwalletDialog = false
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        topFeedback("$methodTitle: $cleaned", true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDarkTop, contentColor = Color.White),
                    modifier = Modifier.testTag("save_ewallet_btn")
                ) {
                    Text(strings.saveChanges, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEwalletDialog = false }) { Text(strings.cancel) }
            }
        )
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
private fun WalletMiniTabPill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) activeColor else Color.Transparent,
        modifier = modifier.defaultMinSize(minHeight = 40.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else TextSecondary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PaymentLogoTile(
    method: PaymentMethod,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val tileShape = RoundedCornerShape(18.dp)
    val logoRes = if (method == PaymentMethod.BKASH) {
        R.drawable.img_bkash_logo_1796967558850
    } else {
        R.drawable.img_nagad_logo_1796967559620
    }
    val brandAccent = if (method == PaymentMethod.BKASH) BkashPink else NagadOrange
    val label = if (method == PaymentMethod.BKASH) strings.bkash else strings.nagad

    Box(modifier = modifier.size(width = 132.dp, height = 108.dp)) {
        Surface(
            onClick = onClick,
            shape = tileShape,
            color = Color.White,
            shadowElevation = if (selected) 8.dp else 4.dp,
            border = BorderStroke(
                width = if (selected) 2.2.dp else 1.dp,
                color = if (selected) MintSelectionBorder else Color(0xFFE2E8F0)
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Image(
                    painter = painterResource(id = logoRes),
                    contentDescription = label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (selected) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-6).dp, y = 6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEC0F65))
                    .border(1.5.dp, Color.White, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .size(width = 24.dp, height = 3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(brandAccent.copy(alpha = 0.25f))
            )
        }
    }
}

@Composable
private fun SkyIconInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    keyboardType: KeyboardType,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    fieldTestTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFCFDFF),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 58.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SkyInputIconBlue)
            ) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f)
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF94A3B8)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    cursorBrush = SolidColor(EmeraldDarkTop),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(fieldTestTag)
                )
            }
            if (isPassword && onTogglePassword != null) {
                IconButton(
                    onClick = onTogglePassword,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = Color(0xFF475569),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
