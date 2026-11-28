package com.example.data

import com.example.model.AppGlobalConfig
import com.example.model.BroadcastChannel
import com.example.model.CallRecord
import com.example.model.ChannelComment
import com.example.model.ChannelPost
import com.example.model.GroupMessage
import com.example.model.GroupRoom
import com.example.model.ModReport
import com.example.model.SmartBot
import com.example.model.StoryItem
import com.example.model.UserPrivate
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ModCommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun handleStreamError(error: Throwable, uid: String, path: String) {
        val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fe == null && error is CancellationException) throw error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(fe ?: error, OperationType.LIST, path)
        }
        throw error
    }

    // --- GROUPS ---
    fun observeGroups(uid: String): Flow<List<GroupRoom>> = flow {
        val publicFlow = db.collection("groups")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { it.toObjects(GroupRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val memberFlow = db.collection("groups")
            .whereArrayContains("memberIds", uid)
            .snapshots()
            .map { it.toObjects(GroupRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

        emitAll(
            combine(publicFlow, memberFlow) { pub, mem ->
                (pub + mem).distinctBy { it.id }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }.catch { handleStreamError(it, uid, "groups") }
        )
    }

    suspend fun createGroup(name: String, description: String, isPublic: Boolean): Result<String> {
        val path = "groups"
        return try {
            val uid = requireUserId()
            val ref = db.collection(path).document()
            val invite = "MOD-G-${UUID.randomUUID().toString().take(6).uppercase()}"
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "name" to name.trim().take(80),
                    "description" to description.trim().take(300),
                    "inviteCode" to invite,
                    "visibility" to if (isPublic) "PUBLIC" else "PRIVATE",
                    "memberIds" to listOf(uid),
                    "adminIds" to listOf(uid),
                    "bannedIds" to emptyList<String>(),
                    "memberCount" to 1L,
                    "messageCount" to 0L,
                    "viewCount" to 0L,
                    "allowMembersSend" to true,
                    "allowMembersMedia" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinGroup(group: GroupRoom): Result<Unit> {
        val path = "groups/${group.id}"
        return try {
            val uid = requireUserId()
            if (uid in group.memberIds) return Result.success(Unit)
            db.collection("groups").document(group.id).update(
                mapOf(
                    "memberIds" to FieldValue.arrayUnion(uid),
                    "memberCount" to FieldValue.increment(1L),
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

    fun observeGroupMessages(group: GroupRoom, uid: String): Flow<List<GroupMessage>> = flow {
        val path = "groups/${group.id}/messages"
        val query = if (group.visibility == "PUBLIC") {
            db.collection("groups").document(group.id).collection("messages")
                .whereEqualTo("groupVisibility", "PUBLIC")
        } else {
            db.collection("groups").document(group.id).collection("messages")
                .whereArrayContains("memberIds", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(GroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { handleStreamError(it, uid, path) }
        )
    }

    suspend fun sendGroupMessage(
        group: GroupRoom,
        senderName: String,
        text: String,
        messageType: String = "TEXT",
        mediaData: String? = null,
        mediaName: String? = null,
        durationSec: Long = 0L,
        replyToId: String? = null,
        replyToText: String? = null
    ): Result<Unit> {
        val path = "groups/${group.id}/messages"
        return try {
            val uid = requireUserId()
            val msgRef = db.collection("groups").document(group.id).collection("messages").document()
            val payload = mapOf(
                "groupId" to group.id,
                "groupVisibility" to group.visibility,
                "memberIds" to group.memberIds.take(500),
                "senderId" to uid,
                "senderName" to senderName.take(60),
                "text" to text.take(4000),
                "messageType" to messageType,
                "mediaData" to mediaData?.take(210_000),
                "mediaName" to mediaName?.take(120),
                "durationSec" to durationSec,
                "replyToId" to replyToId?.take(128),
                "replyToText" to replyToText?.take(300),
                "reactions" to emptyMap<String, Long>(),
                "edited" to false,
                "deleted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            msgRef.set(payload).await()
            db.collection("groups").document(group.id).update(
                mapOf(
                    "messageCount" to FieldValue.increment(1L),
                    "viewCount" to FieldValue.increment(1L),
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

    suspend fun updateGroupModeration(
        groupId: String,
        pinnedText: String? = null,
        allowMembersSend: Boolean? = null,
        allowMembersMedia: Boolean? = null,
        addAdminUid: String? = null,
        banUid: String? = null,
        unbanUid: String? = null,
        addMemberUid: String? = null
    ): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (pinnedText != null) updates["pinnedMessageText"] = pinnedText.take(500)
            if (allowMembersSend != null) updates["allowMembersSend"] = allowMembersSend
            if (allowMembersMedia != null) updates["allowMembersMedia"] = allowMembersMedia
            if (addAdminUid != null) updates["adminIds"] = FieldValue.arrayUnion(addAdminUid)
            if (banUid != null) {
                updates["bannedIds"] = FieldValue.arrayUnion(banUid)
                updates["memberIds"] = FieldValue.arrayRemove(banUid)
            }
            if (unbanUid != null) updates["bannedIds"] = FieldValue.arrayRemove(unbanUid)
            if (addMemberUid != null) {
                updates["memberIds"] = FieldValue.arrayUnion(addMemberUid)
                updates["memberCount"] = FieldValue.increment(1L)
            }
            db.collection("groups").document(groupId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CHANNELS ---
    fun observeChannels(uid: String): Flow<List<BroadcastChannel>> = flow {
        val pubFlow = db.collection("channels")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { it.toObjects(BroadcastChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val subFlow = db.collection("channels")
            .whereArrayContains("subscriberIds", uid)
            .snapshots()
            .map { it.toObjects(BroadcastChannel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        emitAll(
            combine(pubFlow, subFlow) { pub, sub ->
                (pub + sub).distinctBy { it.id }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }.catch { handleStreamError(it, uid, "channels") }
        )
    }

    suspend fun createChannel(name: String, description: String, isPublic: Boolean): Result<String> {
        val path = "channels"
        return try {
            val uid = requireUserId()
            val ref = db.collection(path).document()
            val invite = "MOD-C-${UUID.randomUUID().toString().take(6).uppercase()}"
            ref.set(
                mapOf(
                    "ownerId" to uid,
                    "name" to name.trim().take(80),
                    "description" to description.trim().take(300),
                    "inviteCode" to invite,
                    "visibility" to if (isPublic) "PUBLIC" else "PRIVATE",
                    "adminIds" to listOf(uid),
                    "subscriberIds" to listOf(uid),
                    "subscriberCount" to 1L,
                    "postCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSubscribeChannel(channel: BroadcastChannel): Result<Unit> {
        val path = "channels/${channel.id}"
        return try {
            val uid = requireUserId()
            val isSub = uid in channel.subscriberIds
            db.collection("channels").document(channel.id).update(
                mapOf(
                    "subscriberIds" to if (isSub) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid),
                    "subscriberCount" to FieldValue.increment(if (isSub) -1L else 1L),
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

    fun observeChannelPosts(channel: BroadcastChannel, uid: String): Flow<List<ChannelPost>> = flow {
        val path = "channels/${channel.id}/posts"
        val query = if (channel.visibility == "PUBLIC") {
            db.collection("channels").document(channel.id).collection("posts")
                .whereEqualTo("channelVisibility", "PUBLIC")
        } else {
            db.collection("channels").document(channel.id).collection("posts")
                .whereArrayContains("subscriberIds", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ChannelPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, uid, path) }
        )
    }

    suspend fun publishChannelPost(
        channel: BroadcastChannel,
        authorName: String,
        text: String,
        mediaType: String = "TEXT",
        mediaData: String? = null,
        mediaName: String? = null
    ): Result<Unit> {
        val path = "channels/${channel.id}/posts"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("channels").document(channel.id).collection("posts").document()
            val payload = mapOf(
                "channelId" to channel.id,
                "channelVisibility" to channel.visibility,
                "subscriberIds" to channel.subscriberIds.take(500),
                "authorId" to uid,
                "authorName" to authorName.take(60),
                "text" to text.take(4000),
                "mediaData" to mediaData?.take(210_000),
                "mediaName" to mediaName?.take(120),
                "mediaType" to mediaType,
                "viewCount" to 1L,
                "commentCount" to 0L,
                "reactions" to emptyMap<String, Long>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            postRef.set(payload).await()
            db.collection("channels").document(channel.id).update(
                mapOf(
                    "postCount" to FieldValue.increment(1L),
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

    suspend fun incrementPostView(channelId: String, postId: String): Result<Unit> {
        val path = "channels/$channelId/posts/$postId"
        return try {
            requireUserId()
            db.collection("channels").document(channelId).collection("posts").document(postId)
                .update(
                    mapOf(
                        "viewCount" to FieldValue.increment(1L),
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

    fun observePostComments(channel: BroadcastChannel, postId: String, uid: String): Flow<List<ChannelComment>> = flow {
        val path = "channels/${channel.id}/posts/$postId/comments"
        val query = if (channel.visibility == "PUBLIC") {
            db.collection("channels").document(channel.id).collection("posts").document(postId)
                .collection("comments").whereEqualTo("channelVisibility", "PUBLIC")
        } else {
            db.collection("channels").document(channel.id).collection("posts").document(postId)
                .collection("comments").whereArrayContains("subscriberIds", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ChannelComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { handleStreamError(it, uid, path) }
        )
    }

    suspend fun addPostComment(
        channel: BroadcastChannel,
        postId: String,
        authorName: String,
        text: String
    ): Result<Unit> {
        val path = "channels/${channel.id}/posts/$postId/comments"
        return try {
            val uid = requireUserId()
            val cRef = db.collection("channels").document(channel.id)
                .collection("posts").document(postId)
                .collection("comments").document()
            cRef.set(
                mapOf(
                    "postId" to postId,
                    "channelId" to channel.id,
                    "channelVisibility" to channel.visibility,
                    "subscriberIds" to channel.subscriberIds.take(500),
                    "authorId" to uid,
                    "authorName" to authorName.take(60),
                    "text" to text.trim().take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("channels").document(channel.id).collection("posts").document(postId)
                .update(
                    mapOf(
                        "commentCount" to FieldValue.increment(1L),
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

    // --- BOTS ---
    fun observeBots(uid: String): Flow<List<SmartBot>> = flow {
        val pubFlow = db.collection("bots").whereEqualTo("discoverable", true).snapshots()
            .map { it.toObjects(SmartBot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val mineFlow = db.collection("bots").whereEqualTo("ownerId", uid).snapshots()
            .map { it.toObjects(SmartBot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        emitAll(
            combine(pubFlow, mineFlow) { p, m ->
                (p + m).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }.catch { handleStreamError(it, uid, "bots") }
        )
    }

    suspend fun createBot(
        username: String,
        displayName: String,
        description: String,
        botType: String,
        webhookUrl: String,
        autoReplyKeyword: String,
        autoReplyResponse: String
    ): Result<Unit> {
        val path = "bots"
        return try {
            val uid = requireUserId()
            val cleanUser = username.trim().lowercase().replace(" ", "_").let {
                if (it.endsWith("_bot")) it else "${it}_bot"
            }.take(40)
            val token = "mod_bot_${UUID.randomUUID().toString().replace("-", "").take(24)}"
            db.collection(path).document().set(
                mapOf(
                    "ownerId" to uid,
                    "username" to cleanUser,
                    "displayName" to displayName.trim().take(60),
                    "description" to description.trim().take(300),
                    "botType" to botType,
                    "webhookUrl" to webhookUrl.trim().take(300),
                    "apiToken" to token,
                    "autoReplyKeyword" to autoReplyKeyword.trim().take(60),
                    "autoReplyResponse" to autoReplyResponse.trim().take(500),
                    "active" to true,
                    "discoverable" to true,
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

    suspend fun toggleBotActive(bot: SmartBot): Result<Unit> {
        val path = "bots/${bot.id}"
        return try {
            requireUserId()
            db.collection("bots").document(bot.id).update(
                mapOf(
                    "active" to !bot.active,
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

    // --- STORIES (24H) ---
    fun observeStories(uid: String): Flow<List<StoryItem>> = flow {
        val publicFlow = db.collection("stories")
            .whereIn("privacy", listOf("EVERYONE", "CONTACTS"))
            .snapshots()
            .map { it.toObjects(StoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val myFlow = db.collection("stories")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { it.toObjects(StoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        emitAll(
            combine(publicFlow, myFlow) { pub, mine ->
                val now = System.currentTimeMillis()
                (pub + mine).distinctBy { it.id }
                    .filter { it.expiresAtMillis > now }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }.catch { handleStreamError(it, uid, "stories") }
        )
    }

    suspend fun createStory(
        authorName: String,
        caption: String,
        mediaType: String,
        mediaData: String? = null,
        musicTitle: String = "",
        bgColorHex: String = "#059669",
        privacy: String = "EVERYONE"
    ): Result<Unit> {
        val path = "stories"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "authorName" to authorName.take(60),
                "caption" to caption.trim().take(400),
                "mediaData" to mediaData?.take(210_000),
                "mediaType" to mediaType,
                "musicTitle" to musicTitle.trim().take(100),
                "bgColorHex" to bgColorHex.take(16),
                "privacy" to privacy,
                "viewerIds" to emptyList<String>(),
                "viewerNames" to emptyMap<String, String>(),
                "viewCount" to 0L,
                "expiresAtMillis" to (System.currentTimeMillis() + 86_400_000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection(path).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markStoryViewed(story: StoryItem, viewerName: String): Result<Unit> {
        val path = "stories/${story.id}"
        return try {
            val uid = requireUserId()
            if (uid == story.userId || uid in story.viewerIds) return Result.success(Unit)
            val newNames = story.viewerNames.toMutableMap().apply { put(uid, viewerName) }
            db.collection("stories").document(story.id).update(
                mapOf(
                    "viewerIds" to FieldValue.arrayUnion(uid),
                    "viewerNames" to newNames,
                    "viewCount" to FieldValue.increment(1L),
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

    // --- CALLS ---
    fun observeCalls(uid: String): Flow<List<CallRecord>> = flow {
        val path = "calls"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { handleStreamError(it, uid, path) }
        )
    }

    suspend fun createCall(
        callerName: String,
        calleeId: String,
        calleeName: String,
        callType: String
    ): Result<String> {
        val path = "calls"
        return try {
            val uid = requireUserId()
            val ref = db.collection(path).document()
            ref.set(
                mapOf(
                    "callerId" to uid,
                    "callerName" to callerName.take(60),
                    "calleeId" to calleeId,
                    "calleeName" to calleeName.take(60),
                    "participantIds" to listOf(uid, calleeId),
                    "callType" to callType,
                    "status" to "ACTIVE",
                    "durationSeconds" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun endCall(callId: String, durationSeconds: Long): Result<Unit> {
        val path = "calls/$callId"
        return try {
            requireUserId()
            db.collection("calls").document(callId).update(
                mapOf(
                    "status" to "ENDED",
                    "durationSeconds" to durationSeconds.coerceAtLeast(0L),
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

    // --- REPORTS & ADMIN ---
    suspend fun submitReport(targetId: String, targetType: String, reason: String): Result<Unit> {
        val path = "reports"
        return try {
            val uid = requireUserId()
            db.collection(path).document().set(
                mapOf(
                    "reporterId" to uid,
                    "targetId" to targetId.take(128),
                    "targetType" to targetType,
                    "reason" to reason.trim().take(500),
                    "status" to "OPEN",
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

    fun observeAppConfig(): Flow<AppGlobalConfig?> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        emitAll(
            db.collection("app_config").whereEqualTo("publicConfig", true).snapshots()
                .map { snap ->
                    snap.toObjects(AppGlobalConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull()
                }
                .catch { handleStreamError(it, uid, "app_config") }
        )
    }

    fun observeAdminReports(uid: String): Flow<List<ModReport>> = flow {
        emitAll(
            db.collection("reports").snapshots()
                .map { it.toObjects(ModReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, uid, "reports") }
        )
    }

    fun observeAdminUsers(uid: String): Flow<List<UserPrivate>> = flow {
        emitAll(
            db.collection("users").snapshots()
                .map { it.toObjects(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, uid, "users") }
        )
    }

    suspend fun adminSetUserBanned(targetUid: String, banned: Boolean): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            db.collection("users").document(targetUid).update(
                mapOf("banned" to banned, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            db.collection("directory").document(targetUid).update(
                mapOf("banned" to banned, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(reportId: String, newStatus: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveAppConfig(
        maintenanceMode: Boolean,
        registrationOpen: Boolean,
        announcement: String,
        maxMessageLength: Long
    ): Result<Unit> {
        val path = "app_config/global"
        return try {
            requireUserId()
            db.collection("app_config").document("global").set(
                mapOf(
                    "publicConfig" to true,
                    "maintenanceMode" to maintenanceMode,
                    "registrationOpen" to registrationOpen,
                    "announcement" to announcement.trim().take(300),
                    "maxMessageLength" to maxMessageLength.coerceIn(100L, 10000L),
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
}
