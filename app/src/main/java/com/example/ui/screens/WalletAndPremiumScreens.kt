package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DirectoryUser
import com.example.model.UiState
import com.example.model.UserPrivate
import com.example.ui.components.CountryCodePickerDialog
import com.example.ui.components.ModBrandLogo
import com.example.ui.components.SudaneseAccentBar
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.ModEmerald
import com.example.ui.theme.ModEmeraldBright
import com.example.ui.theme.ModEmeraldSoft
import com.example.ui.theme.ModGold
import com.example.ui.theme.ModObsidian
import com.example.util.AppLanguage
import com.example.util.CountryCodes
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.MediaEncodingHelper
import com.example.util.SecurityHashHelper
import com.example.viewmodel.ModViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    viewModel: ModViewModel,
    userPrivate: UserPrivate,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    val directoryState by viewModel.directoryState.collectAsStateWithLifecycle()
    val txsState by viewModel.walletTransactionsState.collectAsStateWithLifecycle()
    val topUpsState by viewModel.myTopUpRequestsState.collectAsStateWithLifecycle()

    val directory = (directoryState as? UiState.Success)?.data.orEmpty()
    val transactions = (txsState as? UiState.Success)?.data.orEmpty()
    val myTopUps = (topUpsState as? UiState.Success)?.data.orEmpty()

    var showSendDialog by remember { mutableStateOf(false) }
    var showTopUpDialog by remember { mutableStateOf(false) }

    if (showSendDialog) {
        var lookupMode by remember { mutableStateOf("USERNAME") } // USERNAME or PHONE
        var targetUsername by remember { mutableStateOf("") }
        var selectedCountry by remember { mutableStateOf(CountryCodes.all.first()) }
        var showCountryPicker by remember { mutableStateOf(false) }
        var targetPhone by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        if (showCountryPicker) {
            CountryCodePickerDialog(
                onSelect = {
                    selectedCountry = it
                    showCountryPicker = false
                },
                onDismiss = { showCountryPicker = false }
            )
        }

        AlertDialog(
            onDismissRequest = { showSendDialog = false },
            title = { Text(strings.sendCoins, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = lookupMode == "USERNAME",
                            onClick = { lookupMode = "USERNAME" },
                            label = { Text("@username") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ModEmerald, selectedLabelColor = Color.White)
                        )
                        FilterChip(
                            selected = lookupMode == "PHONE",
                            onClick = { lookupMode = "PHONE" },
                            label = { Text(strings.phoneNumberLabel) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ModEmerald, selectedLabelColor = Color.White)
                        )
                    }

                    if (lookupMode == "USERNAME") {
                        OutlinedTextField(
                            value = targetUsername,
                            onValueChange = { targetUsername = it.trim().lowercase().removePrefix("@") },
                            label = { Text("@username") },
                            prefix = { Text("@") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { showCountryPicker = true }) {
                                Text("${selectedCountry.flag} ${selectedCountry.dialCode}")
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                            OutlinedTextField(
                                value = targetPhone,
                                onValueChange = { targetPhone = it.filter { c -> c.isDigit() }.take(15) },
                                label = { Text(strings.phoneNumberLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { c -> c.isDigit() }.take(8) },
                        label = { Text(strings.moodCoins) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(120) },
                        label = { Text(if (lang == AppLanguage.AR) "ملاحظة (اختياري)" else "Note (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorMsg != null) {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: 0L
                        val recipient: DirectoryUser? = if (lookupMode == "USERNAME") {
                            directory.firstOrNull { it.username.equals(targetUsername.trim(), ignoreCase = true) }
                        } else {
                            val hash = SecurityHashHelper.hashPhone(selectedCountry.dialCode, targetPhone)
                            directory.firstOrNull { it.phoneHash.isNotBlank() && it.phoneHash == hash }
                        }
                        if (recipient == null) {
                            errorMsg = if (lang == AppLanguage.AR) "المستلم غير موجود" else "Recipient not found"
                        } else if (recipient.userId == userPrivate.userId) {
                            errorMsg = if (lang == AppLanguage.AR) "لا يمكنك التحويل لنفسك" else "Cannot send to yourself"
                        } else if (amt <= 0L || amt > userPrivate.walletBalance) {
                            errorMsg = if (lang == AppLanguage.AR) "رصيد غير كافٍ أو مبلغ غير صالح" else "Invalid amount or insufficient balance"
                        } else {
                            viewModel.sendMoodCoins(userPrivate, recipient, amt, note) {
                                showSendDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) {
                    Text(strings.send, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSendDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showTopUpDialog) {
        var amountStr by remember { mutableStateOf("500") }
        var paymentMethod by remember { mutableStateOf("BANKAK") }
        var refNumber by remember { mutableStateOf("") }
        var receiptBase64 by remember { mutableStateOf<String?>(null) }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        val receiptPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            if (uri != null) {
                receiptBase64 = MediaEncodingHelper.compressUriImageToBase64(context, uri, maxBytes = 140_000)
            }
        }

        AlertDialog(
            onDismissRequest = { showTopUpDialog = false },
            title = { Text(strings.topUpBalance, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("BANKAK" to "بنكك Bankak", "CARD" to "Card", "FAWRY" to "فوري Fawry").forEach { (key, label) ->
                            FilterChip(
                                selected = paymentMethod == key,
                                onClick = { paymentMethod = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ModEmerald, selectedLabelColor = Color.White)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { c -> c.isDigit() }.take(7) },
                        label = { Text("${strings.moodCoins} (10 - 1,000,000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = refNumber,
                        onValueChange = { refNumber = it.take(80) },
                        label = { Text(if (lang == AppLanguage.AR) "رقم الإشعار / المرجع البنكي" else "Reference / Receipt Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = ModEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (receiptBase64 != null) (if (lang == AppLanguage.AR) "تم إرفاق صورة الإيصال ✓" else "Receipt Attached ✓")
                            else (if (lang == AppLanguage.AR) "رفع صورة إيصال الدفع" else "Upload Payment Receipt")
                        )
                    }
                    val bmp = remember(receiptBase64) { MediaEncodingHelper.decodeBase64ToImageBitmap(receiptBase64) }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Receipt Preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    if (errorMsg != null) {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toLongOrNull() ?: 0L
                        if (amt < 10L) {
                            errorMsg = if (lang == AppLanguage.AR) "الحد الأدنى للشحن 10 عملات" else "Minimum top-up is 10 Coins"
                        } else if (refNumber.isBlank() && receiptBase64 == null) {
                            errorMsg = if (lang == AppLanguage.AR) "أدخل رقم المرجع أو أرفق صورة الإيصال" else "Enter reference number or attach receipt image"
                        } else {
                            viewModel.submitTopUpRequest(userPrivate, amt, paymentMethod, refNumber, receiptBase64) {
                                showTopUpDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ModEmerald)
                ) {
                    Text(strings.send, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTopUpDialog = false }) { Text(strings.cancel) }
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
                            Text(strings.wallet, fontWeight = FontWeight.Bold)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Black & #008751 Emerald Wallet Balance Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(ModObsidian, Color(0xFF005C37), ModEmerald)))
                            .padding(22.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Color.White)
                                    Text("MOOD Wallet", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                if (userPrivate.isPremium || userPrivate.verifiedBadge) {
                                    Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.Verified, contentDescription = null, tint = ModEmeraldBright, modifier = Modifier.size(14.dp))
                                            Text(userPrivate.premiumPlan, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            Column {
                                Text(
                                    text = "${userPrivate.walletBalance} ${strings.moodCoins}",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "@${userPrivate.username}",
                                    color = ModEmeraldSoft,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { showSendDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = ModObsidian),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("wallet_send_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.sendCoins, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { showTopUpDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = ModEmeraldBright, contentColor = ModObsidian),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("wallet_topup_button")
                                ) {
                                    Icon(Icons.Default.AddCard, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.topUpBalance, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // MOOD Premium Upsell / Active Banner
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ModEmeraldSoft.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenPremium() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = ModEmerald, modifier = Modifier.size(32.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.premium, fontWeight = FontWeight.Bold, color = ModObsidian)
                            Text(
                                text = if (userPrivate.isPremium) {
                                    if (lang == AppLanguage.AR) "باقتك النشطة: ${userPrivate.premiumPlan} ✓" else "Active Plan: ${userPrivate.premiumPlan} ✓"
                                } else {
                                    if (lang == AppLanguage.AR) "اشترك برصيد المحفظة واحصل على شارة التوثيق الخضراء والثيمات الحصرية" else "Subscribe with Wallet balance for Green Badge & Exclusive Themes"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ModObsidian.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            if (myTopUps.isNotEmpty()) {
                item {
                    Text(
                        text = if (lang == AppLanguage.AR) "طلبات شحن المحفظة" else "My Top-Up Requests",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(myTopUps, key = { it.id }) { req ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${req.amount} ${strings.moodCoins} • ${req.paymentMethod}", fontWeight = FontWeight.Bold)
                                if (req.referenceNumber.isNotBlank()) {
                                    Text("Ref: ${req.referenceNumber}", style = MaterialTheme.typography.labelSmall)
                                }
                                if (req.adminNote.isNotBlank()) {
                                    Text(req.adminNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(
                                color = when (req.status) {
                                    "APPROVED" -> ModEmerald.copy(alpha = 0.16f)
                                    "REJECTED" -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                    else -> ModGold.copy(alpha = 0.22f)
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = req.status,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (req.status == "APPROVED") ModEmerald else if (req.status == "REJECTED") MaterialTheme.colorScheme.error else ModObsidian
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(strings.transactionHistory, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            when (txsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ModEmerald)
                    }
                }
                is UiState.Error -> item {
                    Text((txsState as UiState.Error).message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    if (transactions.isEmpty()) {
                        item {
                            Text(
                                text = if (lang == AppLanguage.AR) "لا توجد معاملات مالية حتى الآن." else "No wallet transactions yet.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(transactions, key = { it.id }) { tx ->
                            val isIncoming = tx.toUid == userPrivate.userId
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (isIncoming) ModEmerald.copy(alpha = 0.14f) else ModObsidian.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isIncoming) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                                            contentDescription = tx.txType,
                                            tint = if (isIncoming) ModEmerald else ModObsidian
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isIncoming) tx.fromName else tx.toName,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${tx.txType}${if (tx.note.isNotBlank()) " • ${tx.note}" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${if (isIncoming) "+" else "-"}${tx.amount}",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isIncoming) ModEmerald else MaterialTheme.colorScheme.onSurface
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
fun PremiumScreen(
    viewModel: ModViewModel,
    userPrivate: UserPrivate,
    onOpenWallet: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    val plans = listOf(
        Triple("MONTHLY", 500L, if (lang == AppLanguage.AR) "شهري • 30 يوم" else "Monthly • 30 Days"),
        Triple("YEARLY", 4500L, if (lang == AppLanguage.AR) "سنوي • وفر 25%" else "Yearly • Save 25%"),
        Triple("VIP", 10000L, if (lang == AppLanguage.AR) "VIP مدى الحياة" else "VIP Elite")
    )

    val themes = listOf(
        Triple("EMERALD_CLASSIC", if (lang == AppLanguage.AR) "الأخضر الزمردي الكلاسيكي" else "Emerald Classic", ModEmerald),
        Triple("NILE_GOLD", if (lang == AppLanguage.AR) "الذهبي النيلي الملكي" else "Nile Royal Gold", ModGold),
        Triple("OBSIDIAN_VIP", if (lang == AppLanguage.AR) "الأوبسيديان الداكن VIP" else "Obsidian VIP", ModObsidian),
        Triple("SAVANNA_MINT", if (lang == AppLanguage.AR) "نعناع السافانا المشرق" else "Savanna Mint", Color(0xFF00A86B))
    )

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
                            Text(strings.premium, fontWeight = FontWeight.Bold)
                        }
                    },
                    actions = {
                        TextButton(onClick = onOpenWallet) {
                            Text("${userPrivate.walletBalance} 🪙", fontWeight = FontWeight.Bold, color = ModEmerald)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(ModObsidian, Color(0xFF005C37))))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = ModGold, modifier = Modifier.size(30.dp))
                            Text("MOOD Premium", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            VerifiedBadgeIcon(isVerified = userPrivate.isPremium)
                        }
                        Text(
                            text = if (userPrivate.isPremium) {
                                if (lang == AppLanguage.AR) "حسابك موثق ومشترك في باقة ${userPrivate.premiumPlan}" else "Verified & Subscribed (${userPrivate.premiumPlan})"
                            } else {
                                if (lang == AppLanguage.AR) "افتح الشارة الخضراء، استخدام غير محدود لـ MOOD AI، رفع ملفات أكبر وثيمات حصرية." else "Unlock Green Verification Badge, unlimited MOOD AI, larger uploads & exclusive themes."
                            },
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Perks Summary
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PerkRow(Icons.Default.Verified, if (lang == AppLanguage.AR) "شارة التوثيق الخضراء بجوار اسمك" else "Green Verification Badge across MOOD")
                        PerkRow(Icons.Default.AutoAwesome, if (lang == AppLanguage.AR) "استخدام غير محدود لمساعد MOOD AI والبوتات" else "Unlimited MOOD AI & Smart Bot replies")
                        PerkRow(Icons.Default.ReceiptLong, if (lang == AppLanguage.AR) "إرسال ملفات ووسائط بحجم أكبر" else "Larger media & document upload limits")
                        PerkRow(Icons.Default.Palette, if (lang == AppLanguage.AR) "ثيمات حصرية لتخصيص واجهة MOOD" else "Exclusive custom app themes")
                    }
                }
            }

            // Plans
            items(plans) { (planKey, price, subtitle) ->
                val isCurrent = userPrivate.isPremium && userPrivate.premiumPlan == planKey
                val canAfford = userPrivate.walletBalance >= price
                Card(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = if (isCurrent) ModEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(18.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(planKey, fontWeight = FontWeight.ExtraBold, color = ModEmerald)
                            Text(subtitle, style = MaterialTheme.typography.bodySmall)
                            Text("$price ${strings.moodCoins}", fontWeight = FontWeight.Bold)
                        }
                        if (isCurrent) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ModEmerald)
                                Text(strings.subscribed, color = ModEmerald, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (canAfford) {
                                        viewModel.subscribeToPremium(userPrivate, planKey)
                                    } else {
                                        onOpenWallet()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canAfford) ModEmerald else ModObsidian
                                )
                            ) {
                                Text(
                                    text = if (canAfford) strings.subscribeNow else strings.topUpBalance,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Exclusive Themes Picker
            item {
                Text(strings.exclusiveThemes, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(themes) { (themeKey, label, swatch) ->
                val selected = userPrivate.selectedThemeKey == themeKey
                val locked = themeKey != "EMERALD_CLASSIC" && !userPrivate.isPremium
                Card(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (locked) {
                                viewModel.showFeedback(
                                    if (lang == AppLanguage.AR) "اشترك في MOOD Premium لفتح هذا الثيم" else "Subscribe to MOOD Premium to unlock this theme"
                                )
                            } else {
                                viewModel.updateSelectedTheme(themeKey)
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                            )
                            Text(label, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = when {
                                selected -> "✓"
                                locked -> "🔒 Premium"
                                else -> if (lang == AppLanguage.AR) "تفعيل" else "Apply"
                            },
                            color = if (selected) ModEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PerkRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = ModEmerald, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
