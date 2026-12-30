package com.example.ui.user

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdWatchClaim
import com.example.data.model.AdminUserMessage
import com.example.data.model.AppConfig
import com.example.data.model.DepositRequest
import com.example.data.model.EarningPackage
import com.example.data.model.GmailSubmission
import com.example.data.model.HomeBanner
import com.example.data.model.MicroJob
import com.example.data.model.MicroJobCategory
import com.example.data.model.MicroJobSubmission
import com.example.data.model.NoticeItem
import com.example.data.model.PaymentMethod
import com.example.data.model.ReferralRecord
import com.example.data.model.ScratchPlay
import com.example.data.model.SponsoredAd
import com.example.data.model.TaskSubmission
import com.example.data.model.TransactionEntry
import com.example.data.model.UserPackage
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.data.remote.unwrapFirestoreError
import com.example.data.repository.DefaultCatalog
import com.example.data.repository.TamimRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface ProfileLoadState {
    data object Loading : ProfileLoadState
    data object NeedsRegistration : ProfileLoadState
    data class Ready(val profile: UserProfile) : ProfileLoadState
    data class Error(val message: String) : ProfileLoadState
}

class UserViewModel(
    private val repository: TamimRepository,
    val currentUserId: String,
    userEmail: String?,
    emailVerified: Boolean
) : ViewModel() {

    val isAdmin: StateFlow<Boolean> = repository.observeIsAdmin(currentUserId, userEmail, emailVerified)
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val profileState: StateFlow<ProfileLoadState> = repository.observeUserProfile(currentUserId)
        .map { profile ->
            if (profile == null) ProfileLoadState.NeedsRegistration
            else ProfileLoadState.Ready(profile)
        }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing profile", root)
            emit(ProfileLoadState.Error(root.localizedMessage ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ProfileLoadState.Loading)

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .stateIn(viewModelScope, SharingStarted.Eagerly, DefaultCatalog.defaultConfig)

    val activeNotices: StateFlow<List<NoticeItem>> = repository.observeActiveNotices()
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), emptyList())

    private val allPackagesInDb: StateFlow<List<EarningPackage>> =
        repository.observePackages(includeInactive = true)
            .catch { error ->
                unwrapFirestoreError(error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), emptyList())

    val packages: StateFlow<List<EarningPackage>> = allPackagesInDb
        .map { rawList ->
            val list = rawList.filter { it.active }
            if (list.isEmpty()) DefaultCatalog.defaultPackages
            else {
                val existingIds = list.map { it.id }.toSet()
                (list + DefaultCatalog.defaultPackages.filter { it.id !in existingIds })
                    .sortedBy { it.sortOrder }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), DefaultCatalog.defaultPackages)

    val packagesPublishedInDb: StateFlow<Boolean> = allPackagesInDb
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), false)

    val userPackages: StateFlow<List<UserPackage>> = repository.observeUserPackages(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), emptyList())

    val taskSubmissions: StateFlow<List<TaskSubmission>> = repository.observeUserTaskSubmissions(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), emptyList())

    val deposits: StateFlow<List<DepositRequest>> = repository.observeUserDeposits(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), emptyList())

    val withdrawals: StateFlow<List<WithdrawalRequest>> = repository.observeUserWithdrawals(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), emptyList())

    val referrals: StateFlow<List<ReferralRecord>> = repository.observeUserReferrals(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), emptyList())

    val transactions: StateFlow<List<TransactionEntry>> = repository.observeUserTransactions(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val userMessages: StateFlow<List<AdminUserMessage>> = repository.observeUserMessages(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sponsoredAds: StateFlow<List<SponsoredAd>> = repository.observeSponsoredAds(includeInactive = false)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val myAdClaims: StateFlow<List<AdWatchClaim>> = repository.observeUserAdClaims(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val watchedAdIds: StateFlow<Set<String>> = myAdClaims
        .map { claims -> claims.map { it.adId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val myPostedAds: StateFlow<List<SponsoredAd>> = repository.observeUserCreatedSponsoredAds(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), emptyList())

    val homeBanners: StateFlow<List<HomeBanner>> = repository.observeHomeBanners(includeInactive = false)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeMicroJobs: StateFlow<List<MicroJob>> = repository.observeActiveMicroJobs()
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val myPostedJobs: StateFlow<List<MicroJob>> = repository.observeUserCreatedMicroJobs(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), emptyList())

    val myJobSubmissions: StateFlow<List<MicroJobSubmission>> = repository.observeUserMicroJobSubmissions(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val myPostedJobSubmissions: StateFlow<List<MicroJobSubmission>> = repository.observeCreatorMicroJobSubmissions(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val gmailSubmissions: StateFlow<List<GmailSubmission>> = repository.observeUserGmailSubmissions(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), emptyList())

    val scratchPlays: StateFlow<List<ScratchPlay>> = repository.observeScratchPlays()
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(30_000L), emptyList())

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun registerProfile(
        name: String,
        phone: String,
        pin: String,
        referredBy: String?,
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.createUserProfile(name, phone, pin, referredBy)
            onDone(res)
        }
    }

    fun updateProfile(name: String, phone: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.updateProfile(name, phone)
            onDone(res)
        }
    }

    fun updatePin(newPin: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.updateWalletPin(newPin)
            onDone(res)
        }
    }

    fun submitDeposit(
        user: UserProfile,
        method: PaymentMethod,
        paymentNumber: String,
        senderNumber: String,
        amount: Long,
        transactionId: String,
        proofNote: String,
        proofImageBase64: String?,
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.submitDeposit(
                user, method, paymentNumber, senderNumber, amount, transactionId, proofNote, proofImageBase64
            )
            onDone(res)
        }
    }

    fun submitWithdrawal(
        user: UserProfile,
        method: PaymentMethod,
        accountNumber: String,
        amount: Long,
        pin: String,
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.submitWithdrawal(user, method, accountNumber, amount, pin, 0L)
            onDone(res)
        }
    }

    fun submitMobileRecharge(
        user: UserProfile,
        operatorCode: String,
        operatorName: String,
        mobileNumber: String,
        amount: Long,
        pin: String,
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.submitMobileRecharge(user, operatorCode, operatorName, mobileNumber, amount, pin)
            onDone(res)
        }
    }

    fun purchasePackage(pkg: EarningPackage, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.purchasePackage(pkg)
            onDone(res)
        }
    }

    fun collectDailyReward(userPackage: UserPackage, onDone: (Result<Long>) -> Unit) {
        viewModelScope.launch {
            val res = repository.collectDailyPackageReward(userPackage)
            onDone(res)
        }
    }

    fun submitTaskProof(
        user: UserProfile,
        userPackage: UserPackage,
        taskTitle: String,
        workProof: String,
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.submitTaskProof(user, userPackage, taskTitle, workProof)
            onDone(res)
        }
    }

    fun todayCaptchaDate(): String = repository.currentCaptchaDateString()

    private val captchaSolveMutex = Mutex()
    private val adWatchMutex = Mutex()

    fun submitCaptchaSolve(onDone: (Result<Long>) -> Unit) {
        viewModelScope.launch {
            val res = captchaSolveMutex.withLock {
                repository.submitCaptchaSolve()
            }
            onDone(res)
        }
    }

    fun submitAdWatch(ad: SponsoredAd, onDone: (Result<Long>) -> Unit) {
        viewModelScope.launch {
            val res = adWatchMutex.withLock {
                repository.submitAdWatch(ad)
            }
            onDone(res)
        }
    }

    fun postSponsoredAd(
        user: UserProfile,
        title: String,
        description: String,
        actionUrl: String,
        durationSeconds: Long,
        rewardCoins: Long,
        targetViews: Long,
        onDone: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            onDone(
                repository.userPostSponsoredAd(
                    user = user,
                    title = title,
                    description = description,
                    actionUrl = actionUrl,
                    durationSeconds = durationSeconds,
                    rewardCoins = rewardCoins,
                    targetViews = targetViews
                )
            )
        }
    }

    fun deleteMySponsoredAd(adId: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onDone(repository.deleteMySponsoredAd(adId))
        }
    }

    fun claimCaptchaBonus(onDone: (Result<Long>) -> Unit) {
        viewModelScope.launch {
            val res = repository.claimCaptchaDailyBonus()
            onDone(res)
        }
    }

    fun convertTypingCoins(onDone: (Result<Long>) -> Unit) {
        viewModelScope.launch {
            val res = repository.convertTypingCoins()
            onDone(res)
        }
    }

    fun markMessageRead(messageId: String, onDone: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.markUserMessageRead(messageId)
            onDone(res)
        }
    }

    fun postMicroJob(
        user: UserProfile,
        category: MicroJobCategory,
        title: String,
        description: String,
        actionUrl: String?,
        rewardPerSpot: Long,
        totalSpots: Long,
        proofSteps: List<String> = emptyList(),
        sampleImageBase64: String? = null,
        onDone: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            onDone(
                repository.userPostMicroJob(
                    user,
                    category,
                    title,
                    description,
                    actionUrl,
                    rewardPerSpot,
                    totalSpots,
                    proofSteps,
                    sampleImageBase64
                )
            )
        }
    }

    fun submitMicroJobWork(
        user: UserProfile,
        job: MicroJob,
        workProof: String,
        proofImagesBase64: List<String>,
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onDone(repository.submitMicroJobWork(user, job, workProof, proofImagesBase64))
        }
    }

    fun reviewPostedJobSubmission(
        submission: MicroJobSubmission,
        approve: Boolean,
        note: String = "",
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onDone(repository.creatorReviewMicroJobSubmission(submission, approve, note))
        }
    }

    fun submitGmailAccount(
        user: UserProfile,
        email: String,
        password: String,
        rewardAmount: Long,
        onDone: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onDone(repository.submitGmailAccount(user, email, password, rewardAmount))
        }
    }

    fun buyScratchCards(qty: Int, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onDone(repository.buyScratchCards(qty))
        }
    }

    fun claimScratchCardPrize(userName: String, prizeAmount: Long, onDone: (Result<Long>) -> Unit) {
        viewModelScope.launch {
            onDone(repository.claimScratchCardPrize(userName, prizeAmount))
        }
    }

    private companion object {
        const val TAG = "UserVM"
    }
}
