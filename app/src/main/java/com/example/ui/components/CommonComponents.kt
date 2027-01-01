package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.LocalBrandPalette
import com.example.ui.theme.SkyCanvasBottom
import com.example.ui.theme.SkyCanvasMid
import com.example.ui.theme.SkyCanvasTop
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.repository.DefaultCatalog
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberFabGold
import com.example.ui.theme.AmberPending
import com.example.ui.theme.BorderStroke as AppBorderColor
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DeepBlueContainer
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MenuBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavActiveCrimson
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SkyCanvasBottom
import com.example.ui.theme.SkyCanvasMid
import com.example.ui.theme.SkyCanvasTop
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TextMuted
import com.example.data.model.WithdrawalRequest
import com.example.ui.theme.BkashPink
import com.example.ui.theme.MenuOrange
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val DhakaTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

private val BnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
private val BnMonths = arrayOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
)
private val EnMonths = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)
private val BdtNumberFormat = object : ThreadLocal<NumberFormat>() {
    override fun initialValue(): NumberFormat = NumberFormat.getNumberInstance(Locale.US)
}
private val DhakaDateTimeFormat = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).apply { timeZone = DhakaTimeZone }
}
private val DhakaTimeOnlyFormat = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("hh:mm a", Locale.US).apply { timeZone = DhakaTimeZone }
}
private val NavActiveBrush = Brush.linearGradient(
    listOf(Color(0xFFEC0F65), Color(0xFFEC0F65))
)

data class WithdrawTimelineDetails(
    val relativeWhenText: String,
    val timeText: String,
    val dateText: String,
    val dayOfWeekText: String
)

private fun toBengaliDigits(input: String): String {
    return buildString(input.length) {
        for (ch in input) {
            if (ch in '0'..'9') append(BnDigits[ch - '0']) else append(ch)
        }
    }
}

fun formatWithdrawTimelineDetails(
    ts: Timestamp?,
    isBn: Boolean,
    nowMillis: Long = System.currentTimeMillis()
): WithdrawTimelineDetails {
    if (ts == null) {
        val pending = if (isBn) "এইমাত্র / প্রক্রিয়াধীন" else "Just now / Pending"
        return WithdrawTimelineDetails(
            relativeWhenText = pending,
            timeText = "—",
            dateText = "—",
            dayOfWeekText = "—"
        )
    }

    val date = ts.toDate()
    val eventCal = Calendar.getInstance(DhakaTimeZone).apply { time = date }
    val nowCal = Calendar.getInstance(DhakaTimeZone).apply { timeInMillis = nowMillis }

    val rawTime = requireNotNull(DhakaTimeOnlyFormat.get()).format(date)

    val dayOfMonth = eventCal.get(Calendar.DAY_OF_MONTH)
    val monthIdx = eventCal.get(Calendar.MONTH)
    val year = eventCal.get(Calendar.YEAR)

    val dayOfWeekText = when (eventCal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> if (isBn) "শনিবার" else "Saturday"
        Calendar.SUNDAY -> if (isBn) "রবিবার" else "Sunday"
        Calendar.MONDAY -> if (isBn) "সোমবার" else "Monday"
        Calendar.TUESDAY -> if (isBn) "মঙ্গলবার" else "Tuesday"
        Calendar.WEDNESDAY -> if (isBn) "বুধবার" else "Wednesday"
        Calendar.THURSDAY -> if (isBn) "বৃহস্পতিবার" else "Thursday"
        Calendar.FRIDAY -> if (isBn) "শুক্রবার" else "Friday"
        else -> "—"
    }

    val dateText = if (isBn) {
        val dd = toBengaliDigits(dayOfMonth.toString().padStart(2, '0'))
        val yyyy = toBengaliDigits(year.toString())
        "$dd ${BnMonths[monthIdx]} $yyyy"
    } else {
        "${dayOfMonth.toString().padStart(2, '0')} ${EnMonths[monthIdx]} $year"
    }

    val eventDay = eventCal.get(Calendar.DAY_OF_YEAR) + eventCal.get(Calendar.YEAR) * 366
    val nowDay = nowCal.get(Calendar.DAY_OF_YEAR) + nowCal.get(Calendar.YEAR) * 366
    val dayDiff = (nowDay - eventDay).toLong().coerceAtLeast(0L)
    val diffMillis = (nowMillis - date.time).coerceAtLeast(0L)
    val diffMinutes = diffMillis / 60_000L
    val diffHours = diffMillis / 3_600_000L

    val relativeWhenText = when {
        diffMinutes < 1L -> if (isBn) "এইমাত্র" else "Just now"
        diffMinutes < 60L -> if (isBn) "${toBengaliDigits(diffMinutes.toString())} মিনিট আগে" else "${diffMinutes}m ago"
        dayDiff == 0L -> if (isBn) "আজ • ${toBengaliDigits(diffHours.toString())} ঘণ্টা আগে" else "Today • ${diffHours}h ago"
        dayDiff == 1L -> if (isBn) "গতকাল" else "Yesterday"
        else -> if (isBn) "${toBengaliDigits(dayDiff.toString())} দিন আগে" else "$dayDiff days ago"
    }

    return WithdrawTimelineDetails(
        relativeWhenText = relativeWhenText,
        timeText = rawTime,
        dateText = dateText,
        dayOfWeekText = dayOfWeekText
    )
}

fun formatBdt(amount: Long): String =
    "৳${requireNotNull(BdtNumberFormat.get()).format(amount)}"

fun formatTotalPoishaAsBdt(totalPoisha: Long, forceDecimals: Boolean = false): String {
    val safePoisha = totalPoisha.coerceAtLeast(0L)
    val bdt = safePoisha / 100L
    val poisha = safePoisha % 100L
    val formattedBdt = requireNotNull(BdtNumberFormat.get()).format(bdt)
    return if (poisha == 0L && !forceDecimals) {
        "৳$formattedBdt"
    } else {
        "৳$formattedBdt.${poisha.toString().padStart(2, '0')}"
    }
}

fun formatWalletBdt(bdt: Long, poisha: Long, forceDecimals: Boolean = false): String =
    formatTotalPoishaAsBdt(bdt.coerceAtLeast(0L) * 100L + poisha.coerceIn(0L, 99L), forceDecimals)

fun formatTimestamp(ts: Timestamp?): String {
    if (ts == null) return "—"
    return requireNotNull(DhakaDateTimeFormat.get()).format(ts.toDate())
}

fun copyToClipboard(
    context: Context,
    label: String,
    text: String,
    toastMessage: String,
    showToast: Boolean = true
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    if (showToast) {
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }
}

data class TopCheckmarkBannerState(
    val id: Long,
    val message: String,
    val isSuccess: Boolean = true
)

val LocalTopFeedback = staticCompositionLocalOf<(String, Boolean) -> Unit> { { _, _ -> } }

@Composable
fun TopCheckmarkBannerOverlay(
    banner: TopCheckmarkBannerState?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(banner?.id) {
        if (banner != null) {
            delay(1300L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = banner != null,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = tween(100)
        ) + fadeIn(animationSpec = tween(90)),
        exit = slideOutVertically(
            targetOffsetY = { -it },
            animationSpec = tween(90)
        ) + fadeOut(animationSpec = tween(80)),
        modifier = modifier
            .zIndex(120f)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 8.dp, start = 16.dp, end = 16.dp)
            .testTag("top_checkmark_banner")
    ) {
        banner?.let { activeBanner ->
            val bgColor = if (activeBanner.isSuccess) Color(0xFFEC0F65) else CrimsonError
            Surface(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                color = bgColor,
                shadowElevation = 12.dp,
                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.9f)),
                modifier = Modifier.widthIn(min = 180.dp, max = 420.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    ) {
                        Icon(
                            imageVector = if (activeBanner.isSuccess) Icons.Default.Check else Icons.Default.Close,
                            contentDescription = if (activeBanner.isSuccess) "Success" else "Error",
                            tint = bgColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = activeBanner.message,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (activeBanner.isSuccess) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

fun openExternalUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, url, Toast.LENGTH_SHORT).show()
    }
}

fun openEmailClient(context: Context, email: String, subject: String) {
    try {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")).apply {
            putExtra(Intent.EXTRA_SUBJECT, subject)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, email, Toast.LENGTH_SHORT).show()
    }
}

fun openImoContact(context: Context, phone: String, copiedMessage: String) {
    copyToClipboard(context, "imo Helpline", phone, copiedMessage)
    try {
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage("com.imo.android.imoim")
            ?: pm.getLaunchIntentForPackage("com.imo.android.imoimhd")
            ?: pm.getLaunchIntentForPackage("com.imo.android.imoimbeta")
        if (launchIntent != null) {
            context.startActivity(launchIntent)
        }
    } catch (_: Exception) {
        // Clipboard copy already gives user the number to add on imo
    }
}

fun shareText(context: Context, subject: String, text: String, targetPackage: String? = null) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
        if (!targetPackage.isNullOrBlank()) {
            setPackage(targetPackage)
        }
    }
    try {
        if (!targetPackage.isNullOrBlank()) {
            context.startActivity(intent)
        } else {
            context.startActivity(Intent.createChooser(intent, subject))
        }
    } catch (_: Exception) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(fallback, subject))
    }
}

fun shareWhatsApp(context: Context, text: String) {
    val url = "https://wa.me/?text=${Uri.encode(text)}"
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage("com.whatsapp")
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

fun shareTelegram(context: Context, link: String, text: String) {
    val url = "https://t.me/share/url?url=${Uri.encode(link)}&text=${Uri.encode(text)}"
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage("org.telegram.messenger")
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

fun shareFacebook(context: Context, link: String) {
    val url = "https://www.facebook.com/sharer/sharer.php?u=${Uri.encode(link)}"
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        shareText(context, "nice X money", link)
    }
}

val SkyGradientBrush = Brush.verticalGradient(
    colors = listOf(SkyCanvasTop, SkyCanvasMid, SkyCanvasBottom)
)

fun Modifier.websiteWarmGridBackground(): Modifier = this.drawBehind {
    // 1. Warm peach-cream-blush canvas gradient matching the website
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFF5E6),
                Color(0xFFFFF0F4),
                Color(0xFFFCE7EF)
            )
        )
    )
    // 2. Subtle grid lines (soft rose-peach tint)
    val step = 36.dp.toPx()
    val gridColor = Color(0x14EC0F65)
    var x = 0f
    while (x <= size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = 0f
    while (y <= size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
    // 3. Soft translucent floating pink orbs matching website screenshots
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x45FF8AB8), Color(0x00FF8AB8)),
            center = Offset(size.width * 0.94f, size.height * 0.14f),
            radius = size.width * 0.36f
        ),
        radius = size.width * 0.36f,
        center = Offset(size.width * 0.94f, size.height * 0.14f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x38FFA8C5), Color(0x00FFA8C5)),
            center = Offset(size.width * 0.08f, size.height * 0.32f),
            radius = size.width * 0.32f
        ),
        radius = size.width * 0.32f,
        center = Offset(size.width * 0.08f, size.height * 0.32f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x30FFC266), Color(0x00FFC266)),
            center = Offset(size.width * 0.25f, size.height * 0.85f),
            radius = size.width * 0.42f
        ),
        radius = size.width * 0.42f,
        center = Offset(size.width * 0.25f, size.height * 0.85f)
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accentBrush: Brush? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val baseModifier = modifier
        .shadow(
            elevation = 6.dp,
            shape = shape,
            ambientColor = Color(0x330F172A),
            spotColor = Color(0x330F172A)
        )
        .clip(shape)
        .then(
            if (accentBrush != null) Modifier.background(accentBrush)
            else Modifier.background(Color.White)
        )
        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)), shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(16.dp)

    Column(modifier = baseModifier, content = content)
}

@Composable
fun LanguageToggleChip(
    currentLanguage: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalBrandPalette.current
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = Color.White,
        border = BorderStroke(1.5.dp, brand.primary),
        shadowElevation = 2.dp,
        modifier = modifier.testTag("language_toggle_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        ) {
            Text(
                text = if (currentLanguage == AppLanguage.BN) "English" else "বাংলা",
                style = MaterialTheme.typography.labelMedium,
                color = brand.primary,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun StatusBadge(status: String) {
    val strings = LocalStrings.current
    val upper = status.uppercase()
    val (bg, fg, icon, label) = when (upper) {
        "APPROVED", "COMPLETED", "ACTIVE", "VERIFIED" -> Quad(
            EmeraldContainer,
            EmeraldSuccess,
            Icons.Default.CheckCircle,
            when (upper) {
                "APPROVED" -> strings.statusApproved
                "COMPLETED" -> strings.statusCompleted
                "VERIFIED" -> strings.statusVerified
                else -> strings.statusActive
            }
        )
        "REJECTED", "SUSPENDED", "EXPIRED" -> Quad(
            CrimsonContainer,
            CrimsonError,
            Icons.Default.Close,
            if (upper == "SUSPENDED") strings.statusSuspended else strings.statusRejected
        )
        else -> Quad(
            AmberContainer,
            AmberPending,
            Icons.Default.HourglassTop,
            strings.statusPending
        )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun HistoryCheckmarkBadge(status: String) {
    val strings = LocalStrings.current
    val upper = status.uppercase()
    when (upper) {
        "APPROVED", "COMPLETED", "ACTIVE", "VERIFIED" -> {
            Surface(
                shape = CircleShape,
                color = EmeraldSuccess,
                border = BorderStroke(1.5.dp, Color.White),
                shadowElevation = 2.dp,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = strings.statusCompleted,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        else -> StatusBadge(status = status)
    }
}

@Composable
fun HistorySuccessMessageBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = EmeraldContainer,
        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = EmeraldSuccess,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldSuccess,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PaymentMethodLogoBadge(
    method: String,
    sizeDp: Int = 40,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val upper = method.uppercase()
    val resId = when (upper) {
        "BKASH" -> R.drawable.img_bkash_logo_1796967558850
        "NAGAD" -> R.drawable.img_nagad_logo_1796967559620
        else -> null
    }
    val shape = RoundedCornerShape((sizeDp / 4).coerceAtLeast(8).dp)
    if (resId != null) {
        val label = if (upper == "BKASH") strings.bkash else strings.nagad
        val borderColor = if (upper == "BKASH") BkashPink.copy(alpha = 0.28f) else NagadOrange.copy(alpha = 0.28f)
        Surface(
            shape = shape,
            color = Color.White,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 2.dp,
            modifier = modifier.size(sizeDp.dp)
        ) {
            Image(
                painter = painterResource(id = resId),
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(3.dp)
            )
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(sizeDp.dp)
                .clip(shape)
                .background(MenuOrange.copy(alpha = 0.14f))
        ) {
            Icon(
                imageVector = Icons.Default.ArrowUpward,
                contentDescription = method,
                tint = MenuOrange,
                modifier = Modifier.size((sizeDp / 2).coerceAtLeast(16).dp)
            )
        }
    }
}

@Composable
fun WithdrawTimelineDetailCard(
    wd: WithdrawalRequest,
    accentColor: Color = MenuOrange,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    val details = remember(wd.createdAt, wd.updatedAt, isBn) {
        formatWithdrawTimelineDetails(wd.createdAt ?: wd.updatedAt, isBn)
    }
    val methodLabel = if (wd.method == "BKASH") strings.bkash else strings.nagad
    val isCompleted = wd.status.uppercase() in setOf("APPROVED", "COMPLETED", "VERIFIED")

    GlassCard(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                PaymentMethodLogoBadge(method = wd.method, sizeDp = 42)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$methodLabel • ${wd.accountNumber}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = details.relativeWhenText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = formatBdt(wd.amount),
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = accentColor,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                HistoryCheckmarkBadge(wd.status)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WithdrawMetaCell(
                        icon = Icons.Default.History,
                        label = strings.withdrawWhenLabel,
                        value = details.relativeWhenText,
                        tint = MenuBlue,
                        modifier = Modifier.weight(1f)
                    )
                    WithdrawMetaCell(
                        icon = Icons.Default.Schedule,
                        label = strings.withdrawTimeLabel,
                        value = details.timeText,
                        tint = accentColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WithdrawMetaCell(
                        icon = Icons.Default.CalendarMonth,
                        label = strings.withdrawDateLabel,
                        value = details.dateText,
                        tint = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    WithdrawMetaCell(
                        icon = Icons.Default.Today,
                        label = strings.withdrawDayLabel,
                        value = details.dayOfWeekText,
                        tint = RoyalPurple,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.withdrawAmountShortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = formatBdt(wd.amount),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = accentColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        if (!wd.adminNote.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${strings.adminNotePrefix} ${wd.adminNote}",
                style = MaterialTheme.typography.labelSmall,
                color = MenuBlue
            )
        }
        if (isCompleted) {
            Spacer(modifier = Modifier.height(6.dp))
            HistorySuccessMessageBanner(message = strings.historySuccessWithdraw)
        }
    }
}

@Composable
private fun WithdrawMetaCell(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tint.copy(alpha = 0.12f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.width(7.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun MetricStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun OnlineStatusPill(isOnline: Boolean) {
    val strings = LocalStrings.current
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isOnline) EmeraldContainer else CrimsonContainer,
        border = BorderStroke(1.dp, (if (isOnline) EmeraldSuccess else CrimsonError).copy(alpha = 0.4f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isOnline) EmeraldSuccess else CrimsonError)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (isOnline) strings.onlineRequiredBadge else strings.offlineTitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (isOnline) EmeraldSuccess else CrimsonError,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun OfflineWarningOverlay(
    isOffline: Boolean,
    onRetry: () -> Unit
) {
    val strings = LocalStrings.current
    AnimatedVisibility(
        visible = isOffline,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(SkyGradientBrush)
                .padding(24.dp)
                .testTag("offline_warning_overlay")
        ) {
            GlassCard(
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(CrimsonContainer)
                            .border(1.5.dp, CrimsonError.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = strings.offlineTitle,
                            tint = CrimsonError,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = strings.offlineTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.offlineMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = MenuBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("offline_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.retryConnection)
                    }
                }
            }
        }
    }
}

@Composable
fun VerifiedBadgeIcon() {
    Icon(
        imageVector = Icons.Default.VerifiedUser,
        contentDescription = "Verified",
        tint = MenuBlue,
        modifier = Modifier.size(18.dp)
    )
}

@Composable
fun ActionSuccessDialog(
    title: String,
    subtitle: String,
    amountText: String? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }
    val scale by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0.45f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "success_check_scale"
    )

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).testTag("action_success_dialog")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(88.dp)
                        .scale(scale)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFEC0F65), Color(0xFFEC0F65))
                            )
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                        .testTag("success_checkmark_badge")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(54.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = EmeraldSuccess,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("success_dialog_title")
                )

                if (!amountText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldContainer,
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = amountText,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = EmeraldSuccess,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("success_dialog_ok_btn")
                ) {
                    Text(
                        text = strings.okBtn,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun OfficialTelegramWelcomeDialog(
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current

    val bellTransition = rememberInfiniteTransition(label = "notice_bell_transition")
    val bellAngle by bellTransition.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bell_swing_angle"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .testTag("official_telegram_popup")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Curved vibrant blue-to-cyan banner matching reference layout with fresh app color
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val curveDepth = 18.dp.toPx()
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width, size.height - curveDepth)
                            quadraticTo(
                                size.width / 2f,
                                size.height + curveDepth,
                                0f,
                                size.height - curveDepth
                            )
                            close()
                        }
                        drawPath(
                            path = path,
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFEC0F65), Color(0xFFC8004E))
                            )
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .testTag("telegram_popup_close_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.telegramSkipBtn,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = strings.telegramPopupTitle,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(62.dp)
                            .graphicsLayer {
                                rotationZ = bellAngle
                                transformOrigin = TransformOrigin(0.5f, 0.14f)
                            }
                            .testTag("telegram_popup_bell_icon")
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 24.dp)
                ) {
                    Text(
                        text = strings.telegramPopupTitle,
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = strings.telegramPopupMessage,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = {
                            openExternalUrl(context, DefaultCatalog.OFFICIAL_TELEGRAM_URL)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFEC0F65),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("telegram_popup_join_btn")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                tint = Color(0xFFEC0F65),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.telegramJoinBtn,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            onClick = {
                                openExternalUrl(context, DefaultCatalog.OFFICIAL_TELEGRAM_URL)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFDE4EE),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("telegram_popup_link_chip")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = strings.telegramJoinBtn,
                                    tint = Color(0xFFEC0F65),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                openImoContact(context, DefaultCatalog.OFFICIAL_HELPLINE_NUMBER, strings.imoReadyToast)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFDE4EE),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("telegram_popup_support_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Forum,
                                    contentDescription = strings.helplinePhoneLabel,
                                    tint = Color(0xFFEC0F65),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = { openExternalUrl(context, DefaultCatalog.PUBLIC_APP_URL) },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFDE4EE),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("telegram_popup_web_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayCircleFilled,
                                    contentDescription = strings.appName,
                                    tint = Color(0xFFC8004E),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppBrandLogoBadge(
    sizeDp: Int = 40,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    Image(
        painter = painterResource(id = R.drawable.img_nice_x_money_logo),
        contentDescription = strings.appName,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(sizeDp.dp)
            .shadow(4.dp, RoundedCornerShape((sizeDp / 4).coerceAtLeast(8).dp))
            .clip(RoundedCornerShape((sizeDp / 4).coerceAtLeast(8).dp))
            .border(
                1.5.dp,
                Color.White.copy(alpha = 0.9f),
                RoundedCornerShape((sizeDp / 4).coerceAtLeast(8).dp)
            )
    )
}

@Composable
fun FloatingHelplineFab(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val bobRangePx = with(density) { 3.dp.toPx() }
    val transition = rememberInfiniteTransition(label = "helpline_idle_anim")
    val tilt by transition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(260)
        ),
        label = "helpline_tilt"
    )
    val bobY by transition.animateFloat(
        initialValue = -bobRangePx,
        targetValue = bobRangePx,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "helpline_bob"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                rotationZ = tilt
                translationY = bobY
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(2.dp)
            .testTag("floating_helpline_fab")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .shadow(7.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFFEC0F65), Color(0xFFC8004E))
                    )
                )
                .border(2.dp, Color.White, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.SupportAgent,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFFC8004E),
            shadowElevation = 4.dp,
            modifier = Modifier.offset(y = (-7).dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun HelplineDialog(
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .testTag("helpline_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Branded Header Banner
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(MenuBlue, TelegramBlue)
                            )
                        )
                        .padding(vertical = 18.dp, horizontal = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AppBrandLogoBadge(sizeDp = 56)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.helplineTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.helplineSubtitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFDE4EE)
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Text(
                        text = strings.helplineGuideText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    // Official Telegram Helpline Row
                    Surface(
                        onClick = { openExternalUrl(context, DefaultCatalog.OFFICIAL_TELEGRAM_URL) },
                        shape = RoundedCornerShape(14.dp),
                        color = DeepBlueContainer,
                        border = BorderStroke(1.dp, TelegramBlue.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("helpline_telegram_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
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
                                    contentDescription = strings.helplineTelegramLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.helplineTelegramLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = DefaultCatalog.OFFICIAL_TELEGRAM_URL,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TelegramBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = null,
                                tint = TelegramBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Official imo-Only Helpline Row (Direct phone calls disabled; number blended into imo action)
                    Surface(
                        onClick = {
                            openImoContact(context, DefaultCatalog.OFFICIAL_HELPLINE_NUMBER, strings.imoReadyToast)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldContainer,
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("helpline_imo_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(EmeraldSuccess)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SupportAgent,
                                    contentDescription = strings.helplinePhoneLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.helplinePhoneLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.helplineImoOnlyBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldSuccess
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = strings.openImoBtn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.OpenInNew,
                                        contentDescription = strings.openImoBtn,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Official Support Email Row
                    Surface(
                        onClick = {
                            openEmailClient(
                                context,
                                DefaultCatalog.ADMIN_EMAIL,
                                "${strings.appName} - ${strings.helplineTitle}"
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFDE4EE),
                        border = BorderStroke(1.dp, RoyalPurple.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth().testTag("helpline_email_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RoyalPurple)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = strings.helplineEmailLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.helplineEmailLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = DefaultCatalog.ADMIN_EMAIL,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalPurple,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = strings.sendEmailBtn,
                                tint = RoyalPurple,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Support Hours Note
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AmberContainer)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = AmberPending,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.helplineHoursLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = MenuBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("helpline_close_btn")
                    ) {
                        Text(text = strings.okBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingCheckInFab(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val bobRangePx = with(density) { 3.dp.toPx() }
    val transition = rememberInfiniteTransition(label = "checkin_idle_anim")
    val tilt by transition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "checkin_tilt"
    )
    val bobY by transition.animateFloat(
        initialValue = -bobRangePx,
        targetValue = bobRangePx,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(340)
        ),
        label = "checkin_bob"
    )

    val brand = LocalBrandPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer {
                rotationZ = tilt
                translationY = bobY
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(2.dp)
            .testTag("floating_checkin_fab")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .shadow(7.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(brand.primary, brand.primaryDark)
                    )
                )
                .border(2.dp, Color.White, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.CardGiftcard,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = brand.primaryDark,
            shadowElevation = 4.dp,
            modifier = Modifier.offset(y = (-7).dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

data class FloatingNavItem<T>(
    val tab: T,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun <T> FloatingBottomNavBar(
    items: List<FloatingNavItem<T>>,
    selectedTab: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val brand = LocalBrandPalette.current
    val elevateCenter = items.size == 5
    Box(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(12f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .shadow(
                    elevation = 14.dp,
                    ambientColor = Color(0x280F172A),
                    spotColor = Color(0x280F172A)
                )
                .background(Color(0xFFF6F9FF))
                .border(width = 1.dp, color = Color(0xFFE2E8F5))
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                items.forEachIndexed { idx, item ->
                    val isSelected = item.tab == selectedTab
                    val isCenterRaised = elevateCenter && idx == 2
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelect(item.tab) }
                            .padding(top = 4.dp, bottom = 2.dp)
                            .testTag(item.testTag)
                    ) {
                        if (isCenterRaised) {
                            Spacer(modifier = Modifier.height(32.dp))
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (isSelected) brand.primary else Color(0xFF475569),
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (isSelected || isCenterRaised) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (isSelected || isCenterRaised) brand.primary else Color(0xFF475569),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (elevateCenter) {
            val centerItem = items[2]
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 22.dp)
                    .size(62.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        ambientColor = brand.primaryGlow,
                        spotColor = brand.primaryGlow
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(brand.primary.copy(alpha = 0.92f), brand.primary, brand.primaryDark))
                    )
                    .border(3.5.dp, Color.White, CircleShape)
                    .clickable { onSelect(centerItem.tab) }
                    .testTag(centerItem.testTag)
            ) {
                Icon(
                    imageVector = centerItem.icon,
                    contentDescription = centerItem.label,
                    tint = Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }
        }
    }
}

/**
 * Exact hollow-cone magenta megaphone icon matching the notice bar screenshot.
 */
@Composable
fun HollowMegaphoneIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFFEC0F65)
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = (2.1f * ((sx + sy) / 2f)).coerceAtLeast(1.5f)

        // Left solid vertical rounded back cap
        drawRoundRect(
            color = tint,
            topLeft = Offset(2.1f * sx, 9.0f * sy),
            size = Size(3.1f * sx, 6.0f * sy),
            cornerRadius = CornerRadius(1.4f * sx, 1.4f * sy)
        )

        // Hollow trapezoid cone body
        val conePath = Path().apply {
            moveTo(5.5f * sx, 9.1f * sy)
            lineTo(17.2f * sx, 5.2f * sy)
            lineTo(17.2f * sx, 18.8f * sy)
            lineTo(5.5f * sx, 14.9f * sy)
            close()
        }
        drawPath(
            path = conePath,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Right solid tall vertical rounded mouth rim
        drawRoundRect(
            color = tint,
            topLeft = Offset(17.1f * sx, 3.7f * sy),
            size = Size(3.0f * sx, 16.6f * sy),
            cornerRadius = CornerRadius(1.5f * sx, 1.5f * sy)
        )

        // Short tilted solid handle under left side of cone
        val handlePath = Path().apply {
            moveTo(7.3f * sx, 15.1f * sy)
            lineTo(8.9f * sx, 19.6f * sy)
            quadraticTo(9.1f * sx, 20.4f * sy, 10.1f * sx, 20.4f * sy)
            lineTo(11.1f * sx, 20.4f * sy)
            quadraticTo(12.2f * sx, 20.4f * sy, 12.0f * sx, 19.0f * sy)
            lineTo(10.7f * sx, 15.9f * sy)
            close()
        }
        drawPath(path = handlePath, color = tint)
    }
}

/**
 * Pure white rounded notice marquee pill bar matching Screenshot_20270101_112831_2_2117ebbb.jpg.
 */
@Composable
fun LiveNoticeBar(
    message: String,
    modifier: Modifier = Modifier
) {
    val cleanMessage = message.replace(Regex("\\s+"), " ").trim()
    if (cleanMessage.isEmpty()) return

    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .padding(bottom = 6.dp)
            .drawBehind {
                val r = 20.dp.toPx()
                drawRoundRect(
                    color = Color(0xFFE45686).copy(alpha = 0.14f),
                    topLeft = Offset(1.dp.toPx(), 4.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height),
                    cornerRadius = CornerRadius(r, r)
                )
                drawRoundRect(
                    color = Color(0xFFE45686).copy(alpha = 0.18f),
                    topLeft = Offset(2.dp.toPx(), 2.5.dp.toPx()),
                    size = Size(size.width - 4.dp.toPx(), size.height - 0.5.dp.toPx()),
                    cornerRadius = CornerRadius(r, r)
                )
            }
    ) {
        Surface(
            shape = shape,
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFECE3E7)),
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 66.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFF0F5))
                ) {
                    HollowMegaphoneIcon(
                        tint = Color(0xFFEC0F65),
                        modifier = Modifier
                            .size(25.dp)
                            .offset(x = (-0.5).dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = cleanMessage,
                    fontSize = 16.5.sp,
                    lineHeight = 22.sp,
                    color = Color(0xFF162032),
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(0.dp))
                        .basicMarquee(iterations = Int.MAX_VALUE)
                )
            }
        }
    }
}


