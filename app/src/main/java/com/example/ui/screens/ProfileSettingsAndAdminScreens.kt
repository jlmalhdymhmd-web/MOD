package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AdminDashboardStats
import com.example.model.DirectChat
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.ui.components.CountryCodePickerDialog
import com.example.ui.components.ModAvatar
import com.example.ui.components.ModBrandLogo
import com.example.ui.components.SudaneseAccentBar
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.ModEmerald
import com.example.ui.theme.ModEmeraldSoft
import com.example.ui.theme.ModGold
import com.example.ui.theme.ModObsidian
import com.example.util.AppLanguage
import com.example.util.CountryCodes
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.MediaEncodingHelper
import com.example.viewmodel.ModViewModel

@Composable
fun SettingsAndProfileTab(
    viewModel: ModViewModel,
    userPrivate: UserPrivate,
    chats: List<DirectChat>,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    val directoryState by viewModel.directoryState.collectAsStateWithLifecycle()
    val adminUnlocked by viewModel.adminPasscodeUnlocked.collectAsStateWithLifecycle()
    val isAdminCapable by viewModel.isAdminCapable.collectAsStateWithLifecycle()
    val myDirectory = (directoryState as? UiState.Success)?.data?.firstOrNull { it.userId == userPrivate.userId }

    var showEditProfile by remember { mutableStateOf(false) }
    var showChangePhone by remember { mutableStateOf(false) }
    var show2faDialog by remember { mutableStateOf(false) }
    var showBackupEmailDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var cacheBytes by remember { mutableLongStateOf(MediaEncodingHelper.calculateCacheSizeBytes(context)) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.showFeedback(
            if (granted) {
                if (lang == AppLanguage.AR) "تم تفعيل إشعارات MOOD" else "MOOD notifications enabled"
            } else {
                if (lang == AppLanguage.AR) "لم يتم منح إذن الإشعارات" else "Notification permission denied"
            }
        )
    }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val b64 = MediaEncodingHelper.compressUriImageToBase64(context, uri, maxBytes = 90_000)
            if (b64 != null) {
                viewModel.saveUserProfile(
                    username = userPrivate.username,
                    displayName = userPrivate.displayName,
                    firstName = userPrivate.firstName,
                    lastName = userPrivate.lastName,
                    bio = userPrivate.bio,
                    phone = userPrivate.phone,
                    countryCode = userPrivate.countryCode,
                    avatarKey = userPrivate.avatarKey,
                    avatarBase64 = b64,
                    twoFactorEnabled = userPrivate.twoFactorEnabled,
                    twoFactorPin = "",
                    backupEmail = userPrivate.backupEmail,
                    privacyLastSeen = userPrivate.privacyLastSeen,
                    privacyOnline = userPrivate.privacyOnline,
                    privacyAvatar = userPrivate.privacyAvatar,
                    privacyCalls = userPrivate.privacyCalls,
                    privacyStories = userPrivate.privacyStories
                )
            }
        }
    }

    if (showEditProfile) {
        var newName by remember { mutableStateOf(userPrivate.displayName) }
        var newUsername by remember { mutableStateOf(userPrivate.username) }
        var newBio by remember { mutableStateOf(userPrivate.bio) }
        var newBackupEmail by remember { mutableStateOf(userPrivate.backupEmail) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text(if (lang == AppLanguage.AR) "تعديل الملف الشخصي" else "Edit Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(60) },
                        label = { Text(strings.displayNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newUsername,
                        onValueChange = { newUsername = it.filter { c -> c.isLetterOrDigit() || c == '_' }.lowercase().take(30) },
                        label = { Text(strings.usernameLabel) },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newBackupEmail,
                        onValueChange = { newBackupEmail = it.trim().take(120) },
                        label = { Text(strings.backupEmailLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newBio,
                        onValueChange = { newBio = it.take(250) },
                        label = { Text(strings.bioLabel) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (lang == AppLanguage.AR) "تغيير الصورة الشخصية" else "Change Profile Photo")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank() && newUsername.length >= 3) {
                            val parts = newName.trim().split(" ", limit = 2)
                            viewModel.saveUserProfile(
                                username = newUsername,
                                displayName = newName,
                                firstName = parts.getOrNull(0).orEmpty(),
                                lastName = parts.getOrNull(1).orEmpty(),
                                bio = newBio,
                                phone = userPrivate.phone,
                                countryCode = userPrivate.countryCode,
                                avatarKey = userPrivate.avatarKey,
                                avatarBase64 = myDirectory?.avatarBase64,
                                twoFactorEnabled = userPrivate.twoFactorEnabled,
                                twoFactorPin = "",
                                backupEmail = newBackupEmail,
                                privacyLastSeen = userPrivate.privacyLastSeen,
                                privacyOnline = userPrivate.privacyOnline,
                                privacyAvatar = userPrivate.privacyAvatar,
                                privacyCalls = userPrivate.privacyCalls,
                                privacyStories = userPrivate.privacyStories
                            )
                            showEditProfile = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) { Text(strings.save, color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text(strings.cancel) } }
        )
    }

    if (showBackupEmailDialog) {
        var recoveryEmail by remember { mutableStateOf(userPrivate.backupEmail) }
        AlertDialog(
            onDismissRequest = { showBackupEmailDialog = false },
            title = { Text(strings.backupEmailLabel, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (lang == AppLanguage.AR) "أضف بريداً احتياطياً لاستعادة رمز الدخول السري PIN مجاناً عند نسيانه." else "Set a backup email to recover your 6-digit Security PIN for free if forgotten.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = recoveryEmail,
                        onValueChange = { recoveryEmail = it.trim().take(120) },
                        label = { Text(strings.backupEmailLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateBackupEmail(recoveryEmail)
                        showBackupEmailDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) { Text(strings.save, color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showBackupEmailDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showChangePhone) {
        var selectedCountry by remember {
            mutableStateOf(CountryCodes.all.firstOrNull { it.dialCode == userPrivate.countryCode } ?: CountryCodes.all.first())
        }
        var showCountryList by remember { mutableStateOf(false) }
        var newPhone by remember { mutableStateOf(userPrivate.phone) }
        if (showCountryList) {
            CountryCodePickerDialog(
                onSelect = {
                    selectedCountry = it
                    showCountryList = false
                },
                onDismiss = { showCountryList = false }
            )
        }
        AlertDialog(
            onDismissRequest = { showChangePhone = false },
            title = { Text(strings.changePhone, fontWeight = FontWeight.Bold) },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { showCountryList = true }) {
                        Text("${selectedCountry.flag} ${selectedCountry.dialCode}")
                    }
                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = { newPhone = it.filter { c -> c.isDigit() }.take(15) },
                        label = { Text(strings.phoneNumberLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updatePhone(selectedCountry.dialCode, newPhone)
                        showChangePhone = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) { Text(strings.save, color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showChangePhone = false }) { Text(strings.cancel) } }
        )
    }

    if (show2faDialog) {
        var enabled by remember { mutableStateOf(userPrivate.twoFactorEnabled) }
        var pin by remember { mutableStateOf("") }
        var recoveryEmail by remember { mutableStateOf(userPrivate.backupEmail) }
        AlertDialog(
            onDismissRequest = { show2faDialog = false },
            title = { Text(strings.securityPinLabel, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (enabled) (if (lang == AppLanguage.AR) "مفعّل" else "Enabled") else (if (lang == AppLanguage.AR) "معطّل" else "Disabled"))
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    if (enabled) {
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = it.filter { d -> d.isDigit() }.take(6) },
                            label = { Text(if (lang == AppLanguage.AR) "رمز PIN جديد (6 أرقام)" else "New Security PIN (6 digits)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = recoveryEmail,
                            onValueChange = { recoveryEmail = it.trim().take(120) },
                            label = { Text(strings.backupEmailLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TextButton(
                            onClick = {
                                viewModel.resetTwoFactorPin(false, "", recoveryEmail)
                                show2faDialog = false
                            }
                        ) {
                            Text(strings.forgotPinBtn, color = ModEmerald)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!enabled || pin.length == 6) {
                            viewModel.resetTwoFactorPin(enabled, if (enabled) pin else "", recoveryEmail)
                            show2faDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) { Text(strings.save, color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { show2faDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showPrivacyDialog) {
        var lastSeen by remember { mutableStateOf(userPrivate.privacyLastSeen) }
        var online by remember { mutableStateOf(userPrivate.privacyOnline) }
        var avatar by remember { mutableStateOf(userPrivate.privacyAvatar) }
        var calls by remember { mutableStateOf(userPrivate.privacyCalls) }
        var stories by remember { mutableStateOf(userPrivate.privacyStories) }
        fun nextOpt(cur: String) = when (cur) {
            "EVERYONE" -> "CONTACTS"
            "CONTACTS" -> "NOBODY"
            else -> "EVERYONE"
        }

        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.privacy, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrivacyCycleRow(if (lang == AppLanguage.AR) "آخر ظهور" else "Last Seen", lastSeen) { lastSeen = nextOpt(lastSeen) }
                    PrivacyCycleRow(if (lang == AppLanguage.AR) "حالة الاتصال" else "Online Status", online) { online = nextOpt(online) }
                    PrivacyCycleRow(if (lang == AppLanguage.AR) "الصورة الشخصية" else "Profile Photo", avatar) { avatar = nextOpt(avatar) }
                    PrivacyCycleRow(if (lang == AppLanguage.AR) "من يتصل بي" else "Who Can Call", calls) { calls = nextOpt(calls) }
                    PrivacyCycleRow(if (lang == AppLanguage.AR) "الحالات" else "Stories Privacy", stories) { stories = nextOpt(stories) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveUserProfile(
                            username = userPrivate.username,
                            displayName = userPrivate.displayName,
                            firstName = userPrivate.firstName,
                            lastName = userPrivate.lastName,
                            bio = userPrivate.bio,
                            phone = userPrivate.phone,
                            countryCode = userPrivate.countryCode,
                            avatarKey = userPrivate.avatarKey,
                            avatarBase64 = myDirectory?.avatarBase64,
                            twoFactorEnabled = userPrivate.twoFactorEnabled,
                            twoFactorPin = "",
                            backupEmail = userPrivate.backupEmail,
                            privacyLastSeen = lastSeen,
                            privacyOnline = online,
                            privacyAvatar = avatar,
                            privacyCalls = calls,
                            privacyStories = stories
                        )
                        showPrivacyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) { Text(strings.save, color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showBlockedDialog) {
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            title = { Text(strings.blockedUsers, fontWeight = FontWeight.Bold) },
            text = {
                if (userPrivate.blockedUserIds.isEmpty()) {
                    Text(if (lang == AppLanguage.AR) "لا يوجد مستخدمون محظورون" else "No blocked users")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        userPrivate.blockedUserIds.forEach { uid ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(uid.take(14))
                                TextButton(onClick = { viewModel.toggleBlockUser(uid, currentlyBlocked = true) }) {
                                    Text(if (lang == AppLanguage.AR) "رفع الحظر" else "Unblock", color = ModEmerald)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBlockedDialog = false }) { Text(strings.cancel) } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ModAvatar(
                            name = userPrivate.displayName,
                            avatarBase64 = myDirectory?.avatarBase64,
                            size = 64.dp,
                            online = true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(userPrivate.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                VerifiedBadgeIcon(isVerified = (userPrivate.isPremium || userPrivate.verifiedBadge), size = 20.dp)
                            }
                            Text("@${userPrivate.username}", color = ModEmerald, fontWeight = FontWeight.SemiBold)
                            if (userPrivate.phone.isNotBlank()) {
                                Text("${userPrivate.countryCode} ${userPrivate.phone}", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp), tint = ModEmerald)
                                Text(
                                    text = "${myDirectory?.profileViews ?: userPrivate.profileViews} ${strings.views}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ModEmerald
                                )
                            }
                        }
                        IconButton(onClick = { showEditProfile = true }) {
                            Icon(Icons.Default.Edit, contentDescription = strings.edit, tint = ModEmerald)
                        }
                    }
                    if (userPrivate.bio.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(userPrivate.bio, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Wallet & Premium Cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ModObsidian),
                    modifier = Modifier.weight(1f).clickable { onOpenWallet() }
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = strings.wallet, tint = ModEmerald)
                        Column {
                            Text(strings.wallet, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("${userPrivate.walletBalance} 🪙", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ModEmeraldSoft.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).clickable { onOpenPremium() }
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = strings.premium, tint = if (userPrivate.isPremium) ModEmerald else ModGold)
                        Column {
                            Text(strings.premium, color = ModObsidian, fontWeight = FontWeight.Bold)
                            Text(userPrivate.premiumPlan, color = ModEmerald, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Only shown AFTER the owner unlocks the hidden Super-Admin passcode gate
        if (isAdminCapable && adminUnlocked) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ModEmeraldSoft.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenAdmin() }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = ModObsidian)
                        Text(strings.adminPanel, fontWeight = FontWeight.Bold, color = ModObsidian)
                    }
                }
            }
        }

        // Preferences & Settings List
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.DarkMode, contentDescription = null, tint = ModEmerald)
                            Text(strings.darkMode, fontWeight = FontWeight.SemiBold)
                        }
                        Switch(checked = isDarkTheme, onCheckedChange = { onToggleTheme() })
                    }
                    HorizontalDivider()
                    SettingActionRow(
                        icon = Icons.Default.Language,
                        title = strings.languageLabel,
                        subtitle = lang.displayName,
                        onClick = onToggleLanguage
                    )
                    HorizontalDivider()
                    SettingActionRow(
                        icon = Icons.Default.Phone,
                        title = strings.changePhone,
                        subtitle = "${userPrivate.countryCode} ${userPrivate.phone}".trim(),
                        onClick = { showChangePhone = true }
                    )
                    HorizontalDivider()
                    SettingActionRow(
                        icon = Icons.Default.Email,
                        title = strings.backupEmailLabel,
                        subtitle = userPrivate.backupEmail.ifBlank { if (lang == AppLanguage.AR) "غير محدد" else "Not set" },
                        onClick = { showBackupEmailDialog = true }
                    )
                    HorizontalDivider()
                    SettingActionRow(
                        icon = Icons.Default.VerifiedUser,
                        title = strings.securityPinLabel,
                        subtitle = if (userPrivate.twoFactorEnabled) "ON" else "OFF",
                        onClick = { show2faDialog = true }
                    )
                    HorizontalDivider()
                    SettingActionRow(
                        icon = Icons.Default.PrivacyTip,
                        title = strings.privacy,
                        subtitle = "${userPrivate.privacyLastSeen} • ${userPrivate.privacyStories}",
                        onClick = { showPrivacyDialog = true }
                    )
                    HorizontalDivider()
                    SettingActionRow(
                        icon = Icons.Default.Block,
                        title = strings.blockedUsers,
                        subtitle = "${userPrivate.blockedUserIds.size}",
                        onClick = { showBlockedDialog = true }
                    )
                    HorizontalDivider()
                    SettingActionRow(
                        icon = Icons.Default.Notifications,
                        title = strings.notifications,
                        subtitle = if (lang == AppLanguage.AR) "تفعيل تنبيهات الرسائل" else "Enable message alerts",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.showFeedback(if (lang == AppLanguage.AR) "الإشعارات مفعلة" else "Notifications active")
                            }
                        }
                    )
                    HorizontalDivider()
                    SettingActionRow(
                        icon = Icons.Default.CleaningServices,
                        title = strings.storageAndMedia,
                        subtitle = "${cacheBytes / 1024} KB — " + (if (lang == AppLanguage.AR) "اضغط لتنظيف الكاش" else "Tap to clear cache"),
                        onClick = {
                            MediaEncodingHelper.clearAppCache(context)
                            cacheBytes = MediaEncodingHelper.calculateCacheSizeBytes(context)
                            viewModel.showFeedback(if (lang == AppLanguage.AR) "تم مسح ذاكرة التخزين المؤقت" else "Cache cleared")
                        }
                    )
                }
            }
        }

        if (userPrivate.mutedChatIds.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (lang == AppLanguage.AR) "المحادثات المكتومة" else "Muted Chats",
                            fontWeight = FontWeight.Bold
                        )
                        userPrivate.mutedChatIds.forEach { cid ->
                            val chat = chats.firstOrNull { it.id == cid }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.NotificationsOff, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(chat?.lastMessage?.take(24) ?: cid.take(12))
                                }
                                TextButton(onClick = { viewModel.toggleMuteChat(cid, currentlyMuted = true) }) {
                                    Text(if (lang == AppLanguage.AR) "إلغاء الكتم" else "Unmute", color = ModEmerald)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PrivacyCycleRow(label: String, value: String, onCycle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCycle() }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontWeight = FontWeight.SemiBold)
        Text(value, color = ModEmerald, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SettingActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = ModEmerald)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: ModViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    val usersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val channelsState by viewModel.channelsState.collectAsStateWithLifecycle()
    val botsState by viewModel.botsState.collectAsStateWithLifecycle()
    val reportsState by viewModel.adminReportsState.collectAsStateWithLifecycle()
    val topUpsState by viewModel.adminTopUpsState.collectAsStateWithLifecycle()
    val allTxState by viewModel.adminAllTransactionsState.collectAsStateWithLifecycle()
    val allChatsState by viewModel.adminAllChatsState.collectAsStateWithLifecycle()
    val appConfigState by viewModel.appConfigState.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
    val channels = (channelsState as? UiState.Success)?.data.orEmpty()
    val bots = (botsState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val topUps = (topUpsState as? UiState.Success)?.data.orEmpty()
    val allTxs = (allTxState as? UiState.Success)?.data.orEmpty()
    val allChats = (allChatsState as? UiState.Success)?.data.orEmpty()
    val config = (appConfigState as? UiState.Success)?.data

    val revenueCoins = remember(allTxs) {
        allTxs.filter { it.txType == "PREMIUM_SUBSCRIPTION" || it.txType == "TOPUP" }.sumOf { it.amount }
    }

    val stats = AdminDashboardStats(
        totalUsers = users.size,
        totalGroups = groups.size,
        totalChannels = channels.size,
        totalBots = bots.size,
        activeChats = allChats.size,
        platformRevenueCoins = revenueCoins,
        openReports = reports.count { it.status == "OPEN" }
    )

    var maintenance by remember(config) { mutableStateOf(config?.maintenanceMode ?: false) }
    var regOpen by remember(config) { mutableStateOf(config?.registrationOpen ?: true) }
    var announcement by remember(config) { mutableStateOf(config?.announcement ?: "") }
    var maxLen by remember(config) { mutableStateOf((config?.maxMessageLength ?: 4000L).toString()) }

    var adjustTargetUser by remember { mutableStateOf<UserPrivate?>(null) }

    if (adjustTargetUser != null) {
        val target = adjustTargetUser!!
        var deltaStr by remember { mutableStateOf("500") }
        var isDeduct by remember { mutableStateOf(false) }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adjustTargetUser = null },
            title = { Text("${target.displayName} (${target.walletBalance} 🪙)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isDeduct) (if (lang == AppLanguage.AR) "خصم رصيد" else "Deduct Coins") else (if (lang == AppLanguage.AR) "إضافة رصيد" else "Add Coins"))
                        Switch(checked = isDeduct, onCheckedChange = { isDeduct = it })
                    }
                    OutlinedTextField(
                        value = deltaStr,
                        onValueChange = { deltaStr = it.filter { c -> c.isDigit() }.take(7) },
                        label = { Text(strings.moodCoins) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(120) },
                        label = { Text(if (lang == AppLanguage.AR) "السبب" else "Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = deltaStr.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            viewModel.adminAdjustUserBalance(target, if (isDeduct) -amt else amt, reason)
                            adjustTargetUser = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) {
                    Text(strings.save, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { adjustTargetUser = null }) { Text(strings.cancel) }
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
                            ModBrandLogo(size = 28.dp, showWordmark = false)
                            Text(strings.adminPanel, fontWeight = FontWeight.Bold)
                        }
                    }
                )
                SudaneseAccentBar()
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(strings.totalUsers, stats.totalUsers.toString(), Modifier.weight(1f))
                    StatTile(strings.activeChats, stats.activeChats.toString(), Modifier.weight(1f))
                    StatTile(strings.platformRevenue, "${stats.platformRevenueCoins} 🪙", Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatTile(strings.totalGroups, stats.totalGroups.toString(), Modifier.weight(1f))
                    StatTile(strings.totalChannels, stats.totalChannels.toString(), Modifier.weight(1f))
                    StatTile(strings.openReports, stats.openReports.toString(), Modifier.weight(1f))
                }
            }

            // Wallet Top-Up Approval Queue
            item {
                Text(
                    text = if (lang == AppLanguage.AR) "طلبات شحن المحفظة (${topUps.count { it.status == "PENDING" }} قيد الانتظار)" else "Wallet Top-Up Requests (${topUps.count { it.status == "PENDING" }} pending)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(topUps, key = { it.id }) { req ->
                val bmp = remember(req.receiptImageBase64) { MediaEncodingHelper.decodeBase64ToImageBitmap(req.receiptImageBase64) }
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${req.displayName} (@${req.username})", fontWeight = FontWeight.Bold)
                            Text("${req.amount} 🪙", color = ModEmerald, fontWeight = FontWeight.ExtraBold)
                        }
                        Text("${req.paymentMethod} • Ref: ${req.referenceNumber} • ${req.status}", style = MaterialTheme.typography.labelSmall)
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = "Receipt",
                                modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        if (req.status == "PENDING") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.adminApproveOrRejectTopUp(req, true, "Approved by MOOD Admin") },
                                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (lang == AppLanguage.AR) "موافقة وشحن" else "Approve", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.adminApproveOrRejectTopUp(req, false, "Invalid receipt") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (lang == AppLanguage.AR) "رفض" else "Reject", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            // Global Config & Broadcast Announcement
            item {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (lang == AppLanguage.AR) "إعدادات المنصة والإعلانات العامة" else "Global Platform Config & Announcements",
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (lang == AppLanguage.AR) "وضع الصيانة" else "Maintenance Mode")
                            Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (lang == AppLanguage.AR) "فتح التسجيل" else "Registration Open")
                            Switch(checked = regOpen, onCheckedChange = { regOpen = it })
                        }
                        OutlinedTextField(
                            value = announcement,
                            onValueChange = { announcement = it.take(300) },
                            label = { Text(if (lang == AppLanguage.AR) "إعلان عام لجميع المستخدمين" else "Global Banner Announcement") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = maxLen,
                            onValueChange = { maxLen = it.filter { c -> c.isDigit() }.take(5) },
                            label = { Text(if (lang == AppLanguage.AR) "الحد الأقصى لطول الرسالة" else "Max Message Length") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                viewModel.adminSaveAppConfig(
                                    maintenanceMode = maintenance,
                                    registrationOpen = regOpen,
                                    announcement = announcement,
                                    maxMessageLength = maxLen.toLongOrNull()?.coerceIn(100L, 10000L) ?: 4000L
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ModEmerald),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.save, color = Color.White)
                        }
                    }
                }
            }

            // Users Moderation, Balance & Premium Control
            item {
                Text(
                    text = if (lang == AppLanguage.AR) "إدارة المستخدمين والأرصدة والتوثيق" else "Users, Balances & Premium Badges",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(users, key = { it.userId }) { u ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${u.displayName} (@${u.username})", fontWeight = FontWeight.Bold)
                                    VerifiedBadgeIcon(isVerified = (u.isPremium || u.verifiedBadge), size = 16.dp)
                                }
                                Text("${u.countryCode} ${u.phone} • ${u.walletBalance} 🪙 • ${u.premiumPlan}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { adjustTargetUser = u },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (lang == AppLanguage.AR) "رصيد ±" else "Coins ±")
                            }
                            OutlinedButton(
                                onClick = { viewModel.adminSetUserPremium(u.userId, !u.isPremium, "VIP") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (u.isPremium) (if (lang == AppLanguage.AR) "إلغاء VIP" else "Revoke VIP") else (if (lang == AppLanguage.AR) "منح VIP" else "Grant VIP"),
                                    color = ModEmerald
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.adminSetUserBanned(u.userId, !u.banned) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (u.banned) (if (lang == AppLanguage.AR) "رفع الحظر" else "Unban") else (if (lang == AppLanguage.AR) "حظر" else "Ban"),
                                    color = if (u.banned) ModEmerald else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Reports Queue
            item {
                Text(
                    text = strings.openReports,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(reports, key = { it.id }) { r ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${r.targetType}: ${r.targetId.take(16)} • ${r.status}", fontWeight = FontWeight.Bold)
                        Text(r.reason, style = MaterialTheme.typography.bodySmall)
                        if (r.status == "OPEN") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { viewModel.adminResolveReport(r.id, "RESOLVED") }) {
                                    Text("Resolve", color = ModEmerald)
                                }
                                TextButton(onClick = { viewModel.adminResolveReport(r.id, "DISMISSED") }) {
                                    Text("Dismiss")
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
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ModEmerald)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
