package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.CallRecord
import com.example.model.DirectoryUser
import com.example.model.SmartBot
import com.example.model.UiState
import com.example.ui.components.ModAvatar
import com.example.ui.components.ModBrandLogo
import com.example.ui.components.SudaneseAccentBar
import com.example.ui.theme.ModEmerald
import com.example.ui.theme.ModEmeraldBright
import com.example.ui.theme.ModEmeraldSoft
import com.example.ui.theme.ModObsidian
import com.example.util.AppLanguage
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.viewmodel.ModAiViewModel

@Composable
fun BotsTab(
    botsState: UiState<List<SmartBot>>,
    currentUid: String,
    onCreateBot: (
        username: String,
        displayName: String,
        description: String,
        botType: String,
        webhookUrl: String,
        autoReplyKeyword: String,
        autoReplyResponse: String
    ) -> Unit,
    onToggleActive: (SmartBot) -> Unit,
    onOpenBot: (SmartBot) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var showCreate by remember { mutableStateOf(false) }

    if (showCreate) {
        var username by remember { mutableStateOf("") }
        var displayName by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var botType by remember { mutableStateOf("AI") }
        var webhookUrl by remember { mutableStateOf("") }
        var keyword by remember { mutableStateOf("") }
        var reply by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(strings.newBot, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(60) },
                        label = { Text(if (lang == AppLanguage.AR) "اسم البوت" else "Bot Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it.filter { c -> c.isLetterOrDigit() || c == '_' }.lowercase().take(28)
                        },
                        label = { Text(if (lang == AppLanguage.AR) "معرّف البوت (@bot)" else "Bot Username") },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it.take(200) },
                        label = { Text(if (lang == AppLanguage.AR) "الوصف" else "Description") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("AI", "AUTO_REPLY", "GROUP_ADMIN", "WEBHOOK").forEach { type ->
                            FilterChip(
                                selected = botType == type,
                                onClick = { botType = type },
                                label = { Text(type) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ModEmerald,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    if (botType == "WEBHOOK") {
                        OutlinedTextField(
                            value = webhookUrl,
                            onValueChange = { webhookUrl = it.take(250) },
                            label = { Text("HTTPS Webhook URL") },
                            placeholder = { Text("https://api.example.com/hook") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (botType == "AUTO_REPLY") {
                        OutlinedTextField(
                            value = keyword,
                            onValueChange = { keyword = it.take(60) },
                            label = { Text(if (lang == AppLanguage.AR) "كلمة مفتاحية (اختياري)" else "Trigger Keyword (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = reply,
                            onValueChange = { reply = it.take(300) },
                            label = { Text(if (lang == AppLanguage.AR) "الرد التلقائي" else "Auto-Reply Message") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (displayName.isNotBlank() && username.length >= 3) {
                            onCreateBot(username, displayName, desc, botType, webhookUrl, keyword, reply)
                            showCreate = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) {
                    Text(strings.create, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text(strings.cancel) }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (botsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ModEmerald)
            }
            is UiState.Error -> Text(botsState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            is UiState.Success -> {
                if (botsState.data.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(strings.emptyBots, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = ModEmeraldSoft.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.Terminal, contentDescription = null, tint = ModObsidian)
                                    Column {
                                        Text(
                                            text = if (lang == AppLanguage.AR) "منصة مطوري بوتات MOD" else "MOD Bot Developer Console",
                                            fontWeight = FontWeight.Bold,
                                            color = ModObsidian
                                        )
                                        Text(
                                            text = if (lang == AppLanguage.AR)
                                                "أنشئ بوتات ذكاء اصطناعي، رد تلقائي، إدارة مجموعات، أو ربط عبر Webhook API."
                                            else "Build AI, Auto-Reply, Group Admin, or HTTPS Webhook bots.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ModObsidian.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                        items(botsState.data, key = { it.id }) { bot ->
                            val isOwner = bot.ownerId == currentUid
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenBot(bot) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(if (bot.active) ModEmerald else Color.Gray),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.SmartToy, contentDescription = bot.displayName, tint = Color.White)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(bot.displayName, fontWeight = FontWeight.Bold)
                                            Text(
                                                "@${bot.username} • ${bot.botType}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ModEmerald
                                            )
                                            if (bot.description.isNotBlank()) {
                                                Text(
                                                    bot.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (isOwner) {
                                            Switch(
                                                checked = bot.active,
                                                onCheckedChange = { onToggleActive(bot) }
                                            )
                                        }
                                    }
                                    if (isOwner) {
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Token: ${bot.apiToken.take(14)}...",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            TextButton(
                                                onClick = {
                                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cb.setPrimaryClip(ClipData.newPlainText("MOD Bot Token", bot.apiToken))
                                                }
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (lang == AppLanguage.AR) "نسخ التوكن" else "Copy Token")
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
        FloatingActionButton(
            onClick = { showCreate = true },
            containerColor = ModEmerald,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("create_bot_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.newBot)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BotChatScreen(
    bot: SmartBot,
    aiViewModel: ModAiViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val botMessagesMap by aiViewModel.botMessages.collectAsStateWithLifecycle()
    val messages = botMessagesMap[bot.id].orEmpty()
    var input by remember { mutableStateOf("") }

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
                            ModBrandLogo(size = 28.dp, showWordmark = false)
                            Column {
                                Text(bot.displayName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("@${bot.username} • ${bot.botType}", style = MaterialTheme.typography.labelSmall, color = ModEmerald)
                            }
                        }
                    }
                )
                SudaneseAccentBar()
            }
        },
        bottomBar = {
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
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(strings.messageHint) },
                    shape = RoundedCornerShape(22.dp),
                    maxLines = 3,
                    modifier = Modifier.weight(1f).testTag("bot_chat_input")
                )
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            aiViewModel.sendToBot(bot, input)
                            input = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ModEmerald)
                        .testTag("bot_chat_send")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send, tint = Color.White)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(bot.description.ifBlank { bot.displayName }, fontWeight = FontWeight.SemiBold)
                        if (bot.webhookUrl.isNotBlank()) {
                            Text("Webhook: ${bot.webhookUrl}", style = MaterialTheme.typography.labelSmall, color = ModEmerald)
                        }
                        if (!bot.active) {
                            Text(
                                text = if (lang == AppLanguage.AR) "البوت متوقف حالياً" else "This bot is currently paused",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = when {
                            msg.isError -> MaterialTheme.colorScheme.errorContainer
                            msg.fromUser -> ModEmerald
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = when {
                                msg.isError -> MaterialTheme.colorScheme.onErrorContainer
                                msg.fromUser -> Color.White
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CallsTab(
    callsState: UiState<List<CallRecord>>,
    currentUid: String,
    directory: List<DirectoryUser>,
    onStartCall: (peerId: String, peerName: String, callType: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val peers = remember(directory, currentUid) { directory.filter { it.userId != currentUid } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (peers.isNotEmpty()) {
            item {
                Text(
                    text = if (lang == AppLanguage.AR) "بدء مكالمة جديدة" else "Start a Call",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    peers.take(12).forEach { peer ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.width(155.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ModAvatar(name = peer.displayName, avatarBase64 = peer.avatarBase64, size = 44.dp, online = peer.online)
                                Spacer(Modifier.height(6.dp))
                                Text(peer.displayName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(
                                        onClick = { onStartCall(peer.userId, peer.displayName, "VOICE") },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(ModEmerald)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = strings.voiceCall, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onStartCall(peer.userId, peer.displayName, "VIDEO") },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(ModObsidian)
                                    ) {
                                        Icon(Icons.Default.Videocam, contentDescription = strings.videoCall, tint = ModEmeraldBright, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = strings.calls,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        when (callsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ModEmerald)
                }
            }
            is UiState.Error -> item {
                Text(callsState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                if (callsState.data.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.emptyCalls,
                                modifier = Modifier.padding(20.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(callsState.data, key = { it.id }) { rec ->
                        val isCaller = rec.callerId == currentUid
                        val otherId = if (isCaller) rec.calleeId else rec.callerId
                        val otherName = if (isCaller) rec.calleeName else rec.callerName
                        val mins = rec.durationSeconds / 60
                        val secs = rec.durationSeconds % 60
                        val durLabel = "%02d:%02d".format(mins, secs)

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ModAvatar(name = otherName)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(otherName, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${rec.callType} • ${rec.status} • $durLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ModEmerald
                                    )
                                }
                                IconButton(onClick = { onStartCall(otherId, otherName, rec.callType) }) {
                                    Icon(
                                        imageVector = if (rec.callType == "VIDEO") Icons.Default.Videocam else Icons.Default.Call,
                                        contentDescription = rec.callType,
                                        tint = ModEmerald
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModAiScreen(
    aiViewModel: ModAiViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val messages by aiViewModel.messages.collectAsStateWithLifecycle()
    val isBusy by aiViewModel.isBusy.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    var imageMode by remember { mutableStateOf(false) }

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
                            ModBrandLogo(size = 28.dp, showWordmark = false)
                            Column {
                                Text("MOD AI 🇸🇩", fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = if (isBusy) strings.loading else "Gemini AI Logic",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ModEmerald
                                )
                            }
                        }
                    },
                    actions = {
                        FilterChip(
                            selected = imageMode,
                            onClick = { imageMode = !imageMode },
                            label = { Text(strings.aiGenerateImage) },
                            leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ModEmerald,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                )
                SudaneseAccentBar()
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {
                            aiViewModel.sendToModAi(
                                if (lang == AppLanguage.AR) "اقترح 3 رسائل ترحيب سودانية دافئة لمجموعة أصدقاء"
                                else "Write 3 warm Sudanese greeting messages for a group chat"
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (lang == AppLanguage.AR) "ترحيب سوداني" else "Sudanese Greeting") }
                    )
                    AssistChip(
                        onClick = {
                            aiViewModel.translateWithAi(
                                if (input.isNotBlank()) input else "حبابك عشرة يا زول في منصة MOD السودانية",
                                if (lang == AppLanguage.AR) "English" else "Arabic"
                            )
                            input = ""
                        },
                        leadingIcon = { Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(strings.aiTranslate) }
                    )
                    AssistChip(
                        onClick = {
                            aiViewModel.generateAiImage(
                                if (input.isNotBlank()) input else "Modern emerald green and obsidian Nile sunset skyline in Khartoum, sleek digital art"
                            )
                            input = ""
                        },
                        leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(strings.aiGenerateImage) }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                if (imageMode) {
                                    if (lang == AppLanguage.AR) "صف الصورة التي تريد إنشاءها..." else "Describe the image to generate..."
                                } else strings.aiAskHint
                            )
                        },
                        shape = RoundedCornerShape(22.dp),
                        maxLines = 4,
                        modifier = Modifier.weight(1f).testTag("mod_ai_input")
                    )
                    IconButton(
                        enabled = !isBusy && input.isNotBlank(),
                        onClick = {
                            val prompt = input
                            input = ""
                            if (imageMode) aiViewModel.generateAiImage(prompt)
                            else aiViewModel.sendToModAi(prompt)
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isBusy) Color.Gray else ModEmerald)
                            .testTag("mod_ai_send")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send, tint = Color.White)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ModEmeraldSoft.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.aiGreeting,
                        color = ModObsidian,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = when {
                            msg.isError -> MaterialTheme.colorScheme.errorContainer
                            msg.fromUser -> ModEmerald
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            msg.imageBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = msg.text,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(
                                text = msg.text.ifBlank { "..." },
                                color = when {
                                    msg.isError -> MaterialTheme.colorScheme.onErrorContainer
                                    msg.fromUser -> Color.White
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
