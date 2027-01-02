package com.example.ui.admin

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.MicroJob
import com.example.data.model.MicroJobCategory
import com.example.data.model.MicroJobSubmission
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.JobBriefcaseIcon
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.AmberPending
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletGlow
import com.example.ui.user.defaultStepsForCategory
import com.example.ui.user.encodeJobProofImage
import com.example.ui.user.microJobCategoryLabel

@Composable
fun AdminMyJobsManagerTab(
    microJobs: List<MicroJob>,
    submissions: List<MicroJobSubmission>,
    onSaveJob: (MicroJob, Boolean, (Result<Unit>) -> Unit) -> Unit,
    onDeleteJob: (String, (Result<Unit>) -> Unit) -> Unit,
    onSeedStarterJobs: ((Result<Unit>) -> Unit) -> Unit,
    onReviewCampaign: (MicroJob, Boolean, String, (Result<Unit>) -> Unit) -> Unit,
    onReviewSubmission: (MicroJobSubmission, Boolean, String, (Result<Unit>) -> Unit) -> Unit
) {
    val strings = LocalStrings.current
    val mj = strings.myJobs
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current

    var subTab by remember { mutableIntStateOf(0) }
    var editingJob by remember { mutableStateOf<MicroJob?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var reviewCampaignTarget by remember { mutableStateOf<Pair<MicroJob, Boolean>?>(null) }
    var reviewSubmissionTarget by remember { mutableStateOf<Pair<MicroJobSubmission, Boolean>?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    val pendingProofsCount = remember(submissions) { submissions.count { it.status == "PENDING" } }
    val userCampaigns = remember(microJobs) {
        microJobs
            .filter { it.creatorRole == "USER" }
            .sortedBy { if (it.status == "PENDING") 0 else 1 }
    }
    val pendingCampaignsCount = remember(userCampaigns) { userCampaigns.count { it.status == "PENDING" } }
    val sortedSubmissions = remember(submissions) {
        submissions.sortedBy { if (it.status == "PENDING") 0 else 1 }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 860.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            SegmentedButton(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 3),
                modifier = Modifier.testTag("admin_myjobs_subtab_proofs")
            ) {
                Text("${mj.adminSubTabProofs} ($pendingProofsCount)", maxLines = 1)
            }
            SegmentedButton(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 3),
                modifier = Modifier.testTag("admin_myjobs_subtab_campaigns")
            ) {
                Text("${mj.adminSubTabCampaigns} ($pendingCampaignsCount)", maxLines = 1)
            }
            SegmentedButton(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(2, 3),
                modifier = Modifier.testTag("admin_myjobs_subtab_all")
            ) {
                Text("${mj.adminSubTabManageJobs} (${microJobs.size})", maxLines = 1)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            when (subTab) {
                0 -> {
                    if (sortedSubmissions.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                                Text(
                                    text = if (strings.language == AppLanguage.BN) {
                                        "এখনো কোনো মাই জবস কাজের প্রুফ জমা পড়েনি।"
                                    } else {
                                        "No worker proof submissions yet."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        items(sortedSubmissions, key = { "mj_sub_${it.id}" }) { sub ->
                            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sub.workerName.ifBlank { "Member" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${sub.jobTitle} • ${microJobCategoryLabel(sub.parsedCategory, mj)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VioletGlow,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = sub.workProof,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        if (!sub.adminNote.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${strings.adminNotePrefix} ${sub.adminNote}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberPending
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = formatTimestamp(sub.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatBdt(sub.rewardAmount),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                            color = EmeraldSuccess,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        StatusBadge(sub.status)
                                    }
                                }

                                val proofPhotos = sub.allProofImages
                                if (proofPhotos.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        itemsIndexed(proofPhotos) { idx, imgB64 ->
                                            val proofBmp = remember(imgB64) {
                                                try {
                                                    val bytes = Base64.decode(imgB64, Base64.DEFAULT)
                                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                                } catch (_: Exception) {
                                                    null
                                                }
                                            }
                                            if (proofBmp != null) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = "${mj.proofStepHintPrefix} #${idx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = CyanAccent,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Image(
                                                        bitmap = proofBmp,
                                                        contentDescription = "Micro job work proof image ${idx + 1}",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .width(180.dp)
                                                            .height(170.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .border(1.dp, CyanAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (sub.status == "PENDING") {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { reviewSubmissionTarget = sub to true },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldSuccess,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("admin_approve_job_sub_${sub.id}")
                                        ) {
                                            Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.approve)
                                        }
                                        OutlinedButton(
                                            onClick = { reviewSubmissionTarget = sub to false },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("admin_reject_job_sub_${sub.id}")
                                        ) {
                                            Icon(Icons.Default.Close, null, tint = CrimsonError, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.reject, color = CrimsonError)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (userCampaigns.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                                Text(
                                    text = if (strings.language == AppLanguage.BN) {
                                        "এখনো কোনো ইউজার জব পোস্ট করেনি।"
                                    } else {
                                        "No user-posted campaigns yet."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        items(userCampaigns, key = { "mj_camp_${it.id}" }) { job ->
                            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = job.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${job.creatorName} • ${microJobCategoryLabel(job.parsedCategory, mj)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = VioletGlow
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = job.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "${job.totalSpots} x ${formatBdt(job.rewardPerSpot)} = ${formatBdt(job.totalBudget)} (${job.completedSpots}/${job.totalSpots})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = CyanAccent
                                        )
                                        if (!job.actionUrl.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            OutlinedButton(
                                                onClick = { openExternalUrl(context, job.actionUrl) },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(mj.openJobLinkBtn, maxLines = 1)
                                            }
                                        }
                                        if (!job.adminNote.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${strings.adminNotePrefix} ${job.adminNote}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberPending
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatBdt(job.totalBudget),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                            color = EmeraldSuccess,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        StatusBadge(job.status)
                                    }
                                }

                                val steps = job.resolvedProofSteps(strings.language == AppLanguage.BN)
                                if (steps.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    steps.forEachIndexed { idx, step ->
                                        Text(
                                            text = "${idx + 1}. $step",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }

                                if (!job.sampleImageBase64.isNullOrBlank()) {
                                    val sampleBmp = remember(job.sampleImageBase64) {
                                        try {
                                            val bytes = Base64.decode(job.sampleImageBase64, Base64.DEFAULT)
                                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                        } catch (_: Exception) {
                                            null
                                        }
                                    }
                                    if (sampleBmp != null) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Image(
                                            bitmap = sampleBmp,
                                            contentDescription = mj.sampleScreenshotLabel,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                }

                                if (job.status == "PENDING") {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = mj.adminCampaignRefundNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { reviewCampaignTarget = job to true },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldSuccess,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("admin_approve_job_camp_${job.id}")
                                        ) {
                                            Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.approve)
                                        }
                                        OutlinedButton(
                                            onClick = { reviewCampaignTarget = job to false },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("admin_reject_job_camp_${job.id}")
                                        ) {
                                            Icon(Icons.Default.Close, null, tint = CrimsonError, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.reject, color = CrimsonError)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)
                        ) {
                            Button(
                                enabled = !isBusy,
                                onClick = {
                                    isCreatingNew = true
                                    editingJob = MicroJob(
                                        category = MicroJobCategory.FACEBOOK.name,
                                        rewardPerSpot = 5L,
                                        totalSpots = 50L,
                                        totalBudget = 250L,
                                        status = "ACTIVE"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_create_microjob_btn")
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(mj.adminPublishJobBtn, maxLines = 1)
                            }
                            if (microJobs.size < 4) {
                                OutlinedButton(
                                    enabled = !isBusy,
                                    onClick = {
                                        isBusy = true
                                        onSeedStarterJobs { res ->
                                            isBusy = false
                                            if (res.isSuccess) {
                                                topFeedback(strings.statusCompleted, true)
                                            } else {
                                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color.White,
                                        contentColor = RoyalPurple
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_seed_microjobs_btn")
                                ) {
                                    Text(mj.adminSeedJobsBtn, maxLines = 1)
                                }
                            }
                        }
                    }

                    if (microJobs.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(JobBriefcaseIcon, null, tint = RoyalPurple)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (strings.language == AppLanguage.BN) {
                                            "এখনো কোনো জব পাবলিশ করা হয়নি। উপরে \"নতুন জব দিন\" অথবা \"ডিফল্ট ৪টি জব যুক্ত করুন\" চাপুন।"
                                        } else {
                                            "No micro-jobs yet. Tap Publish Job or Seed 4 Starter Jobs above."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    items(microJobs, key = { "mj_all_${it.id}" }) { job ->
                        GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = (if (job.creatorRole == "ADMIN") ElectricBlue else RoyalPurple).copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = job.creatorRole,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (job.creatorRole == "ADMIN") ElectricBlue else RoyalPurple,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = job.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${microJobCategoryLabel(job.parsedCategory, mj)} • ${formatBdt(job.rewardPerSpot)} • ${job.completedSpots}/${job.totalSpots}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = CyanAccent
                                    )
                                    Text(
                                        text = job.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    StatusBadge(job.status)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (job.status == "ACTIVE" || job.status == "PAUSED") {
                                            Switch(
                                                checked = job.status == "ACTIVE",
                                                onCheckedChange = { checked ->
                                                    val nextStatus = if (checked) "ACTIVE" else "PAUSED"
                                                    onSaveJob(job.copy(status = nextStatus), false) { res ->
                                                        if (res.isFailure) {
                                                            topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.testTag("admin_toggle_microjob_${job.id}")
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                isCreatingNew = false
                                                editingJob = job
                                            },
                                            modifier = Modifier.testTag("admin_edit_microjob_${job.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Micro Job", tint = VioletGlow)
                                        }
                                        IconButton(
                                            onClick = {
                                                onDeleteJob(job.id) { res ->
                                                    if (res.isSuccess) {
                                                        topFeedback(strings.statusCompleted, true)
                                                    } else {
                                                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.testTag("admin_delete_microjob_${job.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Micro Job", tint = CrimsonError)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingJob?.let { job ->
        val isBn = strings.language == AppLanguage.BN
        var selectedCategory by remember(job) { mutableStateOf(job.parsedCategory) }
        var titleStr by remember(job) { mutableStateOf(job.title) }
        var descStr by remember(job) { mutableStateOf(job.description) }
        var urlStr by remember(job) { mutableStateOf(job.actionUrl.orEmpty()) }
        var rewardStr by remember(job) { mutableStateOf(job.rewardPerSpot.coerceAtLeast(1L).toString()) }
        var spotsStr by remember(job) { mutableStateOf(job.totalSpots.coerceAtLeast(1L).toString()) }
        var isActive by remember(job) { mutableStateOf(job.status != "PAUSED") }
        var sampleImageBase64 by remember(job) { mutableStateOf(job.sampleImageBase64) }
        var hasCustomSteps by remember(job) { mutableStateOf(!isCreatingNew || job.proofSteps.isNotEmpty()) }
        val proofStepInputs = remember(job) {
            mutableStateListOf<String>().apply {
                addAll(job.resolvedProofSteps(isBn))
            }
        }
        var isSaving by remember { mutableStateOf(false) }

        val samplePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                val encoded = encodeJobProofImage(context, uri)
                if (encoded != null) {
                    sampleImageBase64 = encoded
                } else {
                    topFeedback("Image too large", false)
                }
            }
        }

        val parsedReward = (rewardStr.toLongOrNull() ?: 0L).coerceIn(0L, 10_000L)
        val parsedSpots = (spotsStr.toLongOrNull() ?: 0L).coerceIn(0L, 100_000L)
        val calculatedBudget = parsedReward * parsedSpots
        val cleanedProofSteps = proofStepInputs.map { it.trim() }.filter { it.isNotEmpty() }.take(3)

        AlertDialog(
            onDismissRequest = { if (!isSaving) editingJob = null },
            title = {
                Text(
                    text = if (isCreatingNew) mj.adminCreateJobTitle else mj.adminMyJobsTabTitle,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(mj.postJobCategoryLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MicroJobCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = cat
                                    if (!hasCustomSteps) {
                                        proofStepInputs.clear()
                                        proofStepInputs.addAll(defaultStepsForCategory(cat, isBn))
                                    }
                                },
                                label = { Text(microJobCategoryLabel(cat, mj), maxLines = 1) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = titleStr,
                        onValueChange = { titleStr = it.take(120) },
                        label = { Text(mj.postJobTitleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_job_title_input")
                    )
                    OutlinedTextField(
                        value = descStr,
                        onValueChange = { descStr = it.take(800) },
                        label = { Text(mj.postJobDescLabel) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("admin_job_desc_input")
                    )
                    OutlinedTextField(
                        value = urlStr,
                        onValueChange = { urlStr = it.take(500) },
                        label = { Text(mj.postJobUrlLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_job_url_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rewardStr,
                            onValueChange = { rewardStr = it.filter { c -> c.isDigit() }.take(5) },
                            label = { Text(mj.postJobRewardLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_job_reward_input")
                        )
                        OutlinedTextField(
                            value = spotsStr,
                            onValueChange = { spotsStr = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text(mj.postJobSpotsLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_job_spots_input")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = mj.proofStepsSetupLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (proofStepInputs.size < 3) {
                            TextButton(
                                onClick = {
                                    hasCustomSteps = true
                                    proofStepInputs.add("")
                                }
                            ) {
                                Text(mj.addProofStepBtn, color = RoyalPurple, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    proofStepInputs.forEachIndexed { idx, stepText ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = stepText,
                                onValueChange = {
                                    hasCustomSteps = true
                                    proofStepInputs[idx] = it.take(120)
                                },
                                label = { Text("${idx + 1}. ${mj.proofStepHintPrefix}") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("admin_job_proof_step_$idx")
                            )
                            if (proofStepInputs.size > 1) {
                                IconButton(
                                    onClick = {
                                        hasCustomSteps = true
                                        proofStepInputs.removeAt(idx)
                                    }
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove step", tint = CrimsonError)
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            samplePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_job_sample_img_btn")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (sampleImageBase64 == null) mj.attachSampleScreenshotBtn else mj.fileChosenBadge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!sampleImageBase64.isNullOrBlank()) {
                        val previewBmp = remember(sampleImageBase64) {
                            try {
                                val bytes = Base64.decode(sampleImageBase64, Base64.DEFAULT)
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                            } catch (_: Exception) {
                                null
                            }
                        }
                        if (previewBmp != null) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Image(
                                    bitmap = previewBmp,
                                    contentDescription = mj.sampleScreenshotLabel,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                IconButton(
                                    onClick = { sampleImageBase64 = null },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.9f)) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove sample", tint = CrimsonError, modifier = Modifier.padding(4.dp))
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "${mj.postJobTotalBudgetLabel}: ${formatBdt(calculatedBudget)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isCreatingNew && (job.status == "ACTIVE" || job.status == "PAUSED")) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.statusActive, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = isActive, onCheckedChange = { isActive = it })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSaving && titleStr.trim().length >= 2 && descStr.trim().length >= 4 && parsedReward > 0L && parsedSpots > 0L && cleanedProofSteps.isNotEmpty(),
                    onClick = {
                        isSaving = true
                        val nextStatus = when {
                            isCreatingNew -> "ACTIVE"
                            job.status == "ACTIVE" || job.status == "PAUSED" -> if (isActive) "ACTIVE" else "PAUSED"
                            else -> job.status
                        }
                        val updated = job.copy(
                            category = selectedCategory.name,
                            title = titleStr.trim(),
                            description = descStr.trim(),
                            actionUrl = urlStr.trim().takeIf { it.isNotEmpty() },
                            rewardPerSpot = parsedReward,
                            totalSpots = parsedSpots,
                            totalBudget = calculatedBudget,
                            proofSteps = cleanedProofSteps,
                            sampleImageBase64 = sampleImageBase64,
                            status = nextStatus
                        )
                        onSaveJob(updated, isCreatingNew) { res ->
                            isSaving = false
                            if (res.isSuccess) {
                                editingJob = null
                                topFeedback(strings.statusCompleted, true)
                            } else {
                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = Color.White),
                    modifier = Modifier.testTag("admin_job_save_confirm")
                ) {
                    Text(if (isCreatingNew) mj.adminPublishJobBtn else strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(enabled = !isSaving, onClick = { editingJob = null }) { Text(strings.cancel) }
            }
        )
    }

    reviewCampaignTarget?.let { (campaign, approve) ->
        var note by remember(campaign.id, approve) { mutableStateOf("") }
        var isSubmitting by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!isSubmitting) reviewCampaignTarget = null },
            title = {
                Text(
                    text = if (approve) strings.approve else strings.reject,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${campaign.title} (${formatBdt(campaign.totalBudget)})", style = MaterialTheme.typography.titleSmall)
                    if (!approve) {
                        Text(mj.adminCampaignRefundNote, style = MaterialTheme.typography.bodySmall, color = AmberPending)
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(300) },
                        label = { Text(strings.adminNoteOptional) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        isSubmitting = true
                        onReviewCampaign(campaign, approve, note) { res ->
                            isSubmitting = false
                            if (res.isSuccess) {
                                reviewCampaignTarget = null
                                topFeedback(strings.statusCompleted, true)
                            } else {
                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (approve) EmeraldSuccess else CrimsonError)
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(enabled = !isSubmitting, onClick = { reviewCampaignTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    reviewSubmissionTarget?.let { (sub, approve) ->
        var note by remember(sub.id, approve) { mutableStateOf("") }
        var isSubmitting by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!isSubmitting) reviewSubmissionTarget = null },
            title = {
                Text(
                    text = if (approve) strings.approve else strings.reject,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${sub.workerName} • ${formatBdt(sub.rewardAmount)}", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(300) },
                        label = { Text(strings.adminNoteOptional) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        isSubmitting = true
                        onReviewSubmission(sub, approve, note) { res ->
                            isSubmitting = false
                            if (res.isSuccess) {
                                reviewSubmissionTarget = null
                                topFeedback(strings.statusCompleted, true)
                            } else {
                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (approve) EmeraldSuccess else CrimsonError)
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(enabled = !isSubmitting, onClick = { reviewSubmissionTarget = null }) { Text(strings.cancel) }
            }
        )
    }
}
