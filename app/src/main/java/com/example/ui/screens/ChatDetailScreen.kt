package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ChatMessage
import com.example.model.DirectChat
import com.example.model.DirectoryUser
import com.example.model.GroupMessage
import com.example.model.GroupRoom
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.ui.components.AudioPlayerBubbleRow
import com.example.ui.components.ModBrandLogo
import com.example.ui.components.SudaneseAccentBar
import com.example.ui.theme.ModEmerald
import com.example.ui.theme.ModEmeraldBright
import com.example.ui.theme.ModEmeraldSoft
import com.example.ui.theme.ModObsidian
import com.example.util.AppLanguage
import com.example.util.AudioPlayerController
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.MediaEncodingHelper
import com.example.util.VoiceRecorderController
import com.example.util.quickReactions
import com.example.util.sudaneseStickers
import com.example.viewmodel.ModAiViewModel
import com.example.viewmodel.ModViewModel
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectChatDetailScreen(
    chat: DirectChat,
    userPrivate: UserPrivate,
    allChats: List<DirectChat>,
    viewModel: ModViewModel,
    aiViewModel: ModAiViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    LaunchedEffect(chat.id) {
        viewModel.selectChat(chat.id)
    }

    val messagesState by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()

    val peerId = chat.participantIds.firstOrNull { it != userPrivate.userId } ?: userPrivate.userId
    val peerName = chat.participantNames[peerId] ?: strings.savedMessages
    val isMuted = chat.id in userPrivate.mutedChatIds

    var inputText by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showStickers by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var aiTranslationResult by remember { mutableStateOf<String?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var playingMsgId by remember { mutableStateOf<String?>(null) }

    val voiceRecorder = remember { VoiceRecorderController(context) }
    val audioPlayer = remember { AudioPlayerController(context) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopAndRelease()
            audioPlayer.stop()
            viewModel.setTyping(chat.id, false)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val b64 = MediaEncodingHelper.compressUriImageToBase64(context, uri)
            if (b64 != null) {
                viewModel.sendChatMessage(chat, userPrivate.displayName, "", messageType = "IMAGE", mediaData = b64)
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val name = MediaEncodingHelper.getFileName(context, uri)
            viewModel.sendChatMessage(chat, userPrivate.displayName, name, messageType = "VIDEO", mediaName = name)
        }
    }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val name = MediaEncodingHelper.getFileName(context, uri)
            val mime = context.contentResolver.getType(uri).orEmpty()
            if (mime.startsWith("audio/")) {
                val b64 = MediaEncodingHelper.readAudioUriBase64(context, uri)
                viewModel.sendChatMessage(chat, userPrivate.displayName, name, messageType = "MUSIC", mediaData = b64, mediaName = name, durationSec = 30L)
            } else {
                viewModel.sendChatMessage(chat, userPrivate.displayName, name, messageType = "FILE", mediaName = name)
            }
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            isRecording = voiceRecorder.startRecording()
        } else {
            viewModel.showFeedback(if (lang == AppLanguage.AR) "يرجى منح إذن الميكروفون للتسجيل" else "Microphone permission required")
        }
    }

    @SuppressLint("MissingPermission")
    fun sendCurrentLocation() {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation.addOnSuccessListener { loc ->
            val lat = loc?.latitude ?: 15.5007 // Khartoum fallback coordinates if lastLocation null
            val lng = loc?.longitude ?: 32.5599
            viewModel.sendChatMessage(
                chat = chat,
                senderName = userPrivate.displayName,
                text = "📍 ${"%.4f".format(lat)}, ${"%.4f".format(lng)}",
                messageType = "LOCATION",
                locationLat = lat,
                locationLng = lng
            )
        }.addOnFailureListener {
            viewModel.sendChatMessage(
                chat = chat,
                senderName = userPrivate.displayName,
                text = "📍 15.5007, 32.5599 (Khartoum)",
                messageType = "LOCATION",
                locationLat = 15.5007,
                locationLng = 32.5599
            )
        }
    }

    val locPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) sendCurrentLocation()
        else viewModel.showFeedback(if (lang == AppLanguage.AR) "يرجى منح إذن الموقع" else "Location permission required")
    }

    if (forwardTarget != null) {
        AlertDialog(
            onDismissRequest = { forwardTarget = null },
            title = { Text(strings.forward) },
            text = {
                LazyColumn(modifier = Modifier.height(220.dp)) {
                    items(allChats, key = { it.id }) { target ->
                        val pId = target.participantIds.firstOrNull { it != userPrivate.userId } ?: userPrivate.userId
                        val pName = target.participantNames[pId] ?: strings.savedMessages
                        TextButton(
                            onClick = {
                                val msg = forwardTarget!!
                                viewModel.sendChatMessage(
                                    chat = target,
                                    senderName = userPrivate.displayName,
                                    text = msg.text,
                                    messageType = msg.messageType,
                                    mediaData = msg.mediaData,
                                    mediaName = msg.mediaName,
                                    forwardedFrom = msg.senderName
                                )
                                forwardTarget = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(pName)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { forwardTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    if (aiTranslationResult != null) {
        AlertDialog(
            onDismissRequest = { aiTranslationResult = null },
            title = { Text("MOD AI") },
            text = { Text(aiTranslationResult!!) },
            confirmButton = {
                TextButton(onClick = { aiTranslationResult = null }) { Text("OK") }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModBrandLogo(size = 28.dp, showWordmark = false)
                            Column {
                                Text(peerName, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (!chat.typingUserId.isNullOrBlank() && chat.typingUserId != userPrivate.userId) strings.typing else strings.online,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ModEmerald
                                )
                            }
                        }
                    },
                    actions = {
                        if (peerId != userPrivate.userId) {
                            IconButton(onClick = { viewModel.startCall(userPrivate.displayName, peerId, peerName, "VOICE") }) {
                                Icon(Icons.Default.Call, contentDescription = strings.voiceCall, tint = ModEmerald)
                            }
                            IconButton(onClick = { viewModel.startCall(userPrivate.displayName, peerId, peerName, "VIDEO") }) {
                                Icon(Icons.Default.Videocam, contentDescription = strings.videoCall, tint = ModEmerald)
                            }
                        }
                        IconButton(onClick = { searchMode = !searchMode }) {
                            Icon(Icons.Default.Search, contentDescription = strings.searchHint)
                        }
                        IconButton(onClick = { viewModel.toggleMuteChat(chat.id, isMuted) }) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.NotificationsOff else Icons.Default.Notifications,
                                contentDescription = strings.notifications
                            )
                        }
                        if (peerId != userPrivate.userId) {
                            IconButton(onClick = { viewModel.submitReport(peerId, "USER", "Reported from chat") }) {
                                Icon(Icons.Default.Report, contentDescription = strings.report)
                            }
                        }
                    }
                )
                SudaneseAccentBar()
                if (searchMode) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (!chat.pinnedMessageText.isNullOrBlank()) {
                    Surface(
                        color = ModEmeraldSoft.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.PushPin, contentDescription = null, tint = ModEmerald, modifier = Modifier.size(16.dp))
                            Text("${strings.pinnedMessage}: ${chat.pinnedMessageText}", maxLines = 1, overflow = TextOverflow.Ellipsis, color = ModObsidian)
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .imePadding()
            ) {
                if (replyTarget != null || editTarget != null) {
                    Surface(color = ModEmeraldSoft.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (editTarget != null) "${strings.edit}: ${editTarget!!.text}" else "${strings.reply}: ${replyTarget!!.text}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                color = ModObsidian
                            )
                            IconButton(onClick = { replyTarget = null; editTarget = null }) {
                                Icon(Icons.Default.Close, contentDescription = strings.cancel)
                            }
                        }
                    }
                }

                if (showStickers) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sudaneseStickers.forEach { st ->
                            Surface(
                                onClick = {
                                    viewModel.sendChatMessage(
                                        chat = chat,
                                        senderName = userPrivate.displayName,
                                        text = "${st.emoji} ${if (lang == AppLanguage.AR) st.labelAr else st.labelEn}",
                                        messageType = "STICKER"
                                    )
                                    showStickers = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = ModEmeraldSoft
                            ) {
                                Text(
                                    text = "${st.emoji} ${if (lang == AppLanguage.AR) st.labelAr else st.labelEn}",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    color = ModObsidian,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Attachment Quick Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showStickers = !showStickers }) {
                        Icon(Icons.Default.EmojiEmotions, contentDescription = "Stickers", tint = ModEmerald)
                    }
                    IconButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Default.Image, contentDescription = "Photo", tint = ModEmerald)
                    }
                    IconButton(onClick = {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }) {
                        Icon(Icons.Default.Videocam, contentDescription = "Video", tint = ModEmerald)
                    }
                    IconButton(onClick = { docPicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Default.AttachFile, contentDescription = "File", tint = ModEmerald)
                    }
                    IconButton(onClick = { docPicker.launch(arrayOf("audio/*")) }) {
                        Icon(Icons.Default.MusicNote, contentDescription = "Music", tint = ModEmerald)
                    }
                    IconButton(onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                            sendCurrentLocation()
                        } else {
                            locPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    }) {
                        Icon(Icons.Default.LocationOn, contentDescription = "Location", tint = ModEmerald)
                    }
                    IconButton(onClick = {
                        if (isRecording) {
                            isRecording = false
                            val (b64, dur) = voiceRecorder.stopAndEncodeBase64()
                            if (b64 != null) {
                                viewModel.sendChatMessage(chat, userPrivate.displayName, "Voice Note", messageType = "AUDIO", mediaData = b64, durationSec = dur.toLong())
                            }
                        } else {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                isRecording = voiceRecorder.startRecording()
                            } else {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    }) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Voice Note",
                            tint = if (isRecording) Color.Red else ModEmerald
                        )
                    }
                    IconButton(onClick = {
                        scope.launch {
                            val prompt = if (inputText.isBlank()) "اكتب تحية سودانية دافئة ومختصرة لصديق" else "Improve or translate this chat reply cleanly: $inputText"
                            aiViewModel.draftQuickReply(prompt).onSuccess { inputText = it }
                        }
                    }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "MOD AI Draft", tint = ModEmerald)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = {
                            inputText = it
                            viewModel.setTyping(chat.id, it.isNotBlank())
                        },
                        placeholder = { Text(strings.messageHint) },
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                        modifier = Modifier.weight(1f).testTag("chat_message_input")
                    )
                    IconButton(
                        onClick = {
                            val txt = inputText.trim()
                            if (txt.isNotEmpty()) {
                                if (editTarget != null) {
                                    viewModel.editChatMessage(chat.id, editTarget!!.id, txt)
                                    editTarget = null
                                } else {
                                    viewModel.sendChatMessage(
                                        chat = chat,
                                        senderName = userPrivate.displayName,
                                        text = txt,
                                        replyToId = replyTarget?.id,
                                        replyToText = replyTarget?.text
                                    )
                                    replyTarget = null
                                }
                                inputText = ""
                                viewModel.setTyping(chat.id, false)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ModEmerald)
                            .testTag("chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send, tint = Color.White)
                    }
                }
            }
        }
    ) { innerPadding ->
        when (val st = messagesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text(strings.loading)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text(st.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                val filtered = st.data.filter {
                    searchQuery.isBlank() || it.text.contains(searchQuery, ignoreCase = true)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { msg ->
                        val isMe = msg.senderId == userPrivate.userId
                        LaunchedEffect(msg.id) {
                            if (!isMe && userPrivate.userId !in msg.readBy) {
                                viewModel.markMessageRead(chat.id, msg.id)
                            }
                        }
                        var menuExpanded by remember { mutableStateOf(false) }

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isMe) ModEmerald else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .widthIn(max = 310.dp)
                                    .clickable { menuExpanded = true }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    if (!msg.forwardedFrom.isNullOrBlank()) {
                                        Text(
                                            text = "↪ ${msg.forwardedFrom}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isMe) Color.White.copy(alpha = 0.8f) else ModEmerald
                                        )
                                    }
                                    if (!msg.replyToText.isNullOrBlank()) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                                        ) {
                                            Text(
                                                text = msg.replyToText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                modifier = Modifier.padding(6.dp)
                                            )
                                        }
                                    }

                                    if (msg.deleted) {
                                        Text(
                                            text = if (lang == AppLanguage.AR) "تم حذف هذه الرسالة" else "Message deleted",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isMe) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        when (msg.messageType) {
                                            "IMAGE" -> {
                                                val bmp = remember(msg.mediaData) {
                                                    MediaEncodingHelper.decodeBase64ToImageBitmap(msg.mediaData)
                                                }
                                                if (bmp != null) {
                                                    Image(
                                                        bitmap = bmp,
                                                        contentDescription = "Photo",
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(180.dp)
                                                            .clip(RoundedCornerShape(12.dp)),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                }
                                            }
                                            "AUDIO", "MUSIC" -> {
                                                val label = if (msg.messageType == "MUSIC") "🎵 ${msg.mediaName ?: "Music"}" else "🎤 Voice"
                                                if (!msg.mediaData.isNullOrBlank()) {
                                                    AudioPlayerBubbleRow(
                                                        isPlaying = playingMsgId == msg.id,
                                                        durationSec = msg.durationSec,
                                                        speed = playbackSpeed,
                                                        label = label,
                                                        isFromMe = isMe,
                                                        onTogglePlay = {
                                                            if (playingMsgId == msg.id) {
                                                                audioPlayer.stop()
                                                                playingMsgId = null
                                                            } else {
                                                                playingMsgId = msg.id
                                                                audioPlayer.playBase64Audio(msg.id, msg.mediaData, playbackSpeed) {
                                                                    playingMsgId = null
                                                                }
                                                            }
                                                        },
                                                        onCycleSpeed = {
                                                            val next = viewModel.cyclePlaybackSpeed()
                                                            audioPlayer.updateSpeed(next)
                                                        }
                                                    )
                                                } else {
                                                    Text(label, color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface)
                                                }
                                            }
                                            else -> {
                                                Text(
                                                    text = msg.text,
                                                    color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    fontSize = if (msg.messageType == "STICKER") 20.sp else 15.sp
                                                )
                                            }
                                        }
                                    }

                                    if (msg.reactions.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.padding(top = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            msg.reactions.forEach { (emoji, count) ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = Color.Black.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        "$emoji $count",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.padding(top = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (msg.edited) {
                                            Text(
                                                text = strings.edit,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMe) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isMe) {
                                            val isRead = msg.readBy.size > 1
                                            Icon(
                                                imageVector = Icons.Default.DoneAll,
                                                contentDescription = "Read status",
                                                modifier = Modifier.size(15.dp),
                                                tint = if (isRead) ModEmeraldSoft else Color.White.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }

                                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                    Row(Modifier.padding(horizontal = 8.dp)) {
                                        quickReactions.forEach { emoji ->
                                            Text(
                                                emoji,
                                                fontSize = 20.sp,
                                                modifier = Modifier
                                                    .clickable {
                                                        viewModel.reactToChatMessage(chat.id, msg, emoji)
                                                        menuExpanded = false
                                                    }
                                                    .padding(6.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider()
                                    DropdownMenuItem(text = { Text(strings.reply) }, onClick = { replyTarget = msg; menuExpanded = false })
                                    DropdownMenuItem(text = { Text(strings.forward) }, onClick = { forwardTarget = msg; menuExpanded = false })
                                    DropdownMenuItem(text = { Text(strings.pin) }, onClick = { viewModel.pinChatMessage(chat.id, msg.id, msg.text); menuExpanded = false })
                                    DropdownMenuItem(
                                        text = { Text("${strings.aiTranslate} (MOD AI)") },
                                        onClick = {
                                            menuExpanded = false
                                            scope.launch {
                                                val target = if (lang == AppLanguage.AR) "English" else "Arabic"
                                                aiViewModel.draftQuickReply("Translate accurately to $target:\n${msg.text}")
                                                    .onSuccess { aiTranslationResult = it }
                                                    .onFailure { aiTranslationResult = it.localizedMessage }
                                            }
                                        }
                                    )
                                    if (isMe && !msg.deleted) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                            text = { Text(strings.edit) },
                                            onClick = { editTarget = msg; inputText = msg.text; menuExpanded = false }
                                        )
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                            text = { Text(strings.delete) },
                                            onClick = { viewModel.deleteChatMessage(chat.id, msg.id); menuExpanded = false }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    group: GroupRoom,
    userPrivate: UserPrivate,
    directory: List<DirectoryUser>,
    viewModel: ModViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    LaunchedEffect(group.id) {
        viewModel.selectGroup(group)
    }

    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val liveGroup = (groupsState as? UiState.Success)?.data?.firstOrNull { it.id == group.id } ?: group
    val messagesState by viewModel.activeGroupMessages.collectAsStateWithLifecycle()

    val isAdmin = userPrivate.userId == liveGroup.ownerId || userPrivate.userId in liveGroup.adminIds
    var inputText by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showManageDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val b64 = MediaEncodingHelper.compressUriImageToBase64(context, uri)
            if (b64 != null) {
                viewModel.sendGroupMessage(liveGroup, userPrivate.displayName, "", messageType = "IMAGE", mediaData = b64)
            }
        }
    }

    if (showManageDialog) {
        var allowSend by remember(liveGroup.allowMembersSend) { mutableStateOf(liveGroup.allowMembersSend) }
        var allowMedia by remember(liveGroup.allowMembersMedia) { mutableStateOf(liveGroup.allowMembersMedia) }
        var pinText by remember(liveGroup.pinnedMessageText) { mutableStateOf(liveGroup.pinnedMessageText.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showManageDialog = false },
            title = { Text(liveGroup.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Invite: ${liveGroup.inviteCode}", fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Invite", "https://mod.sd/join/${liveGroup.inviteCode}"))
                            viewModel.showFeedback(strings.copyInviteLink)
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = strings.copyInviteLink)
                        }
                    }
                    Text("${liveGroup.memberCount} ${strings.members} • ${liveGroup.viewCount} ${strings.views}")
                    if (isAdmin) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (lang == AppLanguage.AR) "السماح للأعضاء بالإرسال" else "Members can send")
                            Switch(checked = allowSend, onCheckedChange = { allowSend = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (lang == AppLanguage.AR) "السماح بالوسائط" else "Members can send media")
                            Switch(checked = allowMedia, onCheckedChange = { allowMedia = it })
                        }
                        OutlinedTextField(
                            value = pinText,
                            onValueChange = { pinText = it.take(500) },
                            label = { Text(strings.pinnedMessage) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(if (lang == AppLanguage.AR) "الأعضاء وإدارة المشرفين:" else "Members & Moderation:", fontWeight = FontWeight.Bold)
                        LazyColumn(modifier = Modifier.height(140.dp)) {
                            items(directory.filter { it.userId != userPrivate.userId }, key = { it.userId }) { u ->
                                val isMember = u.userId in liveGroup.memberIds
                                val isBanned = u.userId in liveGroup.bannedIds
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(u.displayName, modifier = Modifier.weight(1f), maxLines = 1)
                                    if (!isMember && !isBanned) {
                                        TextButton(onClick = { viewModel.updateGroupModeration(liveGroup.id, addMemberUid = u.userId) }) {
                                            Text(if (lang == AppLanguage.AR) "إضافة" else "Add")
                                        }
                                    } else if (isBanned) {
                                        TextButton(onClick = { viewModel.updateGroupModeration(liveGroup.id, unbanUid = u.userId) }) {
                                            Text(if (lang == AppLanguage.AR) "رفع الحظر" else "Unban")
                                        }
                                    } else {
                                        Row {
                                            TextButton(onClick = { viewModel.updateGroupModeration(liveGroup.id, addAdminUid = u.userId) }) {
                                                Text(if (lang == AppLanguage.AR) "مشرف" else "Admin")
                                            }
                                            TextButton(onClick = { viewModel.updateGroupModeration(liveGroup.id, banUid = u.userId) }) {
                                                Text(if (lang == AppLanguage.AR) "حظر" else "Ban", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (isAdmin) {
                    Button(
                        onClick = {
                            viewModel.updateGroupModeration(
                                groupId = liveGroup.id,
                                pinnedText = pinText,
                                allowMembersSend = allowSend,
                                allowMembersMedia = allowMedia
                            )
                            showManageDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                    ) {
                        Text(strings.save, color = Color.White)
                    }
                } else {
                    TextButton(onClick = { showManageDialog = false }) { Text(strings.cancel) }
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ModBrandLogo(size = 26.dp, showWordmark = false)
                            Column {
                                Text(liveGroup.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${liveGroup.memberCount} ${strings.members} • ${liveGroup.messageCount} msg", style = MaterialTheme.typography.labelSmall, color = ModEmerald)
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { searchMode = !searchMode }) {
                            Icon(Icons.Default.Search, contentDescription = strings.searchHint)
                        }
                        IconButton(onClick = { showManageDialog = true }) {
                            Icon(Icons.Default.Group, contentDescription = "Group Settings", tint = ModEmerald)
                        }
                    }
                )
                SudaneseAccentBar()
                if (searchMode) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (!liveGroup.pinnedMessageText.isNullOrBlank()) {
                    Surface(color = ModEmeraldSoft.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "📌 ${liveGroup.pinnedMessageText}",
                            color = ModObsidian,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            val canSend = isAdmin || liveGroup.allowMembersSend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .imePadding()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isAdmin || liveGroup.allowMembersMedia) {
                    IconButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Default.Image, contentDescription = "Photo", tint = ModEmerald)
                    }
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    enabled = canSend,
                    placeholder = { Text(if (canSend) strings.messageHint else "Only admins can send") },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val txt = inputText.trim()
                        if (txt.isNotEmpty() && canSend) {
                            viewModel.sendGroupMessage(liveGroup, userPrivate.displayName, txt)
                            inputText = ""
                        }
                    },
                    enabled = canSend,
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(ModEmerald)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send, tint = Color.White)
                }
            }
        }
    ) { innerPadding ->
        when (val st = messagesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text(strings.loading)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text(st.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                val filtered = st.data.filter { searchQuery.isBlank() || it.text.contains(searchQuery, true) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { msg ->
                        val isMe = msg.senderId == userPrivate.userId
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isMe) ModEmerald else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.widthIn(max = 310.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    if (!isMe) {
                                        Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = ModEmerald, fontWeight = FontWeight.Bold)
                                    }
                                    if (msg.messageType == "IMAGE") {
                                        val bmp = remember(msg.mediaData) { MediaEncodingHelper.decodeBase64ToImageBitmap(msg.mediaData) }
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = "Group photo",
                                                modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(10.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    } else {
                                        Text(msg.text, color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
