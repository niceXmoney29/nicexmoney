package com.example.ui.user

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.data.repository.DefaultCatalog
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.ActionSuccessDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.HistoryCheckmarkBadge
import com.example.ui.components.HistorySuccessMessageBanner
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AmberPending
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

private val RechargeMagentaTop = Color(0xFFEA1E63)
private val RechargeMagentaBottom = Color(0xFFC6004F)
private val RechargeAccentPink = Color(0xFFD10053)
private val RechargeCanvasBg = Color(0xFFF8F9FB)

data class TelecomOperator(
    val code: String,
    val displayName: String,
    val displayNameBn: String,
    val accentColor: Color,
    @DrawableRes val logoRes: Int? = null
) {
    fun localizedName(isBn: Boolean): String = if (isBn) displayNameBn else displayName
}

private val telecomOperators = listOf(
    TelecomOperator("RECHARGE_GP", "Grameenphone", "গ্রামীণফোন", Color(0xFF0099DF), R.drawable.img_op_gp_1797430857661),
    TelecomOperator("RECHARGE_BL", "Banglalink", "বাংলালিংক", Color(0xFFF97316), R.drawable.img_op_banglalink_1797430858959),
    TelecomOperator("RECHARGE_ROBI", "Robi", "রবি", Color(0xFFE11D48), R.drawable.img_op_robi_1797430858642),
    TelecomOperator("RECHARGE_CIRKLE", "Cirkle", "সার্কেল", Color(0xFFDC2626), R.drawable.img_op_cirkle_1797432506686),
    TelecomOperator("RECHARGE_AIRTEL", "Airtel", "এয়ারটেল", Color(0xFFEF4444), R.drawable.img_op_airtel_1797430859595),
    TelecomOperator("RECHARGE_TELETALK", "Teletalk", "টেলিটক", Color(0xFF16A34A), R.drawable.img_op_teletalk_1797430860100)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MobileRechargeScreen(
    profile: UserProfile,
    withdrawals: List<WithdrawalRequest>,
    onBack: () -> Unit,
    onSubmitRecharge: (
        user: UserProfile,
        operatorCode: String,
        operatorName: String,
        mobileNumber: String,
        amount: Long,
        pin: String,
        onDone: (Result<Unit>) -> Unit
    ) -> Unit
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current
    val haptic = LocalHapticFeedback.current
    val numberFmt = remember { NumberFormat.getNumberInstance(Locale.US) }

    val rechargeOrders = remember(withdrawals) {
        withdrawals.filter { it.method.startsWith("RECHARGE_") }
    }

    var selectedOperator by remember { mutableStateOf(telecomOperators.first()) }
    var phoneNumber by remember(profile.phone) { mutableStateOf(profile.phone) }
    var amountInput by remember { mutableStateOf("20") }
    var walletPin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var successDialogData by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val availableBalance = profile.balance.coerceAtLeast(0L)
    val presetAmounts = listOf(20L, 50L, 100L, 200L, 500L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RechargeCanvasBg)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // Compact Back Navigation Row
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.testTag("recharge_back_btn")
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
                        text = strings.mobileRechargeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = RechargeAccentPink,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Crimson-Magenta Hero Balance Card (mirrors Screenshot_20261209_120409)
            item {
                val cardShape = RoundedCornerShape(22.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .shadow(10.dp, cardShape)
                        .clip(cardShape)
                        .background(
                            Brush.linearGradient(
                                listOf(RechargeMagentaTop, RechargeMagentaBottom)
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = size.height * 0.65f,
                            center = Offset(size.width * 0.92f, size.height * 0.2f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.07f),
                            radius = size.height * 0.48f,
                            center = Offset(size.width * 0.08f, size.height * 0.85f)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp)
                    ) {
                        Text(
                            text = strings.yourCurrentBalance,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.94f),
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "৳${numberFmt.format(availableBalance)}.00",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 30.sp
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("recharge_hero_balance")
                        )
                    }
                }
            }

            // Centered "অর্ডার হিস্টোরি দেখুন >" Pill Button
            item {
                Surface(
                    onClick = { showHistoryDialog = true },
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("recharge_history_pill_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = strings.viewOrderHistory,
                            tint = RechargeAccentPink,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.viewOrderHistory,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Centered Heading: "অপারেটর সিলেক্ট করুন" + Subtitle
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color(0xFF0F172A))) {
                                append("${strings.selectOperatorPrefix} ")
                            }
                            withStyle(SpanStyle(color = RechargeAccentPink)) {
                                append(strings.selectOperatorAccent)
                            }
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.selectOperatorSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Telecom Operator Selector Grid (3 per row, mirroring screenshot cards)
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp)
                ) {
                    telecomOperators.chunked(3).forEach { rowOperators ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowOperators.forEach { op ->
                                OperatorLogoCard(
                                    operator = op,
                                    selected = selectedOperator.code == op.code,
                                    onClick = { selectedOperator = op },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("operator_${op.code.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Recharge Form Card (20 BDT to 500 BDT)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFFCE7F3)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (selectedOperator.logoRes != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, selectedOperator.accentColor.copy(alpha = 0.3f)),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = selectedOperator.logoRes!!),
                                            contentDescription = selectedOperator.localizedName(isBn),
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize().padding(2.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.SimCard,
                                        contentDescription = null,
                                        tint = selectedOperator.accentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = selectedOperator.localizedName(isBn),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFFF1F2),
                                border = BorderStroke(1.dp, RechargeAccentPink.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "৳${DefaultCatalog.MOBILE_RECHARGE_MIN} – ৳${DefaultCatalog.MOBILE_RECHARGE_MAX}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = RechargeAccentPink,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = strings.rechargeMinMaxNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { phoneNumber = it.filter { c -> c.isDigit() }.take(15) },
                            label = { Text(strings.rechargePhoneLabel) },
                            leadingIcon = { Icon(Icons.Default.PhoneAndroid, null, tint = RechargeAccentPink) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("recharge_phone_input")
                        )

                        // Quick Preset Amount Chips (৳20, ৳50, ৳100, ৳200, ৳500)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            presetAmounts.forEach { preset ->
                                val isChosen = amountInput == preset.toString()
                                Surface(
                                    onClick = { amountInput = preset.toString() },
                                    shape = RoundedCornerShape(50),
                                    color = if (isChosen) RechargeAccentPink else Color(0xFFF8FAFC),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isChosen) RechargeAccentPink else Color(0xFFE2E8F0)
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 40.dp)
                                        .testTag("recharge_preset_$preset")
                                ) {
                                    Text(
                                        text = "৳$preset",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = if (isChosen) Color.White else TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter { c -> c.isDigit() }.take(4) },
                            label = { Text(strings.rechargeAmountLabel) },
                            leadingIcon = { Icon(Icons.Default.Payments, null, tint = RechargeAccentPink) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("recharge_amount_input")
                        )

                        OutlinedTextField(
                            value = walletPin,
                            onValueChange = { walletPin = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text(strings.enterWalletPin) },
                            leadingIcon = { Icon(Icons.Default.Lock, null, tint = RechargeAccentPink) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPin = !showPin },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showPin) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("recharge_pin_input")
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = {
                                val amt = amountInput.toLongOrNull() ?: 0L
                                if (phoneNumber.length !in 10..15) {
                                    Toast.makeText(context, strings.mobileHint, Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (amt < DefaultCatalog.MOBILE_RECHARGE_MIN || amt > DefaultCatalog.MOBILE_RECHARGE_MAX) {
                                    Toast.makeText(
                                        context,
                                        strings.rechargeMinMaxNote,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    return@Button
                                }
                                if (amt > availableBalance) {
                                    Toast.makeText(context, strings.insufficientBalanceMsg, Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                if (walletPin.length < 4) {
                                    Toast.makeText(context, strings.enterWalletPin, Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                isSubmitting = true
                                onSubmitRecharge(
                                    profile,
                                    selectedOperator.code,
                                    selectedOperator.displayName,
                                    phoneNumber,
                                    amt,
                                    walletPin
                                ) { res ->
                                    isSubmitting = false
                                    if (res.isSuccess) {
                                        walletPin = ""
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        topFeedback("${strings.rechargeSuccessTitle} • ${formatBdt(amt)}", true)
                                        successDialogData = Triple(
                                            strings.rechargeSuccessTitle,
                                            strings.rechargeSuccessSubtitle,
                                            "${selectedOperator.localizedName(isBn)} • $phoneNumber • ${formatBdt(amt)}"
                                        )
                                    } else {
                                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                    }
                                }
                            },
                            enabled = !isSubmitting && profile.status == "ACTIVE",
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RechargeAccentPink,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("submit_mobile_recharge_btn")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = strings.submitMobileRechargeBtn,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (rechargeOrders.isNotEmpty()) {
                item {
                    Text(
                        text = strings.viewOrderHistory,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp)
                    )
                }
                items(rechargeOrders.take(5), key = { it.id }) { order ->
                    RechargeOrderRowCard(
                        order = order,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp)
                    )
                }
            }
        }
    }

    // Full Order History Dialog opened from "অর্ডার হিস্টোরি দেখুন >"
    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("${strings.mobileRechargeTitle} • ${strings.viewOrderHistory}", fontWeight = FontWeight.Bold) },
            text = {
                if (rechargeOrders.isEmpty()) {
                    Text(strings.noRechargeOrdersYet, color = TextSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rechargeOrders.take(10).forEach { order ->
                            val opLabel = telecomOperators.firstOrNull { it.code == order.method }?.localizedName(isBn) ?: order.method
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("$opLabel • ${order.accountNumber}", style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text(formatTimestamp(order.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        if (order.status.uppercase() in setOf("APPROVED", "COMPLETED", "VERIFIED")) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            HistorySuccessMessageBanner(message = strings.historySuccessRecharge)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(formatBdt(order.amount), style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), color = RechargeAccentPink, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        HistoryCheckmarkBadge(order.status)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text(strings.okBtn) }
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
private fun OperatorLogoCard(
    operator: TelecomOperator,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(18.dp)
    val isBn = LocalStrings.current.language == AppLanguage.BN
    Box(modifier = modifier.height(114.dp)) {
        Surface(
            onClick = onClick,
            shape = cardShape,
            color = Color.White,
            shadowElevation = if (selected) 8.dp else 4.dp,
            border = BorderStroke(
                width = if (selected) 2.2.dp else 1.dp,
                color = if (selected) RechargeAccentPink else Color(0xFFE2E8F0)
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    if (operator.logoRes != null) {
                        Image(
                            painter = painterResource(id = operator.logoRes),
                            contentDescription = operator.localizedName(isBn),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        OperatorVectorArtwork(code = operator.code)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = operator.localizedName(isBn),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (selected) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-6).dp, y = 6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(RechargeAccentPink)
                    .border(1.5.dp, Color.White, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun OperatorVectorArtwork(code: String) {
    when (code) {
        "RECHARGE_GP" -> {
            // Grameenphone sky-blue 3-petal swirl
            Canvas(modifier = Modifier.size(34.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val blue = Color(0xFF0099DF)
                val p1 = Path().apply {
                    moveTo(cx, cy - 2f)
                    quadraticTo(cx - 16f, cy - 28f, cx + 10f, cy - 16f)
                    close()
                }
                val p2 = Path().apply {
                    moveTo(cx + 2f, cy)
                    quadraticTo(cx + 28f, cy - 10f, cx + 14f, cy + 16f)
                    close()
                }
                val p3 = Path().apply {
                    moveTo(cx - 2f, cy + 2f)
                    quadraticTo(cx - 26f, cy + 18f, cx - 14f, cy - 8f)
                    close()
                }
                drawPath(p1, blue)
                drawPath(p2, blue)
                drawPath(p3, blue)
            }
        }
        "RECHARGE_BL" -> {
            // Banglalink orange stylized heart-B outline
            Canvas(modifier = Modifier.size(34.dp)) {
                val w = size.width
                val h = size.height
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.88f)
                    cubicTo(w * 0.10f, h * 0.62f, w * 0.08f, h * 0.22f, w * 0.36f, h * 0.22f)
                    cubicTo(w * 0.50f, h * 0.22f, w * 0.50f, h * 0.36f, w * 0.50f, h * 0.36f)
                    cubicTo(w * 0.50f, h * 0.36f, w * 0.58f, h * 0.14f, w * 0.78f, h * 0.22f)
                    cubicTo(w * 0.96f, h * 0.30f, w * 0.88f, h * 0.66f, w * 0.50f, h * 0.88f)
                }
                drawPath(p, Color(0xFFF97316), style = Stroke(width = 7f, cap = StrokeCap.Round))
            }
        }
        "RECHARGE_ROBI" -> {
            // Robi crimson Bengali word + geometric multi-color triangles
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(width = 34.dp, height = 16.dp)) {
                    val t1 = Path().apply {
                        moveTo(size.width * 0.45f, 0f)
                        lineTo(size.width * 0.72f, size.height * 0.55f)
                        lineTo(size.width * 0.45f, size.height)
                        close()
                    }
                    val t2 = Path().apply {
                        moveTo(size.width * 0.72f, size.height * 0.2f)
                        lineTo(size.width, size.height * 0.55f)
                        lineTo(size.width * 0.72f, size.height * 0.9f)
                        close()
                    }
                    drawPath(t1, Color(0xFFF59E0B))
                    drawPath(t2, Color(0xFFE11D48))
                }
                Text(
                    text = "রবি",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFDC2626),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        "RECHARGE_CIRKLE" -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(width = 30.dp, height = 12.dp)) {
                    drawCircle(Color(0xFFDC2626), radius = 3.2f, center = Offset(size.width * 0.25f, size.height * 0.55f))
                    drawCircle(Color(0xFFDC2626), radius = 4f, center = Offset(size.width * 0.50f, size.height * 0.32f))
                    drawCircle(Color(0xFFDC2626), radius = 3.2f, center = Offset(size.width * 0.75f, size.height * 0.60f))
                }
                Text(
                    text = "cirkle",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFDC2626),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        "RECHARGE_AIRTEL" -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(28.dp)) {
                    val p = Path().apply {
                        moveTo(size.width * 0.25f, size.height * 0.8f)
                        cubicTo(0f, size.height * 0.25f, size.width * 0.85f, 0f, size.width * 0.8f, size.height * 0.55f)
                        cubicTo(size.width * 0.75f, size.height * 0.9f, size.width * 0.35f, size.height * 0.75f, size.width * 0.55f, size.height * 0.45f)
                    }
                    drawPath(p, Color(0xFFEF4444), style = Stroke(width = 5.5f, cap = StrokeCap.Round))
                }
                Text(
                    text = "airtel",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFEF4444),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        else -> {
            // Teletalk emerald wave
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(28.dp)) {
                    drawCircle(
                        color = Color(0xFF16A34A),
                        radius = size.minDimension * 0.42f,
                        style = Stroke(width = 5f)
                    )
                    drawLine(
                        color = Color(0xFF16A34A),
                        start = Offset(size.width * 0.2f, size.height * 0.5f),
                        end = Offset(size.width * 0.8f, size.height * 0.5f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }
                Text(
                    text = "টেলিটক",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF16A34A),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun RechargeOrderRowCard(
    order: WithdrawalRequest,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    val op = telecomOperators.firstOrNull { it.code == order.method }
    val opLabel = op?.localizedName(isBn) ?: order.method
    GlassCard(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (op?.logoRes != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, op.accentColor.copy(alpha = 0.25f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Image(
                        painter = painterResource(id = op.logoRes),
                        contentDescription = opLabel,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$opLabel • ${order.accountNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (!order.adminNote.isNullOrBlank()) {
                    Text("${strings.adminNotePrefix} ${order.adminNote}", style = MaterialTheme.typography.labelSmall, color = RechargeAccentPink)
                }
                Text(formatTimestamp(order.createdAt), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                if (order.status.uppercase() in setOf("APPROVED", "COMPLETED", "VERIFIED")) {
                    Spacer(modifier = Modifier.height(6.dp))
                    HistorySuccessMessageBanner(message = strings.historySuccessRecharge)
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
