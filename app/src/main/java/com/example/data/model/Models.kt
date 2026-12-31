package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PaymentMethod { BKASH, NAGAD }
enum class AccountStatus { ACTIVE, SUSPENDED }
enum class UserRole { USER, ADMIN }
enum class DepositStatus { PENDING, APPROVED, REJECTED }
enum class WithdrawalStatus { PENDING, COMPLETED, REJECTED }
enum class TaskStatus { PENDING, APPROVED, REJECTED }
enum class ReferralStatus { PENDING, VERIFIED }
enum class TransactionType { DEPOSIT, WITHDRAW, PACKAGE, EARNING, REFERRAL }
enum class TransactionStatus { PENDING, APPROVED, COMPLETED, REJECTED }
enum class MicroJobCategory { FACEBOOK, TIKTOK, YOUTUBE, SIGNUP, TELEGRAM, WHATSAPP, OTHER }
enum class MicroJobStatus { PENDING, ACTIVE, PAUSED, COMPLETED, REJECTED }

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
}

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val bkashNumber: String = "01324321220",
    val nagadNumber: String = "01324321220",
    val minDeposit: Long = 500L,
    val maxDeposit: Long = 100000L,
    val minWithdraw: Long = 100L,
    val referralCommissionPercent: Long = 5L,
    val appDownloadUrl: String = "https://nicexmoney.netlify.app/",
    val referralBaseUrl: String = "https://nicexmoney.nicex.workers.dev",
    val websiteUrl: String = "https://nicexmoney.netlify.app/",
    val webHeroBadge: String = "🎁 নতুন অ্যাকাউন্টে ৳১০ ওয়েলকাম বোনাস",
    val webHeroTitle: String = "আপনার ইনকামের যাত্রা!",
    val webHeroSubtitle: String = "মাইক্রো জব, সরাসরি টাকায় অ্যাড দেখা, ক্যাপচা টাইপিং, মোবাইল রিচার্জ, রেফার এবং আরও অনেক সুযোগ — সবকিছু এক জায়গায়।",
    val webTickerMessage: String = "",
    val referNoticeMessage: String = "",
    val gmailNoticeMessage: String = "",
    val gmailInstruction: String = "জিমেইল জমা দেওয়ার পর অবশ্যই আপনার মোবাইল থেকে জিমেইল অ্যাকাউন্টটি লগআউট করে দিন। লগআউট না করলে অ্যাকাউন্টটি রিজেক্ট হতে পারে।",
    val gmailReportTime: String = "20-24 ঘন্টা",
    val gmailReward: Long = 15L,
    val webVersion: String = "v1.0.0",
    val popupTitle: String = "জরুরী নোটিশ",
    val popupMessage: String = "সব নতুন কাজ, আপডেট এবং পেমেন্ট প্রুফ সবার আগে পেতে আমাদের অফিসিয়াল টেলিগ্রাম চ্যানেলে জয়েন হন!",
    val popupButtonText: String = "আমাদের অফিসিয়াল টেলিগ্রামে জয়েন হন",
    val telegramUrl: String = "https://t.me/shopxmoneyn",
    val whatsappUrl: String = "",
    val youtubeUrl: String = "https://www.youtube.com/",
    val helplineNumber: String = "01954421577",
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "আমরা নতুন ফিচার যোগ করছি। কিছুক্ষণ পর আবার চেষ্টা করুন।",
    val enableMyJobs: Boolean = true,
    val enableWatchAds: Boolean = true,
    val enableCaptcha: Boolean = true,
    val enablePackages: Boolean = true,
    val enableGmailSell: Boolean = true,
    val enableSpin: Boolean = true,
    val enableTeam: Boolean = true,
    val enableDailyMonthly: Boolean = true,
    val enableJobPost: Boolean = true,
    val enableRecharge: Boolean = true,
    val enableWithdraw: Boolean = true,
    val enableDeposit: Boolean = true,
    val enableRefer: Boolean = true,
    val enableDailyGift: Boolean = true,
    val gmailDailyLimit: Long = 1000L,
    val themePrimaryColor: String = "#EC0F65",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoticeItem(
    @DocumentId val id: String = "",
    val titleBn: String = "",
    val titleEn: String = "",
    val messageBn: String = "",
    val messageEn: String = "",
    val active: Boolean = true,
    val priority: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun resolvedDailyCollectAmount(price: Long, configuredAmount: Long): Long =
    if (configuredAmount > 0L) configuredAmount
    else if (price >= 500L) (price / 20L).coerceAtLeast(25L)
    else 25L

@Keep
@IgnoreExtraProperties
data class EarningPackage(
    @DocumentId val id: String = "",
    val nameBn: String = "",
    val nameEn: String = "",
    val descriptionBn: String = "",
    val descriptionEn: String = "",
    val workDetailsBn: String = "",
    val workDetailsEn: String = "",
    val price: Long = 0L,
    val durationDays: Long = 30L,
    val dailyTaskLimit: Long = 5L,
    val rewardPerTask: Long = 10L,
    val dailyCollectAmount: Long = 50L,
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val phoneVerified: Boolean = false,
    val referralCode: String = "",
    val referredByCode: String? = null,
    val referredByUid: String? = null,
    val role: String = "USER",
    val status: String = "ACTIVE",
    val balance: Long = 0L,
    val balancePoisha: Long = 0L,
    val totalIncome: Long = 0L,
    val totalIncomePoisha: Long = 0L,
    val totalDeposit: Long = 0L,
    val totalWithdraw: Long = 0L,
    val referralCount: Long = 0L,
    val activePackagesCount: Long = 0L,
    val lastPurchaseId: String? = null,
    val lastCollectId: String? = null,
    val lastWithdrawId: String? = null,
    val typingCoins: Long = 0L,
    val captchaDailyCount: Long = 0L,
    val captchaLastDate: String? = null,
    val captchaLastBonusDate: String? = null,
    val adWatchDailyCount: Long = 0L,
    val adWatchLastDate: String? = null,
    val lastAdWatchClaimId: String? = null,
    val lastCoinConvertId: String? = null,
    val lastJobPostId: String? = null,
    val lastJobEarnId: String? = null,
    val lastAdPostId: String? = null,
    val scratchCredits: Long = 0L,
    val totalScratchDone: Long = 0L,
    val lastScratchBuyId: String? = null,
    val lastScratchPlayId: String? = null,
    val pinHash: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = safeEnum(role, UserRole.USER)
    val parsedStatus: AccountStatus get() = safeEnum(status, AccountStatus.ACTIVE)
    val totalBalancePoisha: Long get() = balance * 100L + balancePoisha.coerceIn(0L, 99L)
    val totalIncomeAllPoisha: Long get() = totalIncome * 100L + totalIncomePoisha.coerceIn(0L, 99L)
    val totalBalanceBdt: Double get() = totalBalancePoisha / 100.0
    val totalIncomeBdt: Double get() = totalIncomeAllPoisha / 100.0
}

@Keep
@IgnoreExtraProperties
data class UserPackage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val packageId: String = "",
    val packageNameBn: String = "",
    val packageNameEn: String = "",
    val price: Long = 0L,
    val durationDays: Long = 30L,
    val dailyTaskLimit: Long = 5L,
    val rewardPerTask: Long = 10L,
    val dailyCollectAmount: Long = 0L,
    val tasksCompleted: Long = 0L,
    val collectedDays: Long = 0L,
    val earnedAmount: Long = 0L,
    val lastCollectedAt: Timestamp? = null,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPackageId: String = "",
    val packageId: String = "",
    val packageName: String = "",
    val taskTitle: String = "",
    val workProof: String = "",
    val rewardAmount: Long = 0L,
    val status: String = "PENDING",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: TaskStatus get() = safeEnum(status, TaskStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class DepositRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val method: String = "BKASH",
    val paymentNumber: String = "01324321220",
    val senderNumber: String = "",
    val amount: Long = 0L,
    val transactionId: String = "",
    val proofNote: String = "",
    val proofImageBase64: String? = null,
    val status: String = "PENDING",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedMethod: PaymentMethod get() = safeEnum(method, PaymentMethod.BKASH)
    val parsedStatus: DepositStatus get() = safeEnum(status, DepositStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val method: String = "BKASH",
    val accountNumber: String = "",
    val amount: Long = 0L,
    val status: String = "PENDING",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedMethod: PaymentMethod get() = safeEnum(method, PaymentMethod.BKASH)
    val parsedStatus: WithdrawalStatus get() = safeEnum(status, WithdrawalStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referrerCode: String = "",
    val referredUid: String = "",
    val referredName: String = "",
    val commissionAmount: Long = 0L,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ReferralStatus get() = safeEnum(status, ReferralStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class TransactionEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "DEPOSIT",
    val amount: Long = 0L,
    val amountPoisha: Long = 0L,
    val title: String = "",
    val description: String = "",
    val method: String = "",
    val referenceId: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: TransactionType get() = safeEnum(type, TransactionType.DEPOSIT)
    val parsedStatus: TransactionStatus get() = safeEnum(status, TransactionStatus.PENDING)
    val totalAmountPoisha: Long get() = amount * 100L + amountPoisha.coerceIn(0L, 99L)
}

@Keep
@IgnoreExtraProperties
data class AdminUserMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val senderAdminUid: String = "",
    val senderEmail: String = "",
    val title: String = "",
    val body: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SponsoredAd(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val creatorName: String = "Admin",
    val creatorRole: String = "ADMIN",
    val title: String = "",
    val description: String = "",
    val rewardCoins: Long = 200L,
    val durationSeconds: Long = 10L,
    val actionUrl: String? = null,
    val targetViews: Long = 200L,
    val completedViews: Long = 0L,
    val totalBudget: Long = 0L,
    val status: String = "ACTIVE",
    val sortOrder: Long = 1L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safeTargetViews: Long get() = targetViews.coerceAtLeast(1L)
    val safeCompletedViews: Long get() = completedViews.coerceIn(0L, safeTargetViews)
    val remainingViews: Long get() = (safeTargetViews - safeCompletedViews).coerceAtLeast(0L)
    val isCompletedCampaign: Boolean get() = status == "COMPLETED" || remainingViews <= 0L
}

@Keep
@IgnoreExtraProperties
data class AdWatchClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val adId: String = "",
    val adTitle: String = "",
    val rewardCoins: Long = 200L,
    val watchDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HomeBanner(
    @DocumentId val id: String = "",
    val title: String = "",
    val imageBase64: String? = null,
    val imageUrl: String? = null,
    val actionUrl: String? = null,
    val sortOrder: Long = 1L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MicroJob(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val creatorName: String = "",
    val creatorRole: String = "ADMIN",
    val category: String = "FACEBOOK",
    val title: String = "",
    val description: String = "",
    val actionUrl: String? = null,
    val rewardPerSpot: Long = 5L,
    val totalSpots: Long = 50L,
    val completedSpots: Long = 0L,
    val totalBudget: Long = 250L,
    val status: String = "ACTIVE",
    val adminNote: String? = null,
    val proofSteps: List<String> = emptyList(),
    val sampleImageBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: MicroJobCategory get() = safeEnum(category, MicroJobCategory.OTHER)
    val parsedStatus: MicroJobStatus get() = safeEnum(status, MicroJobStatus.ACTIVE)
    val remainingSpots: Long get() = (totalSpots - completedSpots).coerceAtLeast(0L)

    fun resolvedProofSteps(isBn: Boolean): List<String> {
        val cleaned = proofSteps.map { it.trim() }.filter { it.isNotEmpty() }.take(3)
        if (cleaned.isNotEmpty()) return cleaned
        return when (parsedCategory) {
            MicroJobCategory.YOUTUBE, MicroJobCategory.TIKTOK -> if (isBn) {
                listOf(
                    "ভিডিও Play করে টাইম সহ স্ক্রিনশট দিন",
                    "ভিডিও শেষ করে টাইম সহ স্ক্রিনশট দিন",
                    "কমেন্ট করে স্ক্রিনশট দিন"
                )
            } else {
                listOf(
                    "Screenshot of video playing with timestamp",
                    "Screenshot of finished video with timestamp",
                    "Screenshot after leaving a comment"
                )
            }
            MicroJobCategory.FACEBOOK -> if (isBn) {
                listOf(
                    "পেজ ফলো বা লাইক করে স্ক্রিনশট দিন",
                    "পোস্টে লাইক বা কমেন্ট করে স্ক্রিনশট দিন"
                )
            } else {
                listOf(
                    "Screenshot showing page Follow or Like",
                    "Screenshot showing post Like or Comment"
                )
            }
            else -> if (isBn) {
                listOf("কাজটি সম্পন্ন করে স্ক্রিনশট দিন")
            } else {
                listOf("Upload screenshot showing completed task")
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class MicroJobSubmission(
    @DocumentId val id: String = "",
    val jobId: String = "",
    val jobTitle: String = "",
    val jobCreatorUid: String = "",
    val category: String = "FACEBOOK",
    val workerUid: String = "",
    val workerName: String = "",
    val workProof: String = "",
    val proofImageBase64: String? = null,
    val proofImagesBase64: List<String> = emptyList(),
    val rewardAmount: Long = 0L,
    val status: String = "PENDING",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: MicroJobCategory get() = safeEnum(category, MicroJobCategory.OTHER)
    val parsedStatus: TaskStatus get() = safeEnum(status, TaskStatus.PENDING)
    val allProofImages: List<String>
        get() = proofImagesBase64.ifEmpty { listOfNotNull(proofImageBase64?.takeIf { it.isNotBlank() }) }
}

@Keep
@IgnoreExtraProperties
data class GmailSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val email: String = "",
    val password: String = "",
    val rewardAmount: Long = 15L,
    val status: String = "PENDING",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScratchPlay(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val prizeAmount: Long = 0L,
    val cardCost: Long = 10L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)



