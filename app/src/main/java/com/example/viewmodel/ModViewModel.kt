package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ModCommunityRepository
import com.example.data.ModUserAndChatRepository
import com.example.data.ModWalletAndAdminRepository
import com.example.model.AppGlobalConfig
import com.example.model.BroadcastChannel
import com.example.model.CallRecord
import com.example.model.ChannelComment
import com.example.model.ChannelPost
import com.example.model.ChatMessage
import com.example.model.DirectChat
import com.example.model.DirectoryUser
import com.example.model.GroupMessage
import com.example.model.GroupRoom
import com.example.model.ModReport
import com.example.model.SmartBot
import com.example.model.StoryItem
import com.example.model.TopUpRequest
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.model.WalletTransaction
import com.example.util.ContactsDiscoveryHelper
import com.example.util.DeviceContactEntry
import com.example.util.DiscoveredFriend
import com.example.util.SecurityHashHelper
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ModViewModel"
private const val STOP_TIMEOUT_MS = 5000L
private const val ADMIN_EMAIL = "jlmalhdymhmd@gmail.com"

class ModViewModel(
    private val userChatRepo: ModUserAndChatRepository,
    private val communityRepo: ModCommunityRepository,
    private val walletAdminRepo: ModWalletAndAdminRepository,
    val currentUserId: String,
    val currentUserEmail: String
) : ViewModel() {

    private val isEmailAdmin: Boolean = currentUserEmail.equals(ADMIN_EMAIL, ignoreCase = true)

    private val _isAdminCapable = MutableStateFlow(isEmailAdmin)
    val isAdminCapable: StateFlow<Boolean> = _isAdminCapable.asStateFlow()

    private val _adminPasscodeUnlocked = MutableStateFlow(false)
    val adminPasscodeUnlocked: StateFlow<Boolean> = _adminPasscodeUnlocked.asStateFlow()

    private val _adminNeedInitialSetup = MutableStateFlow(false)
    val adminNeedInitialSetup: StateFlow<Boolean> = _adminNeedInitialSetup.asStateFlow()

    init {
        if (!isEmailAdmin) {
            viewModelScope.launch {
                _isAdminCapable.value = userChatRepo.isUidInAdmins(currentUserId)
            }
        }
    }

    private fun <T> Flow<T>.asUiStateFlow(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val userPrivateState: StateFlow<UiState<UserPrivate?>> =
        userChatRepo.observeUserPrivate(currentUserId).asUiStateFlow("profile")

    val directoryState: StateFlow<UiState<List<DirectoryUser>>> =
        userChatRepo.observeDirectory(currentUserId).asUiStateFlow("directory")

    val chatsState: StateFlow<UiState<List<DirectChat>>> =
        userChatRepo.observeChats(currentUserId).asUiStateFlow("chats")

    val groupsState: StateFlow<UiState<List<GroupRoom>>> =
        communityRepo.observeGroups(currentUserId).asUiStateFlow("groups")

    val channelsState: StateFlow<UiState<List<BroadcastChannel>>> =
        communityRepo.observeChannels(currentUserId).asUiStateFlow("channels")

    val botsState: StateFlow<UiState<List<SmartBot>>> =
        communityRepo.observeBots(currentUserId).asUiStateFlow("bots")

    val storiesState: StateFlow<UiState<List<StoryItem>>> =
        communityRepo.observeStories(currentUserId).asUiStateFlow("stories")

    val callsState: StateFlow<UiState<List<CallRecord>>> =
        communityRepo.observeCalls(currentUserId).asUiStateFlow("calls")

    val appConfigState: StateFlow<UiState<AppGlobalConfig?>> =
        communityRepo.observeAppConfig().asUiStateFlow("config")

    val walletTransactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        walletAdminRepo.observeWalletTransactions(currentUserId).asUiStateFlow("walletTransactions")

    val myTopUpRequestsState: StateFlow<UiState<List<TopUpRequest>>> =
        walletAdminRepo.observeMyTopUpRequests(currentUserId).asUiStateFlow("myTopUpRequests")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminReportsState: StateFlow<UiState<List<ModReport>>> = _isAdminCapable
        .flatMapLatest { allowed ->
            if (allowed) communityRepo.observeAdminReports(currentUserId) else flowOf(emptyList())
        }.asUiStateFlow("reports")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminUsersState: StateFlow<UiState<List<UserPrivate>>> = _isAdminCapable
        .flatMapLatest { allowed ->
            if (allowed) communityRepo.observeAdminUsers(currentUserId) else flowOf(emptyList())
        }.asUiStateFlow("adminUsers")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminTopUpsState: StateFlow<UiState<List<TopUpRequest>>> = _isAdminCapable
        .flatMapLatest { allowed ->
            if (allowed) walletAdminRepo.observeAllTopUpRequests(currentUserId) else flowOf(emptyList())
        }.asUiStateFlow("adminTopUps")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminAllTransactionsState: StateFlow<UiState<List<WalletTransaction>>> = _isAdminCapable
        .flatMapLatest { allowed ->
            if (allowed) walletAdminRepo.observeAllWalletTransactions(currentUserId) else flowOf(emptyList())
        }.asUiStateFlow("adminAllTransactions")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminAllChatsState: StateFlow<UiState<List<DirectChat>>> = _isAdminCapable
        .flatMapLatest { allowed ->
            if (allowed) walletAdminRepo.observeAllChatsForAdmin(currentUserId) else flowOf(emptyList())
        }.asUiStateFlow("adminAllChats")

    private val _selectedChatId = MutableStateFlow<String?>(null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChatMessages: StateFlow<UiState<List<ChatMessage>>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) flowOf(emptyList())
            else userChatRepo.observeChatMessages(chatId, currentUserId)
        }
        .asUiStateFlow("chatMessages")

    private val _selectedGroup = MutableStateFlow<GroupRoom?>(null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeGroupMessages: StateFlow<UiState<List<GroupMessage>>> = _selectedGroup
        .flatMapLatest { group ->
            if (group == null) flowOf(emptyList())
            else communityRepo.observeGroupMessages(group, currentUserId)
        }
        .asUiStateFlow("groupMessages")

    private val _selectedChannel = MutableStateFlow<BroadcastChannel?>(null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChannelPosts: StateFlow<UiState<List<ChannelPost>>> = _selectedChannel
        .flatMapLatest { channel ->
            if (channel == null) flowOf(emptyList())
            else communityRepo.observeChannelPosts(channel, currentUserId)
        }
        .asUiStateFlow("channelPosts")

    private val _selectedPostForComments = MutableStateFlow<Pair<BroadcastChannel, String>?>(null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val activePostComments: StateFlow<UiState<List<ChannelComment>>> = _selectedPostForComments
        .flatMapLatest { pair ->
            if (pair == null) flowOf(emptyList())
            else communityRepo.observePostComments(pair.first, pair.second, currentUserId)
        }
        .asUiStateFlow("postComments")

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _twoFactorUnlocked = MutableStateFlow(false)
    val twoFactorUnlocked: StateFlow<Boolean> = _twoFactorUnlocked.asStateFlow()

    private val _activeCall = MutableStateFlow<CallRecord?>(null)
    val activeCall: StateFlow<CallRecord?> = _activeCall.asStateFlow()

    private val _callSeconds = MutableStateFlow(0L)
    val callSeconds: StateFlow<Long> = _callSeconds.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _deviceContacts = MutableStateFlow<List<DeviceContactEntry>>(emptyList())
    private val _contactsSyncedOnce = MutableStateFlow(false)
    val contactsSyncedOnce: StateFlow<Boolean> = _contactsSyncedOnce.asStateFlow()

    private val _contactsSyncBusy = MutableStateFlow(false)
    val contactsSyncBusy: StateFlow<Boolean> = _contactsSyncBusy.asStateFlow()

    val discoveredContactsState: StateFlow<List<DiscoveredFriend>> =
        combine(_deviceContacts, directoryState) { deviceContacts, dirState ->
            val users = (dirState as? UiState.Success)?.data.orEmpty()
            ContactsDiscoveryHelper.matchDirectoryFriends(deviceContacts, users, currentUserId)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val claimedInFlight = mutableSetOf<String>()

    init {
        // Auto-claim incoming P2P wallet transfers atomically once per txId
        viewModelScope.launch {
            combine(userPrivateState, walletTransactionsState) { userState, txState ->
                val user = (userState as? UiState.Success)?.data
                val txs = (txState as? UiState.Success)?.data.orEmpty()
                user to txs
            }.collect { (user, txs) ->
                if (user != null) {
                    val unclaimed = txs.firstOrNull {
                        it.txType == "TRANSFER" &&
                            it.toUid == user.userId &&
                            !it.claimedByRecipient &&
                            it.id !in claimedInFlight
                    }
                    if (unclaimed != null) {
                        claimedInFlight.add(unclaimed.id)
                        walletAdminRepo.claimIncomingTransfer(user, unclaimed)
                            .onFailure { claimedInFlight.remove(unclaimed.id) }
                    }
                }
            }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun showFeedback(msg: String) {
        _feedback.value = msg
    }

    fun unlockTwoFactor() {
        _twoFactorUnlocked.value = true
    }

    fun cyclePlaybackSpeed(): Float {
        val next = when (_playbackSpeed.value) {
            1.0f -> 1.5f
            1.5f -> 2.0f
            else -> 1.0f
        }
        _playbackSpeed.value = next
        return next
    }

    fun selectChat(chatId: String?) {
        _selectedChatId.value = chatId
    }

    fun selectGroup(group: GroupRoom?) {
        _selectedGroup.value = group
    }

    fun selectChannel(channel: BroadcastChannel?) {
        _selectedChannel.value = channel
    }

    fun selectPostForComments(channel: BroadcastChannel?, postId: String?) {
        _selectedPostForComments.value = if (channel != null && postId != null) channel to postId else null
    }

    private fun handleAction(block: suspend () -> Result<*>, successMessage: String? = null) {
        viewModelScope.launch {
            val res = block()
            res.onSuccess {
                if (!successMessage.isNullOrBlank()) _feedback.value = successMessage
            }.onFailure { err ->
                _feedback.value = err.localizedMessage ?: "Operation failed"
            }
        }
    }

    fun syncDeviceContacts(context: Context, defaultCountryCode: String = "+249") {
        if (_contactsSyncBusy.value) return
        viewModelScope.launch {
            _contactsSyncBusy.value = true
            try {
                val read = ContactsDiscoveryHelper.readDeviceContacts(context, defaultCountryCode)
                _deviceContacts.value = read
                _contactsSyncedOnce.value = true
            } finally {
                _contactsSyncBusy.value = false
            }
        }
    }

    // --- PROFILE & SECURITY ---
    fun saveUserProfile(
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
    ) {
        handleAction(
            block = {
                userChatRepo.saveUserProfile(
                    username = username,
                    displayName = displayName,
                    firstName = firstName,
                    lastName = lastName,
                    bio = bio,
                    phone = phone,
                    countryCode = countryCode,
                    avatarKey = avatarKey,
                    avatarBase64 = avatarBase64,
                    twoFactorEnabled = twoFactorEnabled,
                    twoFactorPin = twoFactorPin,
                    backupEmail = backupEmail,
                    privacyLastSeen = privacyLastSeen,
                    privacyOnline = privacyOnline,
                    privacyAvatar = privacyAvatar,
                    privacyCalls = privacyCalls,
                    privacyStories = privacyStories
                )
            },
            successMessage = "Saved"
        )
    }

    fun updatePhone(countryCode: String, phone: String) {
        handleAction({ userChatRepo.updatePhoneNumber(countryCode, phone) }, "Phone updated")
    }

    fun updateSelectedTheme(themeKey: String) {
        handleAction({ userChatRepo.updateSelectedTheme(themeKey) }, "Theme updated")
    }

    fun resetTwoFactorPin(enabled: Boolean, newPin: String, backupEmail: String? = null) {
        handleAction({ userChatRepo.updateTwoFactorPin(enabled, newPin, backupEmail) }, "Security PIN updated")
    }

    fun updateBackupEmail(backupEmail: String) {
        handleAction({ userChatRepo.updateBackupEmail(backupEmail) }, "Backup recovery email saved")
    }

    fun toggleBlockUser(targetUid: String, currentlyBlocked: Boolean) {
        handleAction({ userChatRepo.toggleBlockUser(targetUid, currentlyBlocked) })
    }

    fun toggleMuteChat(chatId: String, currentlyMuted: Boolean) {
        handleAction({ userChatRepo.toggleMuteChat(chatId, currentlyMuted) })
    }

    fun recordProfileView(targetUid: String) {
        viewModelScope.launch { userChatRepo.incrementProfileView(targetUid) }
    }

    // --- WALLET & PREMIUM ---
    fun sendMoodCoins(sender: UserPrivate, recipient: DirectoryUser, amount: Long, note: String, onSent: () -> Unit = {}) {
        viewModelScope.launch {
            walletAdminRepo.sendMoodCoins(sender, recipient, amount, note)
                .onSuccess {
                    _feedback.value = "Sent $amount MOOD Coins to ${recipient.displayName}"
                    onSent()
                }
                .onFailure { _feedback.value = it.localizedMessage ?: "Transfer failed" }
        }
    }

    fun submitTopUpRequest(
        userPrivate: UserPrivate,
        amount: Long,
        paymentMethod: String,
        referenceNumber: String,
        receiptBase64: String?,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            walletAdminRepo.submitTopUpRequest(userPrivate, amount, paymentMethod, referenceNumber, receiptBase64)
                .onSuccess {
                    _feedback.value = "Top-up request submitted for admin approval"
                    onSubmitted()
                }
                .onFailure { _feedback.value = it.localizedMessage ?: "Request failed" }
        }
    }

    fun subscribeToPremium(userPrivate: UserPrivate, plan: String) {
        handleAction(
            block = { walletAdminRepo.subscribeToPremium(userPrivate, plan) },
            successMessage = "MOOD Premium ($plan) activated!"
        )
    }

    // --- HIDDEN ADMIN GATE (SALTED SHA-256 IN FIRESTORE) ---
    fun checkAdminSecretState() {
        if (!_isAdminCapable.value) return
        viewModelScope.launch {
            walletAdminRepo.fetchAdminSecret()
                .onSuccess { config ->
                    _adminNeedInitialSetup.value = (config == null || config.passcodeHash.isBlank())
                }
                .onFailure {
                    _adminNeedInitialSetup.value = false
                }
        }
    }

    fun unlockOrInitializeAdminPasscode(
        passcode: String,
        onUnlocked: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!_isAdminCapable.value) {
            onError("Access denied: Owner privileges required")
            return
        }
        val trimmed = passcode.trim()
        if (trimmed.length < 6) {
            onError("Passcode must be at least 6 characters")
            return
        }
        viewModelScope.launch {
            walletAdminRepo.fetchAdminSecret()
                .onSuccess { existing ->
                    if (existing == null || existing.passcodeHash.isBlank()) {
                        val salt = SecurityHashHelper.generateSaltHex(16)
                        val hash = SecurityHashHelper.saltedSha256Hex(salt, trimmed)
                        walletAdminRepo.saveAdminSecret(salt, hash)
                            .onSuccess {
                                _adminNeedInitialSetup.value = false
                                _adminPasscodeUnlocked.value = true
                                _feedback.value = "Owner master passcode configured securely"
                                onUnlocked()
                            }
                            .onFailure { onError(it.localizedMessage ?: "Failed to store passcode") }
                    } else {
                        val ok = SecurityHashHelper.verifySaltedPasscode(existing.salt, existing.passcodeHash, trimmed)
                        if (ok) {
                            _adminPasscodeUnlocked.value = true
                            onUnlocked()
                        } else {
                            onError("Invalid master passcode")
                        }
                    }
                }
                .onFailure { onError("Unauthorized or failed to verify master secret") }
        }
    }

    fun lockAdminPanel() {
        _adminPasscodeUnlocked.value = false
    }

    fun adminApproveOrRejectTopUp(req: TopUpRequest, approve: Boolean, note: String) {
        handleAction(
            block = { walletAdminRepo.adminApproveOrRejectTopUp(req, approve, note) },
            successMessage = if (approve) "Top-up approved" else "Top-up rejected"
        )
    }

    fun adminAdjustUserBalance(targetUser: UserPrivate, deltaCoins: Long, reason: String) {
        handleAction(
            block = { walletAdminRepo.adminAdjustUserBalance(targetUser, deltaCoins, reason) },
            successMessage = "Balance updated"
        )
    }

    fun adminSetUserPremium(targetUid: String, grantPremium: Boolean, plan: String = "VIP") {
        handleAction(
            block = { walletAdminRepo.adminSetUserPremium(targetUid, grantPremium, plan) },
            successMessage = if (grantPremium) "Premium & Verification granted" else "Premium revoked"
        )
    }

    // --- CHATS, GROUPS, CHANNELS, BOTS, STORIES, CALLS ---
    fun openDirectChat(myName: String, peerUid: String, peerName: String, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            userChatRepo.createOrOpenDirectChat(myName, peerUid, peerName)
                .onSuccess { chatId ->
                    _selectedChatId.value = chatId
                    onOpened(chatId)
                }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun sendChatMessage(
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
    ) {
        handleAction({
            userChatRepo.sendChatMessage(
                chat, senderName, text, messageType, mediaData, mediaName,
                durationSec, locationLat, locationLng, replyToId, replyToText, forwardedFrom
            )
        })
    }

    fun editChatMessage(chatId: String, messageId: String, newText: String) {
        handleAction({ userChatRepo.editChatMessage(chatId, messageId, newText) })
    }

    fun deleteChatMessage(chatId: String, messageId: String) {
        handleAction({ userChatRepo.softDeleteChatMessage(chatId, messageId) })
    }

    fun reactToChatMessage(chatId: String, message: ChatMessage, emoji: String) {
        handleAction({ userChatRepo.reactToChatMessage(chatId, message, emoji) })
    }

    fun markMessageRead(chatId: String, messageId: String) {
        viewModelScope.launch { userChatRepo.markChatMessageRead(chatId, messageId) }
    }

    fun pinChatMessage(chatId: String, messageId: String, preview: String) {
        handleAction({ userChatRepo.pinChatMessage(chatId, messageId, preview) }, "Pinned")
    }

    fun setTyping(chatId: String, typing: Boolean) {
        viewModelScope.launch { userChatRepo.setTypingIndicator(chatId, typing) }
    }

    fun createGroup(name: String, description: String, isPublic: Boolean) {
        handleAction({ communityRepo.createGroup(name, description, isPublic) }, "Group created")
    }

    fun joinGroup(group: GroupRoom) {
        handleAction({ communityRepo.joinGroup(group) }, "Joined ${group.name}")
    }

    fun sendGroupMessage(
        group: GroupRoom,
        senderName: String,
        text: String,
        messageType: String = "TEXT",
        mediaData: String? = null,
        mediaName: String? = null,
        durationSec: Long = 0L,
        replyToId: String? = null,
        replyToText: String? = null
    ) {
        handleAction({
            communityRepo.sendGroupMessage(
                group, senderName, text, messageType, mediaData, mediaName, durationSec, replyToId, replyToText
            )
        })
    }

    fun updateGroupModeration(
        groupId: String,
        pinnedText: String? = null,
        allowMembersSend: Boolean? = null,
        allowMembersMedia: Boolean? = null,
        addAdminUid: String? = null,
        banUid: String? = null,
        unbanUid: String? = null,
        addMemberUid: String? = null
    ) {
        handleAction({
            communityRepo.updateGroupModeration(
                groupId, pinnedText, allowMembersSend, allowMembersMedia, addAdminUid, banUid, unbanUid, addMemberUid
            )
        }, "Updated")
    }

    fun createChannel(name: String, description: String, isPublic: Boolean) {
        handleAction({ communityRepo.createChannel(name, description, isPublic) }, "Channel created")
    }

    fun toggleSubscribeChannel(channel: BroadcastChannel) {
        handleAction({ communityRepo.toggleSubscribeChannel(channel) })
    }

    fun publishChannelPost(
        channel: BroadcastChannel,
        authorName: String,
        text: String,
        mediaType: String = "TEXT",
        mediaData: String? = null,
        mediaName: String? = null
    ) {
        handleAction({
            communityRepo.publishChannelPost(channel, authorName, text, mediaType, mediaData, mediaName)
        }, "Published")
    }

    fun incrementPostView(channelId: String, postId: String) {
        viewModelScope.launch { communityRepo.incrementPostView(channelId, postId) }
    }

    fun addPostComment(channel: BroadcastChannel, postId: String, authorName: String, text: String) {
        handleAction({ communityRepo.addPostComment(channel, postId, authorName, text) })
    }

    fun createBot(
        username: String,
        displayName: String,
        description: String,
        botType: String,
        webhookUrl: String,
        autoReplyKeyword: String,
        autoReplyResponse: String
    ) {
        handleAction({
            communityRepo.createBot(
                username, displayName, description, botType, webhookUrl, autoReplyKeyword, autoReplyResponse
            )
        }, "Bot created")
    }

    fun toggleBotActive(bot: SmartBot) {
        handleAction({ communityRepo.toggleBotActive(bot) })
    }

    fun createStory(
        authorName: String,
        caption: String,
        mediaType: String,
        mediaData: String? = null,
        musicTitle: String = "",
        bgColorHex: String = "#008751",
        privacy: String = "EVERYONE"
    ) {
        handleAction({
            communityRepo.createStory(authorName, caption, mediaType, mediaData, musicTitle, bgColorHex, privacy)
        }, "Story published")
    }

    fun markStoryViewed(story: StoryItem, viewerName: String) {
        viewModelScope.launch { communityRepo.markStoryViewed(story, viewerName) }
    }

    fun startCall(callerName: String, calleeId: String, calleeName: String, callType: String) {
        viewModelScope.launch {
            communityRepo.createCall(callerName, calleeId, calleeName, callType)
                .onSuccess { callId ->
                    val record = CallRecord(
                        id = callId,
                        callerId = currentUserId,
                        callerName = callerName,
                        calleeId = calleeId,
                        calleeName = calleeName,
                        participantIds = listOf(currentUserId, calleeId),
                        callType = callType,
                        status = "ACTIVE"
                    )
                    _activeCall.value = record
                    _callSeconds.value = 0L
                    launch {
                        while (_activeCall.value?.id == callId) {
                            delay(1000L)
                            _callSeconds.value += 1L
                        }
                    }
                }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun endActiveCall() {
        val current = _activeCall.value ?: return
        val duration = _callSeconds.value
        _activeCall.value = null
        _callSeconds.value = 0L
        viewModelScope.launch { communityRepo.endCall(current.id, duration) }
    }

    fun submitReport(targetId: String, targetType: String, reason: String) {
        handleAction({ communityRepo.submitReport(targetId, targetType, reason) }, "Report submitted")
    }

    fun adminSetUserBanned(targetUid: String, banned: Boolean) {
        handleAction({ communityRepo.adminSetUserBanned(targetUid, banned) }, "Updated user status")
    }

    fun adminResolveReport(reportId: String, status: String) {
        handleAction({ communityRepo.adminResolveReport(reportId, status) }, "Report updated")
    }

    fun adminSaveAppConfig(
        maintenanceMode: Boolean,
        registrationOpen: Boolean,
        announcement: String,
        maxMessageLength: Long
    ) {
        handleAction({
            communityRepo.adminSaveAppConfig(maintenanceMode, registrationOpen, announcement, maxMessageLength)
        }, "Config updated")
    }

    companion object {
        fun provideFactory(
            databaseId: String,
            currentUserId: String,
            currentUserEmail: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(databaseId)
                ModViewModel(
                    userChatRepo = ModUserAndChatRepository(db),
                    communityRepo = ModCommunityRepository(db),
                    walletAdminRepo = ModWalletAndAdminRepository(db),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail
                )
            }
        }
    }
}
