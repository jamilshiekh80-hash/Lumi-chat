package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CallRecord
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.data.UserBlock
import com.example.data.UserSettings
import com.example.localization.LocalizedCopy
import com.example.localization.SupportedLanguages
import com.example.localization.findLanguage
import com.example.ui.components.AvatarCircle
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.GlassInfoBanner
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.GlobalThemes

data class ActiveCallSession(
    val peerUid: String,
    val peerName: String,
    val peerColor: String,
    val callType: String
)

@Composable
fun CallsScreen(
    strings: LocalizedCopy,
    callsState: UiState<List<CallRecord>>,
    onCallAgain: (CallRecord) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(strings.calls, style = MaterialTheme.typography.headlineLarge)
            Text(
                "Audio & video call history",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        GlassInfoBanner(
            icon = { Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary) },
            title = "Live WebRTC Calling Setup",
            body = "Call history syncs via Firestore. Real-time audio/video media streams require connecting a WebRTC signaling/TURN server.",
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        when (callsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> EmptyStateIllustration("Couldn't load calls", callsState.message)
            is UiState.Success -> {
                val list = callsState.data
                if (list.isEmpty()) {
                    EmptyStateIllustration(
                        title = "No call history yet",
                        body = "Start an audio or video call from any chat or friend card to record it here."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(list, key = { it.id }) { call ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AvatarCircle(call.peerName, call.peerAvatarColor, size = 48.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(call.peerName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${call.callType.replaceFirstChar { it.uppercase() }} • ${call.status.replace("_", " ")} • ${formatTimestamp(call.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onCallAgain(call) }) {
                                        Icon(
                                            imageVector = if (call.callType == "video") Icons.Rounded.Videocam else Icons.Rounded.Call,
                                            contentDescription = "Call again",
                                            tint = MaterialTheme.colorScheme.primary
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
fun CallSessionScreen(
    session: ActiveCallSession,
    onEndCall: () -> Unit
) {
    BackHandler { onEndCall() }
    var micMuted by remember { mutableStateOf(false) }
    var cameraOff by remember { mutableStateOf(session.callType != "video") }
    var speakerOn by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF060E20), Color(0xFF102042), Color(0xFF070B16)))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (session.callType == "video") "VIDEO CALL" else "VOICE CALL",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF38BDF8)
            )
            Spacer(modifier = Modifier.height(24.dp))
            AvatarCircle(session.peerName, session.peerColor, size = 120.dp)
            Spacer(modifier = Modifier.height(20.dp))
            Text(session.peerName, style = MaterialTheme.typography.displayMedium, color = Color.White)
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Text(
                    text = "Logged to call history. Live media streaming requires configuring a WebRTC signaling/TURN backend server.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5E1),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CallControlButton(
                icon = if (micMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                label = if (micMuted) "Unmute" else "Mute",
                active = micMuted
            ) { micMuted = !micMuted }

            CallControlButton(
                icon = if (cameraOff) Icons.Rounded.VideocamOff else Icons.Rounded.Videocam,
                label = if (cameraOff) "Cam Off" else "Cam On",
                active = !cameraOff
            ) { cameraOff = !cameraOff }

            CallControlButton(
                icon = Icons.Rounded.VolumeUp,
                label = "Speaker",
                active = speakerOn
            ) { speakerOn = !speakerOn }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                        .testTag("end_call_button")
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "End call", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("End", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
    }
}

@Composable
private fun CallControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (active) Color(0xFF38BDF8).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f))
        ) {
            Icon(icon, contentDescription = label, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE2E8F0))
    }
}

@Composable
fun ProfileSettingsScreen(
    profile: PublicProfile?,
    userEmail: String,
    settings: UserSettings,
    blocks: List<UserBlock>,
    strings: LocalizedCopy,
    onEditProfile: () -> Unit,
    onUpdateSettings: (UserSettings) -> Unit,
    onUnblockUser: (String) -> Unit,
    onDeleteAccountData: () -> Unit,
    onSignOut: () -> Unit
) {
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showTransLangDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.profile, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(horizontal = 4.dp))
        }

        // Profile summary card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarCircle(
                        name = profile?.fullName ?: "Member",
                        colorHex = profile?.avatarColor ?: "#3B82F6",
                        size = 64.dp,
                        photoUrl = profile?.photoUrl,
                        showOnline = true,
                        online = true
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.fullName ?: "Member", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "@${profile?.username ?: "user"} • ${profile?.country.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            userEmail.ifBlank { "Private email" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onEditProfile, modifier = Modifier.testTag("edit_profile_button")) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // 8 Global Themes + Dark Mode
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Appearance & 8 Global Themes", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onUpdateSettings(settings.copy(darkMode = !settings.darkMode)) }) {
                            Icon(
                                if (settings.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Toggle dark mode"
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(GlobalThemes, key = { it.id }) { palette ->
                            val selected = settings.globalThemeId == palette.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(72.dp)
                                    .clickable { onUpdateSettings(settings.copy(globalThemeId = palette.id)) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(palette.primary, palette.secondary)))
                                        .border(
                                            if (selected) 3.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    palette.name.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Language & Translation
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    val appLang = findLanguage(settings.appLanguage)
                    val transLang = findLanguage(settings.translationLanguage)
                    SettingsClickRow(
                        icon = Icons.Rounded.Translate,
                        title = "App Language (RTL for Arabic & Urdu)",
                        subtitle = "${appLang.flag} ${appLang.name} (${appLang.nativeName})",
                        onClick = { showLanguageDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettingsClickRow(
                        icon = Icons.Rounded.Translate,
                        title = "AI Message Translation Language",
                        subtitle = "${transLang.flag} ${transLang.name}",
                        onClick = { showTransLangDialog = true }
                    )
                }
            }
        }

        // Notifications & Privacy
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SettingsToggleRow(
                        icon = Icons.Rounded.Notifications,
                        title = "Notifications",
                        checked = settings.notificationsEnabled
                    ) { onUpdateSettings(settings.copy(notificationsEnabled = it)) }
                    SettingsToggleRow(
                        icon = Icons.Rounded.Security,
                        title = "Show Read Receipts",
                        checked = settings.showReadReceipts
                    ) { onUpdateSettings(settings.copy(showReadReceipts = it)) }
                    SettingsToggleRow(
                        icon = Icons.Rounded.Security,
                        title = "Show Last Seen",
                        checked = settings.showLastSeen
                    ) { onUpdateSettings(settings.copy(showLastSeen = it)) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettingsClickRow(
                        icon = Icons.Rounded.Block,
                        title = "Blocked Users",
                        subtitle = "${blocks.size} blocked",
                        onClick = { showBlockedDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettingsClickRow(
                        icon = Icons.Rounded.HelpOutline,
                        title = "Help, Privacy & Service Notes",
                        subtitle = "Storage, Resend OTP & WebRTC setup info",
                        onClick = { showHelpDialog = true }
                    )
                }
            }
        }

        // Sign out & Delete Data
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.signOut)
                }
                Button(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Data")
                }
            }
        }
    }

    if (showLanguageDialog) {
        LanguagePickerDialog("Select App Language", settings.appLanguage, onDismiss = { showLanguageDialog = false }) { code ->
            onUpdateSettings(settings.copy(appLanguage = code))
            showLanguageDialog = false
        }
    }
    if (showTransLangDialog) {
        LanguagePickerDialog("AI Translation Target", settings.translationLanguage, onDismiss = { showTransLangDialog = false }) { code ->
            onUpdateSettings(settings.copy(translationLanguage = code))
            showTransLangDialog = false
        }
    }
    if (showBlockedDialog) {
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            title = { Text("Blocked Users") },
            text = {
                if (blocks.isEmpty()) Text("You haven't blocked anyone.")
                else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    blocks.forEach { b ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("${b.blockedName} (@${b.blockedUsername})", modifier = Modifier.weight(1f))
                            TextButton(onClick = { onUnblockUser(b.blockedUid) }) { Text("Unblock") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBlockedDialog = false }) { Text("Close") } }
        )
    }
    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("About LumiChat Services") },
            text = {
                Text(
                    "Active now:\n" +
                        "• Google Sign-In (Credential Manager)\n" +
                        "• Real-time Firestore messaging, groups, themes, friends & call logs\n" +
                        "• Gemini AI translation via Firebase AI Logic (App Check)\n\n" +
                        "Requires external backend/console setup:\n" +
                        "• Custom Email/Password + Resend OTP verification\n" +
                        "• Firebase Storage binary media uploads\n" +
                        "• FCM push notifications\n" +
                        "• WebRTC signaling/TURN call servers"
                )
            },
            confirmButton = { Button(onClick = { showHelpDialog = false }) { Text("Done") } }
        )
    }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account Data?") },
            text = { Text("This deletes your public profile, settings, and private user record from Firestore and signs you out.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LanguagePickerDialog(
    title: String,
    currentCode: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(modifier = Modifier.height(340.dp)) {
                items(SupportedLanguages, key = { it.code }) { lang ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(lang.code) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${lang.flag}  ${lang.name} (${lang.nativeName})", modifier = Modifier.weight(1f))
                        if (lang.code == currentCode) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun SettingsClickRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
