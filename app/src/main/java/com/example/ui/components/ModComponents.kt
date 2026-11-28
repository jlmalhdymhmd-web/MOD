package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.model.CallRecord
import com.example.ui.theme.ModEmerald
import com.example.ui.theme.ModEmeraldBright
import com.example.ui.theme.ModObsidian
import com.example.util.AppLanguage
import com.example.util.CountryCodes
import com.example.util.CountryDialCode
import com.example.util.LocalAppLanguage
import com.example.util.LocalAppStrings
import com.example.util.MediaEncodingHelper
import com.example.util.onGoogleSignInClicked

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ModBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    showWordmark: Boolean = true,
    darkSurface: Boolean = false,
    onHiddenTrigger: (() -> Unit)? = null
) {
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val logoModifier = if (onHiddenTrigger != null) {
        modifier.combinedClickable(
            onClick = {
                val now = System.currentTimeMillis()
                if (now - lastTapMs > 2000L) {
                    tapCount = 1
                } else {
                    tapCount += 1
                }
                lastTapMs = now
                if (tapCount >= 5) {
                    tapCount = 0
                    onHiddenTrigger()
                }
            },
            onLongClick = {
                tapCount = 0
                onHiddenTrigger()
            }
        )
    } else {
        modifier
    }

    Row(
        modifier = logoModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        listOf(ModObsidian, Color(0xFF064E3B))
                    )
                )
                .border(1.2.dp, ModEmeraldBright.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(size * 0.65f)) {
                val w = this.size.width
                val h = this.size.height
                val diamond = Path().apply {
                    moveTo(w * 0.5f, 0f)
                    lineTo(w, h * 0.45f)
                    lineTo(w * 0.65f, h * 0.9f)
                    lineTo(w * 0.25f, h)
                    lineTo(0f, h * 0.45f)
                    close()
                }
                drawPath(diamond, color = ModEmeraldBright)
                drawCircle(
                    color = Color.White,
                    radius = w * 0.14f,
                    center = Offset(w * 0.5f, h * 0.46f)
                )
            }
        }
        if (showWordmark) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "MOOD",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.5.sp
                        ),
                        color = if (darkSurface) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(ModEmerald)
                    )
                }
            }
        }
    }
}

@Composable
fun VerifiedBadgeIcon(
    isVerified: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    if (isVerified) {
        Icon(
            imageVector = Icons.Default.Verified,
            contentDescription = "MOOD Verified",
            tint = ModEmerald,
            modifier = modifier.size(size)
        )
    }
}

@Composable
fun SudaneseAccentBar(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
    ) {
        Box(Modifier.weight(1f).height(3.dp).background(ModEmerald))
        Box(Modifier.weight(1f).height(3.dp).background(ModObsidian))
        Box(Modifier.weight(1f).height(3.dp).background(ModEmeraldBright))
    }
}

@Composable
fun ModAvatar(
    name: String,
    avatarBase64: String? = null,
    size: Dp = 46.dp,
    online: Boolean = false
) {
    val bmp = remember(avatarBase64) { MediaEncodingHelper.decodeBase64ToImageBitmap(avatarBase64) }
    val initial = name.trim().firstOrNull()?.uppercase() ?: "M"
    Box(modifier = Modifier.size(size)) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = name,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(1.5.dp, ModEmerald, CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(ModEmerald, ModObsidian))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.42f).sp
                )
            }
        }
        if (online) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(ModEmeraldBright)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Composable
fun GoogleSignInButton(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { runCatching { CredentialManager.create(context) }.getOrNull() }
    var isLoading by remember { mutableStateOf(false) }
    val strings = LocalAppStrings.current

    Button(
        onClick = {
            isLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isLoading = false
                    onAuthError(msg)
                },
                scope = scope,
                onAuthCancelled = { isLoading = false }
            )
        },
        enabled = !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("google_sign_in_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ModEmerald,
            contentColor = Color.White
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.5.dp
            )
        } else {
            Text(
                text = strings.signInWithGoogle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CountryCodePickerDialog(
    onSelect: (CountryDialCode) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val lang = LocalAppLanguage.current
    val filtered = remember(query) {
        if (query.isBlank()) CountryCodes.all
        else CountryCodes.all.filter {
            it.nameAr.contains(query, ignoreCase = true) ||
                it.nameEn.contains(query, ignoreCase = true) ||
                it.dialCode.contains(query) ||
                it.iso.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (lang == AppLanguage.AR) "مفاتيح الاتصال الدولية" else "International Dial Codes",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text(if (lang == AppLanguage.AR) "ابحث عن الدولة أو المفتاح..." else "Search country or code...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
                    items(filtered, key = { "${it.iso}_${it.dialCode}" }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(item) }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(item.flag, fontSize = 22.sp)
                                Text(
                                    text = if (lang == AppLanguage.AR) "${item.nameAr} (${item.nameEn})" else item.nameEn,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = item.dialCode,
                                fontWeight = FontWeight.Bold,
                                color = ModEmerald
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(LocalAppStrings.current.cancel)
            }
        }
    )
}

@Composable
fun AudioPlayerBubbleRow(
    isPlaying: Boolean,
    durationSec: Long,
    speed: Float,
    label: String,
    isFromMe: Boolean,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit
) {
    val contentColor = if (isFromMe) Color.White else MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        IconButton(
            onClick = onTogglePlay,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (isFromMe) Color.White.copy(alpha = 0.2f) else ModEmerald.copy(alpha = 0.14f))
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = label,
                tint = contentColor
            )
        }
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${durationSec}s",
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.78f)
            )
        }
        Surface(
            onClick = onCycleSpeed,
            shape = RoundedCornerShape(8.dp),
            color = if (isFromMe) Color.White.copy(alpha = 0.2f) else ModEmerald.copy(alpha = 0.12f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.Speed, contentDescription = "Speed", modifier = Modifier.size(14.dp), tint = contentColor)
                Text("${speed}x", style = MaterialTheme.typography.labelSmall, color = contentColor, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ActiveCallBanner(
    call: CallRecord,
    seconds: Long,
    onEndCall: () -> Unit
) {
    var micMuted by remember { mutableStateOf(false) }
    var speakerOn by remember { mutableStateOf(false) }
    val mins = seconds / 60
    val secs = seconds % 60
    val timerText = "%02d:%02d".format(mins, secs)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        shape = RoundedCornerShape(20.dp),
        color = ModObsidian,
        tonalElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ModEmerald),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (call.callType == "VIDEO") Icons.Default.Videocam else Icons.Default.VolumeUp,
                        contentDescription = call.callType,
                        tint = Color.White
                    )
                }
                Column {
                    Text(call.calleeName, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("${call.callType} • $timerText", color = ModEmeraldBright, style = MaterialTheme.typography.labelSmall)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { micMuted = !micMuted }) {
                    Icon(
                        imageVector = if (micMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mic",
                        tint = if (micMuted) Color.Red else Color.White
                    )
                }
                IconButton(onClick = { speakerOn = !speakerOn }) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "Speaker",
                        tint = if (speakerOn) ModEmeraldBright else Color.White
                    )
                }
                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDC2626))
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = Color.White)
                }
            }
        }
    }
}
