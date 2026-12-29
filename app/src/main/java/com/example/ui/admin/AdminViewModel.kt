package com.example.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminUserMessage
import com.example.data.model.AppConfig
import com.example.data.model.DepositRequest
import com.example.data.model.EarningPackage
import com.example.data.model.GmailSubmission
import com.example.data.model.HomeBanner
import com.example.data.model.MicroJob
import com.example.data.model.MicroJobSubmission
import com.example.data.model.NoticeItem
import com.example.data.model.ReferralRecord
import com.example.data.model.SponsoredAd
import com.example.data.model.TaskSubmission
import com.example.data.model.TransactionEntry
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawalRequest
import com.example.data.remote.unwrapFirestoreError
import com.example.data.repository.DefaultCatalog
import com.example.data.repository.TamimRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val repository: TamimRepository
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.seedDefaultCatalogIfEmpty()
        }
    }

    val allUsers: StateFlow<List<UserProfile>> = repository.observeAllUsers()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allDeposits: StateFlow<List<DepositRequest>> = repository.observeAllDeposits()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allWithdrawals: StateFlow<List<WithdrawalRequest>> = repository.observeAllWithdrawals()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allTasks: StateFlow<List<TaskSubmission>> = repository.observeAllTaskSubmissions()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allReferrals: StateFlow<List<ReferralRecord>> = repository.observeAllReferrals()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allTransactions: StateFlow<List<TransactionEntry>> = repository.observeAllTransactions()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allPackages: StateFlow<List<EarningPackage>> = repository.observePackages(includeInactive = true)
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allNotices: StateFlow<List<NoticeItem>> = repository.observeAllNotices()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allUserMessages: StateFlow<List<AdminUserMessage>> = repository.observeAllUserMessages()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allSponsoredAds: StateFlow<List<SponsoredAd>> = repository.observeSponsoredAds(includeInactive = true)
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allHomeBanners: StateFlow<List<HomeBanner>> = repository.observeHomeBanners(includeInactive = true)
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allMicroJobs: StateFlow<List<MicroJob>> = repository.observeAllMicroJobs()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allMicroJobSubmissions: StateFlow<List<MicroJobSubmission>> = repository.observeAllMicroJobSubmissions()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allGmailSubmissions: StateFlow<List<GmailSubmission>> = repository.observeAllGmailSubmissions()
        .catch { error -> unwrapFirestoreError(error); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultCatalog.defaultConfig)

    fun seedDefaults(onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.seedDefaultCatalogIfEmpty()) }
    }

    fun reviewDeposit(deposit: DepositRequest, approve: Boolean, note: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminReviewDeposit(deposit, approve, note)) }
    }

    fun reviewWithdrawal(withdrawal: WithdrawalRequest, complete: Boolean, note: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminReviewWithdrawal(withdrawal, complete, note)) }
    }

    fun reviewTask(submission: TaskSubmission, approve: Boolean, note: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminReviewTaskSubmission(submission, approve, note)) }
    }

    fun verifyReferral(referral: ReferralRecord, commission: Long, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminVerifyReferralCommission(referral, commission)) }
    }

    fun toggleUserStatus(user: UserProfile, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminToggleUserStatus(user)) }
    }

    fun deleteUser(user: UserProfile, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminDeleteUser(user)) }
    }

    fun savePackage(pkg: EarningPackage, isNew: Boolean, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminSavePackage(pkg, isNew)) }
    }

    fun publishNotice(titleBn: String, titleEn: String, msgBn: String, msgEn: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminPublishNotice(titleBn, titleEn, msgBn, msgEn)) }
    }

    fun toggleNotice(notice: NoticeItem, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminToggleNotice(notice)) }
    }

    fun deleteNotice(noticeId: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminDeleteNotice(noticeId)) }
    }

    fun updateConfig(config: AppConfig, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminUpdateAppConfig(config)) }
    }

    fun sendMessageToUser(targetUser: UserProfile, title: String, body: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminSendUserMessage(targetUser, title, body)) }
    }

    fun sendMessageToAllUsers(users: List<UserProfile>, title: String, body: String, onDone: (Result<Int>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminSendMessageToAllUsers(users, title, body)) }
    }

    fun deleteUserMessage(messageId: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminDeleteUserMessage(messageId)) }
    }

    fun saveSponsoredAd(ad: SponsoredAd, isNew: Boolean, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminSaveSponsoredAd(ad, isNew)) }
    }

    fun deleteSponsoredAd(adId: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminDeleteSponsoredAd(adId)) }
    }

    fun seedStarterAds(onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminSeedStarterSponsoredAds()) }
    }

    fun saveHomeBanner(banner: HomeBanner, isNew: Boolean, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminSaveHomeBanner(banner, isNew)) }
    }

    fun deleteHomeBanner(bannerId: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminDeleteHomeBanner(bannerId)) }
    }

    fun adjustUserBalance(
        targetUser: UserProfile,
        isCredit: Boolean,
        amount: Long,
        note: String,
        onDone: (Result<Long>) -> Unit
    ) {
        viewModelScope.launch {
            onDone(repository.adminAdjustUserBalance(targetUser, isCredit, amount, note))
        }
    }

    fun saveMicroJob(job: MicroJob, isNew: Boolean, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminSaveMicroJob(job, isNew)) }
    }

    fun deleteMicroJob(jobId: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminDeleteMicroJob(jobId)) }
    }

    fun seedStarterMicroJobs(onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminSeedStarterMicroJobs()) }
    }

    fun reviewMicroJobCampaign(job: MicroJob, approve: Boolean, note: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminReviewMicroJobCampaign(job, approve, note)) }
    }

    fun reviewMicroJobSubmission(submission: MicroJobSubmission, approve: Boolean, note: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminReviewMicroJobSubmission(submission, approve, note)) }
    }

    fun reviewGmailSubmission(submission: GmailSubmission, approve: Boolean, note: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminReviewGmailSubmission(submission, approve, note)) }
    }

    fun deleteGmailSubmission(subId: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminDeleteGmailSubmission(subId)) }
    }

    fun deleteDeposit(depositId: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminDeleteDeposit(depositId)) }
    }

    fun deleteWithdrawal(withdrawalId: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminDeleteWithdrawal(withdrawalId)) }
    }

    fun deleteTaskSubmission(subId: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onDone(repository.adminDeleteTaskSubmission(subId)) }
    }
}
