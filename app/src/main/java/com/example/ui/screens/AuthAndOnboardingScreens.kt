package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.R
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
import com.example.util.sendPhoneVerificationCode
import com.example.util.verifyOtpAndSignIn
import com.google.firebase.Firebase
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    var selectedCountry by remember { mutableStateOf(CountryCodes.all.first()) } // Sudan +249 default
    var showCountryPicker by remember { mutableStateOf(false) }
    var phoneDigits by remember { mutableStateOf("") }

    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var otpCode by remember { mutableStateOf("") }
    var countdownSec by remember { mutableIntStateOf(0) }
    var resendSeed by remember { mutableIntStateOf(0) }

    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(verificationId, resendSeed) {
        if (verificationId != null) {
            countdownSec = 60
            while (countdownSec > 0) {
                delay(1000L)
                countdownSec -= 1
            }
        }
    }

    if (verificationId != null) {
        BackHandler {
            verificationId = null
            otpCode = ""
            errorMessage = null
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

    val fullE164 = remember(selectedCountry.dialCode, phoneDigits) {
        val cleaned = phoneDigits.filter { it.isDigit() }.trimStart('0')
        "${selectedCountry.dialCode}$cleaned"
    }

    fun triggerSendOtp(token: PhoneAuthProvider.ForceResendingToken? = null) {
        val cleaned = phoneDigits.filter { it.isDigit() }.trimStart('0')
        if (cleaned.length < 7) {
            errorMessage = if (lang == AppLanguage.AR) "أدخل رقم هاتف صحيحاً" else "Please enter a valid phone number"
            return
        }
        if (activity == null) {
            errorMessage = "Activity context unavailable for SMS verification"
            return
        }
        isBusy = true
        errorMessage = null
        sendPhoneVerificationCode(
            activity = activity,
            e164Phone = fullE164,
            resendToken = token,
            onCodeSent = { vId, newToken ->
                isBusy = false
                verificationId = vId
                resendToken = newToken
                resendSeed += 1
            },
            onAutoVerified = {
                isBusy = false
                onAuthSuccess()
            },
            onError = { msg ->
                isBusy = false
                errorMessage = msg
            },
            scope = scope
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
            Spacer(Modifier.height(20.dp))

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
                            .height(180.dp)
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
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

                        if (verificationId == null) {
                            // Step 1: Country Code Picker + Phone Number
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
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = { triggerSendOtp(null) },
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
                                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.continuePhoneBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            // Step 2: 6-digit SMS OTP Verification with Resend Timer
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = {
                                        verificationId = null
                                        otpCode = ""
                                        errorMessage = null
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(fullE164, fontWeight = FontWeight.Bold, color = ModEmerald)
                                }
                                Text(
                                    text = if (countdownSec > 0) {
                                        if (lang == AppLanguage.AR) "إعادة الإرسال خلال ${countdownSec}ث" else "Resend in ${countdownSec}s"
                                    } else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { otpCode = it.filter { c -> c.isDigit() }.take(6) },
                                label = { Text(strings.otpCodeLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_otp_input")
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    val vId = verificationId ?: return@Button
                                    if (otpCode.length < 6) {
                                        errorMessage = if (lang == AppLanguage.AR) "أدخل الرمز المكون من 6 أرقام" else "Enter the 6-digit SMS code"
                                        return@Button
                                    }
                                    isBusy = true
                                    errorMessage = null
                                    verifyOtpAndSignIn(
                                        verificationId = vId,
                                        smsCode = otpCode,
                                        onSuccess = {
                                            isBusy = false
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            isBusy = false
                                            errorMessage = msg
                                        },
                                        scope = scope
                                    )
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("auth_verify_otp_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ModEmerald, contentColor = Color.White)
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
                                } else {
                                    Text(strings.verifyOtpBtn, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (countdownSec == 0) {
                                TextButton(
                                    onClick = { triggerSendOtp(resendToken) },
                                    enabled = !isBusy
                                ) {
                                    Text(strings.resendOtpBtn, color = ModEmerald, fontWeight = FontWeight.Bold)
                                }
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
                                onAuthSuccess()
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
                                text = if (lang == AppLanguage.AR) "توثيق Firebase الآمن عبر الهاتف أو Google" else "Secured by Firebase Phone Auth & Google",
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
    initialPhoneNumber: String = "",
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
        twoFactorPin: String
    ) -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    val matchedCountry = remember(initialPhoneNumber) {
        CountryCodes.all.firstOrNull { initialPhoneNumber.startsWith(it.dialCode) } ?: CountryCodes.all.first()
    }
    var selectedCountry by remember { mutableStateOf(matchedCountry) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var phone by remember {
        mutableStateOf(
            if (initialPhoneNumber.startsWith(matchedCountry.dialCode)) {
                initialPhoneNumber.removePrefix(matchedCountry.dialCode).filter { it.isDigit() }
            } else ""
        )
    }

    val nameParts = remember(initialName) { initialName.trim().split(" ", limit = 2) }
    var firstName by remember { mutableStateOf(nameParts.getOrNull(0).orEmpty()) }
    var lastName by remember { mutableStateOf(nameParts.getOrNull(1).orEmpty()) }
    var username by remember {
        mutableStateOf(
            initialEmail.substringBefore("@").replace(Regex("[^a-zA-Z0-9_]"), "_").lowercase().take(18)
        )
    }
    var bio by remember { mutableStateOf(if (lang == AppLanguage.AR) "مرحباً بكم في حسابي على MOOD 🇸🇩" else "Hello on MOOD 🇸🇩") }
    var avatarBase64 by remember { mutableStateOf<String?>(null) }
    var twoFactorEnabled by remember { mutableStateOf(false) }
    var twoFactorPin by remember { mutableStateOf("") }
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

                if (initialPhoneNumber.isNotBlank()) {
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
                        Text("${strings.otpVerified}: $initialPhoneNumber", color = ModObsidian, fontWeight = FontWeight.SemiBold)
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
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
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
                                Text(strings.security2fa, fontWeight = FontWeight.SemiBold)
                            }
                            Switch(checked = twoFactorEnabled, onCheckedChange = { twoFactorEnabled = it })
                        }
                        if (twoFactorEnabled) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = twoFactorPin,
                                onValueChange = { twoFactorPin = it.filter { d -> d.isDigit() }.take(8) },
                                label = { Text(if (lang == AppLanguage.AR) "رمز الحماية PIN (4-8 أرقام)" else "2FA PIN (4-8 digits)") },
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
                        if (firstName.isBlank()) {
                            validationError = if (lang == AppLanguage.AR) "يرجى إدخال الاسم الأول" else "Please enter your first name"
                        } else if (username.isNotBlank() && username.length < 3) {
                            validationError = if (lang == AppLanguage.AR) "اسم المستخدم يجب أن يكون 3 أحرف على الأقل أو اتركه فارغاً" else "Username must be 3+ chars or leave blank"
                        } else if (twoFactorEnabled && twoFactorPin.length < 4) {
                            validationError = if (lang == AppLanguage.AR) "أدخل رمز PIN من 4 أرقام على الأقل" else "Enter a 4+ digit 2FA PIN"
                        } else {
                            validationError = null
                            val fullName = listOf(firstName.trim(), lastName.trim()).filter { it.isNotBlank() }.joinToString(" ")
                            onSaveProfile(
                                username,
                                fullName,
                                firstName.trim(),
                                lastName.trim(),
                                bio,
                                phone,
                                selectedCountry.dialCode,
                                avatarBase64,
                                twoFactorEnabled,
                                twoFactorPin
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
    expectedPin: String,
    onUnlocked: () -> Unit,
    onResetPinWithFreshAuth: (newPin: String) -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }

    if (showForgotDialog) {
        val lastSignIn = Firebase.auth.currentUser?.metadata?.lastSignInTimestamp ?: 0L
        val recentlyAuthenticated = (System.currentTimeMillis() - lastSignIn) <= 300_000L
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text(strings.forgotPinBtn, fontWeight = FontWeight.Bold) },
            text = {
                if (recentlyAuthenticated) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (lang == AppLanguage.AR) "تم التحقق من جلستك الحديثة. يمكنك تعيين رمز PIN جديد أو تعطيل التحقق بخطوتين:" else "Recent sign-in verified. Enter a new 4-8 digit PIN (or leave blank to disable 2FA):"
                        )
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(8) },
                            label = { Text(if (lang == AppLanguage.AR) "رمز PIN جديد (اختياري)" else "New PIN (optional)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Text(
                        if (lang == AppLanguage.AR) "لحماية حسابك، قم بتسجيل الخروج ثم أعد تسجيل الدخول برقم هاتفك (OTP) أو Google لتتمكن من إعادة تعيين رمز PIN."
                        else "For security, sign out and sign back in via Phone OTP or Google to reset your 2FA PIN."
                    )
                }
            },
            confirmButton = {
                if (recentlyAuthenticated) {
                    Button(
                        onClick = {
                            if (newPin.isEmpty() || newPin.length >= 4) {
                                onResetPinWithFreshAuth(newPin)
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
                            showForgotDialog = false
                            onSignOut()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                    ) {
                        Text(strings.signOut, color = Color.White)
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
                text = if (lang == AppLanguage.AR) "التحقق بخطوتين (MOOD 2FA)" else "Two-Step Verification",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter { c -> c.isDigit() }.take(8) },
                label = { Text(if (lang == AppLanguage.AR) "أدخل رمز الحماية PIN" else "Enter 2FA PIN") },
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
                    if (pin == expectedPin) {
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
