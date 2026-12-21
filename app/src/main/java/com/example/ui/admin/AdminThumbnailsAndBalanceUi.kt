package com.example.ui.admin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.HomeBanner
import com.example.data.model.UserProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.formatBdt
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun encodeBannerImageCompact(context: Context, uri: Uri): String? {
    return try {
        val stream = context.contentResolver.openInputStream(uri) ?: return null
        val original = BitmapFactory.decodeStream(stream)
        stream.close()
        if (original == null) return null

        val maxDim = 960
        val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val w = (original.width * ratio).toInt().coerceAtLeast(1)
        val h = (original.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(original, w, h, true)

        var quality = 74
        var encoded: String? = null
        while (quality >= 40) {
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            val bytes = baos.toByteArray()
            if (bytes.size <= 260_000) {
                encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                break
            }
            quality -= 12
        }
        encoded
    } catch (_: Exception) {
        null
    }
}

@Composable
fun AdminThumbnailsManagerTab(
    banners: List<HomeBanner>,
    onSaveBanner: (HomeBanner, Boolean, (Result<Unit>) -> Unit) -> Unit,
    onDeleteBanner: (String, (Result<Unit>) -> Unit) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current
    val scope = rememberCoroutineScope()
    val isBn = strings.language == AppLanguage.BN

    var selectedBase64 by remember { mutableStateOf<String?>(null) }
    var imageUrl by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var actionUrl by remember { mutableStateOf("") }
    var isPublishing by remember { mutableStateOf(false) }
    var editingBanner by remember { mutableStateOf<HomeBanner?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) { encodeBannerImageCompact(context, uri) }
                if (encoded != null) {
                    selectedBase64 = encoded
                } else {
                    topFeedback(
                        if (isBn) "ছবিটি প্রসেস করা যায়নি — অন্য ছবি দিন" else "Could not process image",
                        false
                    )
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = RoyalPurple, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.adminCreateThumbnailTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selectedBase64 != null) EmeraldSuccess else RoyalPurple
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_pick_thumbnail_btn")
                ) {
                    Icon(
                        imageVector = if (selectedBase64 != null) Icons.Default.CheckCircle else Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        tint = if (selectedBase64 != null) EmeraldSuccess else RoyalPurple,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedBase64 != null) strings.adminThumbnailSelectedLabel else strings.adminPickThumbnailBtn,
                        color = if (selectedBase64 != null) EmeraldSuccess else RoyalPurple,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val previewBmp = remember(selectedBase64) {
                    selectedBase64?.let { raw ->
                        try {
                            val bytes = Base64.decode(raw, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
                if (previewBmp != null || imageUrl.trim().startsWith("http")) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 360.dp)
                                .height(104.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFE2E8F0))
                        ) {
                            if (previewBmp != null) {
                                Image(
                                    bitmap = previewBmp,
                                    contentDescription = strings.adminCreateThumbnailTitle,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = imageUrl.trim(),
                                    contentDescription = strings.adminCreateThumbnailTitle,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it.take(600) },
                    label = { Text(strings.adminThumbnailUrlLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_thumbnail_url_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(120) },
                    label = { Text(strings.adminThumbnailTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_thumbnail_title_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = actionUrl,
                    onValueChange = { actionUrl = it.take(500) },
                    label = { Text(strings.adminThumbnailLinkLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_thumbnail_link_input")
                )
                Spacer(modifier = Modifier.height(12.dp))

                val hasValidImage = selectedBase64 != null ||
                    (imageUrl.trim().length >= 10 &&
                        (imageUrl.trim().startsWith("https://") || imageUrl.trim().startsWith("http://")))

                Button(
                    enabled = !isPublishing && hasValidImage,
                    onClick = {
                        isPublishing = true
                        val nextOrder = (banners.maxOfOrNull { it.sortOrder } ?: 0L) + 1L
                        val newBanner = HomeBanner(
                            title = caption.trim(),
                            imageBase64 = selectedBase64,
                            imageUrl = imageUrl.trim().takeIf { it.isNotEmpty() },
                            actionUrl = actionUrl.trim().takeIf { it.isNotEmpty() },
                            sortOrder = nextOrder,
                            active = true
                        )
                        onSaveBanner(newBanner, true) { res ->
                            isPublishing = false
                            if (res.isSuccess) {
                                selectedBase64 = null
                                imageUrl = ""
                                caption = ""
                                actionUrl = ""
                                topFeedback(strings.adminThumbnailPublishedToast, true)
                            } else {
                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_publish_thumbnail_btn")
                ) {
                    Text(strings.adminPublishThumbnailBtn, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (banners.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                    Text(
                        text = if (isBn) {
                            "এখনো কোনো হোম পেজ থাম্বনেইল সেট করা হয়নি। উপর থেকে গ্যালারি বা লিংক দিয়ে থাম্বনেইল যুক্ত করুন।"
                        } else {
                            "No home thumbnails published yet. Pick a photo from gallery or paste an image URL above."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        items(banners, key = { "adm_ban_${it.id}" }) { banner ->
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                val bmp = remember(banner.imageBase64) {
                    banner.imageBase64?.takeIf { it.isNotBlank() }?.let { raw ->
                        try {
                            val bytes = Base64.decode(raw, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (bmp != null || !banner.imageUrl.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .width(104.dp)
                                .height(60.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFE2E8F0))
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = banner.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = banner.imageUrl,
                                    contentDescription = banner.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "#${banner.sortOrder} • ${banner.title.ifBlank { strings.adminThumbnailsTabTitle }}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!banner.actionUrl.isNullOrBlank()) {
                            Text(
                                text = banner.actionUrl,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = CyanAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = banner.active,
                            onCheckedChange = { checked ->
                                onSaveBanner(banner.copy(active = checked), false) { res ->
                                    if (res.isFailure) {
                                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                    }
                                }
                            }
                        )
                        IconButton(onClick = { editingBanner = banner }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Thumbnail", tint = VioletGlow)
                        }
                        IconButton(
                            onClick = {
                                onDeleteBanner(banner.id) { res ->
                                    if (res.isSuccess) {
                                        topFeedback(strings.statusCompleted, true)
                                    } else {
                                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Thumbnail", tint = CrimsonError)
                        }
                    }
                }
            }
        }
    }

    editingBanner?.let { banner ->
        var editTitle by remember(banner) { mutableStateOf(banner.title) }
        var editImageUrl by remember(banner) { mutableStateOf(banner.imageUrl.orEmpty()) }
        var editActionUrl by remember(banner) { mutableStateOf(banner.actionUrl.orEmpty()) }
        var editOrder by remember(banner) { mutableStateOf(banner.sortOrder.toString()) }
        var editBase64 by remember(banner) { mutableStateOf(banner.imageBase64) }
        var isSavingEdit by remember { mutableStateOf(false) }

        val editPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val encoded = withContext(Dispatchers.IO) { encodeBannerImageCompact(context, uri) }
                    if (encoded != null) editBase64 = encoded
                }
            }
        }

        AlertDialog(
            onDismissRequest = { if (!isSavingEdit) editingBanner = null },
            title = { Text(strings.adminCreateThumbnailTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            editPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.adminPickThumbnailBtn)
                    }
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it.take(120) },
                        label = { Text(strings.adminThumbnailTitleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editImageUrl,
                        onValueChange = { editImageUrl = it.take(600) },
                        label = { Text(strings.adminThumbnailUrlLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editActionUrl,
                        onValueChange = { editActionUrl = it.take(500) },
                        label = { Text(strings.adminThumbnailLinkLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editOrder,
                        onValueChange = { editOrder = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("#") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val hasEditImg = !editBase64.isNullOrBlank() ||
                    (editImageUrl.trim().length >= 10 &&
                        (editImageUrl.trim().startsWith("https://") || editImageUrl.trim().startsWith("http://")))
                Button(
                    enabled = !isSavingEdit && hasEditImg,
                    onClick = {
                        isSavingEdit = true
                        val updated = banner.copy(
                            title = editTitle.trim(),
                            imageBase64 = editBase64,
                            imageUrl = editImageUrl.trim().takeIf { it.isNotEmpty() },
                            actionUrl = editActionUrl.trim().takeIf { it.isNotEmpty() },
                            sortOrder = (editOrder.toLongOrNull() ?: banner.sortOrder).coerceIn(0L, 10000L)
                        )
                        onSaveBanner(updated, false) { res ->
                            isSavingEdit = false
                            if (res.isSuccess) {
                                editingBanner = null
                                topFeedback(strings.statusCompleted, true)
                            } else {
                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = Color.White)
                ) { Text(strings.saveChanges) }
            },
            dismissButton = {
                TextButton(enabled = !isSavingEdit, onClick = { editingBanner = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
fun AdminBalanceAdjustDialog(
    user: UserProfile,
    onDismiss: () -> Unit,
    onConfirm: (Boolean, Long, String, (Result<Long>) -> Unit) -> Unit
) {
    val strings = LocalStrings.current
    val topFeedback = LocalTopFeedback.current
    val isBn = strings.language == AppLanguage.BN

    var isCredit by remember(user.userId) { mutableStateOf(true) }
    var amountStr by remember(user.userId) { mutableStateOf("") }
    var noteStr by remember(user.userId) { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    val parsedAmount = amountStr.toLongOrNull() ?: 0L
    val exceedsBalanceOnDeduct = !isCredit && parsedAmount > user.balance

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Payments, contentDescription = null, tint = if (isCredit) EmeraldSuccess else CrimsonError)
                Spacer(modifier = Modifier.width(8.dp))
                Text("${strings.adminAdjustBalanceTitle} • ${user.name}", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${strings.totalBalance}: ${formatBdt(user.balance)} • ${user.phone}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = ElectricBlue,
                    fontWeight = FontWeight.Bold
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = isCredit,
                        onClick = { isCredit = true },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("admin_adjust_mode_credit")
                    ) {
                        Text(strings.adminCreditTab, maxLines = 1, color = if (isCredit) EmeraldSuccess else TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    SegmentedButton(
                        selected = !isCredit,
                        onClick = { isCredit = false },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("admin_adjust_mode_deduct")
                    ) {
                        Text(strings.adminDeductTab, maxLines = 1, color = if (!isCredit) CrimsonError else TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(50L, 100L, 500L, 1000L).forEach { preset ->
                        Surface(
                            onClick = { amountStr = preset.toString() },
                            shape = RoundedCornerShape(10.dp),
                            color = (if (isCredit) EmeraldSuccess else CrimsonError).copy(alpha = 0.12f),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "৳$preset",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isCredit) EmeraldSuccess else CrimsonError,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { c -> c.isDigit() }.take(7) },
                    label = { Text(strings.adminAdjustAmountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = exceedsBalanceOnDeduct,
                    modifier = Modifier.fillMaxWidth().testTag("admin_adjust_amount_input")
                )

                if (exceedsBalanceOnDeduct) {
                    Text(
                        text = if (isBn) {
                            "ব্যালেন্সের চেয়ে বেশি টাকা কাটা যাবে না (সর্বোচ্চ: ${formatBdt(user.balance)})"
                        } else {
                            "Cannot deduct more than current balance (${formatBdt(user.balance)})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonError
                    )
                }

                OutlinedTextField(
                    value = noteStr,
                    onValueChange = { noteStr = it.take(280) },
                    label = { Text(strings.adminAdjustNoteLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("admin_adjust_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting && parsedAmount > 0L && !exceedsBalanceOnDeduct,
                onClick = {
                    isSubmitting = true
                    onConfirm(isCredit, parsedAmount, noteStr) { res ->
                        isSubmitting = false
                        if (res.isSuccess) {
                            topFeedback(
                                if (isCredit) strings.adminBalanceCreditedToast else strings.adminBalanceDeductedToast,
                                true
                            )
                            onDismiss()
                        } else {
                            topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCredit) EmeraldSuccess else CrimsonError,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("admin_adjust_confirm_btn")
            ) {
                Text(if (isCredit) strings.adminCreditConfirmBtn else strings.adminDeductConfirmBtn)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
