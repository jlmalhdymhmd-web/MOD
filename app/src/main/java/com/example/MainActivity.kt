package com.example

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.model.BroadcastChannel
import com.example.model.DirectChat
import com.example.model.GroupRoom
import com.example.model.SmartBot
import com.example.model.UiState
import com.example.ui.components.ModBrandLogo
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BotChatScreen
import com.example.ui.screens.ChannelDetailScreen
import com.example.ui.screens.DirectChatDetailScreen
import com.example.ui.screens.GroupDetailScreen
import com.example.ui.screens.HomeShellScreen
import com.example.ui.screens.ModAiScreen
import com.example.ui.screens.PremiumScreen
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.TwoFactorGateScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.ModEmerald
import com.example.ui.theme.ModTheme
import com.example.util.AppLanguage
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.PendingPhoneRegistration
import com.example.util.SecurityHashHelper
import com.example.util.attemptAutoSignIn
import com.example.util.authStateFlow
import com.example.util.configureAppCheck
import com.example.util.signOutUser
import com.example.util.stringsFor
import com.example.viewmodel.ModAiViewModel
import com.example.viewmodel.ModViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.modPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "mod_prefs")
private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
private val KEY_LANGUAGE = stringPreferencesKey("app_language")

private const val ROUTE_HOME = "home"
private const val ROUTE_CHAT_DETAIL = "chat_detail/{chatId}"
private const val ROUTE_GROUP_DETAIL = "group_detail/{groupId}"
private const val ROUTE_CHANNEL_DETAIL = "channel_detail/{channelId}"
private const val ROUTE_BOT_CHAT = "bot_chat/{botId}"
private const val ROUTE_MOD_AI = "mod_ai"
private const val ROUTE_WALLET = "wallet"
private const val ROUTE_PREMIUM = "premium"
private const val ROUTE_ADMIN_DASHBOARD = "admin_dashboard"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { configureAppCheck(this, intent) }
        enableEdgeToEdge()
        setContent {
            ModRootApp()
        }
    }
}

@Composable
private fun ModRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { runCatching { CredentialManager.create(context) }.getOrNull() }
    val firebaseReady = remember {
        runCatching {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        }.getOrDefault(false)
    }

    val isDarkTheme by remember {
        context.modPrefsDataStore.data.map { it[KEY_DARK_THEME] ?: false }
    }.collectAsStateWithLifecycle(initialValue = false)

    val languageCode by remember {
        context.modPrefsDataStore.data.map { it[KEY_LANGUAGE] ?: AppLanguage.AR.code }
    }.collectAsStateWithLifecycle(initialValue = AppLanguage.AR.code)

    var activeThemeKey by remember { mutableStateOf("EMERALD_CLASSIC") }

    val appLang = if (languageCode == AppLanguage.EN.code) AppLanguage.EN else AppLanguage.AR
    val appStrings = remember(appLang) { stringsFor(appLang) }
    val layoutDirection = if (appLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val toggleTheme: () -> Unit = {
        scope.launch {
            context.modPrefsDataStore.edit { prefs ->
                prefs[KEY_DARK_THEME] = !isDarkTheme
            }
        }
    }

    val toggleLanguage: () -> Unit = {
        scope.launch {
            context.modPrefsDataStore.edit { prefs ->
                prefs[KEY_LANGUAGE] = if (appLang == AppLanguage.AR) AppLanguage.EN.code else AppLanguage.AR.code
            }
        }
    }

    CompositionLocalProvider(
        LocalAppLanguage provides appLang,
        LocalAppStrings provides appStrings,
        LocalLayoutDirection provides layoutDirection
    ) {
        ModTheme(darkTheme = isDarkTheme, themeKey = activeThemeKey) {
            if (!firebaseReady) {
                Scaffold { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        ModBrandLogo(size = 56.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = if (appLang == AppLanguage.AR) {
                                "تعذر تهيئة خدمات Firebase. تأكد من إعداد ملف google-services.json للتطبيق."
                            } else {
                                "Firebase services failed to initialize. Please verify app Firebase configuration."
                            },
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                ModFirebaseRootContent(
                    credentialManager = credentialManager,
                    isDarkTheme = isDarkTheme,
                    onThemeKeyChanged = { activeThemeKey = it },
                    onToggleTheme = toggleTheme,
                    onToggleLanguage = toggleLanguage
                )
            }
        }
    }
}

@Composable
private fun ModFirebaseRootContent(
    credentialManager: CredentialManager?,
    isDarkTheme: Boolean,
    onThemeKeyChanged: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = runCatching { Firebase.auth.currentUser }.getOrNull())

    LaunchedEffect(Unit) {
        val signedIn = runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
        if (!signedIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    LaunchedEffect(currentUser) {
        if (currentUser == null) {
            onThemeKeyChanged("EMERALD_CLASSIC")
        }
    }

    var pendingPhoneReg by remember { mutableStateOf<PendingPhoneRegistration?>(null) }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccessWithPending = { pending ->
                pendingPhoneReg = pending
            },
            onToggleLanguage = onToggleLanguage
        )
    } else {
        key(user.uid) {
            AuthenticatedModFlow(
                uid = user.uid,
                displayName = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
                pendingRegistration = pendingPhoneReg,
                onClearPendingRegistration = { pendingPhoneReg = null },
                isDarkTheme = isDarkTheme,
                onThemeKeyChanged = onThemeKeyChanged,
                onToggleTheme = onToggleTheme,
                onToggleLanguage = onToggleLanguage,
                onSignOut = {
                    pendingPhoneReg = null
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedModFlow(
    uid: String,
    displayName: String,
    email: String,
    pendingRegistration: PendingPhoneRegistration?,
    onClearPendingRegistration: () -> Unit,
    isDarkTheme: Boolean,
    onThemeKeyChanged: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val databaseId = remember { context.getString(R.string.firestore_database_id) }

    val modViewModel: ModViewModel = viewModel(
        key = uid,
        factory = ModViewModel.provideFactory(databaseId, uid, email)
    )
    val aiViewModel: ModAiViewModel = viewModel(
        key = "ai_$uid",
        factory = ModAiViewModel.provideFactory()
    )

    val userPrivateState by modViewModel.userPrivateState.collectAsStateWithLifecycle()
    val twoFactorUnlocked by modViewModel.twoFactorUnlocked.collectAsStateWithLifecycle()
    val isAdminCapable by modViewModel.isAdminCapable.collectAsStateWithLifecycle()
    val adminPasscodeUnlocked by modViewModel.adminPasscodeUnlocked.collectAsStateWithLifecycle()

    LaunchedEffect(userPrivateState, pendingRegistration) {
        val u = (userPrivateState as? UiState.Success)?.data
        if (u != null) {
            onThemeKeyChanged(u.selectedThemeKey)
            val enteredPin = pendingRegistration?.pinDigits.orEmpty()
            if (enteredPin.isNotBlank() && !twoFactorUnlocked) {
                if (SecurityHashHelper.verifyUserPin(u.pinSalt, u.pinHash, u.twoFactorPin, enteredPin)) {
                    modViewModel.unlockTwoFactor()
                    onClearPendingRegistration()
                }
            }
        }
    }

    when (val state = userPrivateState) {
        is UiState.Loading -> {
            Scaffold { innerPadding ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ModBrandLogo(size = 56.dp)
                        Spacer(Modifier.height(18.dp))
                        CircularProgressIndicator(color = ModEmerald)
                        Spacer(Modifier.height(8.dp))
                        Text(strings.loading, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        is UiState.Error -> {
            Scaffold { innerPadding ->
                Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    ModBrandLogo(size = 48.dp)
                    Spacer(Modifier.height(16.dp))
                    Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(onClick = onSignOut) {
                        Text(strings.signOut)
                    }
                }
            }
        }
        is UiState.Success -> {
            val userPrivate = state.data
            if (userPrivate == null) {
                ProfileSetupScreen(
                    initialName = displayName,
                    initialEmail = email,
                    pendingRegistration = pendingRegistration,
                    onSaveProfile = { username, name, firstName, lastName, bio, phone, dialCode, avatarB64, tfaEnabled, tfaPin, backupEmail ->
                        onClearPendingRegistration()
                        modViewModel.saveUserProfile(
                            username = username,
                            displayName = name,
                            firstName = firstName,
                            lastName = lastName,
                            bio = bio,
                            phone = phone,
                            countryCode = dialCode,
                            avatarKey = "emerald_diamond",
                            avatarBase64 = avatarB64,
                            twoFactorEnabled = tfaEnabled,
                            twoFactorPin = tfaPin,
                            backupEmail = backupEmail
                        )
                    },
                    onToggleLanguage = onToggleLanguage,
                    onSignOut = onSignOut
                )
            } else if (userPrivate.banned) {
                Scaffold { innerPadding ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        ModBrandLogo(size = 48.dp)
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = if (lang == AppLanguage.AR) "تم تعليق هذا الحساب من قبل إدارة MOOD" else "This account has been suspended by MOOD Administration",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onSignOut,
                            colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                        ) {
                            Text(strings.signOut, color = Color.White)
                        }
                    }
                }
            } else if (userPrivate.twoFactorEnabled && (userPrivate.pinHash.isNotBlank() || userPrivate.twoFactorPin.isNotBlank()) && !twoFactorUnlocked) {
                TwoFactorGateScreen(
                    userPrivate = userPrivate,
                    onUnlocked = {
                        onClearPendingRegistration()
                        modViewModel.unlockTwoFactor()
                    },
                    onResetPinWithFreshAuth = { newPin, recoveryEmail ->
                        modViewModel.resetTwoFactorPin(newPin.isNotEmpty(), newPin, recoveryEmail)
                    },
                    onSignOut = onSignOut
                )
            } else {
                val navController = rememberNavController()
                val chatsState by modViewModel.chatsState.collectAsStateWithLifecycle()
                val groupsState by modViewModel.groupsState.collectAsStateWithLifecycle()
                val channelsState by modViewModel.channelsState.collectAsStateWithLifecycle()
                val botsState by modViewModel.botsState.collectAsStateWithLifecycle()
                val directoryState by modViewModel.directoryState.collectAsStateWithLifecycle()

                val cachedChats = remember { mutableStateMapOf<String, DirectChat>() }
                val cachedGroups = remember { mutableStateMapOf<String, GroupRoom>() }
                val cachedChannels = remember { mutableStateMapOf<String, BroadcastChannel>() }
                val cachedBots = remember { mutableStateMapOf<String, SmartBot>() }

                val allChats = (chatsState as? UiState.Success)?.data.orEmpty()
                val allGroups = (groupsState as? UiState.Success)?.data.orEmpty()
                val allChannels = (channelsState as? UiState.Success)?.data.orEmpty()
                val allBots = (botsState as? UiState.Success)?.data.orEmpty()
                val directory = (directoryState as? UiState.Success)?.data.orEmpty()

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME
                ) {
                    composable(ROUTE_HOME) {
                        HomeShellScreen(
                            viewModel = modViewModel,
                            aiViewModel = aiViewModel,
                            userPrivate = userPrivate,
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = onToggleTheme,
                            onToggleLanguage = onToggleLanguage,
                            onOpenChat = { chat ->
                                cachedChats[chat.id] = chat
                                navController.navigate("chat_detail/${Uri.encode(chat.id)}")
                            },
                            onOpenGroup = { grp ->
                                cachedGroups[grp.id] = grp
                                navController.navigate("group_detail/${Uri.encode(grp.id)}")
                            },
                            onOpenChannel = { ch ->
                                cachedChannels[ch.id] = ch
                                navController.navigate("channel_detail/${Uri.encode(ch.id)}")
                            },
                            onOpenBot = { bot ->
                                cachedBots[bot.id] = bot
                                navController.navigate("bot_chat/${Uri.encode(bot.id)}")
                            },
                            onOpenModAi = { navController.navigate(ROUTE_MOD_AI) },
                            onOpenWallet = { navController.navigate(ROUTE_WALLET) },
                            onOpenPremium = { navController.navigate(ROUTE_PREMIUM) },
                            onOpenAdmin = {
                                if (isAdminCapable && adminPasscodeUnlocked) {
                                    navController.navigate(ROUTE_ADMIN_DASHBOARD)
                                }
                            },
                            onSignOut = onSignOut
                        )
                    }

                    composable(
                        route = ROUTE_CHAT_DETAIL,
                        arguments = listOf(navArgument("chatId") { type = NavType.StringType })
                    ) { backStack ->
                        val chatId = Uri.decode(backStack.arguments?.getString("chatId").orEmpty())
                        val chat = allChats.firstOrNull { it.id == chatId }
                            ?: cachedChats[chatId]
                            ?: DirectChat(
                                id = chatId,
                                userId = userPrivate.userId,
                                participantIds = listOf(userPrivate.userId),
                                participantNames = mapOf(userPrivate.userId to userPrivate.displayName)
                            )
                        DirectChatDetailScreen(
                            chat = chat,
                            userPrivate = userPrivate,
                            allChats = allChats,
                            viewModel = modViewModel,
                            aiViewModel = aiViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = ROUTE_GROUP_DETAIL,
                        arguments = listOf(navArgument("groupId") { type = NavType.StringType })
                    ) { backStack ->
                        val groupId = Uri.decode(backStack.arguments?.getString("groupId").orEmpty())
                        val group = allGroups.firstOrNull { it.id == groupId } ?: cachedGroups[groupId]
                        if (group != null) {
                            GroupDetailScreen(
                                group = group,
                                userPrivate = userPrivate,
                                directory = directory,
                                viewModel = modViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(
                        route = ROUTE_CHANNEL_DETAIL,
                        arguments = listOf(navArgument("channelId") { type = NavType.StringType })
                    ) { backStack ->
                        val channelId = Uri.decode(backStack.arguments?.getString("channelId").orEmpty())
                        val channel = allChannels.firstOrNull { it.id == channelId } ?: cachedChannels[channelId]
                        if (channel != null) {
                            ChannelDetailScreen(
                                channel = channel,
                                userPrivate = userPrivate,
                                viewModel = modViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(
                        route = ROUTE_BOT_CHAT,
                        arguments = listOf(navArgument("botId") { type = NavType.StringType })
                    ) { backStack ->
                        val botId = Uri.decode(backStack.arguments?.getString("botId").orEmpty())
                        val bot = allBots.firstOrNull { it.id == botId } ?: cachedBots[botId]
                        if (bot != null) {
                            BotChatScreen(
                                bot = bot,
                                aiViewModel = aiViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(ROUTE_MOD_AI) {
                        ModAiScreen(
                            aiViewModel = aiViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_WALLET) {
                        WalletScreen(
                            viewModel = modViewModel,
                            userPrivate = userPrivate,
                            onOpenPremium = { navController.navigate(ROUTE_PREMIUM) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_PREMIUM) {
                        PremiumScreen(
                            viewModel = modViewModel,
                            userPrivate = userPrivate,
                            onOpenWallet = { navController.navigate(ROUTE_WALLET) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_ADMIN_DASHBOARD) {
                        if (isAdminCapable && adminPasscodeUnlocked) {
                            AdminDashboardScreen(
                                viewModel = modViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
