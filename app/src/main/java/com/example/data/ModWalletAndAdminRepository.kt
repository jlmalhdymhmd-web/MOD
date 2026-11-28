package com.example.data

import com.example.model.AdminSecretConfig
import com.example.model.DirectChat
import com.example.model.DirectoryUser
import com.example.model.TopUpRequest
import com.example.model.UserPrivate
import com.example.model.WalletTransaction
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

class ModWalletAndAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun handleStreamError(error: Throwable, uid: String, path: String) {
        val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fe == null && error is CancellationException) throw error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(fe ?: error, OperationType.LIST, path)
        }
        throw error
    }

    // --- WALLET OBSERVATION ---
    fun observeWalletTransactions(uid: String): Flow<List<WalletTransaction>> = flow {
        val path = "wallet_transactions"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, uid, path) }
        )
    }

    fun observeMyTopUpRequests(uid: String): Flow<List<TopUpRequest>> = flow {
        val path = "topup_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TopUpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, uid, path) }
        )
    }

    // --- P2P TRANSFER & CLAIM ---
    suspend fun sendMoodCoins(
        sender: UserPrivate,
        recipient: DirectoryUser,
        amount: Long,
        note: String
    ): Result<Unit> {
        val path = "wallet_transactions"
        return try {
            val uid = requireUserId()
            require(uid == sender.userId) { "Unauthorized sender" }
            require(amount > 0L) { "Amount must be greater than zero" }
            require(sender.walletBalance >= amount) { "Insufficient MOOD Coins balance" }
            require(recipient.userId != uid) { "Cannot transfer to yourself" }

            val newBalance = sender.walletBalance - amount
            val userRef = db.collection("users").document(uid)
            val txRef = db.collection("wallet_transactions").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to newBalance,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "fromUid" to uid,
                    "toUid" to recipient.userId,
                    "fromName" to sender.displayName.take(60),
                    "toName" to recipient.displayName.take(60),
                    "amount" to amount,
                    "txType" to "TRANSFER",
                    "note" to note.trim().take(250),
                    "claimedByRecipient" to false,
                    "participantIds" to listOf(uid, recipient.userId),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimIncomingTransfer(userPrivate: UserPrivate, tx: WalletTransaction): Result<Unit> {
        val path = "wallet_transactions/${tx.id}"
        return try {
            val uid = requireUserId()
            if (tx.toUid != uid || tx.txType != "TRANSFER" || tx.claimedByRecipient) {
                return Result.success(Unit)
            }
            val txRef = db.collection("wallet_transactions").document(tx.id)
            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            batch.update(
                txRef,
                mapOf(
                    "claimedByRecipient" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to (userPrivate.walletBalance + tx.amount),
                    "lastClaimedTxId" to tx.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- TOP-UP REQUESTS ---
    suspend fun submitTopUpRequest(
        userPrivate: UserPrivate,
        amount: Long,
        paymentMethod: String,
        referenceNumber: String,
        receiptImageBase64: String?
    ): Result<Unit> {
        val path = "topup_requests"
        return try {
            val uid = requireUserId()
            require(amount in 10L..1_000_000L) { "Amount must be between 10 and 1,000,000 Coins" }
            val ref = db.collection(path).document()
            val payload = mapOf(
                "userId" to uid,
                "username" to userPrivate.username.take(30),
                "displayName" to userPrivate.displayName.take(60),
                "amount" to amount,
                "paymentMethod" to paymentMethod,
                "referenceNumber" to referenceNumber.trim().take(80),
                "receiptImageBase64" to receiptImageBase64?.take(215_000),
                "status" to "PENDING",
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- MOOD PREMIUM ---
    suspend fun subscribeToPremium(userPrivate: UserPrivate, plan: String): Result<Unit> {
        val path = "users/${userPrivate.userId}"
        return try {
            val uid = requireUserId()
            val (priceCoins, durationDays) = when (plan) {
                "MONTHLY" -> 500L to 30L
                "YEARLY" -> 4500L to 365L
                "VIP" -> 10000L to 3650L
                else -> throw IllegalArgumentException("Unknown plan: $plan")
            }
            require(userPrivate.walletBalance >= priceCoins) { "Insufficient MOOD Coins for $plan plan" }

            val newBalance = userPrivate.walletBalance - priceCoins
            val expiresAt = System.currentTimeMillis() + (durationDays * 86_400_000L)

            val userRef = db.collection("users").document(uid)
            val dirRef = db.collection("directory").document(uid)
            val txRef = db.collection("wallet_transactions").document()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "walletBalance" to newBalance,
                    "isPremium" to true,
                    "verifiedBadge" to true,
                    "premiumPlan" to plan,
                    "premiumExpiresAtMillis" to expiresAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                dirRef,
                mapOf(
                    "isPremium" to true,
                    "verifiedBadge" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "fromUid" to uid,
                    "toUid" to "PLATFORM_MOOD",
                    "fromName" to userPrivate.displayName.take(60),
                    "toName" to "MOOD Premium",
                    "amount" to priceCoins,
                    "txType" to "PREMIUM_SUBSCRIPTION",
                    "note" to plan,
                    "claimedByRecipient" to true,
                    "participantIds" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN SECRETS & SUPER-ADMIN OPERATIONS ---
    suspend fun fetchAdminSecret(): Result<AdminSecretConfig?> {
        val path = "admin_secrets/master"
        return try {
            requireUserId()
            val snap = db.collection("admin_secrets").document("master").get().await()
            val config = if (snap.exists()) snap.toObject(AdminSecretConfig::class.java) else null
            Result.success(config)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun saveAdminSecret(salt: String, passcodeHash: String): Result<Unit> {
        val path = "admin_secrets/master"
        return try {
            val uid = requireUserId()
            db.collection("admin_secrets").document("master").set(
                mapOf(
                    "salt" to salt,
                    "passcodeHash" to passcodeHash,
                    "ownerUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAllTopUpRequests(uid: String): Flow<List<TopUpRequest>> = flow {
        val path = "topup_requests"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(TopUpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, uid, path) }
        )
    }

    fun observeAllWalletTransactions(uid: String): Flow<List<WalletTransaction>> = flow {
        val path = "wallet_transactions"
        emitAll(
            db.collection(path).snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, uid, path) }
        )
    }

    fun observeAllChatsForAdmin(uid: String): Flow<List<DirectChat>> = flow {
        val path = "chats"
        emitAll(
            db.collection(path).snapshots()
                .map { it.toObjects(DirectChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, uid, path) }
        )
    }

    suspend fun adminApproveOrRejectTopUp(
        request: TopUpRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val path = "topup_requests/${request.id}"
        return try {
            requireUserId()
            val reqRef = db.collection("topup_requests").document(request.id)
            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to if (approve) "APPROVED" else "REJECTED",
                    "adminNote" to adminNote.trim().take(250),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                val userRef = db.collection("users").document(request.userId)
                val userSnap = userRef.get().await()
                val currentBal = userSnap.getLong("walletBalance") ?: 0L
                val txRef = db.collection("wallet_transactions").document()
                batch.update(
                    userRef,
                    mapOf(
                        "walletBalance" to (currentBal + request.amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    txRef,
                    mapOf(
                        "fromUid" to "PLATFORM_MOOD",
                        "toUid" to request.userId,
                        "fromName" to "MOOD Top-Up (${request.paymentMethod})",
                        "toName" to request.displayName.take(60),
                        "amount" to request.amount,
                        "txType" to "TOPUP",
                        "note" to request.referenceNumber.ifBlank { adminNote }.take(250),
                        "claimedByRecipient" to true,
                        "participantIds" to listOf(request.userId),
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

    suspend fun adminAdjustUserBalance(
        targetUser: UserPrivate,
        deltaAmount: Long,
        reason: String
    ): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            val adminUid = requireUserId()
            require(deltaAmount != 0L) { "Adjustment cannot be zero" }
            val newBal = (targetUser.walletBalance + deltaAmount).coerceAtLeast(0L)
            val absAmount = abs(newBal - targetUser.walletBalance).coerceAtLeast(1L)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUser.userId),
                mapOf(
                    "walletBalance" to newBal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val txRef = db.collection("wallet_transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "fromUid" to if (deltaAmount >= 0) adminUid else targetUser.userId,
                    "toUid" to if (deltaAmount >= 0) targetUser.userId else adminUid,
                    "fromName" to if (deltaAmount >= 0) "MOOD Admin" else targetUser.displayName.take(60),
                    "toName" to if (deltaAmount >= 0) targetUser.displayName.take(60) else "MOOD Admin",
                    "amount" to absAmount,
                    "txType" to "ADMIN_ADJUST",
                    "note" to reason.trim().ifBlank { if (deltaAmount >= 0) "Admin Credit" else "Admin Deduction" }.take(250),
                    "claimedByRecipient" to true,
                    "participantIds" to listOf(targetUser.userId),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetUserPremium(
        targetUid: String,
        grantPremium: Boolean,
        plan: String = "VIP"
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            val expiresAt = if (grantPremium) System.currentTimeMillis() + (365L * 86_400_000L) else 0L
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUid),
                mapOf(
                    "isPremium" to grantPremium,
                    "verifiedBadge" to grantPremium,
                    "premiumPlan" to if (grantPremium) plan else "NONE",
                    "premiumExpiresAtMillis" to expiresAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("directory").document(targetUid),
                mapOf(
                    "isPremium" to grantPremium,
                    "verifiedBadge" to grantPremium,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
