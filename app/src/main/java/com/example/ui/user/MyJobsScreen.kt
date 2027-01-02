package com.example.ui.user

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MicroJob
import com.example.data.model.MicroJobCategory
import com.example.data.model.MicroJobSubmission
import com.example.data.model.UserProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.i18n.MyJobsStrings
import com.example.ui.components.JobBriefcaseIcon
import com.example.ui.components.JobPostNotebookIcon
import com.example.ui.components.LocalTopFeedback
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatBdt
import com.example.ui.components.formatTimestamp
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.ByteArrayOutputStream

private val JobsPageCanvas = Color(0xFFF8F9FB)
private val JobsCrimson = Color(0xFFEC0F65)
private val JobsPinkBg = Color(0xFFFDE4EE)
private val JobsPinkBorder = Color(0xFFF8BBD0)
private val JobsCardBorder = Color(0xFFF8BBD0)
private val JobsTrackGray = Color(0xFFFDE4EE)

fun microJobCategoryLabel(cat: MicroJobCategory, strings: MyJobsStrings): String = when (cat) {
    MicroJobCategory.FACEBOOK -> strings.catFacebook
    MicroJobCategory.TIKTOK -> strings.catTiktok
    MicroJobCategory.YOUTUBE -> strings.catYoutube
    MicroJobCategory.SIGNUP -> strings.catSignup
    MicroJobCategory.TELEGRAM -> strings.catTelegram
    MicroJobCategory.WHATSAPP -> strings.catWhatsapp
    MicroJobCategory.OTHER -> strings.catOther
}

fun microJobCategoryIcon(cat: MicroJobCategory): ImageVector = when (cat) {
    MicroJobCategory.FACEBOOK -> Icons.Default.ThumbUp
    MicroJobCategory.TIKTOK -> Icons.Default.RocketLaunch
    MicroJobCategory.YOUTUBE -> Icons.Default.PlayCircleFilled
    MicroJobCategory.SIGNUP -> Icons.Default.CheckCircle
    MicroJobCategory.TELEGRAM -> Icons.AutoMirrored.Filled.Send
    MicroJobCategory.WHATSAPP -> Icons.Default.Whatshot
    MicroJobCategory.OTHER -> Icons.Default.Chat
}

fun defaultStepsForCategory(cat: MicroJobCategory, isBn: Boolean): List<String> =
    MicroJob(category = cat.name).resolvedProofSteps(isBn)

fun encodeJobProofImage(context: Context, uri: Uri): String? {
    return try {
        val stream = context.contentResolver.openInputStream(uri) ?: return null
        val original = BitmapFactory.decodeStream(stream)
        stream.close()
        if (original == null) return null

        val dimensions = listOf(540, 420)
        val qualities = listOf(55, 40)
        for (maxDim in dimensions) {
            val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
            val w = (original.width * ratio).toInt().coerceAtLeast(1)
            val h = (original.height * ratio).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(original, w, h, true)
            for (q in qualities) {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, q, baos)
                val bytes = baos.toByteArray()
                if (bytes.size <= 85_000) {
                    return Base64.encodeToString(bytes, Base64.NO_WRAP)
                }
            }
        }
        null
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun rememberDecodedBase64Bitmap(base64: String?): ImageBitmap? {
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
fun MyJobsScreen(
    profile: UserProfile,
    activeJobs: List<MicroJob>,
    mySubmissions: List<MicroJobSubmission>,
    myPostedJobs: List<MicroJob>,
    creatorJobSubmissions: List<MicroJobSubmission> = emptyList(),
    onBack: () -> Unit,
    onGoDeposit: () -> Unit,
    onSubmitJobWork: (UserProfile, MicroJob, String, List<String>, (Result<Unit>) -> Unit) -> Unit,
    onPostNewJob: (UserProfile, MicroJobCategory, String, String, String?, Long, Long, List<String>, String?, (Result<String>) -> Unit) -> Unit,
    onReviewPostedJobSubmission: (MicroJobSubmission, Boolean, String, (Result<Unit>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(Unit)) }
) {
    val strings = LocalStrings.current
    val jobStr = strings.myJobs
    val isBn = strings.language == AppLanguage.BN
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<MicroJobCategory?>(null) }
    var showCategoryDropdown by remember { mutableStateOf(false) }

    var activeJobForDetail by remember { mutableStateOf<MicroJob?>(null) }
    var showPostJobDialog by remember { mutableStateOf(false) }
    var showWorkHistoryDialog by remember { mutableStateOf(false) }
    var selectedJobForReview by remember { mutableStateOf<MicroJob?>(null) }

    val submissionByJobId = remember(mySubmissions) {
        mySubmissions.associateBy { it.jobId }
    }

    val filteredJobs = remember(activeJobs, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        activeJobs.filter { job ->
            job.remainingSpots > 0L &&
                (selectedCategory == null || job.parsedCategory == selectedCategory) &&
                (q.isEmpty() ||
                    job.title.lowercase().contains(q) ||
                    job.description.lowercase().contains(q) ||
                    job.category.lowercase().contains(q))
        }
    }

    val detailJob = activeJobForDetail
    if (detailJob != null) {
        val subsForDetailJob = remember(creatorJobSubmissions, detailJob.id) {
            creatorJobSubmissions.filter { it.jobId == detailJob.id }
        }
        JobProofSubmissionScreen(
            profile = profile,
            job = detailJob,
            existingSubmission = submissionByJobId[detailJob.id],
            creatorSubmissionsForJob = subsForDetailJob,
            onBack = { activeJobForDetail = null },
            onSubmitJobWork = onSubmitJobWork,
            onReviewPostedJobSubmission = onReviewPostedJobSubmission
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(JobsPageCanvas)
        ) {
            Surface(
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("my_jobs_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backToHome,
                                tint = TextPrimary
                            )
                        }
                        Text(
                            text = jobStr.menuMyJobs,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = { showPostJobDialog = true },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JobsCrimson,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("my_jobs_post_job_btn")
                    ) {
                        Icon(JobPostNotebookIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = jobStr.postJobBtn.removePrefix("+ "),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Surface(
                        onClick = { showWorkHistoryDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, JobsCardBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                            .height(54.dp)
                            .testTag("my_jobs_history_btn")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = jobStr.viewWorkHistoryBtn,
                                tint = JobsCrimson,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = jobStr.viewWorkHistoryBtn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1F2937),
                                letterSpacing = 0.4.sp
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, JobsCardBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, Color(0xFFDDE3EC), RoundedCornerShape(12.dp))
                                    .background(Color.White)
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 14.dp)
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = jobStr.searchJobsHint,
                                            color = Color(0xFF94A3B8),
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        cursorBrush = SolidColor(JobsCrimson),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("my_jobs_search_input")
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .width(54.dp)
                                        .fillMaxHeight()
                                        .background(JobsCrimson)
                                        .clickable { }
                                        .testTag("my_jobs_search_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = jobStr.searchJobsHint,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    onClick = { showCategoryDropdown = true },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFDDE3EC)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("my_jobs_category_dropdown")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = selectedCategory?.let { microJobCategoryLabel(it, jobStr) }
                                                ?: jobStr.allCategoriesLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = Color(0xFF475569)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showCategoryDropdown,
                                    onDismissRequest = { showCategoryDropdown = false },
                                    modifier = Modifier.background(Color.White)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(jobStr.allCategoriesLabel, fontWeight = FontWeight.SemiBold) },
                                        onClick = {
                                            selectedCategory = null
                                            showCategoryDropdown = false
                                        }
                                    )
                                    MicroJobCategory.entries.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(microJobCategoryLabel(cat, jobStr)) },
                                            onClick = {
                                                selectedCategory = cat
                                                showCategoryDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredJobs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, JobsCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 860.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(28.dp)
                            ) {
                                Icon(
                                    imageVector = JobBriefcaseIcon,
                                    contentDescription = null,
                                    tint = JobsCrimson,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = jobStr.noJobsFound,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(filteredJobs, key = { it.id }) { job ->
                        MicroJobFeedCard(
                            job = job,
                            spotsLeftLabel = "${job.remainingSpots} ${jobStr.spotsLeftSuffix}",
                            onClick = { activeJobForDetail = job },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 860.dp)
                                .testTag("micro_job_card_${job.id}")
                        )
                    }
                }
            }
        }
    }

    // User Post a Job Dialog (includes 1–3 required proof steps + optional sample screenshot)
    if (showPostJobDialog) {
        var selectedCat by remember { mutableStateOf(MicroJobCategory.YOUTUBE) }
        var jobTitle by remember { mutableStateOf("") }
        var jobDesc by remember { mutableStateOf("") }
        var jobUrl by remember { mutableStateOf("") }
        var rewardStr by remember { mutableStateOf("5") }
        var spotsStr by remember { mutableStateOf("20") }
        var sampleImageBase64 by remember { mutableStateOf<String?>(null) }
        var hasCustomProofSteps by remember { mutableStateOf(false) }
        val proofStepInputs = remember {
            mutableStateListOf<String>().apply {
                addAll(defaultStepsForCategory(MicroJobCategory.YOUTUBE, isBn))
            }
        }
        var isPosting by remember { mutableStateOf(false) }

        val sampleImagePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                val encoded = encodeJobProofImage(context, uri)
                if (encoded != null) {
                    sampleImageBase64 = encoded
                } else {
                    topFeedback("ছবি সাইজ বড়, ছোট স্ক্রিনশট দিন", false)
                }
            }
        }
        val sampleBmp = rememberDecodedBase64Bitmap(sampleImageBase64)

        val rewardVal = rewardStr.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        val spotsVal = spotsStr.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        val totalBudget = rewardVal * spotsVal
        val hasEnoughBalance = totalBudget > 0L && profile.balance >= totalBudget
        val cleanedProofSteps = proofStepInputs.map { it.trim() }.filter { it.isNotEmpty() }.take(3)

        AlertDialog(
            onDismissRequest = { if (!isPosting) showPostJobDialog = false },
            title = {
                Text(jobStr.postJobDialogTitle, fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "${jobStr.postJobCategoryLabel}:",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MicroJobCategory.entries.toList()) { cat ->
                            FilterChip(
                                selected = selectedCat == cat,
                                onClick = {
                                    selectedCat = cat
                                    if (!hasCustomProofSteps) {
                                        proofStepInputs.clear()
                                        proofStepInputs.addAll(defaultStepsForCategory(cat, isBn))
                                    }
                                },
                                label = {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = jobTitle,
                        onValueChange = { jobTitle = it.take(120) },
                        label = { Text(jobStr.postJobTitleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("post_job_title_input")
                    )
                    OutlinedTextField(
                        value = jobDesc,
                        onValueChange = { jobDesc = it.take(800) },
                        label = { Text(jobStr.postJobDescLabel) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("post_job_desc_input")
                    )
                    OutlinedTextField(
                        value = jobUrl,
                        onValueChange = { jobUrl = it.take(500) },
                        label = { Text(jobStr.postJobUrlLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("post_job_url_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rewardStr,
                            onValueChange = { rewardStr = it.filter { c -> c.isDigit() }.take(5) },
                            label = { Text(jobStr.postJobRewardLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("post_job_reward_input")
                        )
                        OutlinedTextField(
                            value = spotsStr,
                            onValueChange = { spotsStr = it.filter { c -> c.isDigit() }.take(5) },
                            label = { Text(jobStr.postJobSpotsLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("post_job_spots_input")
                        )
                    }

                    // Required Proof Steps Setup (1–3 screenshots)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = jobStr.proofStepsSetupLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (proofStepInputs.size < 3) {
                            TextButton(
                                onClick = {
                                    hasCustomProofSteps = true
                                    proofStepInputs.add("")
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(jobStr.addProofStepBtn, color = JobsCrimson, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    proofStepInputs.forEachIndexed { idx, value ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = value,
                                onValueChange = {
                                    hasCustomProofSteps = true
                                    proofStepInputs[idx] = it.take(120)
                                },
                                label = { Text("${idx + 1}. ${jobStr.proofStepHintPrefix}") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("post_job_proof_step_$idx")
                            )
                            if (proofStepInputs.size > 1) {
                                IconButton(
                                    onClick = {
                                        hasCustomProofSteps = true
                                        proofStepInputs.removeAt(idx)
                                    },
                                    modifier = Modifier.testTag("post_job_remove_step_$idx")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove step", tint = CrimsonError)
                                }
                            }
                        }
                    }

                    // Optional Sample Screenshot picker
                    OutlinedButton(
                        onClick = {
                            sampleImagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("post_job_sample_image_btn")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, null, tint = JobsCrimson, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (sampleImageBase64 == null) jobStr.attachSampleScreenshotBtn else jobStr.fileChosenBadge,
                            color = if (sampleImageBase64 == null) TextPrimary else EmeraldSuccess,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (sampleBmp != null) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Image(
                                bitmap = sampleBmp,
                                contentDescription = jobStr.sampleScreenshotLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, JobsCardBorder, RoundedCornerShape(10.dp))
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

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (hasEnoughBalance || totalBudget == 0L) JobsPinkBg else Color(0xFFFFF0F5),
                        border = BorderStroke(1.dp, if (hasEnoughBalance || totalBudget == 0L) JobsPinkBorder else CrimsonError),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "${jobStr.postJobTotalBudgetLabel}: ${formatBdt(totalBudget)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = JobsCrimson
                            )
                            Text(
                                text = "${strings.totalBalance}: ${com.example.ui.components.formatWalletBdt(profile.balance, profile.balancePoisha)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            if (totalBudget > 0L && !hasEnoughBalance) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = jobStr.postJobDepositRequiredMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonError,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = {
                                        showPostJobDialog = false
                                        onGoDeposit()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("post_job_go_deposit_btn")
                                ) {
                                    Text(jobStr.postJobGoDepositBtn, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isPosting &&
                        hasEnoughBalance &&
                        jobTitle.trim().length >= 2 &&
                        jobDesc.trim().length >= 4 &&
                        rewardVal >= 1L &&
                        spotsVal >= 1L &&
                        cleanedProofSteps.isNotEmpty(),
                    onClick = {
                        isPosting = true
                        onPostNewJob(
                            profile,
                            selectedCat,
                            jobTitle,
                            jobDesc,
                            jobUrl.ifBlank { null },
                            rewardVal,
                            spotsVal,
                            cleanedProofSteps,
                            sampleImageBase64
                        ) { res ->
                            isPosting = false
                            if (res.isSuccess) {
                                showPostJobDialog = false
                                topFeedback(jobStr.postJobSubmittedToast, true)
                            } else {
                                topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JobsCrimson, contentColor = Color.White),
                    modifier = Modifier.testTag("post_job_confirm_btn")
                ) {
                    Text(jobStr.postJobConfirmBtn, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(enabled = !isPosting, onClick = { showPostJobDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // View Work History & My Posted Jobs Dialog
    if (showWorkHistoryDialog) {
        var historyTab by remember { mutableIntStateOf(0) }

        AlertDialog(
            onDismissRequest = { showWorkHistoryDialog = false },
            title = {
                Text(jobStr.workHistoryTitle, fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = historyTab == 0,
                            onClick = { historyTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) {
                            Text("${jobStr.tabMySubmissions} (${mySubmissions.size})", maxLines = 1)
                        }
                        SegmentedButton(
                            selected = historyTab == 1,
                            onClick = { historyTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) {
                            Text("${jobStr.tabMyPostedJobs} (${myPostedJobs.size})", maxLines = 1)
                        }
                    }

                    if (historyTab == 0) {
                        if (mySubmissions.isEmpty()) {
                            Text(jobStr.noSubmissionsYet, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(mySubmissions, key = { it.id }) { sub ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, JobsCardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = sub.jobTitle,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimary,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                StatusBadge(sub.status)
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "৳${sub.rewardAmount} • ${sub.workProof}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!sub.adminNote.isNullOrBlank()) {
                                                Text(
                                                    text = "${strings.adminNotePrefix} ${sub.adminNote}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = JobsCrimson
                                                )
                                            }
                                            Text(
                                                text = formatTimestamp(sub.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (myPostedJobs.isEmpty()) {
                            Text(jobStr.noPostedJobsYet, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(myPostedJobs, key = { it.id }) { posted ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, JobsCardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = posted.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimary,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                StatusBadge(posted.status)
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${posted.completedSpots}/${posted.totalSpots} • ৳${posted.rewardPerSpot} (${formatBdt(posted.totalBudget)})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = JobsCrimson,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (!posted.adminNote.isNullOrBlank()) {
                                                Text(
                                                    text = "${strings.adminNotePrefix} ${posted.adminNote}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                            val jobSubsCount = creatorJobSubmissions.count { it.jobId == posted.id }
                                            val jobPendingCount = creatorJobSubmissions.count {
                                                it.jobId == posted.id && it.status == "PENDING"
                                            }
                                            if (jobSubsCount > 0) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                OutlinedButton(
                                                    onClick = { selectedJobForReview = posted },
                                                    border = BorderStroke(1.dp, EmeraldSuccess),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldSuccess),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .testTag("posted_job_review_btn_${posted.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.FactCheck,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = if (jobPendingCount > 0) {
                                                            "${jobStr.submittedProofsTitle} ($jobSubsCount) • $jobPendingCount ✓"
                                                        } else {
                                                            "${jobStr.submittedProofsTitle} ($jobSubsCount)"
                                                        },
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWorkHistoryDialog = false }) {
                    Text(strings.okBtn, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    selectedJobForReview?.let { targetJob ->
        val filteredForJob = remember(creatorJobSubmissions, targetJob.id) {
            creatorJobSubmissions.filter { it.jobId == targetJob.id }
        }
        CreatorProofReviewDialog(
            title = targetJob.title,
            submissions = filteredForJob,
            onDismiss = { selectedJobForReview = null },
            onReviewSubmission = onReviewPostedJobSubmission
        )
    }
}

@Composable
private fun JobProofSubmissionScreen(
    profile: UserProfile,
    job: MicroJob,
    existingSubmission: MicroJobSubmission?,
    creatorSubmissionsForJob: List<MicroJobSubmission> = emptyList(),
    onBack: () -> Unit,
    onSubmitJobWork: (UserProfile, MicroJob, String, List<String>, (Result<Unit>) -> Unit) -> Unit,
    onReviewPostedJobSubmission: (MicroJobSubmission, Boolean, String, (Result<Unit>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(Unit)) }
) {
    BackHandler(onBack = onBack)

    val strings = LocalStrings.current
    val jobStr = strings.myJobs
    val isBn = strings.language == AppLanguage.BN
    val context = LocalContext.current
    val topFeedback = LocalTopFeedback.current

    val isOwnUserJob = job.creatorRole != "ADMIN" && job.creatorUid == profile.userId
    val requiredSteps = remember(job, isBn) { job.resolvedProofSteps(isBn) }

    var pickedImages by remember(job.id) { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var activePickerSlot by remember(job.id) { mutableIntStateOf(0) }
    var extraNote by remember(job.id) { mutableStateOf("") }
    var isSubmitting by remember(job.id) { mutableStateOf(false) }

    val proofPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeJobProofImage(context, uri)
            if (encoded != null) {
                pickedImages = pickedImages + (activePickerSlot to encoded)
            } else {
                topFeedback("ছবি সাইজ বড়, ছোট স্ক্রিনশট দিন", false)
            }
        }
    }

    val sampleBmp = rememberDecodedBase64Bitmap(job.sampleImageBase64)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JobsPageCanvas)
    ) {
        Surface(
            color = Color.White,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = { if (!isSubmitting) onBack() },
                    modifier = Modifier.testTag("job_detail_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.backToHome,
                        tint = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = microJobCategoryLabel(job.parsedCategory, jobStr),
                        style = MaterialTheme.typography.labelSmall,
                        color = JobsCrimson,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = JobsPinkBg,
                    border = BorderStroke(1.dp, JobsPinkBorder)
                ) {
                    Text(
                        text = "৳${job.rewardPerSpot}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = JobsCrimson,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp)
        ) {
            // Task Details + Optional Sample Screenshot + Task Link Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                border = BorderStroke(1.dp, JobsCardBorder),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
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
                        Text(
                            text = job.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${job.completedSpots}/${job.totalSpots}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF475569)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, JobsCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = job.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    if (sampleBmp != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = jobStr.sampleScreenshotLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary
                            )
                            Image(
                                bitmap = sampleBmp,
                                contentDescription = jobStr.sampleScreenshotLabel,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, JobsCardBorder, RoundedCornerShape(12.dp))
                            )
                        }
                    }

                    if (!job.actionUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { openExternalUrl(context, job.actionUrl) },
                            border = BorderStroke(1.dp, JobsCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("micro_job_open_link_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = JobsCrimson, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(jobStr.openJobLinkBtn, color = JobsCrimson, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            when {
                isOwnUserJob -> {
                    var detailBusyId by remember { mutableStateOf<String?>(null) }
                    var detailZoomBase64 by remember { mutableStateOf<String?>(null) }
                    var detailRejectTarget by remember { mutableStateOf<MicroJobSubmission?>(null) }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFDE4EE),
                        border = BorderStroke(1.dp, Color(0xFFF8BBD0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                    ) {
                        Text(
                            text = jobStr.ownJobBadge,
                            color = Color(0xFFC8004E),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    if (creatorSubmissionsForJob.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, JobsCardBorder),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 860.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = "${jobStr.submittedProofsTitle} (${creatorSubmissionsForJob.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                creatorSubmissionsForJob.forEach { sub ->
                                    CreatorProofReviewItemCard(
                                        submission = sub,
                                        isBusy = detailBusyId == sub.id,
                                        onZoomImage = { detailZoomBase64 = it },
                                        onApprove = {
                                            detailBusyId = sub.id
                                            onReviewPostedJobSubmission(sub, true, "") { res ->
                                                detailBusyId = null
                                                if (res.isSuccess) {
                                                    topFeedback(jobStr.approveSuccessToast, true)
                                                } else {
                                                    topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                                }
                                            }
                                        },
                                        onRequestReject = { detailRejectTarget = sub }
                                    )
                                }
                            }
                        }
                    }

                    detailZoomBase64?.let { img ->
                        ScreenshotZoomDialog(base64 = img, onDismiss = { detailZoomBase64 = null })
                    }
                    detailRejectTarget?.let { target ->
                        RejectProofReasonDialog(
                            submission = target,
                            isBusy = detailBusyId == target.id,
                            onDismiss = { if (detailBusyId == null) detailRejectTarget = null },
                            onConfirmReject = { reason ->
                                detailBusyId = target.id
                                onReviewPostedJobSubmission(target, false, reason) { res ->
                                    detailBusyId = null
                                    if (res.isSuccess) {
                                        detailRejectTarget = null
                                        topFeedback(jobStr.rejectSuccessToast, true)
                                    } else {
                                        topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                    }
                                }
                            }
                        )
                    }
                }

                existingSubmission != null -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, JobsPinkBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(jobStr.alreadySubmittedBadge, fontWeight = FontWeight.Bold, color = JobsCrimson)
                                StatusBadge(existingSubmission.status)
                            }
                            Text(
                                text = existingSubmission.workProof,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            if (!existingSubmission.adminNote.isNullOrBlank()) {
                                Text(
                                    text = "${strings.adminNotePrefix} ${existingSubmission.adminNote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            val submittedPics = existingSubmission.allProofImages
                            if (submittedPics.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(submittedPics) { imgB64 ->
                                        val bmp = rememberDecodedBase64Bitmap(imgB64)
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = "Submitted proof screenshot",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(110.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(1.dp, JobsCardBorder, RoundedCornerShape(10.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // SUBMIT REQUIRED PROOF White Card matching reference screenshot
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, JobsCardBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudUpload,
                                    contentDescription = jobStr.submitRequiredProofHeader,
                                    tint = JobsCrimson,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = jobStr.submitRequiredProofHeader,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E293B),
                                    letterSpacing = 0.3.sp
                                )
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                            requiredSteps.forEachIndexed { index, stepPrompt ->
                                val selectedBase64 = pickedImages[index]
                                val previewBmp = rememberDecodedBase64Bitmap(selectedBase64)

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(SpanStyle(color = Color(0xFF1E293B), fontWeight = FontWeight.Bold)) {
                                                append("${index + 1}. $stepPrompt")
                                            }
                                            withStyle(SpanStyle(color = JobsCrimson, fontWeight = FontWeight.Bold)) {
                                                append(" *")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodyMedium
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFFAFAFC),
                                        border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.White)
                                                    .border(1.dp, Color(0xFFD1D5DB), RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        activePickerSlot = index
                                                        proofPhotoPicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                                    .testTag("micro_job_choose_file_btn_$index")
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = Color(0xFFF3F4F6),
                                                    border = BorderStroke(1.dp, Color(0xFF9CA3AF))
                                                ) {
                                                    Text(
                                                        text = jobStr.chooseFileBtn,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Medium,
                                                        color = Color(0xFF111827),
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = if (selectedBase64 == null) jobStr.noFileChosenLabel else jobStr.fileChosenBadge,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (selectedBase64 == null) Color(0xFF4B5563) else EmeraldSuccess,
                                                    fontWeight = if (selectedBase64 == null) FontWeight.Normal else FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (selectedBase64 != null) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = EmeraldSuccess,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }

                                            if (previewBmp != null) {
                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    Image(
                                                        bitmap = previewBmp,
                                                        contentDescription = "${index + 1}. $stepPrompt",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(120.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .border(1.dp, JobsCardBorder, RoundedCornerShape(8.dp))
                                                    )
                                                    IconButton(
                                                        onClick = { pickedImages = pickedImages - index },
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .testTag("micro_job_clear_file_btn_$index")
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = Color.White.copy(alpha = 0.92f),
                                                            border = BorderStroke(1.dp, JobsPinkBorder)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Close,
                                                                contentDescription = "Remove screenshot",
                                                                tint = CrimsonError,
                                                                modifier = Modifier.padding(4.dp).size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = extraNote,
                                onValueChange = { extraNote = it.take(500) },
                                label = { Text(jobStr.workNoteOptionalLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("micro_job_proof_input")
                            )

                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                            val allUploaded = pickedImages.size == requiredSteps.size
                            Button(
                                enabled = !isSubmitting && allUploaded,
                                onClick = {
                                    isSubmitting = true
                                    val orderedImages = requiredSteps.indices.mapNotNull { pickedImages[it] }
                                    val proofSummary = extraNote.trim().ifEmpty {
                                        requiredSteps.mapIndexed { idx, step -> "${idx + 1}. $step ✓" }.joinToString(" • ")
                                    }
                                    onSubmitJobWork(profile, job, proofSummary, orderedImages) { res ->
                                        isSubmitting = false
                                        if (res.isSuccess) {
                                            topFeedback(jobStr.workSubmittedToast, true)
                                            onBack()
                                        } else {
                                            topFeedback(res.exceptionOrNull()?.localizedMessage ?: strings.actionFailedMsg, false)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = JobsCrimson,
                                    contentColor = Color.White,
                                    disabledContainerColor = JobsCrimson.copy(alpha = 0.42f),
                                    disabledContentColor = Color.White.copy(alpha = 0.85f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("micro_job_submit_proof_btn")
                            ) {
                                Text(
                                    text = jobStr.submitMyWorkBtn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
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
private fun MicroJobFeedCard(
    job: MicroJob,
    spotsLeftLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (job.totalSpots > 0L) {
        (job.completedSpots.toFloat() / job.totalSpots.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(JobsPinkBg)
                        .border(1.dp, JobsPinkBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = microJobCategoryIcon(job.parsedCategory),
                        contentDescription = job.category,
                        tint = JobsCrimson,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = JobsPinkBg
                        ) {
                            Text(
                                text = "৳${job.rewardPerSpot}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = JobsCrimson,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = spotsLeftLabel,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = Color(0xFF475569),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.width(86.dp)
                ) {
                    Text(
                        text = "${job.completedSpots} / ${job.totalSpots}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = JobsCrimson,
                        trackColor = JobsTrackGray,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}
