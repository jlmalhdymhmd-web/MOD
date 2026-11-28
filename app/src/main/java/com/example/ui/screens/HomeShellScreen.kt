package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.core.content.ContextCompat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.BroadcastChannel
import com.example.model.CallRecord
import com.example.model.DirectChat
import com.example.model.DirectoryUser
import com.example.model.GroupRoom
import com.example.model.SmartBot
import com.example.model.StoryItem
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.ui.components.ActiveCallBanner
import com.example.ui.components.ModAvatar
import com.example.ui.components.ModBrandLogo
import com.example.ui.components.SudaneseAccentBar
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.ModEmerald
import com.example.ui.theme.ModEmeraldBright
import com.example.ui.theme.ModEmeraldSoft
import com.example.ui.theme.ModGold
import com.example.ui.theme.ModObsidian
import com.example.util.AppLanguage
import com.example.util.DiscoveredFriend
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.viewmodel.ModAiViewModel
import com.example.viewmodel.ModViewModel

enum class HomeTab(val tag: String) {
    CHATS("tab_chats"),
    CONTACTS("tab_contacts"),
    GROUPS("tab_groups"),
    CHANNELS("tab_channels"),
    STORIES("tab_stories"),
    BOTS("tab_bots"),
    CALLS("tab_calls"),
    SETTINGS("tab_settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeShellScreen(
    viewModel: ModViewModel,
    aiViewModel: ModAiViewModel,
    userPrivate: UserPrivate,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenChat: (DirectChat) -> Unit,
    onOpenGroup: (GroupRoom) -> Unit,
    onOpenChannel: (BroadcastChannel) -> Unit,
    onOpenBot: (SmartBot) -> Unit,
    onOpenModAi: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var activeTab by remember { mutableStateOf(HomeTab.CHATS) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showHiddenAdminDialog by remember { mutableStateOf(false) }

    var hasContactsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
        if (granted) {
            viewModel.syncDeviceContacts(context, userPrivate.countryCode)
            viewModel.showFeedback(
                if (lang == AppLanguage.AR) "تمت مزامنة جهات الاتصال بنجاح" else "Contacts synced successfully"
            )
        } else {
            viewModel.showFeedback(
                if (lang == AppLanguage.AR) "يمكنك تفعيل إذن جهات الاتصال لاحقاً لاكتشاف أصدقائك" else "Enable Contacts permission anytime to discover friends"
            )
        }
    }

    LaunchedEffect(hasContactsPermission, userPrivate.countryCode) {
        if (hasContactsPermission) {
            viewModel.syncDeviceContacts(context, userPrivate.countryCode)
        }
    }

    val directoryState by viewModel.directoryState.collectAsStateWithLifecycle()
    val discoveredFriends by viewModel.discoveredContactsState.collectAsStateWithLifecycle()
    val contactsSyncBusy by viewModel.contactsSyncBusy.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val channelsState by viewModel.channelsState.collectAsStateWithLifecycle()
    val botsState by viewModel.botsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val callsState by viewModel.callsState.collectAsStateWithLifecycle()
    val appConfigState by viewModel.appConfigState.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val callSeconds by viewModel.callSeconds.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    val requestOrSyncContacts: () -> Unit = {
        if (hasContactsPermission) {
            viewModel.syncDeviceContacts(context, userPrivate.countryCode)
        } else {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    if (showHiddenAdminDialog) {
        HiddenAdminPasscodeDialog(
            viewModel = viewModel,
            onDismiss = { showHiddenAdminDialog = false },
            onUnlocked = {
                showHiddenAdminDialog = false
                onOpenAdmin()
            }
        )
    }

    if (showSearchDialog) {
        GlobalSearchDialog(
            users = (directoryState as? UiState.Success)?.data.orEmpty(),
            groups = (groupsState as? UiState.Success)?.data.orEmpty(),
            channels = (channelsState as? UiState.Success)?.data.orEmpty(),
            bots = (botsState as? UiState.Success)?.data.orEmpty(),
            onDismiss = { showSearchDialog = false },
            onSecretAdminCommand = {
                showSearchDialog = false
                showHiddenAdminDialog = true
            },
            onSelectUser = { user ->
                showSearchDialog = false
                viewModel.recordProfileView(user.userId)
                viewModel.openDirectChat(userPrivate.displayName, user.userId, user.displayName) { id ->
                    val chat = DirectChat(
                        id = id,
                        userId = userPrivate.userId,
                        participantIds = listOf(userPrivate.userId, user.userId),
                        participantNames = mapOf(userPrivate.userId to userPrivate.displayName, user.userId to user.displayName)
                    )
                    onOpenChat(chat)
                }
            },
            onSelectGroup = {
                showSearchDialog = false
                onOpenGroup(it)
            },
            onSelectChannel = {
                showSearchDialog = false
                onOpenChannel(it)
            },
            onSelectBot = {
                showSearchDialog = false
                onOpenBot(it)
            }
        )
    }

    val navItems: List<Triple<HomeTab, String, ImageVector>> = listOf(
        Triple(HomeTab.CHATS, strings.chats, Icons.AutoMirrored.Filled.Chat),
        Triple(HomeTab.CONTACTS, strings.contacts, Icons.Default.Contacts),
        Triple(HomeTab.GROUPS, strings.groups, Icons.Default.Group),
        Triple(HomeTab.CHANNELS, strings.channels, Icons.Default.Campaign),
        Triple(HomeTab.STORIES, strings.stories, Icons.Default.WifiTethering),
        Triple(HomeTab.BOTS, strings.bots, Icons.Default.SmartToy),
        Triple(HomeTab.CALLS, strings.calls, Icons.Default.Call),
        Triple(HomeTab.SETTINGS, strings.settings, Icons.Default.Settings)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Spacer(Modifier.height(12.dp))
                    ModBrandLogo(
                        size = 34.dp,
                        showWordmark = false,
                        onHiddenTrigger = { showHiddenAdminDialog = true }
                    )
                    Spacer(Modifier.height(12.dp))
                    navItems.forEach { (tab, label, icon) ->
                        NavigationRailItem(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Column(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface)
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ModBrandLogo(
                                        size = 34.dp,
                                        onHiddenTrigger = { showHiddenAdminDialog = true }
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showSearchDialog = true },
                                    modifier = Modifier.testTag("global_search_button")
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = strings.searchHint)
                                }
                                IconButton(
                                    onClick = onOpenWallet,
                                    modifier = Modifier.testTag("open_wallet_button")
                                ) {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = strings.wallet, tint = ModEmerald)
                                }
                                IconButton(
                                    onClick = onOpenModAi,
                                    modifier = Modifier.testTag("open_mod_ai_button")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = strings.modAi, tint = ModEmerald)
                                }
                                IconButton(onClick = onToggleLanguage) {
                                    Icon(Icons.Default.Language, contentDescription = strings.languageLabel)
                                }
                                IconButton(onClick = onToggleTheme) {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = strings.darkMode
                                    )
                                }
                            }
                        )
                        SudaneseAccentBar()
                        // All 8 MOD sections accessible right on Home
                        if (!useRail) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                navItems.forEach { (tab, label, icon) ->
                                    FilterChip(
                                        selected = activeTab == tab,
                                        onClick = { activeTab = tab },
                                        label = { Text(label) },
                                        leadingIcon = {
                                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ModEmerald,
                                            selectedLabelColor = Color.White,
                                            selectedLeadingIconColor = Color.White
                                        ),
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        val bottomTabs = listOf(
                            Triple(HomeTab.CHATS, strings.chats, Icons.AutoMirrored.Filled.Chat),
                            Triple(HomeTab.GROUPS, strings.groups, Icons.Default.Group),
                            Triple(HomeTab.CHANNELS, strings.channels, Icons.Default.Campaign),
                            Triple(HomeTab.STORIES, strings.stories, Icons.Default.WifiTethering),
                            Triple(HomeTab.SETTINGS, strings.settings, Icons.Default.Settings)
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            bottomTabs.forEach { (tab, label, icon) ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    val config = (appConfigState as? UiState.Success)?.data
                    if (config != null && config.announcement.isNotBlank()) {
                        Surface(
                            color = ModEmeraldSoft.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "📢 ${config.announcement}",
                                color = ModObsidian,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }

                    activeCall?.let { call ->
                        ActiveCallBanner(
                            call = call,
                            seconds = callSeconds,
                            onEndCall = { viewModel.endActiveCall() }
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (activeTab) {
                            HomeTab.CHATS -> ChatsListTab(
                                chatsState = chatsState,
                                directory = (directoryState as? UiState.Success)?.data.orEmpty(),
                                discoveredFriends = discoveredFriends,
                                hasContactsPermission = hasContactsPermission,
                                contactsSyncBusy = contactsSyncBusy,
                                userPrivate = userPrivate,
                                onSyncContacts = requestOrSyncContacts,
                                onStartChatWithPeer = { peer ->
                                    viewModel.recordProfileView(peer.userId)
                                    viewModel.openDirectChat(userPrivate.displayName, peer.userId, peer.displayName) { id ->
                                        onOpenChat(
                                            DirectChat(
                                                id = id,
                                                userId = userPrivate.userId,
                                                participantIds = listOf(userPrivate.userId, peer.userId),
                                                participantNames = mapOf(userPrivate.userId to userPrivate.displayName, peer.userId to peer.displayName)
                                            )
                                        )
                                    }
                                },
                                onOpenSavedMessages = {
                                    viewModel.openDirectChat(
                                        userPrivate.displayName,
                                        userPrivate.userId,
                                        strings.savedMessages
                                    ) { id ->
                                        onOpenChat(
                                            DirectChat(
                                                id = id,
                                                userId = userPrivate.userId,
                                                participantIds = listOf(userPrivate.userId),
                                                participantNames = mapOf(userPrivate.userId to strings.savedMessages)
                                            )
                                        )
                                    }
                                },
                                onOpenChat = onOpenChat,
                                onOpenModAi = onOpenModAi,
                                onOpenWallet = onOpenWallet,
                                onOpenPremium = onOpenPremium,
                                onGoContacts = { activeTab = HomeTab.CONTACTS }
                            )
                            HomeTab.CONTACTS -> ContactsTab(
                                directoryState = directoryState,
                                discoveredFriends = discoveredFriends,
                                hasContactsPermission = hasContactsPermission,
                                contactsSyncBusy = contactsSyncBusy,
                                userPrivate = userPrivate,
                                onSyncContacts = requestOrSyncContacts,
                                onStartChat = { peer ->
                                    viewModel.recordProfileView(peer.userId)
                                    viewModel.openDirectChat(userPrivate.displayName, peer.userId, peer.displayName) { id ->
                                        onOpenChat(
                                            DirectChat(
                                                id = id,
                                                userId = userPrivate.userId,
                                                participantIds = listOf(userPrivate.userId, peer.userId),
                                                participantNames = mapOf(userPrivate.userId to userPrivate.displayName, peer.userId to peer.displayName)
                                            )
                                        )
                                    }
                                },
                                onStartCall = { peer, callType ->
                                    viewModel.startCall(userPrivate.displayName, peer.userId, peer.displayName, callType)
                                },
                                onToggleBlock = { peer, blocked ->
                                    viewModel.toggleBlockUser(peer.userId, blocked)
                                }
                            )
                            HomeTab.GROUPS -> GroupsListTab(
                                groupsState = groupsState,
                                currentUid = userPrivate.userId,
                                onCreateGroup = { name, desc, isPub -> viewModel.createGroup(name, desc, isPub) },
                                onOpenGroup = { grp ->
                                    if (userPrivate.userId !in grp.memberIds) viewModel.joinGroup(grp)
                                    onOpenGroup(grp)
                                }
                            )
                            HomeTab.CHANNELS -> ChannelsListTab(
                                channelsState = channelsState,
                                currentUid = userPrivate.userId,
                                onCreateChannel = { name, desc, isPub -> viewModel.createChannel(name, desc, isPub) },
                                onToggleSubscribe = { viewModel.toggleSubscribeChannel(it) },
                                onOpenChannel = onOpenChannel
                            )
                            HomeTab.STORIES -> StoriesTab(
                                storiesState = storiesState,
                                userPrivate = userPrivate,
                                onCreateStory = { cap, type, media, music, bg, priv ->
                                    viewModel.createStory(userPrivate.displayName, cap, type, media, music, bg, priv)
                                },
                                onMarkViewed = { story -> viewModel.markStoryViewed(story, userPrivate.displayName) }
                            )
                            HomeTab.BOTS -> BotsTab(
                                botsState = botsState,
                                currentUid = userPrivate.userId,
                                onCreateBot = { user, name, desc, type, url, kw, resp ->
                                    viewModel.createBot(user, name, desc, type, url, kw, resp)
                                },
                                onToggleActive = { viewModel.toggleBotActive(it) },
                                onOpenBot = onOpenBot
                            )
                            HomeTab.CALLS -> CallsTab(
                                callsState = callsState,
                                currentUid = userPrivate.userId,
                                directory = (directoryState as? UiState.Success)?.data.orEmpty(),
                                onStartCall = { peerId, peerName, type ->
                                    viewModel.startCall(userPrivate.displayName, peerId, peerName, type)
                                }
                            )
                            HomeTab.SETTINGS -> SettingsAndProfileTab(
                                viewModel = viewModel,
                                userPrivate = userPrivate,
                                chats = (chatsState as? UiState.Success)?.data.orEmpty(),
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onToggleLanguage = onToggleLanguage,
                                onOpenWallet = onOpenWallet,
                                onOpenPremium = onOpenPremium,
                                onOpenAdmin = onOpenAdmin,
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatsListTab(
    chatsState: UiState<List<DirectChat>>,
    directory: List<DirectoryUser>,
    discoveredFriends: List<DiscoveredFriend>,
    hasContactsPermission: Boolean,
    contactsSyncBusy: Boolean,
    userPrivate: UserPrivate,
    onSyncContacts: () -> Unit,
    onStartChatWithPeer: (DirectoryUser) -> Unit,
    onOpenSavedMessages: () -> Unit,
    onOpenChat: (DirectChat) -> Unit,
    onOpenModAi: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenPremium: () -> Unit,
    onGoContacts: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Sudanese Hero Strip + MOOD AI Quick Launch Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenModAi() }
                        .testTag("mod_ai_banner_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_mod_hero_banner),
                            contentDescription = "MOOD Banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ModObsidian.copy(alpha = 0.55f))
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MOOD AI 🇸🇩",
                                    color = ModEmeraldBright,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (lang == AppLanguage.AR) "اسأل، ترجم، لخّص المحادثات، وأنشئ صوراً بالذكاء الاصطناعي" else "Ask, translate, summarize & generate AI images",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(ModEmerald),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = strings.modAi, tint = Color.White)
                            }
                        }
                    }
                }
            }

            // MOOD Wallet & MOOD Premium Quick Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ModObsidian),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenWallet() }
                            .testTag("home_wallet_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = strings.wallet, tint = ModEmeraldBright)
                            Column {
                                Text(strings.wallet, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Text("${userPrivate.walletBalance} 🪙", color = ModEmeraldBright, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ModEmeraldSoft.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenPremium() }
                            .testTag("home_premium_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = strings.premium, tint = if (userPrivate.isPremium) ModEmerald else ModGold)
                            Column {
                                Text(strings.premium, color = ModObsidian, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = if (userPrivate.isPremium) userPrivate.premiumPlan else (if (lang == AppLanguage.AR) "اشترك الآن" else "Upgrade"),
                                    color = ModEmerald,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // Saved Messages
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSavedMessages() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(ModEmerald),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Bookmark, contentDescription = strings.savedMessages, tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.savedMessages, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (lang == AppLanguage.AR) "ملاحظاتك وملفاتك الخاصة" else "Your personal cloud notes & media",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Automatic Contacts Discovery Banner / Matched Friends
            if (!hasContactsPermission) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = ModEmeraldSoft.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSyncContacts() }
                            .testTag("sync_contacts_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Contacts, contentDescription = null, tint = ModEmerald)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.syncContactsBtn, fontWeight = FontWeight.Bold, color = ModObsidian)
                                Text(
                                    text = if (lang == AppLanguage.AR) "اعثر على أصدقائك المسجلين برقم الهاتف تلقائياً" else "Automatically match friends using MOOD by phone number",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ModObsidian.copy(alpha = 0.78f)
                                )
                            }
                            Icon(Icons.Default.Sync, contentDescription = null, tint = ModEmerald)
                        }
                    }
                }
            } else if (discoveredFriends.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.syncedFriendsTitle} (${discoveredFriends.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = ModEmerald
                            )
                            TextButton(onClick = onSyncContacts, enabled = !contactsSyncBusy) {
                                Text(if (lang == AppLanguage.AR) "تحديث" else "Refresh", color = ModEmerald)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            discoveredFriends.forEach { friend ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                    modifier = Modifier
                                        .width(132.dp)
                                        .clickable { onStartChatWithPeer(friend.directoryUser) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        ModAvatar(
                                            name = friend.directoryUser.displayName,
                                            avatarBase64 = friend.directoryUser.avatarBase64,
                                            size = 44.dp,
                                            online = friend.directoryUser.online && friend.directoryUser.showOnlineStatus
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = friend.contactName,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            VerifiedBadgeIcon(
                                                isVerified = (friend.directoryUser.isPremium || friend.directoryUser.verifiedBadge),
                                                size = 13.dp
                                            )
                                        }
                                        Text(
                                            text = "@${friend.directoryUser.username}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ModEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (chatsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ModEmerald)
                    }
                }
                is UiState.Error -> item {
                    Text(chatsState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val list = chatsState.data.filter { it.participantIds.size > 1 }
                    if (list.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(strings.emptyChats, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = onGoContacts,
                                        colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                                    ) {
                                        Text(strings.newChat, color = Color.White)
                                    }
                                }
                            }
                        }
                    } else {
                        items(list, key = { it.id }) { chat ->
                            val peerId = chat.participantIds.firstOrNull { it != userPrivate.userId } ?: userPrivate.userId
                            val peerDir = directory.firstOrNull { it.userId == peerId }
                            val peerName = chat.participantNames[peerId] ?: peerDir?.displayName ?: "MOOD User"
                            val isTyping = !chat.typingUserId.isNullOrBlank() && chat.typingUserId != userPrivate.userId
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenChat(chat) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ModAvatar(name = peerName, avatarBase64 = peerDir?.avatarBase64, online = true)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(peerName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            VerifiedBadgeIcon(isVerified = (peerDir?.isPremium == true || peerDir?.verifiedBadge == true), size = 16.dp)
                                        }
                                        Text(
                                            text = if (isTyping) strings.typing else chat.lastMessage.ifBlank { "..." },
                                            color = if (isTyping) ModEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
            onClick = onGoContacts,
            containerColor = ModEmerald,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("new_chat_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.newChat)
        }
    }
}

@Composable
private fun ContactsTab(
    directoryState: UiState<List<DirectoryUser>>,
    discoveredFriends: List<DiscoveredFriend>,
    hasContactsPermission: Boolean,
    contactsSyncBusy: Boolean,
    userPrivate: UserPrivate,
    onSyncContacts: () -> Unit,
    onStartChat: (DirectoryUser) -> Unit,
    onStartCall: (DirectoryUser, String) -> Unit,
    onToggleBlock: (DirectoryUser, Boolean) -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    val discoveredMap = remember(discoveredFriends) {
        discoveredFriends.associateBy({ it.directoryUser.userId }, { it.contactName })
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text(if (lang == AppLanguage.AR) "ابحث بالاسم أو @username..." else "Search by name or @username...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onSyncContacts,
            enabled = !contactsSyncBusy,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("contacts_tab_sync_button")
        ) {
            Icon(Icons.Default.Sync, contentDescription = null, tint = ModEmerald, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (hasContactsPermission) {
                    if (lang == AppLanguage.AR) "تحديث جهات الاتصال (${discoveredFriends.size} متطابق)" else "Refresh Contacts (${discoveredFriends.size} matched)"
                } else {
                    strings.syncContactsBtn
                },
                color = ModEmerald,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(12.dp))
        when (directoryState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ModEmerald)
            }
            is UiState.Error -> Text(directoryState.message, color = MaterialTheme.colorScheme.error)
            is UiState.Success -> {
                val users = directoryState.data.filter {
                    it.userId != userPrivate.userId &&
                        (query.isBlank() ||
                            it.displayName.contains(query, ignoreCase = true) ||
                            it.username.contains(query, ignoreCase = true) ||
                            (discoveredMap[it.userId]?.contains(query, ignoreCase = true) == true))
                }.sortedByDescending { discoveredMap.containsKey(it.userId) }

                if (users.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (lang == AppLanguage.AR) "لا يوجد مستخدمون آخرون ظاهرون حالياً. ادعُ أصدقاءك للانضمام لـ MOOD!" else "No other users in directory yet. Invite friends to join MOOD!",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(users, key = { it.userId }) { peer ->
                            val isBlocked = peer.userId in userPrivate.blockedUserIds
                            val contactMatchName = discoveredMap[peer.userId]
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (contactMatchName != null) ModEmeraldSoft.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier.fillMaxWidth().clickable { onStartChat(peer) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ModAvatar(
                                        name = peer.displayName,
                                        avatarBase64 = peer.avatarBase64,
                                        online = peer.online && peer.showOnlineStatus
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(peer.displayName, fontWeight = FontWeight.Bold)
                                            VerifiedBadgeIcon(isVerified = (peer.isPremium || peer.verifiedBadge), size = 16.dp)
                                        }
                                        if (contactMatchName != null) {
                                            Text(
                                                text = if (lang == AppLanguage.AR) "📱 في جهات اتصالك: $contactMatchName" else "📱 In your contacts: $contactMatchName",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ModEmerald,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text("@${peer.username} • ${peer.profileViews} ${strings.views}", style = MaterialTheme.typography.bodySmall, color = ModEmerald)
                                        if (peer.bio.isNotBlank()) {
                                            Text(peer.bio, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    IconButton(onClick = { onStartCall(peer, "VOICE") }) {
                                        Icon(Icons.Default.Call, contentDescription = strings.voiceCall, tint = ModEmerald)
                                    }
                                    IconButton(onClick = { onToggleBlock(peer, isBlocked) }) {
                                        Icon(
                                            Icons.Default.Block,
                                            contentDescription = "Block",
                                            tint = if (isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun GroupsListTab(
    groupsState: UiState<List<GroupRoom>>,
    currentUid: String,
    onCreateGroup: (String, String, Boolean) -> Unit,
    onOpenGroup: (GroupRoom) -> Unit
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
            title = { Text(strings.newGroup, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
                        label = { Text(if (lang == AppLanguage.AR) "اسم المجموعة" else "Group Name") },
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isPublic) strings.publicLabel else strings.privateLabel, fontWeight = FontWeight.SemiBold)
                        Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreateGroup(name, desc, isPublic)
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
        when (groupsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ModEmerald)
            }
            is UiState.Error -> Text(groupsState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            is UiState.Success -> {
                if (groupsState.data.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(strings.emptyGroups, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(groupsState.data, key = { it.id }) { grp ->
                            val isMember = currentUid in grp.memberIds
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().clickable { onOpenGroup(grp) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ModAvatar(name = grp.name)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(grp.name, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${grp.memberCount} ${strings.members} • ${grp.messageCount} msg • ${if (grp.visibility == "PUBLIC") strings.publicLabel else strings.privateLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ModEmerald
                                        )
                                        if (grp.description.isNotBlank()) {
                                            Text(grp.description, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    if (!isMember) {
                                        OutlinedButton(onClick = { onOpenGroup(grp) }) {
                                            Text(strings.joinGroup)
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
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag("create_group_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = strings.newGroup)
        }
    }
}

@Composable
private fun HiddenAdminPasscodeDialog(
    viewModel: ModViewModel,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val needSetup by viewModel.adminNeedInitialSetup.collectAsStateWithLifecycle()
    val isCapable by viewModel.isAdminCapable.collectAsStateWithLifecycle()
    var passcode by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.checkAdminSecretState()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = ModEmerald) },
        title = {
            Text(
                text = if (needSetup && isCapable) {
                    if (lang == AppLanguage.AR) "تعيين رمز المالك الرئيسي" else "Set Owner Master Passcode"
                } else {
                    if (lang == AppLanguage.AR) "بوابة المالك السرية" else "Owner Security Gate"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (needSetup && isCapable) {
                        if (lang == AppLanguage.AR) "أدخل رمزاً رئيسياً قوياً (6 أحرف على الأقل). سيتم تشفيره وحفظه ببصمة SHA-256 مملحة في السحابة."
                        else "Choose a master passcode (6+ chars). Stored securely as a salted SHA-256 hash in Firestore."
                    } else {
                        if (lang == AppLanguage.AR) "أدخل رمز الدخول السري للوحة تحكم المالك:"
                        else "Enter the master passcode to unlock Owner Controls:"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = passcode,
                    onValueChange = { passcode = it.take(32) },
                    label = { Text(if (lang == AppLanguage.AR) "الرمز السري" else "Master Passcode") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_passcode_input")
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.unlockOrInitializeAdminPasscode(
                        passcode = passcode,
                        onUnlocked = onUnlocked,
                        onError = { error = it }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ModEmerald),
                modifier = Modifier.testTag("admin_passcode_submit")
            ) {
                Text(if (lang == AppLanguage.AR) "تحقق" else "Unlock", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun GlobalSearchDialog(
    users: List<DirectoryUser>,
    groups: List<GroupRoom>,
    channels: List<BroadcastChannel>,
    bots: List<SmartBot>,
    onDismiss: () -> Unit,
    onSecretAdminCommand: () -> Unit,
    onSelectUser: (DirectoryUser) -> Unit,
    onSelectGroup: (GroupRoom) -> Unit,
    onSelectChannel: (BroadcastChannel) -> Unit,
    onSelectBot: (SmartBot) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val strings = LocalAppStrings.current

    LaunchedEffect(query) {
        if (query.trim().equals("/moodadmin", ignoreCase = true)) {
            onSecretAdminCommand()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.searchHint, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("global_search_input")
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val u = users.filter { query.isBlank() || it.displayName.contains(query, true) || it.username.contains(query, true) }
                    val g = groups.filter { query.isBlank() || it.name.contains(query, true) }
                    val c = channels.filter { query.isBlank() || it.name.contains(query, true) }
                    val b = bots.filter { query.isBlank() || it.displayName.contains(query, true) || it.username.contains(query, true) }

                    items(u, key = { "u_${it.userId}" }) { item ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onSelectUser(item) }.padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("👤 ${item.displayName} (@${item.username})", fontWeight = FontWeight.SemiBold)
                            VerifiedBadgeIcon(isVerified = (item.isPremium || item.verifiedBadge), size = 14.dp)
                        }
                        HorizontalDivider()
                    }
                    items(g, key = { "g_${it.id}" }) { item ->
                        Row(Modifier.fillMaxWidth().clickable { onSelectGroup(item) }.padding(6.dp)) {
                            Text("👥 ${item.name}", fontWeight = FontWeight.SemiBold)
                        }
                        HorizontalDivider()
                    }
                    items(c, key = { "c_${it.id}" }) { item ->
                        Row(Modifier.fillMaxWidth().clickable { onSelectChannel(item) }.padding(6.dp)) {
                            Text("📢 ${item.name}", fontWeight = FontWeight.SemiBold)
                        }
                        HorizontalDivider()
                    }
                    items(b, key = { "b_${it.id}" }) { item ->
                        Row(Modifier.fillMaxWidth().clickable { onSelectBot(item) }.padding(6.dp)) {
                            Text("🤖 ${item.displayName} (@${item.username})", fontWeight = FontWeight.SemiBold)
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
