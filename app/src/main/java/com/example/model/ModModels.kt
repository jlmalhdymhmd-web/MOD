package com.example.model

import android.graphics.Bitmap
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val bio: String = "",
    val phone: String = "",
    val countryCode: String = "+249",
    val email: String = "",
    val backupEmail: String = "",
    val avatarKey: String = "emerald_diamond",
    val twoFactorEnabled: Boolean = false,
    val twoFactorPin: String = "",
    val pinSalt: String = "",
    val pinHash: String = "",
    val privacyLastSeen: String = "EVERYONE",
    val privacyOnline: String = "EVERYONE",
    val privacyAvatar: String = "EVERYONE",
    val privacyCalls: String = "EVERYONE",
    val privacyStories: String = "EVERYONE",
    val blockedUserIds: List<String> = emptyList(),
    val mutedChatIds: List<String> = emptyList(),
    val banned: Boolean = false,
    val profileViews: Long = 0L,
    val walletBalance: Long = 0L,
    val lastClaimedTxId: String = "",
    @get:PropertyName("isPremium")
    @PropertyName("isPremium")
    val isPremium: Boolean = false,
    val verifiedBadge: Boolean = false,
    val premiumPlan: String = "NONE",
    val premiumExpiresAtMillis: Long = 0L,
    val selectedThemeKey: String = "EMERALD_CLASSIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectoryUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val phoneHash: String = "",
    val avatarKey: String = "emerald_diamond",
    val avatarBase64: String? = null,
    val online: Boolean = true,
    val showLastSeen: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val discoverable: Boolean = true,
    val banned: Boolean = false,
    @get:PropertyName("isPremium")
    @PropertyName("isPremium")
    val isPremium: Boolean = false,
    val verifiedBadge: Boolean = false,
    val profileViews: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectChat(
    @DocumentId val id: String = "",
    val userId: String = "",
    val participantIds: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val pinnedMessageId: String? = null,
    val pinnedMessageText: String? = null,
    val typingUserId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    val messageType: String = "TEXT",
    val mediaData: String? = null,
    val mediaName: String? = null,
    val durationSec: Long = 0L,
    val locationLat: Double? = null,
    val locationLng: Double? = null,
    val replyToId: String? = null,
    val replyToText: String? = null,
    val forwardedFrom: String? = null,
    val reactions: Map<String, Long> = emptyMap(),
    val readBy: List<String> = emptyList(),
    val edited: Boolean = false,
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupRoom(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val inviteCode: String = "",
    val visibility: String = "PUBLIC",
    val memberIds: List<String> = emptyList(),
    val adminIds: List<String> = emptyList(),
    val bannedIds: List<String> = emptyList(),
    val memberCount: Long = 1L,
    val messageCount: Long = 0L,
    val viewCount: Long = 0L,
    val pinnedMessageText: String? = null,
    val allowMembersSend: Boolean = true,
    val allowMembersMedia: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupMessage(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val groupVisibility: String = "PUBLIC",
    val memberIds: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "TEXT",
    val mediaData: String? = null,
    val mediaName: String? = null,
    val durationSec: Long = 0L,
    val replyToId: String? = null,
    val replyToText: String? = null,
    val reactions: Map<String, Long> = emptyMap(),
    val edited: Boolean = false,
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BroadcastChannel(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val inviteCode: String = "",
    val visibility: String = "PUBLIC",
    val adminIds: List<String> = emptyList(),
    val subscriberIds: List<String> = emptyList(),
    val subscriberCount: Long = 1L,
    val postCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChannelPost(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val channelVisibility: String = "PUBLIC",
    val subscriberIds: List<String> = emptyList(),
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val mediaData: String? = null,
    val mediaName: String? = null,
    val mediaType: String = "TEXT",
    val viewCount: Long = 1L,
    val commentCount: Long = 0L,
    val reactions: Map<String, Long> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChannelComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val channelId: String = "",
    val channelVisibility: String = "PUBLIC",
    val subscriberIds: List<String> = emptyList(),
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SmartBot(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val username: String = "",
    val displayName: String = "",
    val description: String = "",
    val botType: String = "AI",
    val webhookUrl: String = "",
    val apiToken: String = "",
    val autoReplyKeyword: String = "",
    val autoReplyResponse: String = "",
    val active: Boolean = true,
    val discoverable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val caption: String = "",
    val mediaData: String? = null,
    val mediaType: String = "TEXT",
    val musicTitle: String = "",
    val bgColorHex: String = "#059669",
    val privacy: String = "EVERYONE",
    val viewerIds: List<String> = emptyList(),
    val viewerNames: Map<String, String> = emptyMap(),
    val viewCount: Long = 0L,
    val expiresAtMillis: Long = System.currentTimeMillis() + 86_400_000L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val participantIds: List<String> = emptyList(),
    val callType: String = "VOICE",
    val status: String = "ENDED",
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetId: String = "",
    val targetType: String = "USER",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppGlobalConfig(
    @DocumentId val id: String = "",
    val publicConfig: Boolean = true,
    val maintenanceMode: Boolean = false,
    val registrationOpen: Boolean = true,
    val announcement: String = "",
    val maxMessageLength: Long = 4000L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val fromName: String = "",
    val toName: String = "",
    val amount: Long = 0L,
    val txType: String = "TRANSFER",
    val note: String = "",
    val claimedByRecipient: Boolean = false,
    val participantIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TopUpRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val amount: Long = 0L,
    val paymentMethod: String = "BANKAK",
    val referenceNumber: String = "",
    val receiptImageBase64: String? = null,
    val status: String = "PENDING",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminSecretConfig(
    @DocumentId val id: String = "",
    val salt: String = "",
    val passcodeHash: String = "",
    val ownerUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AiChatBubble(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val imageBitmap: Bitmap? = null,
    val isError: Boolean = false
)

data class AdminDashboardStats(
    val totalUsers: Int = 0,
    val totalGroups: Int = 0,
    val totalChannels: Int = 0,
    val totalBots: Int = 0,
    val activeChats: Int = 0,
    val platformRevenueCoins: Long = 0L,
    val openReports: Int = 0
)
