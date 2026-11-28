package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.BroadcastChannel
import com.example.model.ChannelPost
import com.example.model.StoryItem
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.ui.components.ModAvatar
import com.example.ui.components.ModBrandLogo
import com.example.ui.components.SudaneseAccentBar
import com.example.ui.theme.ModEmerald
import com.example.ui.theme.ModEmeraldSoft
import com.example.ui.theme.ModObsidian
import com.example.util.AppLanguage
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.MediaEncodingHelper
import com.example.viewmodel.ModViewModel

@Composable
fun ChannelsListTab(
    channelsState: UiState<List<BroadcastChannel>>,
    currentUid: String,
    onCreateChannel: (String, String, Boolean) -> Unit,
    onToggleSubscribe: (BroadcastChannel) -> Unit,
    onOpenChannel: (BroadcastChannel) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var showCreate by remember { mutableStateOf(false) }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var isPublic by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(strings.newChannel, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
                        label = { Text(if (lang == AppLanguage.AR) "اسم القناة" else "Channel Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it.take(300) },
                        label = { Text(if (lang == AppLanguage.AR) "الوصف" else "Description") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isPublic) strings.publicLabel else strings.privateLabel, fontWeight = FontWeight.SemiBold)
                        Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreateChannel(name, desc, isPublic)
                            showCreate = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) { Text(strings.create, color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(strings.cancel) } }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (channelsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ModEmerald)
            }
            is UiState.Error -> Text(channelsState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            is UiState.Success -> {
                if (channelsState.data.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(strings.emptyChannels, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(channelsState.data, key = { it.id }) { ch ->
                            val isSub = currentUid in ch.subscriberIds
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().clickable { onOpenChannel(ch) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(46.dp).clip(CircleShape).background(ModEmerald),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Campaign, contentDescription = null, tint = Color.White)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ch.name, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${ch.subscriberCount} ${strings.subscribers} • ${ch.postCount} posts • ${if (ch.visibility == "PUBLIC") strings.publicLabel else strings.privateLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ModEmerald
                                        )
                                        if (ch.description.isNotBlank()) {
                                            Text(ch.description, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    OutlinedButton(onClick = { onToggleSubscribe(ch) }) {
                                        Text(if (isSub) strings.subscribed else strings.subscribe)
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
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("create_channel_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.newChannel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelDetailScreen(
    channel: BroadcastChannel,
    userPrivate: UserPrivate,
    viewModel: ModViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    LaunchedEffect(channel.id) {
        viewModel.selectChannel(channel)
    }

    val channelsState by viewModel.channelsState.collectAsStateWithLifecycle()
    val liveChannel = (channelsState as? UiState.Success)?.data?.firstOrNull { it.id == channel.id } ?: channel
    val postsState by viewModel.activeChannelPosts.collectAsStateWithLifecycle()
    val commentsState by viewModel.activePostComments.collectAsStateWithLifecycle()

    val isAdmin = userPrivate.userId == liveChannel.ownerId || userPrivate.userId in liveChannel.adminIds
    var postText by remember { mutableStateOf("") }
    var activePostForComments by remember { mutableStateOf<ChannelPost?>(null) }
    var commentInput by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val b64 = MediaEncodingHelper.compressUriImageToBase64(context, uri)
            if (b64 != null) {
                viewModel.publishChannelPost(liveChannel, userPrivate.displayName, postText, mediaType = "IMAGE", mediaData = b64)
                postText = ""
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val name = MediaEncodingHelper.getFileName(context, uri)
            viewModel.publishChannelPost(liveChannel, userPrivate.displayName, postText.ifBlank { name }, mediaType = "FILE", mediaName = name)
            postText = ""
        }
    }

    if (activePostForComments != null) {
        LaunchedEffect(activePostForComments!!.id) {
            viewModel.selectPostForComments(liveChannel, activePostForComments!!.id)
        }
        AlertDialog(
            onDismissRequest = {
                activePostForComments = null
                viewModel.selectPostForComments(null, null)
            },
            title = { Text(strings.comments, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    when (val cs = commentsState) {
                        is UiState.Loading -> CircularProgressIndicator(color = ModEmerald)
                        is UiState.Error -> Text(cs.message, color = MaterialTheme.colorScheme.error)
                        is UiState.Success -> {
                            LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(cs.data, key = { it.id }) { c ->
                                    Column {
                                        Text(c.authorName, style = MaterialTheme.typography.labelSmall, color = ModEmerald, fontWeight = FontWeight.Bold)
                                        Text(c.text)
                                        HorizontalDivider(Modifier.padding(top = 6.dp))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = commentInput,
                            onValueChange = { commentInput = it },
                            placeholder = { Text(strings.messageHint) },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (commentInput.isNotBlank()) {
                                viewModel.addPostComment(liveChannel, activePostForComments!!.id, userPrivate.displayName, commentInput)
                                commentInput = ""
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send, tint = ModEmerald)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    activePostForComments = null
                    viewModel.selectPostForComments(null, null)
                }) { Text(strings.cancel) }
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
                                Text(liveChannel.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${liveChannel.subscriberCount} ${strings.subscribers}", style = MaterialTheme.typography.labelSmall, color = ModEmerald)
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Channel", "https://mod.sd/c/${liveChannel.inviteCode}"))
                            viewModel.showFeedback(strings.copyInviteLink)
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = strings.copyInviteLink)
                        }
                        TextButton(onClick = { viewModel.toggleSubscribeChannel(liveChannel) }) {
                            Text(if (userPrivate.userId in liveChannel.subscriberIds) strings.subscribed else strings.subscribe, color = ModEmerald)
                        }
                    }
                )
                SudaneseAccentBar()
            }
        },
        bottomBar = {
            if (isAdmin) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .imePadding()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Default.Image, contentDescription = "Photo", tint = ModEmerald)
                    }
                    IconButton(onClick = { docPicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Default.AttachFile, contentDescription = "File", tint = ModEmerald)
                    }
                    OutlinedTextField(
                        value = postText,
                        onValueChange = { postText = it },
                        placeholder = { Text(if (lang == AppLanguage.AR) "انشر تحديثاً في القناة..." else "Broadcast an update...") },
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (postText.isNotBlank()) {
                                viewModel.publishChannelPost(liveChannel, userPrivate.displayName, postText)
                                postText = ""
                            }
                        },
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(ModEmerald)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send, tint = Color.White)
                    }
                }
            }
        }
    ) { innerPadding ->
        when (val st = postsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ModEmerald)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text(st.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(st.data, key = { it.id }) { post ->
                        LaunchedEffect(post.id) {
                            viewModel.incrementPostView(liveChannel.id, post.id)
                        }
                        Card(shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(1.dp)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(post.authorName, fontWeight = FontWeight.Bold, color = ModEmerald)
                                Spacer(Modifier.height(6.dp))
                                if (post.mediaType == "IMAGE") {
                                    val bmp = remember(post.mediaData) { MediaEncodingHelper.decodeBase64ToImageBitmap(post.mediaData) }
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "Post image",
                                            modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(Modifier.height(6.dp))
                                    }
                                }
                                if (post.text.isNotBlank()) {
                                    Text(post.text)
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Default.Visibility, contentDescription = strings.views, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${post.viewCount} ${strings.views}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { activePostForComments = post }) {
                                        Icon(Icons.Default.Comment, contentDescription = strings.comments, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${post.commentCount} ${strings.comments}")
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

@Composable
fun StoriesTab(
    storiesState: UiState<List<StoryItem>>,
    userPrivate: UserPrivate,
    onCreateStory: (caption: String, mediaType: String, mediaData: String?, musicTitle: String, bgColor: String, privacy: String) -> Unit,
    onMarkViewed: (StoryItem) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var showCreate by remember { mutableStateOf(false) }
    var viewingStory by remember { mutableStateOf<StoryItem?>(null) }

    if (showCreate) {
        var caption by remember { mutableStateOf("") }
        var musicTitle by remember { mutableStateOf("") }
        var privacy by remember { mutableStateOf("EVERYONE") }
        var pickedMediaB64 by remember { mutableStateOf<String?>(null) }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri != null) {
                pickedMediaB64 = MediaEncodingHelper.compressUriImageToBase64(context, uri)
            }
        }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(strings.newStory, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.storyExpires24h, style = MaterialTheme.typography.labelSmall, color = ModEmerald)
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it.take(400) },
                        label = { Text(if (lang == AppLanguage.AR) "نص الحالة..." else "Story text...") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = musicTitle,
                        onValueChange = { musicTitle = it.take(100) },
                        leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null) },
                        label = { Text(if (lang == AppLanguage.AR) "اسم الموسيقى (اختياري)" else "Music track (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (pickedMediaB64 != null) "✓ Photo Selected" else if (lang == AppLanguage.AR) "اختيار صورة للحالة" else "Pick Photo")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("EVERYONE", "CONTACTS", "ONLY_ME").forEach { p ->
                            FilterChip(
                                selected = privacy == p,
                                onClick = { privacy = p },
                                label = { Text(p, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (caption.isNotBlank() || pickedMediaB64 != null) {
                            val type = if (pickedMediaB64 != null) "IMAGE" else if (musicTitle.isNotBlank()) "MUSIC" else "TEXT"
                            onCreateStory(caption, type, pickedMediaB64, musicTitle, "#059669", privacy)
                            showCreate = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) { Text(strings.create, color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(strings.cancel) } }
        )
    }

    if (viewingStory != null) {
        val story = viewingStory!!
        LaunchedEffect(story.id) { onMarkViewed(story) }
        AlertDialog(
            onDismissRequest = { viewingStory = null },
            title = {
                Column {
                    LinearProgressIndicator(progress = { 1f }, modifier = Modifier.fillMaxWidth(), color = ModEmerald)
                    Spacer(Modifier.height(8.dp))
                    Text(story.authorName, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val bmp = remember(story.mediaData) { MediaEncodingHelper.decodeBase64ToImageBitmap(story.mediaData) }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Story image",
                            modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    if (story.caption.isNotBlank()) {
                        Surface(color = ModObsidian, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(story.caption, color = Color.White, modifier = Modifier.padding(16.dp))
                        }
                    }
                    if (story.musicTitle.isNotBlank()) {
                        Text("🎵 ${story.musicTitle}", color = ModEmerald, fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider()
                    Text("👁 ${story.viewCount} ${strings.views}", fontWeight = FontWeight.Bold)
                    if (story.viewerNames.isNotEmpty()) {
                        Text(
                            text = story.viewerNames.values.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingStory = null }) { Text("OK") }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (storiesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ModEmerald)
            }
            is UiState.Error -> Text(storiesState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            is UiState.Success -> {
                if (storiesState.data.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(strings.emptyStories, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(storiesState.data, key = { it.id }) { story ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().clickable { viewingStory = story }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .border(2.5.dp, ModEmerald, CircleShape)
                                            .padding(3.dp)
                                    ) {
                                        ModAvatar(name = story.authorName, avatarBase64 = story.mediaData, size = 46.dp)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(story.authorName, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = story.caption.ifBlank { story.musicTitle.ifBlank { "📷 Photo Story" } },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "${story.viewCount} ${strings.views} • ${story.privacy}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ModEmerald
                                        )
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
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("create_story_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.newStory)
        }
    }
}
