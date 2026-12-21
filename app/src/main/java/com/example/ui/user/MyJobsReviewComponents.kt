package com.example.ui.user

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MicroJobSubmission
import com.example.i18n.LocalStrings
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

private val ReviewCrimson = Color(0xFFE11D48)
private val ReviewCardBorder = Color(0xFFE5E7EB)
private val ReviewPendingBg = Color(0xFFFFFBEB)
private val ReviewPendingBorder = Color(0xFFFDE68A)

@Composable
private fun rememberProofImageBitmap(base64: String?): ImageBitmap? {
    return remember(base64) {
        if (base64.isNullOrBlank()) null
        else {
            try {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
    }
}

@Composable
fun CreatorPendingApprovalsCard(
    pendingSubmissions: List<MicroJobSubmission>,
    onApprove: (MicroJobSubmission) -> Unit,
    onRequestReject: (MicroJobSubmission) -> Unit,
    onZoomImage: (String) -> Unit,
    busySubmissionId: String?,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val jobStr = strings.myJobs

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ReviewPendingBorder),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 860.dp)
            .testTag("creator_pending_approvals_section")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(EmeraldSuccess.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FactCheck,
                            contentDescription = jobStr.creatorReviewQueueTitle,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = jobStr.creatorReviewQueueTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        Text(
                            text = jobStr.creatorReviewSectionHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ReviewCrimson
                ) {
                    Text(
                        text = "${pendingSubmissions.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = Color(0xFFF1F5F9))

            pendingSubmissions.forEach { sub ->
                CreatorProofReviewItemCard(
                    submission = sub,
                    onApprove = { onApprove(sub) },
                    onRequestReject = { onRequestReject(sub) },
                    onZoomImage = onZoomImage,
                    isBusy = busySubmissionId == sub.id
                )
            }
        }
    }
}

@Composable
fun CreatorProofReviewItemCard(
    submission: MicroJobSubmission,
    onApprove: () -> Unit,
    onRequestReject: () -> Unit,
    onZoomImage: (String) -> Unit,
    isBusy: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val jobStr = strings.myJobs
    val isPending = submission.status == "PENDING"
    val proofImages = submission.allProofImages

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isPending) ReviewPendingBg.copy(alpha = 0.65f) else Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, if (isPending) ReviewPendingBorder else ReviewCardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("creator_review_item_${submission.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = ReviewCrimson,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = submission.workerName.ifBlank { "Worker" },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFF1F2)
                    ) {
                        Text(
                            text = "৳${submission.rewardAmount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ReviewCrimson,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                StatusBadge(submission.status)
            }

            Text(
                text = submission.jobTitle,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = ReviewCrimson,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = submission.workProof,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )

            if (proofImages.isNotEmpty()) {
                Text(
                    text = jobStr.tapScreenshotHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(proofImages) { idx, imgB64 ->
                        val bmp = rememberProofImageBitmap(imgB64)
                        if (bmp != null) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, ReviewCardBorder, RoundedCornerShape(10.dp))
                                    .clickable { onZoomImage(imgB64) }
                                    .testTag("creator_review_img_${submission.id}_$idx")
                            ) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Proof screenshot ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ZoomIn,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.padding(3.dp).size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!submission.adminNote.isNullOrBlank()) {
                Text(
                    text = "${strings.adminNotePrefix} ${submission.adminNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (submission.status == "REJECTED") CrimsonError else EmeraldSuccess
                )
            }

            val tsText = formatTimestamp(submission.createdAt)
            if (tsText.isNotBlank()) {
                Text(
                    text = tsText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Directly underneath the pending submission: Checkmark (✓ Approve) & Reject (✕) actions
            if (isPending) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = onRequestReject,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CrimsonError),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(48.dp)
                            .testTag("creator_reject_btn_${submission.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = jobStr.rejectCrossBtn,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = jobStr.rejectCrossBtn,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Button(
                        enabled = !isBusy,
                        onClick = onApprove,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldSuccess,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("creator_approve_btn_${submission.id}")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = jobStr.approveCheckBtn,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = jobStr.approveCheckBtn,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreatorProofReviewDialog(
    title: String,
    submissions: List<MicroJobSubmission>,
    onDismiss: () -> Unit,
    onReviewSubmission: (MicroJobSubmission, Boolean, String, (Result<Unit>) -> Unit) -> Unit
) {
    val strings = LocalStrings.current
    val jobStr = strings.myJobs
    val topFeedback = LocalTopFeedback.current

    var busySubmissionId by remember { mutableStateOf<String?>(null) }
    var zoomedImageBase64 by remember { mutableStateOf<String?>(null) }
    var rejectingTarget by remember { mutableStateOf<MicroJobSubmission?>(null) }

    AlertDialog(
        onDismissRequest = { if (busySubmissionId == null) onDismiss() },
        title = {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = EmeraldSuccess)
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = strings.cancel)
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (submissions.isEmpty()) {
                    Text(
                        text = jobStr.noPendingApprovalsBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    submissions.forEach { sub ->
                        CreatorProofReviewItemCard(
                            submission = sub,
                            isBusy = busySubmissionId == sub.id,
                            onZoomImage = { zoomedImageBase64 = it },
                            onApprove = {
                                busySubmissionId = sub.id
                                onReviewSubmission(sub, true, "") { res ->
                                    busySubmissionId = null
                                    if (res.isSuccess) {
                                        topFeedback(jobStr.approveSuccessToast, true)
                                    } else {
                                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                    }
                                }
                            },
                            onRequestReject = { rejectingTarget = sub }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(strings.okBtn, fontWeight = FontWeight.Bold, color = ReviewCrimson)
            }
        }
    )

    zoomedImageBase64?.let { img ->
        ScreenshotZoomDialog(base64 = img, onDismiss = { zoomedImageBase64 = null })
    }

    rejectingTarget?.let { target ->
        RejectProofReasonDialog(
            submission = target,
            isBusy = busySubmissionId == target.id,
            onDismiss = { if (busySubmissionId == null) rejectingTarget = null },
            onConfirmReject = { reason ->
                busySubmissionId = target.id
                onReviewSubmission(target, false, reason) { res ->
                    busySubmissionId = null
                    if (res.isSuccess) {
                        rejectingTarget = null
                        topFeedback(jobStr.rejectSuccessToast, true)
                    } else {
                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                    }
                }
            }
        )
    }
}

@Composable
fun RejectProofReasonDialog(
    submission: MicroJobSubmission,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmReject: (String) -> Unit
) {
    val strings = LocalStrings.current
    val jobStr = strings.myJobs
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(jobStr.rejectReasonDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${submission.workerName} • ${submission.jobTitle}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(300) },
                    label = { Text(jobStr.rejectReasonHint) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("creator_reject_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = { onConfirmReject(reason.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp).testTag("creator_confirm_reject_btn")
            ) {
                Text(jobStr.rejectCrossBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isBusy,
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(strings.cancel) }
        }
    )
}

@Composable
fun ScreenshotZoomDialog(
    base64: String,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val bmp = rememberProofImageBitmap(base64)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.myJobs.submittedProofsTitle, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = strings.cancel)
                }
            }
        },
        text = {
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = "Zoomed proof screenshot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(strings.okBtn, fontWeight = FontWeight.Bold, color = ReviewCrimson)
            }
        }
    )
}

internal fun formatPendingApprovalsBadge(template: String, count: Int): String =
    String.format(Locale.US, template, count)
