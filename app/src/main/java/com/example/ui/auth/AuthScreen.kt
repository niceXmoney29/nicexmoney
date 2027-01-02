package com.example.ui.auth

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.AppBrandLogoBadge
import com.example.ui.components.HelplineDialog
import com.example.ui.components.JobBriefcaseIcon
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.SupportHeadsetIcon
import com.example.ui.components.websiteWarmGridBackground
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalBrandPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SoftHeaderBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.auth.FirebaseUser
import kotlin.random.Random

@Composable
fun AuthScreen(
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    val brand = LocalBrandPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showHelplineDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Stay on sign-in screen */ },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .websiteWarmGridBackground()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // Top Website-Matched Ice-Blue Header Bar
            Surface(
                color = SoftHeaderBlue.copy(alpha = 0.94f),
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, Color(0xFFDCE6F7)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppBrandLogoBadge(sizeDp = 36)
                        Spacer(modifier = Modifier.width(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "nice ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                            Text(
                                text = "X ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = brand.primary
                            )
                            Text(
                                text = "money",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                        }
                    }
                    LanguageToggleChip(currentLanguage = currentLanguage, onToggle = onToggleLanguage)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 18.dp, vertical = 20.dp)
            ) {
                // Blush Welcome Pill Badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = brand.primarySoft,
                    border = BorderStroke(1.dp, brand.primaryBorder)
                ) {
                    Text(
                        text = if (isBn) "আবার স্বাগতম" else "WELCOME BACK",
                        style = MaterialTheme.typography.labelMedium,
                        color = brand.primary,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Main White Rounded Auth Card (28.dp radius matching website)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, Color(0xFFF3E2EA)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 26.dp)
                    ) {
                        AppBrandLogoBadge(sizeDp = 76)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = if (isBn) "লগইন করুন" else "Sign In",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBn) {
                                "নিরাপদে গুগল অ্যাকাউন্ট দিয়ে প্রবেশ করুন"
                            } else {
                                "Continue securely with your Google account"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // ৳10 Welcome Bonus Highlight Pill
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = brand.primarySoft,
                            border = BorderStroke(1.dp, brand.primaryBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = null,
                                    tint = brand.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) {
                                        "নতুন অ্যাকাউন্টে ৳১০ ওয়েলকাম বোনাস"
                                    } else {
                                        "৳10 Welcome Bonus for New Accounts"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = brand.primaryDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        if (errorMessage != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CrimsonContainer,
                                border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    color = CrimsonError,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // 3D Magenta Sign-In Button matching website
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(
                                    elevation = 10.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    ambientColor = brand.primaryGlow,
                                    spotColor = brand.primaryGlow
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .background(brand.primaryDark)
                                .padding(bottom = 4.dp)
                        ) {
                            Button(
                                onClick = {
                                    errorMessage = null
                                    isLoading = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isLoading = false
                                        }
                                    )
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = brand.primary,
                                    contentColor = Color.White,
                                    disabledContainerColor = brand.primary.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("google_sign_in_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = strings.signInWithGoogle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = { showHelplineDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, brand.primaryBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("auth_helpline_button")
                        ) {
                            Icon(
                                imageVector = SupportHeadsetIcon,
                                contentDescription = strings.menuHelpline,
                                tint = brand.primary,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.menuHelpline,
                                color = brand.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Promo Star Card (exact match to website screenshot!)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = brand.primarySoft,
                    border = BorderStroke(1.dp, brand.primaryBorder.copy(alpha = 0.7f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(brand.primary)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row {
                                    Text(
                                        text = "nice ",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "X ",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        color = brand.primary
                                    )
                                    Text(
                                        text = "money",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (isBn) " এর সাথে" else " Earning",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = if (isBn) "ইনকাম করুন" else "Start Today",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = brand.primaryDark
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isBn) {
                                "রিসেল, মাইক্রো জব, জিমেইল সেল, স্ক্র্যাচ কার্ড ও রেফার বোনাস — সব সম্ভাবনা এখন আপনার হাতে।"
                            } else {
                                "Reselling, micro jobs, Gmail sell, scratch cards, and referral bonuses — all in one platform."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            lineHeight = 19.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 4-Feature Row matching website screenshot verbatim
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AuthFeatureMiniItem(
                        icon = Icons.Default.ShoppingBag,
                        label = if (isBn) "রিসেল\nকরে ইনকাম" else "Resell &\nEarn",
                        tint = brand.primary,
                        modifier = Modifier.weight(1f)
                    )
                    AuthFeatureMiniItem(
                        icon = JobBriefcaseIcon,
                        label = if (isBn) "মাইক্রো\nজব" else "Micro\nJobs",
                        tint = brand.primary,
                        modifier = Modifier.weight(1f)
                    )
                    AuthFeatureMiniItem(
                        icon = Icons.Default.Mail,
                        label = if (isBn) "জিমেইল\nবিক্রি" else "Gmail\nSell",
                        tint = brand.primary,
                        modifier = Modifier.weight(1f)
                    )
                    AuthFeatureMiniItem(
                        icon = Icons.Default.CardGiftcard,
                        label = if (isBn) "রেফার ও\nবোনাস" else "Refer &\nBonus",
                        tint = brand.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Clean Website Footer
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppBrandLogoBadge(sizeDp = 32)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "nice ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary
                        )
                        Text(
                            text = "X ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = brand.primary
                        )
                        Text(
                            text = "money",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isBn) {
                            "বাংলাদেশের সেরা মাইক্রো-টাস্ক ও প্রোডাক্ট রিসেলিং প্ল্যাটফর্ম। ঘরে বসেই স্মার্টফোন দিয়ে আয় করার বিশ্বস্ত মাধ্যম।"
                        } else {
                            "Bangladesh's trusted micro-task and reselling platform. Earn directly from your smartphone."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (showHelplineDialog) {
            HelplineDialog(onDismiss = { showHelplineDialog = false })
        }
    }
}

@Composable
private fun AuthFeatureMiniItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(vertical = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.85f))
                .border(1.dp, tint.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp
        )
    }
}

@Composable
fun CompleteRegistrationScreen(
    firebaseUser: FirebaseUser,
    initialReferralCode: String?,
    currentLanguage: AppLanguage,
    onToggleLanguage: () -> Unit,
    onSubmit: (name: String, phone: String, pin: String, referredBy: String?, onDone: (Result<Unit>) -> Unit) -> Unit,
    onRegistrationSuccess: () -> Unit = {},
    onLogout: () -> Unit
) {
    val strings = LocalStrings.current
    val isBn = strings.language == AppLanguage.BN
    val brand = LocalBrandPalette.current
    val context = LocalContext.current
    var name by remember { mutableStateOf(firebaseUser.displayName.orEmpty()) }
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var referralCode by remember { mutableStateOf(initialReferralCode.orEmpty()) }
    LaunchedEffect(initialReferralCode) {
        if (!initialReferralCode.isNullOrBlank() && referralCode.isBlank()) {
            referralCode = initialReferralCode
        }
    }
    var generatedOtp by remember { mutableStateOf<String?>(Random.nextInt(100000, 999999).toString()) }
    var enteredOtp by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .websiteWarmGridBackground()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Surface(
                color = SoftHeaderBlue.copy(alpha = 0.94f),
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, Color(0xFFDCE6F7)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppBrandLogoBadge(sizeDp = 34)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Black
                        )
                    }
                    LanguageToggleChip(currentLanguage = currentLanguage, onToggle = onToggleLanguage)
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = brand.primarySoft,
                    border = BorderStroke(1.dp, brand.primaryBorder)
                ) {
                    Text(
                        text = if (isBn) "আজই যোগ দিন" else "JOIN TODAY",
                        style = MaterialTheme.typography.labelMedium,
                        color = brand.primary,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, Color(0xFFF3E2EA)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(22.dp)) {
                        Text(
                            text = strings.completeRegistration,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = firebaseUser.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldContainer,
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("welcome_bonus_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.welcomeBonusBadge,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(strings.fullName) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            leadingIcon = { Icon(Icons.Default.AccountCircle, null, tint = brand.primary) },
                            modifier = Modifier.fillMaxWidth().testTag("reg_name_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { input ->
                                phone = input.filter { it.isDigit() }.take(13)
                            },
                            label = { Text(strings.mobileNumber) },
                            supportingText = { Text(strings.mobileHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            leadingIcon = { Icon(Icons.Default.PhoneAndroid, null, tint = brand.primary) },
                            modifier = Modifier.fillMaxWidth().testTag("reg_phone_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = pin,
                            onValueChange = { input ->
                                pin = input.filter { it.isDigit() }.take(6)
                            },
                            label = { Text(strings.securityPin) },
                            supportingText = { Text(strings.securityPinHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            leadingIcon = { Icon(Icons.Default.Lock, null, tint = brand.primary) },
                            modifier = Modifier.fillMaxWidth().testTag("reg_pin_input")
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = referralCode,
                            onValueChange = { referralCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(24) },
                            label = { Text(strings.referralCodeOptional) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            leadingIcon = { Icon(Icons.Default.Share, null, tint = brand.primary) },
                            modifier = Modifier.fillMaxWidth().testTag("reg_referral_input")
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = enteredOtp,
                                onValueChange = { enteredOtp = it.filter { c -> c.isDigit() }.take(6) },
                                label = { Text(strings.verificationCodeLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                leadingIcon = { Icon(Icons.Default.Security, null, tint = brand.primary) },
                                modifier = Modifier.weight(1f).testTag("reg_otp_input")
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            OutlinedButton(
                                onClick = {
                                    generatedOtp = Random.nextInt(100000, 999999).toString()
                                    errorText = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, brand.primaryBorder),
                                modifier = Modifier.height(54.dp).testTag("send_otp_button")
                            ) {
                                Text(strings.sendOtpBtn, color = brand.primary, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (generatedOtp != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldContainer,
                                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${strings.otpCodeInfo} $generatedOtp",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                        color = EmeraldSuccess
                                    )
                                }
                            }
                        }

                        if (errorText != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = errorText.orEmpty(),
                                color = CrimsonError,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Start
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(8.dp, RoundedCornerShape(16.dp), ambientColor = brand.primaryGlow, spotColor = brand.primaryGlow)
                                .clip(RoundedCornerShape(16.dp))
                                .background(brand.primaryDark)
                                .padding(bottom = 4.dp)
                        ) {
                            Button(
                                onClick = {
                                    when {
                                        name.trim().isEmpty() -> errorText = strings.fullName
                                        phone.length !in 10..15 -> errorText = strings.mobileHint
                                        pin.length !in 4..6 -> errorText = strings.securityPinHint
                                        generatedOtp == null || enteredOtp != generatedOtp -> errorText = "${strings.otpCodeInfo} ${generatedOtp ?: "-"}"
                                        else -> {
                                            errorText = null
                                            isSubmitting = true
                                            onSubmit(name, phone, pin, referralCode.ifBlank { null }) { res ->
                                                isSubmitting = false
                                                if (res.isSuccess) {
                                                    onRegistrationSuccess()
                                                    Toast.makeText(context, strings.welcomeBonusCreditedToast, Toast.LENGTH_LONG).show()
                                                } else {
                                                    errorText = res.exceptionOrNull()?.localizedMessage ?: "Registration failed"
                                                }
                                            }
                                        }
                                    }
                                },
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = brand.primary, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("submit_registration_button")
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(strings.submitRegistration, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onLogout,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reg_logout_button")
                        ) {
                            Text(strings.logout, color = CrimsonError, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
