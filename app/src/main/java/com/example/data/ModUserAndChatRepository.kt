package com.example.data

import com.example.model.ChatMessage
import com.example.model.DirectChat
import com.example.model.DirectoryUser
import com.example.model.UserPrivate
import com.example.util.OperationType
import com.example.util.SecurityHashHelper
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

class ModUserAndChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)

    suspend fun isUidInAdmins(uid: String): Boolean {
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observeUserPrivate(uid: String): Flow<UserPrivate?> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDirectory(uid: String): Flow<List<DirectoryUser>> = flow {
        val path = "directory"
        emitAll(
            db.collection(path)
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectoryUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.online }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(
        username: String,
        displayName: String,
        firstName: String = "",
        lastName: String = "",
        bio: String,
        phone: String,
        countryCode: String,
        avatarKey: String,
        avatarBase64: String? = null,
        twoFactorEnabled: Boolean = false,
        twoFactorPin: String = "",
        backupEmail: String = "",
        privacyLastSeen: String = "EVERYONE",
        privacyOnline: String = "EVERYONE",
        privacyAvatar: String = "EVERYONE",
        privacyCalls: String = "EVERYONE",
        privacyStories: String = "EVERYONE"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val cleanFirst = firstName.trim().take(40)
            val cleanLast = lastName.trim().take(40)
            val cleanName = displayName.trim()
                .ifBlank { listOf(cleanFirst, cleanLast).filter { it.isNotBlank() }.joinToString(" ") }
                .take(60)
            val rawUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_").take(30)
            val cleanUsername = if (rawUsername.length >= 3) rawUsername else "mood_${currentUid.take(6).lowercase()}"
            require(cleanName.isNotEmpty()) { "Display name is required" }

            val userRef = db.collection("users").document(currentUid)
            val dirRef = db.collection("directory").document(currentUid)
            val existingUser = userRef.get().await()
            val existingDir = dirRef.get().await()

            val email = auth.currentUser?.email.orEmpty().take(120)
            val cleanBackupEmail = backupEmail.trim().take(120)
            val cleanPhone = phone.trim().take(30)
            val cleanDial = countryCode.trim().take(10).ifBlank { "+249" }
            val phoneHash = SecurityHashHelper.hashPhone(cleanDial, cleanPhone)

            val cleanPin = twoFactorPin.trim()
            val pinEnabled = twoFactorEnabled && cleanPin.length >= 4
            val pinSalt = if (pinEnabled) SecurityHashHelper.generateSaltHex(16) else ""
            val pinHash = if (pinEnabled) SecurityHashHelper.saltedSha256Hex(pinSalt, cleanPin) else ""

            if (existingUser.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "username" to cleanUsername,
                    "displayName" to cleanName,
                    "firstName" to cleanFirst,
                    "lastName" to cleanLast,
                    "bio" to bio.trim().take(250),
                    "phone" to cleanPhone,
                    "countryCode" to cleanDial,
                    "email" to email,
                    "backupEmail" to cleanBackupEmail,
                    "avatarKey" to avatarKey.take(64),
                    "twoFactorEnabled" to twoFactorEnabled,
                    "privacyLastSeen" to privacyLastSeen,
                    "privacyOnline" to privacyOnline,
                    "privacyAvatar" to privacyAvatar,
                    "privacyCalls" to privacyCalls,
                    "privacyStories" to privacyStories,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPin.isNotEmpty()) {
                    updates["pinSalt"] = pinSalt
                    updates["pinHash"] = pinHash
                    updates["twoFactorPin"] = ""
                } else if (!twoFactorEnabled) {
                    updates["pinSalt"] = ""
                    updates["pinHash"] = ""
                    updates["twoFactorPin"] = ""
                }
                userRef.update(updates).await()
            } else {
                val createPrivate = mapOf(
                    "userId" to currentUid,
                    "username" to cleanUsername,
                    "displayName" to cleanName,
                    "firstName" to cleanFirst,
                    "lastName" to cleanLast,
                    "bio" to bio.trim().take(250),
                    "phone" to cleanPhone,
                    "countryCode" to cleanDial,
                    "email" to email,
                    "backupEmail" to cleanBackupEmail,
                    "avatarKey" to avatarKey.take(64),
                    "twoFactorEnabled" to twoFactorEnabled,
                    "twoFactorPin" to "",
                    "pinSalt" to pinSalt,
                    "pinHash" to pinHash,
                    "privacyLastSeen" to privacyLastSeen,
                    "privacyOnline" to privacyOnline,
                    "privacyAvatar" to privacyAvatar,
                    "privacyCalls" to privacyCalls,
                    "privacyStories" to privacyStories,
                    "blockedUserIds" to emptyList<String>(),
                    "mutedChatIds" to emptyList<String>(),
                    "banned" to false,
                    "profileViews" to 0L,
                    "walletBalance" to 0L,
                    "isPremium" to false,
                    "verifiedBadge" to false,
                    "premiumPlan" to "NONE",
                    "premiumExpiresAtMillis" to 0L,
                    "selectedThemeKey" to "EMERALD_CLASSIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(createPrivate).await()
            }

            if (existingDir.exists()) {
                val updateDir = mutableMapOf<String, Any>(
                    "username" to cleanUsername,
                    "displayName" to cleanName,
                    "bio" to bio.trim().take(250),
                    "phoneHash" to phoneHash,
                    "avatarKey" to avatarKey.take(64),
                    "online" to true,
                    "showLastSeen" to (privacyLastSeen != "NOBODY"),
                    "showOnlineStatus" to (privacyOnline != "NOBODY"),
                    "discoverable" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (avatarBase64 != null) {
                    updateDir["avatarBase64"] = avatarBase64.take(195_000)
                }
                dirRef.update(updateDir).await()
            } else {
                val createDir = mapOf(
                    "userId" to currentUid,
                    "username" to cleanUsername,
                    "displayName" to cleanName,
                    "bio" to bio.trim().take(250),
                    "phoneHash" to phoneHash,
                    "avatarKey" to avatarKey.take(64),
                    "avatarBase64" to avatarBase64?.take(195_000),
                    "online" to true,
                    "showLastSeen" to (privacyLastSeen != "NOBODY"),
                    "showOnlineStatus" to (privacyOnline != "NOBODY"),
                    "discoverable" to true,
                    "banned" to false,
                    "isPremium" to false,
                    "verifiedBadge" to false,
                    "profileViews" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                dirRef.set(createDir).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePhoneNumber(countryCode: String, phone: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val cleanDial = countryCode.trim().take(10)
            val cleanPhone = phone.trim().take(30)
            val phoneHash = SecurityHashHelper.hashPhone(cleanDial, cleanPhone)
            db.collection("users").document(currentUid).update(
                mapOf(
                    "countryCode" to cleanDial,
                    "phone" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("directory").document(currentUid).update(
                mapOf(
                    "phoneHash" to phoneHash,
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

    suspend fun updateSelectedTheme(themeKey: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            db.collection("users").document(currentUid).update(
                mapOf(
                    "selectedThemeKey" to themeKey,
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

    suspend fun updateTwoFactorPin(enabled: Boolean, pin: String, backupEmail: String? = null): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val cleanPin = pin.trim()
            val active = enabled && cleanPin.length >= 4
            val salt = if (active) SecurityHashHelper.generateSaltHex(16) else ""
            val hash = if (active) SecurityHashHelper.saltedSha256Hex(salt, cleanPin) else ""
            val updates = mutableMapOf<String, Any>(
                "twoFactorEnabled" to active,
                "twoFactorPin" to "",
                "pinSalt" to salt,
                "pinHash" to hash,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (backupEmail != null) {
                updates["backupEmail"] = backupEmail.trim().take(120)
            }
            db.collection("users").document(currentUid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBackupEmail(backupEmail: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            db.collection("users").document(currentUid).update(
                mapOf(
                    "backupEmail" to backupEmail.trim().take(120),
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

    suspend fun toggleBlockUser(targetUserId: String, currentlyBlocked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val op = if (currentlyBlocked) FieldValue.arrayRemove(targetUserId) else FieldValue.arrayUnion(targetUserId)
            db.collection("users").document(currentUid).update(
                mapOf(
                    "blockedUserIds" to op,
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

    suspend fun toggleMuteChat(chatOrRoomId: String, currentlyMuted: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val currentUid = requireUserId()
            val op = if (currentlyMuted) FieldValue.arrayRemove(chatOrRoomId) else FieldValue.arrayUnion(chatOrRoomId)
            db.collection("users").document(currentUid).update(
                mapOf(
                    "mutedChatIds" to op,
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

    suspend fun incrementProfileView(targetUid: String): Result<Unit> {
        val path = "directory/$targetUid"
        return try {
            val currentUid = requireUserId()
            if (currentUid == targetUid) return Result.success(Unit)
            db.collection("directory").document(targetUid).update(
                mapOf(
                    "profileViews" to FieldValue.increment(1L),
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

    fun observeChats(uid: String): Flow<List<DirectChat>> = flow {
        val path = "chats"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createOrOpenDirectChat(
        myName: String,
        peerUid: String,
        peerName: String
    ): Result<String> {
        var path = "chats"
        return try {
            val uid = requireUserId()
            val chatId = if (uid == peerUid) {
                sanitizeId("saved_$uid")
            } else {
                sanitizeId(listOf(uid, peerUid).sorted().joinToString("_"))
            }
            path = "chats/$chatId"
            val docRef = db.collection("chats").document(chatId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val participants = if (uid == peerUid) listOf(uid) else listOf(uid, peerUid)
                val names = if (uid == peerUid) mapOf(uid to myName) else mapOf(uid to myName, peerUid to peerName)
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "participantIds" to participants,
                        "participantNames" to names,
                        "lastMessage" to "",
                        "lastSenderId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeChatMessages(chatId: String, uid: String): Flow<List<ChatMessage>> = flow {
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendChatMessage(
        chat: DirectChat,
        senderName: String,
        text: String,
        messageType: String = "TEXT",
        mediaData: String? = null,
        mediaName: String? = null,
        durationSec: Long = 0L,
        locationLat: Double? = null,
        locationLng: Double? = null,
        replyToId: String? = null,
        replyToText: String? = null,
        forwardedFrom: String? = null
    ): Result<Unit> {
        val path = "chats/${chat.id}/messages"
        return try {
            val uid = requireUserId()
            val msgRef = db.collection("chats").document(chat.id).collection("messages").document()
            val payload = mapOf(
                "chatId" to chat.id,
                "senderId" to uid,
                "senderName" to senderName.take(60),
                "participantIds" to chat.participantIds,
                "text" to text.take(4000),
                "messageType" to messageType,
                "mediaData" to mediaData?.take(210_000),
                "mediaName" to mediaName?.take(120),
                "durationSec" to durationSec,
                "locationLat" to locationLat,
                "locationLng" to locationLng,
                "replyToId" to replyToId?.take(128),
                "replyToText" to replyToText?.take(300),
                "forwardedFrom" to forwardedFrom?.take(60),
                "reactions" to emptyMap<String, Long>(),
                "readBy" to listOf(uid),
                "edited" to false,
                "deleted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(payload).await()

            val preview = when (messageType) {
                "IMAGE" -> "📷 Photo"
                "AUDIO" -> "🎤 Voice (${durationSec}s)"
                "MUSIC" -> "🎵 ${mediaName ?: "Music"}"
                "VIDEO" -> "🎬 ${mediaName ?: "Video"}"
                "FILE" -> "📎 ${mediaName ?: "File"}"
                "LOCATION" -> "📍 Location"
                "STICKER" -> text
                else -> text
            }.take(500)

            db.collection("chats").document(chat.id).update(
                mapOf(
                    "lastMessage" to preview,
                    "lastSenderId" to uid,
                    "typingUserId" to "",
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

    suspend fun editChatMessage(chatId: String, messageId: String, newText: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to newText.take(4000),
                        "edited" to true,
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

    suspend fun softDeleteChatMessage(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to "",
                        "deleted" to true,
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

    suspend fun reactToChatMessage(
        chatId: String,
        message: ChatMessage,
        emoji: String
    ): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            requireUserId()
            val updated = message.reactions.toMutableMap()
            updated[emoji] = (updated[emoji] ?: 0L) + 1L
            db.collection("chats").document(chatId).collection("messages").document(message.id)
                .update(
                    mapOf(
                        "reactions" to updated,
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

    suspend fun markChatMessageRead(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId()
            db.collection("chats").document(chatId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "readBy" to FieldValue.arrayUnion(uid),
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

    suspend fun pinChatMessage(chatId: String, messageId: String, preview: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "pinnedMessageId" to messageId,
                    "pinnedMessageText" to preview.take(500),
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

    suspend fun setTypingIndicator(chatId: String, typing: Boolean): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            db.collection("chats").document(chatId).update(
                mapOf(
                    "typingUserId" to if (typing) uid else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }
}
