package com.example.data.repository

import android.content.Context
import com.example.R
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
import com.example.data.model.resolvedDailyCollectAmount
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class TamimRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun newDocId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    // --- AUTH & ADMIN ROLE ---

    fun observeIsAdmin(uid: String, email: String?, emailVerified: Boolean): Flow<Boolean> {
        val isBootstrappedAdmin =
            emailVerified && email?.equals(DefaultCatalog.ADMIN_EMAIL, ignoreCase = true) == true
        return db.collection("admins").document(uid)
            .snapshots()
            .map { snap -> isBootstrappedAdmin || snap.exists() }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(isBootstrappedAdmin)
            }
            .flowOn(Dispatchers.Default)
    }

    // --- USER OBSERVATION ---

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .flowOn(Dispatchers.Default)

    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("settings")
            .snapshots()
            .map { snap ->
                snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: DefaultCatalog.defaultConfig
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(DefaultCatalog.defaultConfig)
            }
            .flowOn(Dispatchers.Default)

    fun observePublicThemeColor(): Flow<String> =
        db.collection("web_public").document("live")
            .snapshots()
            .map { snap ->
                snap.getString("themePrimaryColor")?.trim().takeUnless { it.isNullOrBlank() } ?: "#EC0F65"
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit("#EC0F65")
            }
            .flowOn(Dispatchers.Default)

    fun observeActiveNotices(): Flow<List<NoticeItem>> =
        db.collection("notices")
            .snapshots()
            .map { snap ->
                snap.toObjects(NoticeItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.active }
                    .sortedBy { it.priority }
            }
            .flowOn(Dispatchers.Default)

    fun observeAllNotices(): Flow<List<NoticeItem>> =
        db.collection("notices")
            .snapshots()
            .map { snap ->
                snap.toObjects(NoticeItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.priority }
            }
            .flowOn(Dispatchers.Default)

    fun observePackages(includeInactive: Boolean = false): Flow<List<EarningPackage>> =
        db.collection("packages")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(EarningPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
                if (includeInactive) list else list.filter { it.active }
            }
            .flowOn(Dispatchers.Default)

    fun observeSponsoredAds(includeInactive: Boolean = false): Flow<List<SponsoredAd>> =
        db.collection("sponsored_ads")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(SponsoredAd::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<SponsoredAd> { it.sortOrder }.thenByDescending { it.createdAt?.seconds ?: 0L })
                if (includeInactive) list
                else list.filter { it.active && !it.isCompletedCampaign }
            }
            .flowOn(Dispatchers.Default)

    fun observeUserCreatedSponsoredAds(uid: String): Flow<List<SponsoredAd>> =
        db.collection("sponsored_ads")
            .whereEqualTo("creatorUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(SponsoredAd::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeUserAdClaims(uid: String): Flow<List<AdWatchClaim>> =
        db.collection("ad_watch_claims")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AdWatchClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeHomeBanners(includeInactive: Boolean = false): Flow<List<HomeBanner>> =
        db.collection("home_banners")
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(HomeBanner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<HomeBanner> { it.sortOrder }.thenBy { it.createdAt?.seconds ?: 0L })
                if (includeInactive) list else list.filter { it.active }
            }
            .flowOn(Dispatchers.Default)

    fun observeActiveMicroJobs(): Flow<List<MicroJob>> =
        db.collection("micro_jobs")
            .whereEqualTo("status", "ACTIVE")
            .snapshots()
            .map { snap ->
                snap.toObjects(MicroJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeUserCreatedMicroJobs(uid: String): Flow<List<MicroJob>> =
        db.collection("micro_jobs")
            .whereEqualTo("creatorUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MicroJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeAllMicroJobs(): Flow<List<MicroJob>> =
        db.collection("micro_jobs")
            .snapshots()
            .map { snap ->
                snap.toObjects(MicroJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeUserMicroJobSubmissions(uid: String): Flow<List<MicroJobSubmission>> =
        db.collection("micro_job_submissions")
            .whereEqualTo("workerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MicroJobSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeCreatorMicroJobSubmissions(creatorUid: String): Flow<List<MicroJobSubmission>> =
        db.collection("micro_job_submissions")
            .whereEqualTo("jobCreatorUid", creatorUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MicroJobSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeAllMicroJobSubmissions(): Flow<List<MicroJobSubmission>> {
        val roleFlow = db.collection("micro_job_submissions")
            .whereEqualTo("jobCreatorRole", "ADMIN")
            .snapshots()
            .map { snap ->
                snap.toObjects(MicroJobSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        val adminUid = auth.currentUser?.uid.orEmpty()
        if (adminUid.isBlank()) {
            return roleFlow
                .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
                .flowOn(Dispatchers.Default)
        }
        val creatorFlow = db.collection("micro_job_submissions")
            .whereEqualTo("jobCreatorUid", adminUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(MicroJobSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
        return combine(roleFlow, creatorFlow) { byRole, byCreator ->
            (byRole + byCreator)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }.flowOn(Dispatchers.Default)
    }

    fun observeUserPackages(uid: String): Flow<List<UserPackage>> =
        db.collection("user_packages")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeUserTaskSubmissions(uid: String): Flow<List<TaskSubmission>> =
        db.collection("task_submissions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(TaskSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeUserDeposits(uid: String): Flow<List<DepositRequest>> =
        db.collection("deposits")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeUserWithdrawals(uid: String): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeUserReferrals(uid: String): Flow<List<ReferralRecord>> =
        db.collection("referrals")
            .whereEqualTo("referrerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeUserTransactions(uid: String): Flow<List<TransactionEntry>> =
        db.collection("transactions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(TransactionEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    fun observeUserMessages(uid: String): Flow<List<AdminUserMessage>> =
        db.collection("user_messages")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminUserMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .flowOn(Dispatchers.Default)

    // --- USER MUTATIONS ---

    suspend fun createUserProfile(
        name: String,
        phone: String,
        pin: String,
        referredByCodeInput: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val email = auth.currentUser?.email.orEmpty()
            val cleanName = name.trim().take(80)
            val cleanPhone = phone.trim().take(20)
            val cleanRefInput = referredByCodeInput?.trim()?.uppercase()?.take(24)

            require(cleanName.isNotEmpty()) { "Name is required" }
            require(cleanPhone.length in 10..15) { "Valid mobile number required" }
            require(pin.length in 4..6 && pin.all { it.isDigit() }) { "4-6 digit PIN required" }

            // Generate unique uppercase referral code
            val generatedCode = "TAMIM${currentUid.uppercase().filter { it.isLetterOrDigit() }.take(6)}"

            var resolvedReferrerUid: String? = null
            var resolvedReferrerCode: String? = null
            if (!cleanRefInput.isNullOrBlank() && cleanRefInput != generatedCode) {
                val codeSnap = db.collection("referral_codes").document(cleanRefInput).get().await()
                if (codeSnap.exists()) {
                    val refUid = codeSnap.getString("uid")
                    if (!refUid.isNullOrBlank() && refUid != currentUid) {
                        resolvedReferrerUid = refUid
                        resolvedReferrerCode = cleanRefInput
                    }
                }
            }

            val batch = db.batch()
            val userRef = db.collection("users").document(currentUid)
            val userPayload = mapOf(
                "userId" to currentUid,
                "name" to cleanName,
                "email" to email,
                "phone" to cleanPhone,
                "phoneVerified" to true,
                "referralCode" to generatedCode,
                "referredByCode" to resolvedReferrerCode,
                "referredByUid" to resolvedReferrerUid,
                "role" to "USER",
                "status" to "ACTIVE",
                "balance" to DefaultCatalog.WELCOME_BONUS_AMOUNT,
                "balancePoisha" to 0L,
                "totalIncome" to DefaultCatalog.WELCOME_BONUS_AMOUNT,
                "totalIncomePoisha" to 0L,
                "totalDeposit" to 0L,
                "totalWithdraw" to 0L,
                "referralCount" to 0L,
                "activePackagesCount" to 0L,
                "pinHash" to hashPin(pin),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(userRef, userPayload)

            val welcomeTxRef = db.collection("transactions").document("welcome_$currentUid")
            batch.set(
                welcomeTxRef,
                mapOf(
                    "userId" to currentUid,
                    "type" to "EARNING",
                    "amount" to DefaultCatalog.WELCOME_BONUS_AMOUNT,
                    "title" to "Welcome Bonus",
                    "description" to "Automatic registration welcome bonus",
                    "method" to "WELCOME_BONUS",
                    "referenceId" to currentUid,
                    "status" to "COMPLETED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val codeRef = db.collection("referral_codes").document(generatedCode)
            batch.set(
                codeRef,
                mapOf(
                    "uid" to currentUid,
                    "displayName" to cleanName,
                    "code" to generatedCode,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            if (resolvedReferrerUid != null && resolvedReferrerCode != null) {
                val referralRef = db.collection("referrals").document(newDocId("ref"))
                batch.set(
                    referralRef,
                    mapOf(
                        "referrerUid" to resolvedReferrerUid,
                        "referrerCode" to resolvedReferrerCode,
                        "referredUid" to currentUid,
                        "referredName" to cleanName,
                        "commissionAmount" to 0L,
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(name: String, phone: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanPhone = phone.trim().take(20)
            require(cleanName.isNotEmpty()) { "Name required" }
            require(cleanPhone.length in 10..15) { "Valid phone required" }
            db.collection("users").document(uid).update(
                mapOf(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "phoneVerified" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWalletPin(newPin: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(newPin.length in 4..6 && newPin.all { it.isDigit() }) { "4-6 digit PIN required" }
            db.collection("users").document(uid).update(
                mapOf(
                    "pinHash" to hashPin(newPin),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDeposit(
        user: UserProfile,
        method: PaymentMethod,
        paymentNumber: String,
        senderNumber: String,
        amount: Long,
        transactionId: String,
        proofNote: String,
        proofImageBase64: String?
    ): Result<Unit> {
        val depId = newDocId("dep")
        val path = "deposits/$depId"
        return try {
            val uid = requireUserId()
            check(uid == user.userId) { "User mismatch" }
            require(amount in 100L..500000L) { "Amount out of bounds" }
            val cleanTrx = transactionId.trim().take(64)
            val cleanSender = senderNumber.trim().take(20)
            require(cleanTrx.length >= 4) { "Invalid Transaction ID" }
            require(cleanSender.length >= 6) { "Invalid sender number" }

            val batch = db.batch()
            val depRef = db.collection("deposits").document(depId)
            val depPayload = mapOf(
                "userId" to uid,
                "userName" to user.name.ifBlank { "Member" }.take(80),
                "userPhone" to user.phone.ifBlank { cleanSender }.take(20),
                "method" to method.name,
                "paymentNumber" to paymentNumber.take(20),
                "senderNumber" to cleanSender,
                "amount" to amount,
                "transactionId" to cleanTrx,
                "proofNote" to proofNote.trim().take(500),
                "proofImageBase64" to proofImageBase64?.take(120000),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(depRef, depPayload)

            val txRef = db.collection("transactions").document(newDocId("tx"))
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "DEPOSIT",
                    "amount" to amount,
                    "title" to "${method.name} Deposit",
                    "description" to "TrxID: $cleanTrx",
                    "method" to method.name,
                    "referenceId" to depId,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawal(
        user: UserProfile,
        method: PaymentMethod,
        accountNumber: String,
        amount: Long,
        pin: String,
        @Suppress("UNUSED_PARAMETER") pendingWithdrawalsSum: Long = 0L
    ): Result<Unit> {
        val wdId = newDocId("wd")
        val path = "withdrawals/$wdId"
        return try {
            val uid = requireUserId()
            check(uid == user.userId) { "User mismatch" }
            if (!user.pinHash.isNullOrBlank()) {
                require(hashPin(pin) == user.pinHash) { "Incorrect Wallet PIN" }
            }
            val cleanAccount = accountNumber.trim().take(20)
            require(cleanAccount.length >= 6) { "Valid account number required" }
            require(amount >= 50L) { "Amount below minimum withdrawal" }

            val userRef = db.collection("users").document(uid)
            val wdRef = db.collection("withdrawals").document(wdId)
            val txRef = db.collection("transactions").document(newDocId("tx"))

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                require(userSnap.exists()) { "User profile missing" }
                require(userSnap.getString("status") == "ACTIVE") { "Account is suspended" }

                val currentBalance = userSnap.getLong("balance") ?: 0L
                val currentTotalWithdraw = userSnap.getLong("totalWithdraw") ?: 0L
                require(amount <= currentBalance) { "Insufficient available balance" }

                val fee = kotlin.math.round(amount * 0.10).toLong()
                val net = (amount - fee).coerceAtLeast(0L)

                tx.set(
                    wdRef,
                    mapOf(
                        "userId" to uid,
                        "userName" to user.name.ifBlank { "Member" }.take(80),
                        "method" to method.name,
                        "accountNumber" to cleanAccount,
                        "amount" to amount,
                        "status" to "PENDING",
                        "adminNote" to "কমিশন 10%: ৳$fee • পাঠাতে হবে: ৳$net",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "balance" to (currentBalance - amount),
                        "totalWithdraw" to (currentTotalWithdraw + amount),
                        "lastWithdrawId" to wdId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "WITHDRAW",
                        "amount" to amount,
                        "title" to "${method.name} Withdraw",
                        "description" to "To: $cleanAccount • চার্জ ১০% (৳$fee) • প্রাপ্য ৳$net",
                        "method" to method.name,
                        "referenceId" to wdId,
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val rawName = user.name.trim().ifBlank { "Member" }
                val masked = if (rawName.length <= 2) "$rawName ***" else "${rawName.take(3)}***"
                val methodLabel = when (method.name.uppercase()) {
                    "NAGAD" -> "Nagad personal"
                    "BKASH" -> "Bkash personal"
                    else -> method.name
                }
                tx.set(
                    db.collection("payment_proofs").document(wdId),
                    mapOf(
                        "initial" to rawName.first().toString().take(4),
                        "maskedName" to masked.take(24),
                        "method" to methodLabel.take(40),
                        "amount" to amount.coerceIn(1L, 1_000_000L),
                        "status" to "PENDING",
                        "paidAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitMobileRecharge(
        user: UserProfile,
        operatorCode: String,
        operatorName: String,
        mobileNumber: String,
        amount: Long,
        pin: String
    ): Result<Unit> {
        val wdId = newDocId("rech")
        val path = "withdrawals/$wdId"
        return try {
            val uid = requireUserId()
            check(uid == user.userId) { "User mismatch" }
            if (!user.pinHash.isNullOrBlank()) {
                require(hashPin(pin) == user.pinHash) { "Incorrect Wallet PIN" }
            }
            val cleanNumber = mobileNumber.trim().take(20)
            require(cleanNumber.length in 10..15) { "Valid mobile number required" }
            require(amount in DefaultCatalog.MOBILE_RECHARGE_MIN..DefaultCatalog.MOBILE_RECHARGE_MAX) {
                "Recharge amount must be ৳${DefaultCatalog.MOBILE_RECHARGE_MIN}–৳${DefaultCatalog.MOBILE_RECHARGE_MAX}"
            }

            val userRef = db.collection("users").document(uid)
            val wdRef = db.collection("withdrawals").document(wdId)
            val txRef = db.collection("transactions").document(newDocId("tx"))

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                require(userSnap.exists()) { "User profile missing" }
                require(userSnap.getString("status") == "ACTIVE") { "Account is suspended" }

                val currentBalance = userSnap.getLong("balance") ?: 0L
                val currentTotalWithdraw = userSnap.getLong("totalWithdraw") ?: 0L
                require(amount <= currentBalance) { "Insufficient available balance" }

                tx.set(
                    wdRef,
                    mapOf(
                        "userId" to uid,
                        "userName" to user.name.ifBlank { "Member" }.take(80),
                        "method" to operatorCode,
                        "accountNumber" to cleanNumber,
                        "amount" to amount,
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "balance" to (currentBalance - amount),
                        "totalWithdraw" to (currentTotalWithdraw + amount),
                        "lastWithdrawId" to wdId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "WITHDRAW",
                        "amount" to amount,
                        "title" to "Mobile Recharge • $operatorName".take(120),
                        "description" to "To: $cleanNumber",
                        "method" to operatorCode,
                        "referenceId" to wdId,
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val rawName = user.name.trim().ifBlank { "Member" }
                val masked = if (rawName.length <= 2) "$rawName ***" else "${rawName.take(3)}***"
                val methodLabel = "Mobile Recharge (${operatorCode.removePrefix("RECHARGE_")})"
                tx.set(
                    db.collection("payment_proofs").document(wdId),
                    mapOf(
                        "initial" to rawName.first().toString().take(4),
                        "maskedName" to masked.take(24),
                        "method" to methodLabel.take(40),
                        "amount" to amount.coerceIn(1L, 1_000_000L),
                        "status" to "PENDING",
                        "paidAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchasePackage(pkg: EarningPackage): Result<Unit> {
        val purchaseId = newDocId("purch")
        val path = "user_packages/$purchaseId"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val pkgRef = db.collection("packages").document(pkg.id)
            val purchaseRef = db.collection("user_packages").document(purchaseId)
            val txRef = db.collection("transactions").document(newDocId("tx"))

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val pkgSnap = tx.get(pkgRef)
                require(userSnap.exists()) { "User profile missing" }
                require(pkgSnap.exists()) { "Package not published in database yet" }
                val active = pkgSnap.getBoolean("active") ?: false
                require(active) { "Package is currently inactive" }
                val officialPrice = pkgSnap.getLong("price") ?: 0L
                require(officialPrice > 0L) { "Invalid package price" }
                val currentBalance = userSnap.getLong("balance") ?: 0L
                val currentCount = userSnap.getLong("activePackagesCount") ?: 0L
                require(currentBalance >= officialPrice) { "Insufficient balance" }

                val nameBn = pkgSnap.getString("nameBn") ?: pkg.nameBn
                val nameEn = pkgSnap.getString("nameEn") ?: pkg.nameEn
                val duration = pkgSnap.getLong("durationDays") ?: pkg.durationDays
                val dailyLimit = pkgSnap.getLong("dailyTaskLimit") ?: pkg.dailyTaskLimit
                val reward = pkgSnap.getLong("rewardPerTask") ?: pkg.rewardPerTask
                val dailyCollect = resolvedDailyCollectAmount(
                    officialPrice,
                    pkgSnap.getLong("dailyCollectAmount") ?: pkg.dailyCollectAmount
                )

                tx.set(
                    purchaseRef,
                    mapOf(
                        "userId" to uid,
                        "packageId" to pkg.id,
                        "packageNameBn" to nameBn.take(100),
                        "packageNameEn" to nameEn.take(100),
                        "price" to officialPrice,
                        "durationDays" to duration,
                        "dailyTaskLimit" to dailyLimit,
                        "rewardPerTask" to reward,
                        "dailyCollectAmount" to dailyCollect,
                        "tasksCompleted" to 0L,
                        "collectedDays" to 0L,
                        "earnedAmount" to 0L,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "balance" to (currentBalance - officialPrice),
                        "activePackagesCount" to (currentCount + 1L),
                        "lastPurchaseId" to purchaseId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "PACKAGE",
                        "amount" to officialPrice,
                        "title" to nameEn.take(120),
                        "description" to "Package activated ($duration days)",
                        "method" to "WALLET",
                        "referenceId" to purchaseId,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun collectDailyPackageReward(userPackage: UserPackage): Result<Long> {
        val collectTxId = newDocId("collect")
        val path = "user_packages/${userPackage.id}"
        return try {
            val uid = requireUserId()
            check(uid == userPackage.userId) { "Ownership mismatch" }
            val userRef = db.collection("users").document(uid)
            val userPkgRef = db.collection("user_packages").document(userPackage.id)
            val txRef = db.collection("transactions").document(collectTxId)

            val rewardCredited = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val pkgSnap = tx.get(userPkgRef)
                require(userSnap.exists()) { "User profile missing" }
                require(userSnap.getString("status") == "ACTIVE") { "Account is suspended" }
                require(pkgSnap.exists()) { "Purchased package not found" }
                require(pkgSnap.getString("userId") == uid) { "Ownership mismatch" }
                require(pkgSnap.getString("status") == "ACTIVE") { "Package is already completed" }

                val collectedDays = pkgSnap.getLong("collectedDays") ?: 0L
                val durationDays = pkgSnap.getLong("durationDays") ?: userPackage.durationDays
                require(collectedDays < durationDays) { "All days for this package are already collected" }

                val lastCollected = pkgSnap.getTimestamp("lastCollectedAt")
                if (lastCollected != null) {
                    val elapsedMs = System.currentTimeMillis() - lastCollected.toDate().time
                    require(elapsedMs >= 86_400_000L) { "Already collected today. Please wait 24 hours." }
                }

                val pkgPrice = pkgSnap.getLong("price") ?: userPackage.price
                val configuredDaily = pkgSnap.getLong("dailyCollectAmount") ?: userPackage.dailyCollectAmount
                val reward = resolvedDailyCollectAmount(pkgPrice, configuredDaily)

                val nextDays = collectedDays + 1L
                val nextStatus = if (nextDays >= durationDays) "COMPLETED" else "ACTIVE"
                val curPkgEarned = pkgSnap.getLong("earnedAmount") ?: 0L
                val curBalance = userSnap.getLong("balance") ?: 0L
                val curIncome = userSnap.getLong("totalIncome") ?: 0L

                tx.update(
                    userPkgRef,
                    mapOf(
                        "collectedDays" to nextDays,
                        "earnedAmount" to (curPkgEarned + reward),
                        "lastCollectedAt" to FieldValue.serverTimestamp(),
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "balance" to (curBalance + reward),
                        "totalIncome" to (curIncome + reward),
                        "lastCollectId" to collectTxId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "EARNING",
                        "amount" to reward,
                        "title" to "${userPackage.packageNameEn.ifBlank { "Package" }} • Daily Collect".take(120),
                        "description" to "Day $nextDays/$durationDays daily collect",
                        "method" to "DAILY_COLLECT",
                        "referenceId" to userPackage.id,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                reward
            }.await()
            Result.success(rewardCredited)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitTaskProof(
        user: UserProfile,
        userPackage: UserPackage,
        taskTitle: String,
        workProof: String
    ): Result<Unit> {
        val subId = newDocId("task")
        val path = "task_submissions/$subId"
        return try {
            val uid = requireUserId()
            check(uid == user.userId && uid == userPackage.userId) { "Ownership mismatch" }
            val cleanTitle = taskTitle.trim().take(120)
            val cleanProof = workProof.trim().take(1000)
            require(cleanTitle.length >= 2) { "Task title required" }
            require(cleanProof.length >= 5) { "Detailed work proof required" }

            val batch = db.batch()
            val subRef = db.collection("task_submissions").document(subId)
            batch.set(
                subRef,
                mapOf(
                    "userId" to uid,
                    "userName" to user.name.ifBlank { "Member" }.take(80),
                    "userPackageId" to userPackage.id,
                    "packageId" to userPackage.packageId,
                    "packageName" to userPackage.packageNameEn.take(100),
                    "taskTitle" to cleanTitle,
                    "workProof" to cleanProof,
                    "rewardAmount" to userPackage.rewardPerTask,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val txRef = db.collection("transactions").document(newDocId("tx"))
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "EARNING",
                    "amount" to userPackage.rewardPerTask,
                    "title" to cleanTitle,
                    "description" to "Task proof under review",
                    "method" to "TASK",
                    "referenceId" to subId,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- CAPTCHA TYPING (TYPE & EARN) ---

    fun currentCaptchaDateString(): String =
        requireNotNull(captchaDateFormatter.get()).format(Date())

    private companion object {
        val dhakaTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")
        val captchaDateFormatter: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
            override fun initialValue(): SimpleDateFormat =
                SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = dhakaTimeZone }
        }
    }

    suspend fun submitCaptchaSolve(): Result<Long> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val today = currentCaptchaDateString()
            val userRef = db.collection("users").document(activeUid)

            val newCount = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                require(userSnap.exists()) { "User profile missing" }
                require(userSnap.getString("status") == "ACTIVE") { "Account is suspended" }

                val prevDate = userSnap.getString("captchaLastDate") ?: ""
                val prevCount = userSnap.getLong("captchaDailyCount") ?: 0L
                val prevCoins = userSnap.getLong("typingCoins") ?: 0L
                require(today >= prevDate) { "Invalid system date" }

                val nextCount = if (today == prevDate) prevCount + 1L else 1L

                tx.update(
                    userRef,
                    mapOf(
                        "typingCoins" to (prevCoins + DefaultCatalog.CAPTCHA_REWARD_COINS),
                        "captchaDailyCount" to nextCount,
                        "captchaLastDate" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                nextCount
            }.await()
            Result.success(newCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAdWatch(ad: SponsoredAd): Result<Long> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            require(ad.id.isNotBlank()) { "Invalid ad selection" }
            val today = currentCaptchaDateString()
            val claimId = "${activeUid}_${ad.id}"
            val userRef = db.collection("users").document(activeUid)
            val adRef = db.collection("sponsored_ads").document(ad.id)
            val claimRef = db.collection("ad_watch_claims").document(claimId)
            val txRef = db.collection("transactions").document(newDocId("tx_adw"))

            val creditedUnits = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val adSnap = tx.get(adRef)
                val claimSnap = tx.get(claimRef)
                require(userSnap.exists()) { "User profile missing" }
                require(userSnap.getString("status") == "ACTIVE") { "Account is suspended" }
                require(adSnap.exists() && adSnap.getBoolean("active") == true) { "এই অ্যাডটি আর সক্রিয় নেই" }
                val adStatus = adSnap.getString("status") ?: "ACTIVE"
                require(adStatus == "ACTIVE") { "এই অ্যাডটি সম্পন্ন হয়ে গেছে" }
                val creatorRole = adSnap.getString("creatorRole") ?: "ADMIN"
                val creatorUid = adSnap.getString("creatorUid") ?: ""
                require(creatorRole == "ADMIN" || creatorUid != activeUid) {
                    "নিজের দেওয়া অ্যাডে নিজে ক্লেম করা যাবে না"
                }
                require(!claimSnap.exists()) { "আপনি ইতিমধ্যেই এই অ্যাডটি দেখে ফেলেছেন" }

                val targetViews = (adSnap.getLong("targetViews") ?: ad.safeTargetViews).coerceAtLeast(1L)
                val prevCompleted = (adSnap.getLong("completedViews") ?: 0L).coerceAtLeast(0L)
                require(prevCompleted < targetViews) { "এই অ্যাডের সব টার্গেট ভিউ সম্পন্ন হয়ে গেছে" }

                val nextCompleted = prevCompleted + 1L
                val isCompletedNow = nextCompleted >= targetViews

                val rawReward = (adSnap.getLong("rewardCoins") ?: ad.rewardCoins).coerceIn(10L, 2000L)
                val reward = ((rawReward / 10L) * 10L).coerceIn(10L, 2000L)
                val rewardPoisha = reward / 10L
                val rewardBdtPart = rewardPoisha / 100L
                val rewardPoishaPart = rewardPoisha % 100L
                val rewardFormatted = String.format(Locale.US, "%.2f", rewardPoisha / 100.0)

                val adTitle = (adSnap.getString("title") ?: ad.title).ifBlank { "Sponsored Ad" }.take(120)
                val prevDate = userSnap.getString("adWatchLastDate") ?: ""
                val prevCount = userSnap.getLong("adWatchDailyCount") ?: 0L
                require(today >= prevDate) { "Invalid system date" }

                val prevBalBdt = userSnap.getLong("balance") ?: 0L
                val prevBalPoisha = (userSnap.getLong("balancePoisha") ?: 0L).coerceIn(0L, 99L)
                val nextTotalBalPoisha = prevBalBdt * 100L + prevBalPoisha + rewardPoisha
                val nextBalBdt = nextTotalBalPoisha / 100L
                val nextBalPoisha = nextTotalBalPoisha % 100L

                val prevIncBdt = userSnap.getLong("totalIncome") ?: 0L
                val prevIncPoisha = (userSnap.getLong("totalIncomePoisha") ?: 0L).coerceIn(0L, 99L)
                val nextTotalIncPoisha = prevIncBdt * 100L + prevIncPoisha + rewardPoisha
                val nextIncBdt = nextTotalIncPoisha / 100L
                val nextIncPoisha = nextTotalIncPoisha % 100L

                val nextCount = if (today == prevDate) prevCount + 1L else 1L

                tx.set(
                    claimRef,
                    mapOf(
                        "userId" to activeUid,
                        "adId" to ad.id,
                        "adTitle" to adTitle,
                        "rewardCoins" to reward,
                        "watchDate" to today,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "balance" to nextBalBdt,
                        "balancePoisha" to nextBalPoisha,
                        "totalIncome" to nextIncBdt,
                        "totalIncomePoisha" to nextIncPoisha,
                        "adWatchDailyCount" to nextCount,
                        "adWatchLastDate" to today,
                        "lastAdWatchClaimId" to claimId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    adRef,
                    mapOf(
                        "completedViews" to nextCompleted,
                        "active" to !isCompletedNow,
                        "status" to if (isCompletedNow) "COMPLETED" else "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to activeUid,
                        "type" to "EARNING",
                        "amount" to rewardBdtPart,
                        "amountPoisha" to rewardPoishaPart,
                        "title" to adTitle,
                        "description" to "Ad watch reward +৳$rewardFormatted".take(300),
                        "method" to "AD_WATCH",
                        "referenceId" to claimId,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                reward
            }.await()
            Result.success(creditedUnits)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun userPostSponsoredAd(
        user: UserProfile,
        title: String,
        description: String,
        actionUrl: String,
        durationSeconds: Long,
        rewardCoins: Long,
        targetViews: Long
    ): Result<String> {
        val adId = newDocId("uad")
        val path = "sponsored_ads/$adId"
        return try {
            val uid = requireUserId()
            check(uid == user.userId) { "User mismatch" }
            val cleanTitle = title.trim().take(120)
            val cleanDesc = description.trim().ifBlank { cleanTitle }.take(400)
            val cleanUrl = actionUrl.trim().take(500)
            val cleanDuration = durationSeconds.coerceIn(5L, 60L)
            val cleanRewardCoins = rewardCoins.coerceIn(100L, 2000L)
            val cleanTargetViews = targetViews.coerceIn(1L, 100_000L)

            require(cleanTitle.length >= 2) { "অ্যাডের শিরোনাম দিন" }
            require(cleanUrl.length >= 8 && (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://"))) {
                "সঠিক https:// বা http:// লিংক দিন"
            }
            require((cleanRewardCoins * cleanTargetViews) % 1000L == 0L) {
                "মোট বাজেট পূর্ণ টাকায় (৳) হতে হবে"
            }
            val totalBudget = (cleanRewardCoins * cleanTargetViews) / 1000L
            require(totalBudget in 1L..5_000_000L) { "অবৈধ বাজেট" }

            val userRef = db.collection("users").document(uid)
            val adRef = db.collection("sponsored_ads").document(adId)
            val txRef = db.collection("transactions").document(newDocId("tx_adp"))

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val currentBalance = userSnap.getLong("balance") ?: 0L
                val accountStatus = userSnap.getString("status") ?: "ACTIVE"
                require(accountStatus == "ACTIVE") { "অ্যাকাউন্ট সক্রিয় নয়" }
                require(currentBalance >= totalBudget) {
                    "অ্যাড দেওয়ার জন্য ব্যালেন্সে পর্যাপ্ত টাকা নেই (প্রয়োজন ৳$totalBudget, আছে ৳$currentBalance)"
                }

                tx.set(
                    adRef,
                    mapOf(
                        "creatorUid" to uid,
                        "creatorName" to user.name.ifBlank { "Member" }.take(80),
                        "creatorRole" to "USER",
                        "title" to cleanTitle,
                        "description" to cleanDesc,
                        "actionUrl" to cleanUrl,
                        "rewardCoins" to cleanRewardCoins,
                        "durationSeconds" to cleanDuration,
                        "targetViews" to cleanTargetViews,
                        "completedViews" to 0L,
                        "totalBudget" to totalBudget,
                        "status" to "ACTIVE",
                        "sortOrder" to 50L,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "balance" to (currentBalance - totalBudget),
                        "lastAdPostId" to adId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "WITHDRAW",
                        "amount" to totalBudget,
                        "title" to "Ad Campaign • $cleanTitle".take(120),
                        "description" to "$cleanTargetViews views × ৳${String.format(Locale.US, "%.2f", cleanRewardCoins / 1000.0)}".take(300),
                        "method" to "AD_POST",
                        "referenceId" to adId,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(adId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimCaptchaDailyBonus(): Result<Long> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val today = currentCaptchaDateString()
            val userRef = db.collection("users").document(activeUid)

            val bonus = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                require(userSnap.exists()) { "User profile missing" }
                require(userSnap.getString("status") == "ACTIVE") { "Account is suspended" }

                val prevBonusDate = userSnap.getString("captchaLastBonusDate") ?: ""
                require(today > prevBonusDate) { "Daily bonus already claimed today" }
                val prevCoins = userSnap.getLong("typingCoins") ?: 0L

                tx.update(
                    userRef,
                    mapOf(
                        "typingCoins" to (prevCoins + DefaultCatalog.CAPTCHA_BONUS_COINS),
                        "captchaLastBonusDate" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                DefaultCatalog.CAPTCHA_BONUS_COINS
            }.await()
            Result.success(bonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun convertTypingCoins(): Result<Long> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val activeUid = requireUserId()
            val convertTxId = newDocId("conv")
            val userRef = db.collection("users").document(activeUid)
            val txRef = db.collection("transactions").document(convertTxId)

            val addedBdt = db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                require(userSnap.exists()) { "User profile missing" }
                require(userSnap.getString("status") == "ACTIVE") { "Account is suspended" }

                val prevCoins = userSnap.getLong("typingCoins") ?: 0L
                val bdtAmount = prevCoins / DefaultCatalog.COINS_PER_BDT
                require(bdtAmount >= 1L) { "Minimum 1,000 coins required to convert" }

                val deductCoins = bdtAmount * DefaultCatalog.COINS_PER_BDT
                val curBalance = userSnap.getLong("balance") ?: 0L
                val curIncome = userSnap.getLong("totalIncome") ?: 0L

                tx.update(
                    userRef,
                    mapOf(
                        "typingCoins" to (prevCoins - deductCoins),
                        "balance" to (curBalance + bdtAmount),
                        "totalIncome" to (curIncome + bdtAmount),
                        "lastCoinConvertId" to convertTxId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to activeUid,
                        "type" to "EARNING",
                        "amount" to bdtAmount,
                        "title" to "Captcha Coins Converted",
                        "description" to "Converted $deductCoins coins to ৳$bdtAmount",
                        "method" to "CAPTCHA_CONVERT",
                        "referenceId" to activeUid,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                bdtAmount
            }.await()
            Result.success(addedBdt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN OBSERVATION STREAMS ---

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users").snapshots().map { snap ->
            snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }.flowOn(Dispatchers.Default)

    fun observeAllDeposits(): Flow<List<DepositRequest>> =
        db.collection("deposits").snapshots().map { snap ->
            snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }.flowOn(Dispatchers.Default)

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals").snapshots().map { snap ->
            snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }.flowOn(Dispatchers.Default)

    fun observeAllTaskSubmissions(): Flow<List<TaskSubmission>> =
        db.collection("task_submissions").snapshots().map { snap ->
            snap.toObjects(TaskSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }.flowOn(Dispatchers.Default)

    fun observeAllReferrals(): Flow<List<ReferralRecord>> =
        db.collection("referrals").snapshots().map { snap ->
            snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }.flowOn(Dispatchers.Default)

    fun observeAllTransactions(): Flow<List<TransactionEntry>> =
        db.collection("transactions").snapshots().map { snap ->
            snap.toObjects(TransactionEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }.flowOn(Dispatchers.Default)

    fun observeAllUserMessages(): Flow<List<AdminUserMessage>> =
        db.collection("user_messages").snapshots().map { snap ->
            snap.toObjects(AdminUserMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }.flowOn(Dispatchers.Default)

    // --- ADMIN ACTIONS ---

    suspend fun seedDefaultCatalogIfEmpty(): Result<Unit> {
        return try {
            requireUserId()
            val pkgSnap = db.collection("packages").get().await()
            val cfgSnap = db.collection("app_config").document("settings").get().await()
            val noticeSnap = db.collection("notices").limit(1).get().await()

            val existingPackagesById = pkgSnap.documents.associateBy { it.id }
            val batch = db.batch()
            var hasChanges = false

            DefaultCatalog.defaultPackages.forEach { pkg ->
                val existingDoc = existingPackagesById[pkg.id]
                val ref = db.collection("packages").document(pkg.id)
                if (existingDoc == null) {
                    hasChanges = true
                    batch.set(
                        ref,
                        mapOf(
                            "nameBn" to pkg.nameBn,
                            "nameEn" to pkg.nameEn,
                            "descriptionBn" to pkg.descriptionBn,
                            "descriptionEn" to pkg.descriptionEn,
                            "workDetailsBn" to pkg.workDetailsBn,
                            "workDetailsEn" to pkg.workDetailsEn,
                            "price" to pkg.price,
                            "durationDays" to pkg.durationDays,
                            "dailyTaskLimit" to pkg.dailyTaskLimit,
                            "rewardPerTask" to pkg.rewardPerTask,
                            "dailyCollectAmount" to pkg.dailyCollectAmount,
                            "active" to pkg.active,
                            "sortOrder" to pkg.sortOrder,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val needsSync =
                        existingDoc.getString("nameEn") != pkg.nameEn ||
                        existingDoc.getLong("price") != pkg.price ||
                        existingDoc.getLong("durationDays") != pkg.durationDays ||
                        existingDoc.getLong("dailyCollectAmount") != pkg.dailyCollectAmount ||
                        existingDoc.getLong("sortOrder") != pkg.sortOrder
                    if (needsSync) {
                        hasChanges = true
                        batch.update(
                            ref,
                            mapOf(
                                "nameBn" to pkg.nameBn,
                                "nameEn" to pkg.nameEn,
                                "descriptionBn" to pkg.descriptionBn,
                                "descriptionEn" to pkg.descriptionEn,
                                "workDetailsBn" to pkg.workDetailsBn,
                                "workDetailsEn" to pkg.workDetailsEn,
                                "price" to pkg.price,
                                "durationDays" to pkg.durationDays,
                                "dailyTaskLimit" to pkg.dailyTaskLimit,
                                "rewardPerTask" to pkg.rewardPerTask,
                                "dailyCollectAmount" to pkg.dailyCollectAmount,
                                "active" to pkg.active,
                                "sortOrder" to pkg.sortOrder,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }
            if (!cfgSnap.exists()) {
                val c = DefaultCatalog.defaultConfig
                batch.set(
                    db.collection("app_config").document("settings"),
                    mapOf(
                        "bkashNumber" to c.bkashNumber,
                        "nagadNumber" to c.nagadNumber,
                        "minDeposit" to c.minDeposit,
                        "maxDeposit" to c.maxDeposit,
                        "minWithdraw" to c.minWithdraw,
                        "referralCommissionPercent" to c.referralCommissionPercent,
                        "appDownloadUrl" to c.appDownloadUrl,
                        "referralBaseUrl" to c.referralBaseUrl,
                        "websiteUrl" to c.websiteUrl,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (noticeSnap.isEmpty) {
                val n = DefaultCatalog.defaultNotice
                batch.set(
                    db.collection("notices").document(n.id),
                    mapOf(
                        "titleBn" to n.titleBn,
                        "titleEn" to n.titleEn,
                        "messageBn" to n.messageBn,
                        "messageEn" to n.messageEn,
                        "active" to n.active,
                        "priority" to n.priority,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (hasChanges || !cfgSnap.exists() || noticeSnap.isEmpty) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "packages")
            Result.failure(e)
        }
    }

    suspend fun adminReviewDeposit(
        deposit: DepositRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val path = "deposits/${deposit.id}"
        return try {
            requireUserId()
            val depRef = db.collection("deposits").document(deposit.id)
            val userRef = db.collection("users").document(deposit.userId)
            val matchingTxs = db.collection("transactions")
                .whereEqualTo("referenceId", deposit.id)
                .get()
                .await()

            db.runTransaction { tx ->
                val depSnap = tx.get(depRef)
                val userSnap = tx.get(userRef)
                require(depSnap.exists() && userSnap.exists()) { "Deposit or user missing" }
                require(depSnap.getString("status") == "PENDING") { "Deposit already processed" }

                val newStatus = if (approve) "APPROVED" else "REJECTED"
                val depUpdate = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (adminNote.isNotBlank()) depUpdate["adminNote"] = adminNote.trim().take(300)
                tx.update(depRef, depUpdate)

                if (approve) {
                    val curBalance = userSnap.getLong("balance") ?: 0L
                    val curDep = userSnap.getLong("totalDeposit") ?: 0L
                    tx.update(
                        userRef,
                        mapOf(
                            "balance" to (curBalance + deposit.amount),
                            "totalDeposit" to (curDep + deposit.amount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                matchingTxs.documents.forEach { txDoc ->
                    tx.update(
                        txDoc.reference,
                        mapOf(
                            "status" to newStatus,
                            "description" to if (approve) "Verified TrxID: ${deposit.transactionId}" else "Rejected: ${adminNote.ifBlank { "Verification failed" }}",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewWithdrawal(
        withdrawal: WithdrawalRequest,
        complete: Boolean,
        adminNote: String
    ): Result<Unit> {
        val path = "withdrawals/${withdrawal.id}"
        return try {
            requireUserId()
            val wdRef = db.collection("withdrawals").document(withdrawal.id)
            val userRef = db.collection("users").document(withdrawal.userId)
            val matchingTxs = db.collection("transactions")
                .whereEqualTo("referenceId", withdrawal.id)
                .get()
                .await()

            db.runTransaction { tx ->
                val wdSnap = tx.get(wdRef)
                val userSnap = tx.get(userRef)
                require(wdSnap.exists() && userSnap.exists()) { "Withdrawal or user missing" }
                require(wdSnap.getString("status") == "PENDING") { "Withdrawal already processed" }

                // Balance & totalWithdraw were already deducted atomically upon submission.
                // If Admin rejects the request, refund the exact amount back to the user's balance.
                if (!complete) {
                    val curBalance = userSnap.getLong("balance") ?: 0L
                    val curWd = userSnap.getLong("totalWithdraw") ?: 0L
                    tx.update(
                        userRef,
                        mapOf(
                            "balance" to (curBalance + withdrawal.amount),
                            "totalWithdraw" to (curWd - withdrawal.amount).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val newStatus = if (complete) "COMPLETED" else "REJECTED"
                val wdUpdate = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (adminNote.isNotBlank()) wdUpdate["adminNote"] = adminNote.trim().take(300)
                tx.update(wdRef, wdUpdate)

                val proofRef = db.collection("payment_proofs").document(withdrawal.id)
                if (complete) {
                    val rawName = withdrawal.userName.trim().ifBlank { "User" }
                    val initial = rawName.first().toString().take(4)
                    val masked = if (rawName.length <= 2) "$rawName ***" else "${rawName.take(3)}***"
                    val methodUpper = withdrawal.method.uppercase()
                    val methodLabel = when {
                        methodUpper == "NAGAD" -> "Nagad personal"
                        methodUpper == "BKASH" -> "Bkash personal"
                        methodUpper.startsWith("RECHARGE_") -> "Mobile Recharge (${methodUpper.removePrefix("RECHARGE_")})"
                        else -> methodUpper.ifBlank { "Bkash personal" }
                    }
                    tx.set(
                        proofRef,
                        mapOf(
                            "initial" to initial,
                            "maskedName" to masked.take(24),
                            "method" to methodLabel.take(40),
                            "amount" to withdrawal.amount.coerceIn(1L, 1_000_000L),
                            "status" to "COMPLETED",
                            "paidAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.delete(proofRef)
                }

                matchingTxs.documents.forEach { txDoc ->
                    tx.update(
                        txDoc.reference,
                        mapOf(
                            "status" to newStatus,
                            "description" to if (complete) "Sent to ${withdrawal.accountNumber}" else "Rejected: ${adminNote.ifBlank { "Declined" }}",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewTaskSubmission(
        submission: TaskSubmission,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val path = "task_submissions/${submission.id}"
        return try {
            requireUserId()
            val subRef = db.collection("task_submissions").document(submission.id)
            val userRef = db.collection("users").document(submission.userId)
            val userPkgRef = db.collection("user_packages").document(submission.userPackageId)
            val matchingTxs = db.collection("transactions")
                .whereEqualTo("referenceId", submission.id)
                .get()
                .await()

            db.runTransaction { tx ->
                val subSnap = tx.get(subRef)
                val userSnap = tx.get(userRef)
                val pkgSnap = tx.get(userPkgRef)
                require(subSnap.exists() && userSnap.exists()) { "Submission or user missing" }
                require(subSnap.getString("status") == "PENDING") { "Task already processed" }

                val newStatus = if (approve) "APPROVED" else "REJECTED"
                val subUpdate = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (adminNote.isNotBlank()) subUpdate["adminNote"] = adminNote.trim().take(300)
                tx.update(subRef, subUpdate)

                if (approve) {
                    val curBalance = userSnap.getLong("balance") ?: 0L
                    val curIncome = userSnap.getLong("totalIncome") ?: 0L
                    tx.update(
                        userRef,
                        mapOf(
                            "balance" to (curBalance + submission.rewardAmount),
                            "totalIncome" to (curIncome + submission.rewardAmount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (pkgSnap.exists()) {
                        val tasksCompleted = pkgSnap.getLong("tasksCompleted") ?: 0L
                        val earned = pkgSnap.getLong("earnedAmount") ?: 0L
                        tx.update(
                            userPkgRef,
                            mapOf(
                                "tasksCompleted" to (tasksCompleted + 1L),
                                "earnedAmount" to (earned + submission.rewardAmount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                matchingTxs.documents.forEach { txDoc ->
                    tx.update(
                        txDoc.reference,
                        mapOf(
                            "status" to newStatus,
                            "description" to if (approve) "Verified task reward credited" else "Rejected: ${adminNote.ifBlank { "Proof incomplete" }}",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminVerifyReferralCommission(
        referral: ReferralRecord,
        commissionAmount: Long
    ): Result<Unit> {
        val path = "referrals/${referral.id}"
        return try {
            requireUserId()
            require(commissionAmount in 1L..100000L) { "Invalid commission amount" }
            val refDoc = db.collection("referrals").document(referral.id)
            val referrerRef = db.collection("users").document(referral.referrerUid)
            val txRef = db.collection("transactions").document(newDocId("tx"))

            db.runTransaction { tx ->
                val refSnap = tx.get(refDoc)
                val userSnap = tx.get(referrerRef)
                require(refSnap.exists() && userSnap.exists()) { "Referral or referrer missing" }
                require(refSnap.getString("status") == "PENDING") { "Referral already verified" }

                val curBalance = userSnap.getLong("balance") ?: 0L
                val curIncome = userSnap.getLong("totalIncome") ?: 0L
                val curCount = userSnap.getLong("referralCount") ?: 0L

                tx.update(
                    refDoc,
                    mapOf(
                        "commissionAmount" to commissionAmount,
                        "status" to "VERIFIED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    referrerRef,
                    mapOf(
                        "balance" to (curBalance + commissionAmount),
                        "totalIncome" to (curIncome + commissionAmount),
                        "referralCount" to (curCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to referral.referrerUid,
                        "type" to "REFERRAL",
                        "amount" to commissionAmount,
                        "title" to "Referral Bonus",
                        "description" to "Verified activity by ${referral.referredName}",
                        "method" to "REFERRAL",
                        "referenceId" to referral.id,
                        "status" to "APPROVED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleUserStatus(user: UserProfile): Result<Unit> {
        val path = "users/${user.userId}"
        return try {
            requireUserId()
            val newStatus = if (user.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
            db.collection("users").document(user.userId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteUser(user: UserProfile): Result<Unit> {
        val path = "users/${user.userId}"
        return try {
            val adminUid = requireUserId()
            require(user.userId != adminUid && user.role != "ADMIN") {
                "Admin accounts cannot be deleted."
            }
            db.collection("users").document(user.userId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSavePackage(pkg: EarningPackage, isNew: Boolean): Result<Unit> {
        val id = if (isNew) newDocId("pkg") else pkg.id
        val path = "packages/$id"
        return try {
            requireUserId()
            val ref = db.collection("packages").document(id)
            if (isNew) {
                ref.set(
                    mapOf(
                        "nameBn" to pkg.nameBn.trim().take(100),
                        "nameEn" to pkg.nameEn.trim().take(100),
                        "descriptionBn" to pkg.descriptionBn.trim().take(500),
                        "descriptionEn" to pkg.descriptionEn.trim().take(500),
                        "workDetailsBn" to pkg.workDetailsBn.trim().take(800),
                        "workDetailsEn" to pkg.workDetailsEn.trim().take(800),
                        "price" to pkg.price,
                        "durationDays" to pkg.durationDays,
                        "dailyTaskLimit" to pkg.dailyTaskLimit,
                        "rewardPerTask" to pkg.rewardPerTask,
                        "dailyCollectAmount" to resolvedDailyCollectAmount(pkg.price, pkg.dailyCollectAmount),
                        "active" to pkg.active,
                        "sortOrder" to pkg.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "nameBn" to pkg.nameBn.trim().take(100),
                        "nameEn" to pkg.nameEn.trim().take(100),
                        "descriptionBn" to pkg.descriptionBn.trim().take(500),
                        "descriptionEn" to pkg.descriptionEn.trim().take(500),
                        "workDetailsBn" to pkg.workDetailsBn.trim().take(800),
                        "workDetailsEn" to pkg.workDetailsEn.trim().take(800),
                        "price" to pkg.price,
                        "durationDays" to pkg.durationDays,
                        "dailyTaskLimit" to pkg.dailyTaskLimit,
                        "rewardPerTask" to pkg.rewardPerTask,
                        "dailyCollectAmount" to resolvedDailyCollectAmount(pkg.price, pkg.dailyCollectAmount),
                        "active" to pkg.active,
                        "sortOrder" to pkg.sortOrder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPublishNotice(titleBn: String, titleEn: String, messageBn: String, messageEn: String): Result<Unit> {
        val id = newDocId("notice")
        val path = "notices/$id"
        return try {
            requireUserId()
            db.collection("notices").document(id).set(
                mapOf(
                    "titleBn" to titleBn.trim().take(150),
                    "titleEn" to titleEn.trim().take(150),
                    "messageBn" to messageBn.trim().take(600),
                    "messageEn" to messageEn.trim().take(600),
                    "active" to true,
                    "priority" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleNotice(notice: NoticeItem): Result<Unit> {
        val path = "notices/${notice.id}"
        return try {
            requireUserId()
            db.collection("notices").document(notice.id).update(
                mapOf(
                    "active" to !notice.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteNotice(noticeId: String): Result<Unit> {
        val path = "notices/$noticeId"
        return try {
            requireUserId()
            db.collection("notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateAppConfig(config: AppConfig): Result<Unit> {
        val path = "app_config/settings"
        return try {
            requireUserId()
            val apkUrl = config.appDownloadUrl.trim().ifBlank { DefaultCatalog.PUBLIC_APP_URL }.take(500)
            val rawRefUrl = config.referralBaseUrl.trim().trimEnd('/').take(300)
            val cleanRefUrl = if (rawRefUrl.isEmpty() || rawRefUrl.startsWith("https://", ignoreCase = true) || rawRefUrl.startsWith("http://", ignoreCase = true)) {
                rawRefUrl
            } else {
                ""
            }
            val rawSiteUrl = config.websiteUrl.trim().take(300)
            val cleanSiteUrl = if (rawSiteUrl.isEmpty() || rawSiteUrl.startsWith("https://", ignoreCase = true) || rawSiteUrl.startsWith("http://", ignoreCase = true)) {
                rawSiteUrl
            } else {
                ""
            }
            val webPublicMap = mapOf(
                "webHeroBadge" to config.webHeroBadge.trim().take(160),
                "webHeroTitle" to config.webHeroTitle.trim().take(160),
                "webHeroSubtitle" to config.webHeroSubtitle.trim().take(400),
                "webTickerMessage" to config.webTickerMessage.trim().take(400),
                "referNoticeMessage" to config.referNoticeMessage.trim().take(400),
                "gmailNoticeMessage" to config.gmailNoticeMessage.trim().take(400),
                "gmailInstruction" to config.gmailInstruction.trim().take(500),
                "gmailReportTime" to config.gmailReportTime.trim().ifBlank { "20-24 ঘন্টা" }.take(80),
                "gmailReward" to config.gmailReward.coerceIn(0L, 10000L),
                "webVersion" to config.webVersion.trim().ifBlank { "v1.0.0" }.take(40),
                "popupTitle" to config.popupTitle.trim().take(120),
                "popupMessage" to config.popupMessage.trim().take(500),
                "popupButtonText" to config.popupButtonText.trim().take(100),
                "telegramUrl" to config.telegramUrl.trim().take(300),
                "whatsappUrl" to config.whatsappUrl.trim().take(300),
                "youtubeUrl" to config.youtubeUrl.trim().take(300),
                "helplineNumber" to config.helplineNumber.trim().take(30),
                "appDownloadUrl" to apkUrl,
                "referralBaseUrl" to cleanRefUrl,
                "websiteUrl" to cleanSiteUrl,
                "maintenanceMode" to config.maintenanceMode,
                "maintenanceMessage" to config.maintenanceMessage.trim().take(400),
                "enableMyJobs" to config.enableMyJobs,
                "enableWatchAds" to config.enableWatchAds,
                "enableCaptcha" to config.enableCaptcha,
                "enablePackages" to config.enablePackages,
                "enableGmailSell" to config.enableGmailSell,
                "enableSpin" to config.enableSpin,
                "enableTeam" to config.enableTeam,
                "enableDailyMonthly" to config.enableDailyMonthly,
                "enableJobPost" to config.enableJobPost,
                "enableRecharge" to config.enableRecharge,
                "enableWithdraw" to config.enableWithdraw,
                "enableDeposit" to config.enableDeposit,
                "enableRefer" to config.enableRefer,
                "enableDailyGift" to config.enableDailyGift,
                "gmailDailyLimit" to config.gmailDailyLimit.coerceIn(1L, 100000L),
                "themePrimaryColor" to (config.themePrimaryColor.trim().takeIf { Regex("^#[0-9a-fA-F]{6}$").matches(it) } ?: "#EC0F65"),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val configMap = webPublicMap + mapOf(
                "bkashNumber" to config.bkashNumber.trim().take(20),
                "nagadNumber" to config.nagadNumber.trim().take(20),
                "minDeposit" to config.minDeposit,
                "maxDeposit" to config.maxDeposit,
                "minWithdraw" to config.minWithdraw,
                "referralCommissionPercent" to config.referralCommissionPercent
            )
            val batch = db.batch()
            batch.set(db.collection("app_config").document("settings"), configMap, SetOptions.merge())
            batch.set(db.collection("web_public").document("live"), webPublicMap, SetOptions.merge())
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeUserGmailSubmissions(userId: String): Flow<List<GmailSubmission>> = callbackFlow {
        val reg = db.collection("gmail_submissions")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "gmail_submissions")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.toObject(GmailSubmission::class.java)?.copy(id = doc.id) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAllGmailSubmissions(): Flow<List<GmailSubmission>> = callbackFlow {
        val reg = db.collection("gmail_submissions")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "gmail_submissions")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.toObject(GmailSubmission::class.java)?.copy(id = doc.id) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun submitGmailAccount(
        user: UserProfile,
        email: String,
        password: String,
        rewardAmount: Long
    ): Result<Unit> {
        val subId = newDocId("gmsub")
        val path = "gmail_submissions/$subId"
        return try {
            val uid = requireUserId()
            check(uid == user.userId) { "User mismatch" }
            val cleanEmail = email.trim().take(120)
            val cleanPass = password.trim().take(80)
            require(cleanEmail.length >= 5) { "Valid email required" }
            require(cleanPass.length >= 4) { "Valid password required" }
            val safeReward = rewardAmount.coerceIn(0L, 10000L)
            db.collection("gmail_submissions").document(subId).set(
                mapOf(
                    "userId" to uid,
                    "userName" to user.name.ifBlank { "User" }.trim().take(80),
                    "email" to cleanEmail,
                    "password" to cleanPass,
                    "rewardAmount" to safeReward,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewGmailSubmission(
        submission: GmailSubmission,
        approve: Boolean,
        note: String
    ): Result<Unit> {
        val path = "gmail_submissions/${submission.id}"
        return try {
            requireUserId()
            val status = if (approve) "APPROVED" else "REJECTED"
            val reward = submission.rewardAmount.coerceIn(0L, 10000L)
            val cleanNote = note.trim().ifBlank {
                if (approve) "অ্যাডমিন অনুমোদন করেছে" else "ভুল তথ্য বা লগআউট না করায় বাতিল"
            }.take(200)

            val subRef = db.collection("gmail_submissions").document(submission.id)
            val userRef = db.collection("users").document(submission.userId)
            val txRef = db.collection("transactions").document("gmsub_${submission.id}")

            val batch = db.batch()
            batch.update(
                subRef,
                mapOf(
                    "status" to status,
                    "adminNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve && reward > 0L) {
                val uSnap = userRef.get().await()
                if (uSnap.exists()) {
                    val curBal = uSnap.getLong("balance") ?: 0L
                    val curInc = uSnap.getLong("totalIncome") ?: 0L
                    batch.update(
                        userRef,
                        mapOf(
                            "balance" to (curBal + reward),
                            "totalIncome" to (curInc + reward),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to submission.userId,
                        "type" to "EARNING",
                        "amount" to reward,
                        "amountPoisha" to 0L,
                        "title" to "জিমেইল সেল আয়",
                        "description" to submission.email.take(120),
                        "method" to "GMAIL_SELL",
                        "referenceId" to submission.id,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteGmailSubmission(subId: String): Result<Unit> {
        val path = "gmail_submissions/$subId"
        return try {
            requireUserId()
            db.collection("gmail_submissions").document(subId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteDeposit(depositId: String): Result<Unit> {
        val path = "deposits/$depositId"
        return try {
            requireUserId()
            db.collection("deposits").document(depositId).delete().await()
            try {
                db.collection("transactions").document("dep_$depositId").delete().await()
            } catch (_: Exception) { }
            try {
                val txSnap = db.collection("transactions")
                    .whereEqualTo("referenceId", depositId)
                    .get().await()
                for (txDoc in txSnap.documents) {
                    try { txDoc.reference.delete().await() } catch (_: Exception) { }
                }
            } catch (_: Exception) { }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteWithdrawal(withdrawalId: String): Result<Unit> {
        val path = "withdrawals/$withdrawalId"
        return try {
            requireUserId()
            db.collection("withdrawals").document(withdrawalId).delete().await()
            try {
                val txSnap = db.collection("transactions")
                    .whereEqualTo("referenceId", withdrawalId)
                    .get().await()
                for (txDoc in txSnap.documents) {
                    try { txDoc.reference.delete().await() } catch (_: Exception) { }
                }
            } catch (_: Exception) { }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteTaskSubmission(subId: String): Result<Unit> {
        val path = "task_submissions/$subId"
        return try {
            requireUserId()
            db.collection("task_submissions").document(subId).delete().await()
            try {
                val txSnap = db.collection("transactions")
                    .whereEqualTo("referenceId", subId)
                    .get().await()
                for (txDoc in txSnap.documents) {
                    try { txDoc.reference.delete().await() } catch (_: Exception) { }
                }
            } catch (_: Exception) { }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markUserMessageRead(messageId: String): Result<Unit> {
        val path = "user_messages/$messageId"
        return try {
            requireUserId()
            db.collection("user_messages").document(messageId).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSendUserMessage(
        targetUser: UserProfile,
        title: String,
        body: String
    ): Result<Unit> {
        val id = newDocId("msg")
        val path = "user_messages/$id"
        return try {
            val adminUid = requireUserId()
            val adminEmail = auth.currentUser?.email.orEmpty().take(120)
            val cleanTitle = title.trim().take(150)
            val cleanBody = body.trim().take(1000)
            require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) { "Title and message required" }

            db.collection("user_messages").document(id).set(
                mapOf(
                    "userId" to targetUser.userId,
                    "userName" to targetUser.name.ifBlank { "Member" }.take(80),
                    "senderAdminUid" to adminUid,
                    "senderEmail" to adminEmail,
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSendMessageToAllUsers(
        users: List<UserProfile>,
        title: String,
        body: String
    ): Result<Int> {
        return try {
            val adminUid = requireUserId()
            val adminEmail = auth.currentUser?.email.orEmpty().take(120)
            val cleanTitle = title.trim().take(150)
            val cleanBody = body.trim().take(1000)
            require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) { "Title and message required" }
            var sentCount = 0
            users.chunked(400).forEach { group ->
                val batch = db.batch()
                group.forEach { target ->
                    val ref = db.collection("user_messages").document(newDocId("msg"))
                    batch.set(
                        ref,
                        mapOf(
                            "userId" to target.userId,
                            "userName" to target.name.ifBlank { "Member" }.take(80),
                            "senderAdminUid" to adminUid,
                            "senderEmail" to adminEmail,
                            "title" to cleanTitle,
                            "body" to cleanBody,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    sentCount++
                }
                batch.commit().await()
            }
            Result.success(sentCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "user_messages")
            Result.failure(e)
        }
    }

    suspend fun adminDeleteUserMessage(messageId: String): Result<Unit> {
        val path = "user_messages/$messageId"
        return try {
            requireUserId()
            db.collection("user_messages").document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveSponsoredAd(ad: SponsoredAd, isNew: Boolean): Result<Unit> {
        val id = if (isNew) newDocId("ad") else ad.id
        val path = "sponsored_ads/$id"
        return try {
            val adminUid = requireUserId()
            val cleanTitle = ad.title.trim().take(120)
            val cleanDesc = ad.description.trim().ifBlank { cleanTitle }.take(400)
            val cleanUrl = ad.actionUrl?.trim()?.takeIf {
                it.length >= 8 && (it.startsWith("https://") || it.startsWith("http://"))
            }?.take(500)
            require(cleanTitle.isNotEmpty() && cleanDesc.isNotEmpty()) { "Ad title and description required" }
            val safeTarget = ad.targetViews.coerceIn(1L, 100_000L)
            val safeCompleted = ad.completedViews.coerceIn(0L, safeTarget)
            val resolvedStatus = when {
                safeCompleted >= safeTarget -> "COMPLETED"
                !ad.active -> "PAUSED"
                else -> "ACTIVE"
            }

            val basePayload = mutableMapOf<String, Any>(
                "creatorUid" to (if (isNew) adminUid else ad.creatorUid.ifBlank { adminUid }),
                "creatorName" to (if (isNew) "Admin" else ad.creatorName.ifBlank { "Admin" }).take(80),
                "creatorRole" to (if (isNew) "ADMIN" else ad.creatorRole.ifBlank { "ADMIN" }),
                "title" to cleanTitle,
                "description" to cleanDesc,
                "rewardCoins" to ((ad.rewardCoins.coerceIn(10L, 2000L) / 10L) * 10L).coerceIn(10L, 2000L),
                "durationSeconds" to ad.durationSeconds.coerceIn(5L, 60L),
                "targetViews" to safeTarget,
                "completedViews" to safeCompleted,
                "totalBudget" to ad.totalBudget.coerceIn(0L, 5_000_000L),
                "status" to resolvedStatus,
                "sortOrder" to ad.sortOrder.coerceIn(0L, 10000L),
                "active" to (ad.active && resolvedStatus == "ACTIVE"),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanUrl != null) {
                basePayload["actionUrl"] = cleanUrl
            }

            val ref = db.collection("sponsored_ads").document(id)
            if (isNew) {
                basePayload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(basePayload).await()
            } else {
                val updatePayload = basePayload.toMutableMap()
                if (cleanUrl == null) {
                    updatePayload["actionUrl"] = FieldValue.delete()
                }
                ref.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteSponsoredAd(adId: String): Result<Unit> {
        val path = "sponsored_ads/$adId"
        return try {
            requireUserId()
            db.collection("sponsored_ads").document(adId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMySponsoredAd(adId: String): Result<Unit> {
        val path = "sponsored_ads/$adId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("sponsored_ads").document(adId)
            val snap = ref.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val ownerUid = snap.getString("creatorUid").orEmpty()
            val ownerRole = snap.getString("creatorRole").orEmpty()
            require(ownerUid == uid && ownerRole == "USER") {
                "You can only delete your own posted ads."
            }
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSeedStarterSponsoredAds(): Result<Unit> {
        return try {
            val adminUid = requireUserId()
            val existing = db.collection("sponsored_ads").get().await().documents.map { it.id }.toSet()
            val batch = db.batch()
            var added = 0
            DefaultCatalog.defaultSponsoredAds.forEach { ad ->
                if (ad.id !in existing) {
                    added++
                    val payload = mutableMapOf<String, Any>(
                        "creatorUid" to adminUid,
                        "creatorName" to "Admin",
                        "creatorRole" to "ADMIN",
                        "title" to ad.title,
                        "description" to ad.description,
                        "rewardCoins" to ad.rewardCoins,
                        "durationSeconds" to ad.durationSeconds,
                        "targetViews" to ad.safeTargetViews,
                        "completedViews" to 0L,
                        "totalBudget" to 0L,
                        "status" to "ACTIVE",
                        "sortOrder" to ad.sortOrder,
                        "active" to ad.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (!ad.actionUrl.isNullOrBlank()) {
                        payload["actionUrl"] = ad.actionUrl
                    }
                    batch.set(db.collection("sponsored_ads").document(ad.id), payload)
                }
            }
            if (added > 0) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "sponsored_ads")
            Result.failure(e)
        }
    }

    suspend fun adminSaveHomeBanner(banner: HomeBanner, isNew: Boolean): Result<Unit> {
        val id = if (isNew) newDocId("ban") else banner.id
        val path = "home_banners/$id"
        return try {
            requireUserId()
            val cleanTitle = banner.title.trim().take(120)
            val cleanBase64 = banner.imageBase64?.trim()?.takeIf { it.length >= 20 }?.take(400000)
            val cleanImageUrl = banner.imageUrl?.trim()?.takeIf {
                it.length >= 10 && (it.startsWith("https://") || it.startsWith("http://"))
            }?.take(600)
            val cleanActionUrl = banner.actionUrl?.trim()?.takeIf {
                it.length >= 10 && (it.startsWith("https://") || it.startsWith("http://"))
            }?.take(500)
            require(cleanBase64 != null || cleanImageUrl != null) {
                "Select a thumbnail image or provide a valid image URL"
            }

            val basePayload = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "sortOrder" to banner.sortOrder.coerceIn(0L, 10000L),
                "active" to banner.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanBase64 != null) basePayload["imageBase64"] = cleanBase64
            if (cleanImageUrl != null) basePayload["imageUrl"] = cleanImageUrl
            if (cleanActionUrl != null) basePayload["actionUrl"] = cleanActionUrl

            val ref = db.collection("home_banners").document(id)
            if (isNew) {
                basePayload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(basePayload).await()
            } else {
                val updatePayload = basePayload.toMutableMap()
                if (cleanBase64 == null) updatePayload["imageBase64"] = FieldValue.delete()
                if (cleanImageUrl == null) updatePayload["imageUrl"] = FieldValue.delete()
                if (cleanActionUrl == null) updatePayload["actionUrl"] = FieldValue.delete()
                ref.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteHomeBanner(bannerId: String): Result<Unit> {
        val path = "home_banners/$bannerId"
        return try {
            requireUserId()
            db.collection("home_banners").document(bannerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAdjustUserBalance(
        targetUser: UserProfile,
        isCredit: Boolean,
        amount: Long,
        note: String
    ): Result<Long> {
        val userPath = "users/${targetUser.userId}"
        return try {
            requireUserId()
            require(amount in 1L..1_000_000L) { "Amount must be between ৳1 and ৳10,00,000" }
            val cleanNote = note.trim().take(280)
            val txId = newDocId("tx_adm")

            val newBalance = db.runTransaction { tx ->
                val userRef = db.collection("users").document(targetUser.userId)
                val userSnap = tx.get(userRef)
                val currentBalance = userSnap.getLong("balance") ?: 0L
                val currentIncome = userSnap.getLong("totalIncome") ?: 0L

                val updatedBalance = if (isCredit) {
                    currentBalance + amount
                } else {
                    if (currentBalance < amount) {
                        throw IllegalArgumentException("ব্যালেন্সের চেয়ে বেশি টাকা কাটা যাবে না (বর্তমান: ৳$currentBalance)")
                    }
                    currentBalance - amount
                }

                val userUpdates = mutableMapOf<String, Any>(
                    "balance" to updatedBalance,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isCredit) {
                    userUpdates["totalIncome"] = currentIncome + amount
                }
                tx.update(userRef, userUpdates)

                tx.set(
                    db.collection("transactions").document(txId),
                    mapOf(
                        "userId" to targetUser.userId,
                        "type" to if (isCredit) "EARNING" else "WITHDRAW",
                        "amount" to amount,
                        "title" to if (isCredit) "Admin Balance Credit" else "Admin Balance Deduct",
                        "description" to cleanNote.ifBlank {
                            if (isCredit) "অ্যাডমিন কর্তৃক ব্যালেন্স প্রদান" else "অ্যাডমিন কর্তৃক ব্যালেন্স কর্তন"
                        },
                        "method" to if (isCredit) "ADMIN_CREDIT" else "ADMIN_DEDUCT",
                        "referenceId" to targetUser.userId,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                updatedBalance
            }.await()

            Result.success(newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    // --- MY JOBS (MICRO-JOB MARKETPLACE) ---

    suspend fun userPostMicroJob(
        user: UserProfile,
        category: MicroJobCategory,
        title: String,
        description: String,
        actionUrl: String?,
        rewardPerSpot: Long,
        totalSpots: Long,
        proofSteps: List<String> = emptyList(),
        sampleImageBase64: String? = null
    ): Result<String> {
        val jobId = newDocId("mjob")
        val path = "micro_jobs/$jobId"
        return try {
            val uid = requireUserId()
            check(uid == user.userId) { "User mismatch" }
            val cleanTitle = title.trim().take(120)
            val cleanDesc = description.trim().take(800)
            val cleanUrl = actionUrl?.trim()?.takeIf {
                it.length >= 8 && (it.startsWith("https://") || it.startsWith("http://"))
            }?.take(500)
            val cleanSteps = proofSteps.map { it.trim().take(140) }.filter { it.isNotEmpty() }.take(3)
            val cleanSampleImg = sampleImageBase64?.trim()?.takeIf { it.length >= 20 }?.take(155_000)
            require(cleanTitle.length >= 2) { "কাজের শিরোনাম দিন" }
            require(cleanDesc.length >= 4) { "কাজের বিবরণ দিন" }
            require(rewardPerSpot in 1L..10_000L) { "প্রতি কাজের টাকা ১ থেকে ১০,০০০ হতে হবে" }
            require(totalSpots in 1L..100_000L) { "মোট কাজের সংখ্যা কমপক্ষে ১ হতে হবে" }

            val totalBudget = rewardPerSpot * totalSpots
            require(totalBudget in 1L..5_000_000L) { "মোট বাজেট সীমা অতিক্রম করেছে" }

            val userRef = db.collection("users").document(uid)
            val jobRef = db.collection("micro_jobs").document(jobId)
            val txRef = db.collection("transactions").document(newDocId("tx_jpost"))

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val currentBalance = userSnap.getLong("balance") ?: 0L
                val accountStatus = userSnap.getString("status") ?: "ACTIVE"
                require(accountStatus == "ACTIVE") { "অ্যাকাউন্ট সক্রিয় নয়" }
                require(currentBalance >= totalBudget) {
                    "কাজ দেওয়ার জন্য ব্যালেন্সে পর্যাপ্ত টাকা নেই (প্রয়োজন ৳$totalBudget, আছে ৳$currentBalance)। আগে ডিপোজিট করুন।"
                }

                val jobPayload = mutableMapOf<String, Any>(
                    "creatorUid" to uid,
                    "creatorName" to user.name.ifBlank { "Member" }.take(80),
                    "creatorRole" to "USER",
                    "category" to category.name,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "rewardPerSpot" to rewardPerSpot,
                    "totalSpots" to totalSpots,
                    "completedSpots" to 0L,
                    "totalBudget" to totalBudget,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanUrl != null) {
                    jobPayload["actionUrl"] = cleanUrl
                }
                if (cleanSteps.isNotEmpty()) {
                    jobPayload["proofSteps"] = cleanSteps
                }
                if (cleanSampleImg != null) {
                    jobPayload["sampleImageBase64"] = cleanSampleImg
                }
                tx.set(jobRef, jobPayload)

                tx.update(
                    userRef,
                    mapOf(
                        "balance" to (currentBalance - totalBudget),
                        "lastJobPostId" to jobId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "WITHDRAW",
                        "amount" to totalBudget,
                        "title" to "My Jobs Post • $cleanTitle".take(120),
                        "description" to "$totalSpots x ৳$rewardPerSpot (Admin review pending)".take(300),
                        "method" to "JOB_POST",
                        "referenceId" to jobId,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(jobId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitMicroJobWork(
        user: UserProfile,
        job: MicroJob,
        workProof: String,
        proofImagesBase64: List<String>
    ): Result<Unit> {
        val submissionId = "${user.userId}_${job.id}"
        val path = "micro_job_submissions/$submissionId"
        return try {
            val uid = requireUserId()
            check(uid == user.userId) { "User mismatch" }
            val cleanImages = proofImagesBase64
                .map { it.trim() }
                .filter { it.length >= 20 }
                .map { it.take(155_000) }
                .take(3)
            require(cleanImages.isNotEmpty()) { "প্রুফ হিসেবে স্ক্রিনশট দিন" }
            val rawProof = workProof.trim().ifBlank {
                "${cleanImages.size} screenshot proof(s) attached"
            }.take(800)
            val cleanProof = if (rawProof.length < 2) "$rawProof proof" else rawProof
            require(job.status == "ACTIVE" && job.remainingSpots > 0L) { "এই জবটিতে আর খালি স্পট নেই" }
            if (job.creatorRole != "ADMIN" && job.creatorUid == uid) {
                throw IllegalArgumentException("নিজের পোস্ট করা জবে কাজ জমা দেওয়া যাবে না")
            }

            val subRef = db.collection("micro_job_submissions").document(submissionId)
            val alreadyExists = try {
                subRef.get().await().exists()
            } catch (e: CancellationException) {
                throw e
            } catch (e: com.google.firebase.firestore.FirebaseFirestoreException) {
                if (e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    false
                } else {
                    throw e
                }
            }
            if (alreadyExists) {
                throw IllegalStateException("আপনি ইতিমধ্যেই এই কাজটি জমা দিয়েছেন")
            }

            val batch = db.batch()
            val subPayload = mutableMapOf<String, Any>(
                "jobId" to job.id,
                "jobTitle" to job.title.trim().take(120),
                "jobCreatorUid" to job.creatorUid,
                "jobCreatorRole" to (if (job.creatorRole == "ADMIN") "ADMIN" else "USER"),
                "category" to job.parsedCategory.name,
                "workerUid" to uid,
                "workerName" to user.name.ifBlank { "Member" }.take(80),
                "workProof" to cleanProof,
                "proofImageBase64" to cleanImages.first(),
                "proofImagesBase64" to cleanImages,
                "rewardAmount" to job.rewardPerSpot,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(subRef, subPayload)

            val txRef = db.collection("transactions").document("mjob_$submissionId")
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "EARNING",
                    "amount" to job.rewardPerSpot,
                    "title" to "My Jobs: ${job.title}".take(120),
                    "description" to "Submitted proof: $cleanProof".take(300),
                    "method" to "MICRO_JOB",
                    "referenceId" to submissionId,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveMicroJob(job: MicroJob, isNew: Boolean): Result<Unit> {
        val id = if (isNew) newDocId("mjob") else job.id
        val path = "micro_jobs/$id"
        return try {
            val adminUid = requireUserId()
            val cleanTitle = job.title.trim().take(120)
            val cleanDesc = job.description.trim().take(800)
            val cleanUrl = job.actionUrl?.trim()?.takeIf {
                it.length >= 8 && (it.startsWith("https://") || it.startsWith("http://"))
            }?.take(500)
            val cleanSteps = job.proofSteps.map { it.trim().take(140) }.filter { it.isNotEmpty() }.take(3)
            val cleanSampleImg = job.sampleImageBase64?.trim()?.takeIf { it.length >= 20 }?.take(155_000)
            require(cleanTitle.length >= 2 && cleanDesc.length >= 4) { "Title and instructions required" }
            val reward = job.rewardPerSpot.coerceIn(1L, 10_000L)
            val spots = job.totalSpots.coerceIn(1L, 100_000L)
            val completed = job.completedSpots.coerceIn(0L, spots)
            val totalBudget = reward * spots

            val payload = mutableMapOf<String, Any>(
                "creatorUid" to (if (isNew) adminUid else job.creatorUid.ifBlank { adminUid }),
                "creatorName" to (if (isNew) "Admin" else job.creatorName.ifBlank { "Admin" }).take(80),
                "creatorRole" to (if (isNew) "ADMIN" else job.creatorRole.ifBlank { "ADMIN" }),
                "category" to job.parsedCategory.name,
                "title" to cleanTitle,
                "description" to cleanDesc,
                "rewardPerSpot" to reward,
                "totalSpots" to spots,
                "completedSpots" to completed,
                "totalBudget" to totalBudget,
                "status" to job.parsedStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanUrl != null) {
                payload["actionUrl"] = cleanUrl
            }
            if (cleanSteps.isNotEmpty()) {
                payload["proofSteps"] = cleanSteps
            }
            if (cleanSampleImg != null) {
                payload["sampleImageBase64"] = cleanSampleImg
            }

            val ref = db.collection("micro_jobs").document(id)
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                val updatePayload = payload.toMutableMap()
                if (cleanUrl == null) {
                    updatePayload["actionUrl"] = FieldValue.delete()
                }
                if (cleanSteps.isEmpty()) {
                    updatePayload["proofSteps"] = FieldValue.delete()
                }
                if (cleanSampleImg == null) {
                    updatePayload["sampleImageBase64"] = FieldValue.delete()
                }
                ref.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteMicroJob(jobId: String): Result<Unit> {
        val path = "micro_jobs/$jobId"
        return try {
            requireUserId()
            db.collection("micro_jobs").document(jobId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSeedStarterMicroJobs(): Result<Unit> {
        return try {
            val adminUid = requireUserId()
            val existing = db.collection("micro_jobs").get().await().documents.map { it.id }.toSet()
            val batch = db.batch()
            var added = 0
            DefaultCatalog.defaultMicroJobs.forEach { job ->
                if (job.id !in existing) {
                    added++
                    val payload = mutableMapOf<String, Any>(
                        "creatorUid" to adminUid,
                        "creatorName" to "Admin",
                        "creatorRole" to "ADMIN",
                        "category" to job.category,
                        "title" to job.title,
                        "description" to job.description,
                        "rewardPerSpot" to job.rewardPerSpot,
                        "totalSpots" to job.totalSpots,
                        "completedSpots" to 0L,
                        "totalBudget" to job.totalBudget,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (!job.actionUrl.isNullOrBlank()) {
                        payload["actionUrl"] = job.actionUrl
                    }
                    if (job.proofSteps.isNotEmpty()) {
                        payload["proofSteps"] = job.proofSteps
                    }
                    batch.set(db.collection("micro_jobs").document(job.id), payload)
                }
            }
            if (added > 0) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "micro_jobs")
            Result.failure(e)
        }
    }

    suspend fun adminReviewMicroJobCampaign(
        job: MicroJob,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val path = "micro_jobs/${job.id}"
        return try {
            requireUserId()
            val cleanNote = adminNote.trim().take(300)
            val jobRef = db.collection("micro_jobs").document(job.id)
            val creatorRef = db.collection("users").document(job.creatorUid)
            val refundTxRef = db.collection("transactions").document(newDocId("tx_jref"))

            db.runTransaction { tx ->
                val jobSnap = tx.get(jobRef)
                require(jobSnap.exists()) { "Job not found" }
                require(jobSnap.getString("status") == "PENDING") { "Job already reviewed" }

                val updates = mutableMapOf<String, Any>(
                    "status" to if (approve) "ACTIVE" else "REJECTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote.isNotEmpty()) {
                    updates["adminNote"] = cleanNote
                }
                tx.update(jobRef, updates)

                if (!approve && job.creatorRole == "USER") {
                    val creatorSnap = tx.get(creatorRef)
                    if (creatorSnap.exists()) {
                        val curBal = creatorSnap.getLong("balance") ?: 0L
                        tx.update(
                            creatorRef,
                            mapOf(
                                "balance" to (curBal + job.totalBudget),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            refundTxRef,
                            mapOf(
                                "userId" to job.creatorUid,
                                "type" to "EARNING",
                                "amount" to job.totalBudget,
                                "title" to "My Jobs Refund • ${job.title}".take(120),
                                "description" to cleanNote.ifBlank { "Rejected job budget refunded" }.take(300),
                                "method" to "JOB_REFUND",
                                "referenceId" to job.id,
                                "status" to "COMPLETED",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewMicroJobSubmission(
        submission: MicroJobSubmission,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val path = "micro_job_submissions/${submission.id}"
        return try {
            requireUserId()
            val cleanNote = adminNote.trim().take(300)
            val subRef = db.collection("micro_job_submissions").document(submission.id)
            val workerRef = db.collection("users").document(submission.workerUid)
            val jobRef = db.collection("micro_jobs").document(submission.jobId)
            val matchingTxs = db.collection("transactions")
                .whereEqualTo("referenceId", submission.id)
                .whereEqualTo("method", "MICRO_JOB")
                .get()
                .await()

            db.runTransaction { tx ->
                val subSnap = tx.get(subRef)
                val workerSnap = tx.get(workerRef)
                val jobSnap = tx.get(jobRef)
                require(subSnap.exists() && workerSnap.exists()) { "Submission or worker not found" }
                require(subSnap.getString("status") == "PENDING") { "Submission already reviewed" }

                val newStatus = if (approve) "APPROVED" else "REJECTED"
                val subUpdates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote.isNotEmpty()) {
                    subUpdates["adminNote"] = cleanNote
                }
                tx.update(subRef, subUpdates)

                if (approve) {
                    val curBalance = workerSnap.getLong("balance") ?: 0L
                    val curIncome = workerSnap.getLong("totalIncome") ?: 0L
                    tx.update(
                        workerRef,
                        mapOf(
                            "balance" to (curBalance + submission.rewardAmount),
                            "totalIncome" to (curIncome + submission.rewardAmount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (jobSnap.exists()) {
                        val totalSpots = jobSnap.getLong("totalSpots") ?: 1L
                        val completed = (jobSnap.getLong("completedSpots") ?: 0L) + 1L
                        val cappedCompleted = completed.coerceAtMost(totalSpots)
                        val jobStatus = if (cappedCompleted >= totalSpots) "COMPLETED" else (jobSnap.getString("status") ?: "ACTIVE")
                        tx.update(
                            jobRef,
                            mapOf(
                                "completedSpots" to cappedCompleted,
                                "status" to jobStatus,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                matchingTxs.documents.forEach { txDoc ->
                    tx.update(
                        txDoc.reference,
                        mapOf(
                            "status" to newStatus,
                            "description" to if (approve) {
                                "Verified My Jobs reward credited"
                            } else {
                                "Rejected: ${cleanNote.ifBlank { "Proof incomplete" }}".take(300)
                            },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun creatorReviewMicroJobSubmission(
        submission: MicroJobSubmission,
        approve: Boolean,
        creatorNote: String = ""
    ): Result<Unit> {
        val path = "micro_job_submissions/${submission.id}"
        return try {
            val creatorUid = requireUserId()
            val cleanNote = creatorNote.trim().take(300)
            val subRef = db.collection("micro_job_submissions").document(submission.id)
            val jobRef = db.collection("micro_jobs").document(submission.jobId)
            val workerRef = db.collection("users").document(submission.workerUid)
            val mjobTxRef = db.collection("transactions").document("mjob_${submission.id}")

            db.runTransaction { tx ->
                val subSnap = tx.get(subRef)
                val jobSnap = tx.get(jobRef)
                val mjobTxSnap = tx.get(mjobTxRef)

                require(subSnap.exists() && jobSnap.exists()) { "Submission or job not found" }
                require(subSnap.getString("status") == "PENDING") { "এই কাজটি ইতিমধ্যেই যাচাই করা হয়েছে" }
                require(jobSnap.getString("creatorUid") == creatorUid && jobSnap.getString("creatorRole") == "USER") {
                    "শুধুমাত্র এই জবটির পোস্টদাতা অনুমোদন দিতে পারবেন"
                }

                val newStatus = if (approve) "APPROVED" else "REJECTED"
                val subUpdates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote.isNotEmpty()) {
                    subUpdates["adminNote"] = cleanNote
                }
                tx.update(subRef, subUpdates)

                if (approve) {
                    val totalSpots = jobSnap.getLong("totalSpots") ?: 1L
                    val prevCompleted = jobSnap.getLong("completedSpots") ?: 0L
                    require(jobSnap.getString("status") == "ACTIVE" && prevCompleted < totalSpots) {
                        "এই জবের সব স্পট পূরণ হয়ে গেছে"
                    }
                    val nextCompleted = prevCompleted + 1L
                    val nextJobStatus = if (nextCompleted >= totalSpots) "COMPLETED" else "ACTIVE"
                    tx.update(
                        jobRef,
                        mapOf(
                            "completedSpots" to nextCompleted,
                            "status" to nextJobStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )

                    val reward = subSnap.getLong("rewardAmount") ?: submission.rewardAmount
                    tx.update(
                        workerRef,
                        mapOf(
                            "balance" to FieldValue.increment(reward),
                            "totalIncome" to FieldValue.increment(reward),
                            "lastJobEarnId" to submission.id,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (mjobTxSnap.exists() && mjobTxSnap.getString("status") == "PENDING") {
                    tx.update(
                        mjobTxRef,
                        mapOf(
                            "status" to newStatus,
                            "description" to if (approve) {
                                "Approved by job creator • reward credited"
                            } else {
                                "Rejected by job creator: ${cleanNote.ifBlank { "Proof incomplete" }}".take(300)
                            },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeScratchPlays(limitCount: Int = 50): Flow<List<ScratchPlay>> =
        db.collection("scratch_plays")
            .snapshots()
            .map { snap ->
                snap.toObjects(ScratchPlay::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    .take(limitCount)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, "scratch_plays")
                emit(emptyList())
            }
            .flowOn(Dispatchers.Default)

    suspend fun buyScratchCards(qty: Int): Result<Unit> {
        val safeQty = qty.coerceIn(1, 50)
        val cost = safeQty * 10L
        val path = "transactions/scbuy"
        return try {
            val uid = requireUserId()
            val txId = "scbuy_${System.currentTimeMillis()}_${(1000..9999).random()}"
            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("transactions").document(txId)
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                require(userSnap.exists()) { "User profile not found" }
                val curBal = userSnap.getLong("balance") ?: 0L
                val prevCards = userSnap.getLong("scratchCredits") ?: 0L
                require(curBal >= cost) { "পর্যাপ্ত ব্যালেন্স নেই! আগে ডিপোজিট করুন।" }
                tx.update(
                    userRef,
                    mapOf(
                        "balance" to (curBal - cost),
                        "scratchCredits" to (prevCards + safeQty),
                        "lastScratchBuyId" to txId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "WITHDRAW",
                        "amount" to cost,
                        "amountPoisha" to 0L,
                        "title" to "স্ক্র্যাচ কার্ড ক্রয় (${safeQty}টি)",
                        "description" to "প্রতি কার্ড ৳10",
                        "method" to "SCRATCH_BUY",
                        "referenceId" to uid,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimScratchCardPrize(userName: String, rawPrizeAmount: Long): Result<Long> {
        val validPrizes = setOf(1L, 2L, 5L, 8L, 10L, 15L, 20L, 25L, 50L)
        val prize = if (rawPrizeAmount in validPrizes) rawPrizeAmount else 5L
        val path = "scratch_plays"
        return try {
            val uid = requireUserId()
            val playId = "scplay_${System.currentTimeMillis()}_${(1000..9999).random()}"
            val cleanName = userName.trim().ifBlank { "User" }.take(80)
            val userRef = db.collection("users").document(uid)
            val playRef = db.collection("scratch_plays").document(playId)
            val txRef = db.collection("transactions").document("scwin_$playId")
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                require(userSnap.exists()) { "User profile not found" }
                val prevCards = userSnap.getLong("scratchCredits") ?: 0L
                val prevBal = userSnap.getLong("balance") ?: 0L
                val prevInc = userSnap.getLong("totalIncome") ?: 0L
                val prevDone = userSnap.getLong("totalScratchDone") ?: 0L
                require(prevCards >= 1L) { "কোনো অব্যবহৃত স্ক্র্যাচ কার্ড নেই!" }
                tx.set(
                    playRef,
                    mapOf(
                        "userId" to uid,
                        "userName" to cleanName,
                        "prizeAmount" to prize,
                        "cardCost" to 10L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "balance" to (prevBal + prize),
                        "totalIncome" to (prevInc + prize),
                        "scratchCredits" to (prevCards - 1L),
                        "totalScratchDone" to (prevDone + 1L),
                        "lastScratchPlayId" to playId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "EARNING",
                        "amount" to prize,
                        "amountPoisha" to 0L,
                        "title" to "স্ক্র্যাচ কার্ড উইন (+৳$prize)",
                        "description" to "গিফট স্ক্র্যাচ কার্ড থেকে সরাসরি আয়",
                        "method" to "SCRATCH_WIN",
                        "referenceId" to playId,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(prize)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}

