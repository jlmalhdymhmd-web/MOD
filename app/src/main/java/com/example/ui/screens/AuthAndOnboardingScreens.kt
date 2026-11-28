package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.model.UserPrivate
import com.example.ui.components.CountryCodePickerDialog
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.ModAvatar
import com.example.ui.components.ModBrandLogo
import com.example.ui.components.SudaneseAccentBar
import com.example.ui.theme.ModEmerald
import com.example.ui.theme.ModEmeraldSoft
import com.example.ui.theme.ModObsidian
import com.example.util.AppLanguage
import com.example.util.CountryCodes
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.MediaEncodingHelper
import com.example.util.PendingPhoneRegistration
import com.example.util.SecurityHashHelper
import com.example.util.onGoogleSignInClicked
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun AuthScreen(
    onAuthSuccessWithPending: (PendingPhoneRegistration?) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { runCatching { CredentialManager.create(context) }.getOrNull() }
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    var selectedCountry by remember { mutableStateOf(CountryCodes.all.first()) } // Sudan +249 default
    var showCountryPicker by remember { mutableStateOf(false) }
    var phoneDigits by remember { mutableStateOf("") }
    var pinDigits by remember { mutableStateOf("") }

    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showForgotPinHelp by remember { mutableStateOf(false) }

    if (showCountryPicker) {
        CountryCodePickerDialog(
            onSelect = {
                selectedCountry = it
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false }
        )
    }

    if (showForgotPinHelp) {
        AlertDialog(
            onDismissRequest = { showForgotPinHelp = false },
            title = { Text(strings.forgotPinBtn, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = if (lang == AppLanguage.AR) {
                        "لاستعادة رمز الدخول السري مجاناً، سجّل الدخول عبر حساب Google المرتبط بحسابك ثم اضغط (نسيت رمز الدخول؟) في شاشة الرمز لإعادة تعيينه عبر البريد الاحتياطي."
                    } else {
                        "To recover your 6-digit Security PIN for free, sign in with your linked Google account and tap Forgot Security PIN on the PIN lock screen to verify your backup email and set a new PIN."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotPinHelp = false
                        isBusy = true
                        errorMessage = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isBusy = false
                                onAuthSuccessWithPending(null)
                            },
                            onAuthError = { msg ->
                                isBusy = false
                                errorMessage = msg
                            },
                            onAuthCancelled = { isBusy = false },
                            scope = scope
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) {
                    Text(strings.signInWithGoogle, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotPinHelp = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModBrandLogo(size = 40.dp)
                OutlinedButton(
                    onClick = onToggleLanguage,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("auth_language_toggle")
                ) {
                    Icon(Icons.Default.Language, contentDescription = strings.languageLabel, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (lang == AppLanguage.AR) "English" else "العربية")
                }
            }

            Spacer(Modifier.height(12.dp))
            SudaneseAccentBar()
            Spacer(Modifier.height(18.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sudan_welcome_art),
                        contentDescription = strings.welcomeTitle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = ModEmeraldSoft,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                text = if (lang == AppLanguage.AR) "✨ مجاني 100% على Spark Plan — بدون رسوم SMS" else "✨ 100% Free Spark Plan — Zero SMS Fees",
                                color = ModObsidian,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.welcomeTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.welcomeSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))

                        // Global Country Code Picker + Phone Number
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showCountryPicker = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(56.dp)
                                    .testTag("auth_country_picker_button")
                            ) {
                                Text("${selectedCountry.flag} ${selectedCountry.dialCode}", fontWeight = FontWeight.Bold)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                            OutlinedTextField(
                                value = phoneDigits,
                                onValueChange = { phoneDigits = it.filter { c -> c.isDigit() }.take(15) },
                                label = { Text(strings.phoneNumberLabel) },
                                placeholder = { Text("912345678") },
                                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = ModEmerald) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_phone_input")
                            )
                        }
                        Spacer(Modifier.height(12.dp))

                        // 6-Digit Security PIN
                        OutlinedTextField(
                            value = pinDigits,
                            onValueChange = { pinDigits = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text(strings.securityPinLabel) },
                            placeholder = { Text("••••••") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = ModEmerald) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_pin_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { showForgotPinHelp = true }) {
                                Text(strings.forgotPinBtn, color = ModEmerald, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Button(
                            onClick = {
                                val cleanedPhone = phoneDigits.filter { it.isDigit() }.trimStart('0')
                                if (cleanedPhone.length < 7) {
                                    errorMessage = if (lang == AppLanguage.AR) "أدخل رقم هاتف صحيحاً" else "Please enter a valid phone number"
                                    return@Button
                                }
                                if (pinDigits.length != 6) {
                                    errorMessage = if (lang == AppLanguage.AR) "أدخل رمز أمان مكون من 6 أرقام" else "Please enter a 6-digit Security PIN"
                                    return@Button
                                }
                                val pending = PendingPhoneRegistration(
                                    countryCode = selectedCountry.dialCode,
                                    phoneDigits = cleanedPhone,
                                    pinDigits = pinDigits
                                )
                                isBusy = true
                                errorMessage = null
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isBusy = false
                                        onAuthSuccessWithPending(pending)
                                    },
                                    onAuthError = { msg ->
                                        isBusy = false
                                        errorMessage = msg
                                    },
                                    onAuthCancelled = { isBusy = false },
                                    scope = scope
                                )
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("auth_continue_phone_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ModEmerald,
                                contentColor = Color.White
                            )
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
                            } else {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.continuePhoneBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = errorMessage!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f))
                            Text(
                                text = if (lang == AppLanguage.AR) "  أو  " else "  OR  ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))

                        GoogleSignInButton(
                            onAuthSuccess = {
                                errorMessage = null
                                onAuthSuccessWithPending(null)
                            },
                            onAuthError = { msg -> errorMessage = msg }
                        )

                        Spacer(Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = ModEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (lang == AppLanguage.AR) "حماية مجانية عبر Google ورمز PIN المشفّر" else "Free Firebase Auth via Google & Salted PIN",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSetupScreen(
    initialName: String,
    initialEmail: String,
    pendingRegistration: PendingPhoneRegistration?,
    onSaveProfile: (
        username: String,
        displayName: String,
        firstName: String,
        lastName: String,
        bio: String,
        phone: String,
        countryCode: String,
        avatarBase64: String?,
        twoFactorEnabled: Boolean,
        twoFactorPin: String,
        backupEmail: String
    ) -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    val matchedCountry = remember(pendingRegistration?.countryCode) {
        val code = pendingRegistration?.countryCode ?: "+249"
        CountryCodes.all.firstOrNull { it.dialCode == code } ?: CountryCodes.all.first()
    }
    var selectedCountry by remember { mutableStateOf(matchedCountry) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf(pendingRegistration?.phoneDigits.orEmpty()) }

    val nameParts = remember(initialName) { initialName.trim().split(" ", limit = 2) }
    var firstName by remember { mutableStateOf(nameParts.getOrNull(0).orEmpty()) }
    var lastName by remember { mutableStateOf(nameParts.getOrNull(1).orEmpty()) }
    var username by remember {
        mutableStateOf(
            initialEmail.substringBefore("@").replace(Regex("[^a-zA-Z0-9_]"), "_").lowercase().take(18)
        )
    }
    var bio by remember { mutableStateOf(if (lang == AppLanguage.AR) "مرحباً بكم في حسابي على MOOD 🇸🇩" else "Hello on MOOD 🇸🇩") }
    var backupEmail by remember { mutableStateOf(initialEmail) }
    var avatarBase64 by remember { mutableStateOf<String?>(null) }
    var twoFactorEnabled by remember { mutableStateOf(pendingRegistration?.pinDigits?.length == 6) }
    var twoFactorPin by remember { mutableStateOf(pendingRegistration?.pinDigits.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            avatarBase64 = MediaEncodingHelper.compressUriImageToBase64(context, uri, maxBytes = 90_000)
        }
    }

    if (showCountryPicker) {
        CountryCodePickerDialog(
            onSelect = {
                selectedCountry = it
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false }
        )
    }

    val previewName = listOf(firstName.trim(), lastName.trim()).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "MOOD" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModBrandLogo(size = 36.dp)
                Row {
                    IconButton(onClick = onToggleLanguage) {
                        Icon(Icons.Default.Language, contentDescription = strings.languageLabel)
                    }
                    TextButton(onClick = onSignOut) {
                        Text(strings.signOut, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            SudaneseAccentBar()
            Spacer(Modifier.height(18.dp))

            Column(modifier = Modifier.widthIn(max = 560.dp)) {
                Text(
                    text = strings.setupProfileTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("setup_avatar_picker")
                ) {
                    ModAvatar(name = previewName, avatarBase64 = avatarBase64, size = 88.dp)
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(ModEmerald)
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = "Pick avatar", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (!pendingRegistration?.phoneDigits.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ModEmeraldSoft.copy(alpha = 0.5f))
                            .padding(10.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ModEmerald)
                        Text(
                            "${strings.otpVerified}: ${selectedCountry.dialCode}$phone",
                            color = ModObsidian,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showCountryPicker = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("country_code_button")
                        ) {
                            Text("${selectedCountry.flag} ${selectedCountry.dialCode}", fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(15) },
                            label = { Text(strings.phoneNumberLabel) },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = ModEmerald) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("phone_input")
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it.take(40) },
                        label = { Text(strings.firstNameLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("first_name_input")
                    )
                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it.take(40) },
                        label = { Text(strings.lastNameLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("last_name_input")
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.filter { c -> c.isLetterOrDigit() || c == '_' }.lowercase().take(30) },
                    label = { Text(strings.usernameLabel) },
                    prefix = { Text("@") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("username_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = backupEmail,
                    onValueChange = { backupEmail = it.trim().take(120) },
                    label = { Text(strings.backupEmailLabel) },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = ModEmerald) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("backup_email_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(250) },
                    label = { Text(strings.bioLabel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("bio_input")
                )

                Spacer(Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = ModEmerald)
                                Text(strings.securityPinLabel, fontWeight = FontWeight.SemiBold)
                            }
                            Switch(checked = twoFactorEnabled, onCheckedChange = { twoFactorEnabled = it })
                        }
                        if (twoFactorEnabled) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = twoFactorPin,
                                onValueChange = { twoFactorPin = it.filter { d -> d.isDigit() }.take(6) },
                                label = { Text(if (lang == AppLanguage.AR) "رمز الحماية PIN (6 أرقام)" else "Security PIN (6 digits)") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (!validationError.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        val cleanedPhone = phone.filter { it.isDigit() }.trimStart('0')
                        if (cleanedPhone.length < 7) {
                            validationError = if (lang == AppLanguage.AR) "يرجى إدخال رقم هاتف صحيح لاكتشاف أصدقائك" else "Enter a valid phone number so friends can find you"
                        } else if (firstName.isBlank()) {
                            validationError = if (lang == AppLanguage.AR) "يرجى إدخال الاسم الأول" else "Please enter your first name"
                        } else if (username.isNotBlank() && username.length < 3) {
                            validationError = if (lang == AppLanguage.AR) "اسم المستخدم يجب أن يكون 3 أحرف على الأقل أو اتركه فارغاً" else "Username must be 3+ chars or leave blank"
                        } else if (twoFactorEnabled && twoFactorPin.length < 6) {
                            validationError = if (lang == AppLanguage.AR) "أدخل رمز PIN من 6 أرقام" else "Enter a 6-digit Security PIN"
                        } else {
                            validationError = null
                            val fullName = listOf(firstName.trim(), lastName.trim()).filter { it.isNotBlank() }.joinToString(" ")
                            onSaveProfile(
                                username,
                                fullName,
                                firstName.trim(),
                                lastName.trim(),
                                bio,
                                cleanedPhone,
                                selectedCountry.dialCode,
                                avatarBase64,
                                twoFactorEnabled,
                                twoFactorPin,
                                backupEmail
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("complete_setup_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) {
                    Text(strings.completeSetupBtn, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun TwoFactorGateScreen(
    userPrivate: UserPrivate,
    onUnlocked: () -> Unit,
    onResetPinWithFreshAuth: (newPin: String, backupEmail: String?) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }

    if (showForgotDialog) {
        val lastSignIn = Firebase.auth.currentUser?.metadata?.lastSignInTimestamp ?: 0L
        var recentlyAuthenticated by remember {
            mutableStateOf((System.currentTimeMillis() - lastSignIn) <= 300_000L)
        }
        val expectedRecoveryEmail = userPrivate.backupEmail.ifBlank { userPrivate.email }
        val maskedEmail = remember(expectedRecoveryEmail) {
            if (expectedRecoveryEmail.contains("@")) {
                val local = expectedRecoveryEmail.substringBefore("@")
                val domain = expectedRecoveryEmail.substringAfter("@")
                "${local.take(2)}***@$domain"
            } else ""
        }
        var confirmEmail by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var resetError by remember { mutableStateOf<String?>(null) }
        var reAuthBusy by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text(strings.forgotPinBtn, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (recentlyAuthenticated) {
                        if (expectedRecoveryEmail.isNotBlank()) {
                            Text(
                                text = if (lang == AppLanguage.AR) {
                                    "أدخل البريد الاحتياطي المؤكد ($maskedEmail) ثم اختر رمز دخول جديد:"
                                } else {
                                    "Confirm your recovery email ($maskedEmail) and set a new 6-digit PIN:"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedTextField(
                                value = confirmEmail,
                                onValueChange = { confirmEmail = it.trim().take(120) },
                                label = { Text(strings.backupEmailLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = if (lang == AppLanguage.AR) {
                                    "تم التحقق من حسابك عبر Google. أدخل رمز دخول جديد من 6 أرقام:"
                                } else {
                                    "Google session verified. Enter a new 6-digit Security PIN (or leave blank to disable):"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text(if (lang == AppLanguage.AR) "رمز الدخول الجديد (6 أرقام)" else "New 6-digit PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            if (lang == AppLanguage.AR) {
                                "أعد توثيق حسابك عبر Google (مجاناً) لتأكيد الملكية وإعادة تعيين رمز الدخول السري."
                            } else {
                                "Re-verify your Google session (free) to reset your 6-digit Security PIN."
                            }
                        )
                    }
                    if (!resetError.isNullOrBlank()) {
                        Text(resetError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                if (recentlyAuthenticated) {
                    Button(
                        onClick = {
                            if (expectedRecoveryEmail.isNotBlank() && !confirmEmail.equals(expectedRecoveryEmail, ignoreCase = true)) {
                                resetError = if (lang == AppLanguage.AR) "البريد الاحتياطي غير مطابق" else "Recovery email does not match"
                            } else if (newPin.isNotEmpty() && newPin.length != 6) {
                                resetError = if (lang == AppLanguage.AR) "الرمز يجب أن يكون 6 أرقام" else "PIN must be 6 digits"
                            } else {
                                onResetPinWithFreshAuth(newPin, confirmEmail.ifBlank { null })
                                showForgotDialog = false
                                onUnlocked()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                    ) {
                        Text(strings.save, color = Color.White)
                    }
                } else {
                    Button(
                        onClick = {
                            reAuthBusy = true
                            resetError = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    reAuthBusy = false
                                    recentlyAuthenticated = true
                                },
                                onAuthError = {
                                    reAuthBusy = false
                                    resetError = it
                                },
                                onAuthCancelled = { reAuthBusy = false },
                                scope = scope
                            )
                        },
                        enabled = !reAuthBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                    ) {
                        Text(strings.signInWithGoogle, color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ModBrandLogo(size = 44.dp)
            Spacer(Modifier.height(24.dp))
            Icon(Icons.Default.Lock, contentDescription = null, tint = ModEmerald, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (lang == AppLanguage.AR) "قفل الأمان (MOOD PIN)" else "MOOD Security PIN",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter { c -> c.isDigit() }.take(6) },
                label = { Text(strings.securityPinLabel) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
            )
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(error!!, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    val ok = SecurityHashHelper.verifyUserPin(
                        pinSalt = userPrivate.pinSalt,
                        pinHash = userPrivate.pinHash,
                        legacyPlainPin = userPrivate.twoFactorPin,
                        candidatePin = pin
                    )
                    if (ok) {
                        onUnlocked()
                    } else {
                        error = if (lang == AppLanguage.AR) "الرمز غير صحيح" else "Incorrect PIN"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ModEmerald),
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().height(48.dp)
            ) {
                Text(if (lang == AppLanguage.AR) "فتح التطبيق" else "Unlock", color = Color.White)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TextButton(onClick = { showForgotDialog = true }) {
                    Text(strings.forgotPinBtn, color = ModEmerald, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onSignOut) {
                    Text(strings.signOut)
                }
            }
        }
    }
}
