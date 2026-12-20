package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.calling.WebRtcCallEngine
import com.example.data.CallRecord
import com.example.data.CallSignal
import com.example.data.LocalAppearancePrefs
import com.example.data.LumiRepository
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.data.UserBlock
import com.example.data.UserSettings
import com.example.localization.LocalizedCopy
import com.example.localization.SupportedLanguages
import com.example.localization.findLanguage
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.AvatarCircle
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.LiveAudioWaveform
import com.example.ui.components.bouncePressScale
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.GlobalThemes
import kotlinx.coroutines.delay
import org.webrtc.SurfaceViewRenderer
import java.util.Locale

data class ActiveCallSession(
    val peerUid: String,
    val peerName: String,
    val peerColor: String,
    val callType: String,
    val signalId: String? = null,
    val isIncoming: Boolean = false,
    val peerPhotoUrl: String? = null
)

@Composable
fun CallsScreen(
    strings: LocalizedCopy,
    callsState: UiState<List<CallRecord>>,
    callingPrefs: LocalAppearancePrefs,
    onSaveCallingConfig: (stunUrl: String, turnUrl: String, enabled: Boolean) -> Unit,
    onCallAgain: (CallRecord) -> Unit
) {
    val context = LocalContext.current
    var showSetupDialog by remember { mutableStateOf(false) }

    var hasMic by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCam by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasMic = grants[Manifest.permission.RECORD_AUDIO] ?: hasMic
        hasCam = grants[Manifest.permission.CAMERA] ?: hasCam
    }

    val allReady = hasMic && hasCam && callingPrefs.webrtcEnabled

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(strings.calls, style = MaterialTheme.typography.headlineLarge)
            Text(
                "Live Firestore signaling & call history",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedEntranceItem(index = 0) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (allReady) Color(0xFF065F46).copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(
                    1.dp,
                    if (allReady) Color(0xFF10B981).copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .bouncePressScale()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { showSetupDialog = true }
                    .testTag("webrtc_setup_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (allReady) Color(0xFF10B981).copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (allReady) Icons.Rounded.PhoneInTalk else Icons.Rounded.SettingsEthernet,
                                contentDescription = null,
                                tint = if (allReady) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (allReady) "Live WebRTC Calling Ready" else "Live WebRTC Calling Setup",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (allReady) "Signaling enabled • Mic & Camera granted"
                                else "Tap to enable permissions & STUN/TURN",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Configure calling",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SetupStatusChip("Mic", hasMic)
                        SetupStatusChip("Camera", hasCam)
                        SetupStatusChip("Signaling", callingPrefs.webrtcEnabled)
                    }
                }
            }
        }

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
                        body = "Start an audio or video call from any chat or friend card to ring live via Firestore signaling."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(list, key = { _, it -> it.id }) { idx, call ->
                            AnimatedEntranceItem(index = idx + 1) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bouncePressScale(0.98f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AvatarCircle(call.peerName, call.peerAvatarColor, size = 48.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(call.peerName, style = MaterialTheme.typography.titleMedium)
                                            val dur = if (call.durationSeconds > 0L) " • ${formatDuration(call.durationSeconds)}" else ""
                                            Text(
                                                "${call.callType.replaceFirstChar { it.uppercase() }} • ${call.status.replace("_", " ")}$dur • ${formatTimestamp(call.createdAt)}",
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

    if (showSetupDialog) {
        WebRtcSetupDialog(
            initialStun = callingPrefs.stunServerUrl,
            initialTurn = callingPrefs.turnServerUrl,
            initialEnabled = callingPrefs.webrtcEnabled,
            hasMic = hasMic,
            hasCam = hasCam,
            onRequestPermissions = {
                permLauncher.launch(
                    arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
                )
            },
            onSave = { stun, turn, enabled ->
                onSaveCallingConfig(stun, turn, enabled)
                showSetupDialog = false
            },
            onDismiss = { showSetupDialog = false }
        )
    }
}

@Composable
private fun SetupStatusChip(label: String, ready: Boolean) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (ready) Color(0xFF10B981).copy(alpha = 0.16f) else Color(0xFFF59E0B).copy(alpha = 0.16f),
        border = BorderStroke(
            1.dp,
            if (ready) Color(0xFF10B981).copy(alpha = 0.45f) else Color(0xFFF59E0B).copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.Tune,
                contentDescription = null,
                tint = if (ready) Color(0xFF10B981) else Color(0xFFF59E0B),
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (ready) Color(0xFF10B981) else Color(0xFFF59E0B)
            )
        }
    }
}

@Composable
private fun WebRtcSetupDialog(
    initialStun: String,
    initialTurn: String,
    initialEnabled: Boolean,
    hasMic: Boolean,
    hasCam: Boolean,
    onRequestPermissions: () -> Unit,
    onSave: (String, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var stunUrl by remember { mutableStateOf(initialStun) }
    var turnUrl by remember { mutableStateOf(initialTurn) }
    var enabled by remember { mutableStateOf(initialEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Live WebRTC Calling Setup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Enable Live Call Signaling", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                OutlinedButton(
                    onClick = onRequestPermissions,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(
                        if (hasMic && hasCam) Icons.Rounded.CheckCircle else Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (hasMic && hasCam) "Mic & Camera Ready" else "Grant Mic & Camera Access"
                    )
                }

                OutlinedTextField(
                    value = stunUrl,
                    onValueChange = { stunUrl = it.take(256) },
                    label = { Text("STUN Server URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = turnUrl,
                    onValueChange = { turnUrl = it.take(256) },
                    label = { Text("TURN Server URL (optional)") },
                    placeholder = { Text("turn:your-server.com:3478") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Firestore handles real-time call ringing, accept/decline & audio routing immediately. Peer-to-peer video/audio media relay across networks uses the STUN/TURN server above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(stunUrl, turnUrl, enabled) }) {
                Text("Save Setup")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun IncomingCallPopupDialog(
    signal: CallSignal,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(signal.id) {
        val ringtone = try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            RingtoneManager.getRingtone(context, uri)?.also { it.play() }
        } catch (_: Exception) {
            null
        }
        val vibrator = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
        try {
            val pattern = longArrayOf(0, 600, 600)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (_: Exception) {
        }
        onDispose {
            try { ringtone?.stop() } catch (_: Exception) {}
            try { vibrator?.cancel() } catch (_: Exception) {}
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "incomingRing")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(780, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "incomingScale"
    )

    Dialog(onDismissRequest = onDecline) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0B1630),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.55f)),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (signal.callType == "video") "INCOMING VIDEO CALL" else "INCOMING VOICE CALL",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF38BDF8),
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(18.dp))
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(102.dp)
                            .scale(ringScale)
                            .clip(CircleShape)
                            .background(Color(0xFF38BDF8).copy(alpha = 0.2f))
                    )
                    AvatarCircle(signal.callerName, signal.callerAvatarColor, size = 82.dp)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = signal.callerName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                LiveAudioWaveform(color = Color(0xFF38BDF8), isActive = true)
                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = onDecline,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        modifier = Modifier.weight(1f).height(52.dp).bouncePressScale()
                    ) {
                        Icon(Icons.Rounded.CallEnd, null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Decline")
                    }
                    Button(
                        onClick = onAccept,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        modifier = Modifier.weight(1f).height(52.dp).bouncePressScale()
                    ) {
                        Icon(Icons.Rounded.Call, null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Answer")
                    }
                }
            }
        }
    }
}

@Composable
fun CallSessionScreen(
    session: ActiveCallSession,
    liveSignal: CallSignal?,
    repository: LumiRepository,
    currentUserId: String,
    stunServer: String,
    turnServer: String = "",
    onEndCall: (durationSeconds: Long) -> Unit
) {
    val context = LocalContext.current

    var micMuted by remember { mutableStateOf(false) }
    var cameraOff by remember { mutableStateOf(session.callType != "video") }
    var speakerOn by remember { mutableStateOf(session.callType == "video") }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var hasMic by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCam by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasMic = grants[Manifest.permission.RECORD_AUDIO] ?: hasMic
        hasCam = grants[Manifest.permission.CAMERA] ?: hasCam
    }

    BackHandler { onEndCall(elapsedSeconds) }

    LaunchedEffect(Unit) {
        if (!hasMic || (session.callType == "video" && !hasCam)) {
            permLauncher.launch(
                if (session.callType == "video") {
                    arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
                } else {
                    arrayOf(Manifest.permission.RECORD_AUDIO)
                }
            )
        }
    }

    // Real two-way WebRTC engine (audio + optional video)
    val webrtcEngine = remember(session.signalId, hasMic) {
        if (!session.signalId.isNullOrBlank() && hasMic) {
            WebRtcCallEngine(
                context = context,
                repository = repository,
                signalId = session.signalId,
                currentUserId = currentUserId,
                peerUid = session.peerUid,
                isCaller = !session.isIncoming,
                isVideoCall = session.callType == "video" && hasCam,
                stunServerUrl = stunServer,
                turnServerUrl = turnServer
            )
        } else null
    }

    val mediaStatus by (webrtcEngine?.mediaState ?: remember {
        kotlinx.coroutines.flow.MutableStateFlow("Waiting for microphone permission...")
    }).collectAsStateWithLifecycle()
    val mediaConnected by (webrtcEngine?.isMediaConnected ?: remember {
        kotlinx.coroutines.flow.MutableStateFlow(false)
    }).collectAsStateWithLifecycle()

    DisposableEffect(webrtcEngine) {
        webrtcEngine?.start(speakerOn)
        onDispose {
            webrtcEngine?.release()
        }
    }

    LaunchedEffect(webrtcEngine, micMuted) {
        webrtcEngine?.setMicMuted(micMuted)
    }
    LaunchedEffect(webrtcEngine, cameraOff) {
        webrtcEngine?.setCameraOff(cameraOff)
    }
    LaunchedEffect(webrtcEngine, speakerOn) {
        webrtcEngine?.setSpeakerphone(speakerOn)
    }

    val signalStatus = liveSignal?.status ?: if (session.signalId != null) "ringing" else "calling"
    val isConnected = mediaConnected || signalStatus == "connected"

    LaunchedEffect(signalStatus, isConnected) {
        if (signalStatus == "declined" || signalStatus == "ended") {
            delay(450)
            onEndCall(elapsedSeconds)
        } else if (isConnected) {
            while (true) {
                delay(1000)
                elapsedSeconds += 1
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "callRings")
    val ring1 by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.48f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "ring1"
    )
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.48f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "ringAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF050D22), Color(0xFF0F2550), Color(0xFF060B18)))
            )
    ) {
        // Full-screen remote video feed when on a video call
        if (session.callType == "video" && webrtcEngine != null) {
            AndroidView(
                factory = { ctx ->
                    SurfaceViewRenderer(ctx).also { webrtcEngine.attachRemoteRenderer(it) }
                },
                modifier = Modifier.fillMaxSize()
            )
            // Subtle dark scrim so controls stay crisp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x99050D22),
                                Color.Transparent,
                                Color(0xCC060B18)
                            )
                        )
                    )
            )
        }

        // Local camera PiP preview for video calls
        if (session.callType == "video" && webrtcEngine != null && !cameraOff && hasCam) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.7f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 18.dp, end = 16.dp)
                    .width(106.dp)
                    .height(148.dp)
            ) {
                AndroidView(
                    factory = { ctx ->
                        SurfaceViewRenderer(ctx).also { webrtcEngine.attachLocalRenderer(it) }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(
            modifier = Modifier
                .align(if (session.callType == "video" && mediaConnected) Alignment.TopCenter else Alignment.Center)
                .statusBarsPadding()
                .padding(top = if (session.callType == "video" && mediaConnected) 22.dp else 0.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (mediaConnected) Color(0xFF065F46).copy(alpha = 0.65f) else Color(0xFF38BDF8).copy(alpha = 0.16f),
                border = BorderStroke(
                    1.dp,
                    if (mediaConnected) Color(0xFF34D399).copy(alpha = 0.7f) else Color(0xFF38BDF8).copy(alpha = 0.4f)
                )
            ) {
                Text(
                    text = "${if (session.callType == "video") "VIDEO CALL" else "VOICE CALL"} • ${if (mediaConnected) "LIVE" else signalStatus.uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (mediaConnected) Color(0xFFA7F3D0) else Color(0xFF7DD3FC),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            if (!(session.callType == "video" && mediaConnected)) {
                Spacer(modifier = Modifier.height(34.dp))

                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .scale(ring1)
                            .clip(CircleShape)
                            .border(2.dp, Color(0xFF38BDF8).copy(alpha = ringAlpha), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .scale(0.88f + (ring1 - 1f) * 0.65f)
                            .clip(CircleShape)
                            .background(Color(0xFF2563EB).copy(alpha = ringAlpha * 0.5f))
                    )
                    AvatarCircle(session.peerName, session.peerColor, size = 122.dp, photoUrl = session.peerPhotoUrl)
                }

                Spacer(modifier = Modifier.height(22.dp))
                Text(session.peerName, style = MaterialTheme.typography.displayMedium, color = Color.White)
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text(session.peerName, style = MaterialTheme.typography.titleLarge, color = Color.White)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    signalStatus == "declined" -> "Call declined"
                    signalStatus == "ended" -> "Call ended"
                    isConnected -> formatDuration(elapsedSeconds)
                    else -> "Ringing..."
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (isConnected) Color(0xFF34D399) else Color(0xFF93C5FD)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (signalStatus == "declined" || signalStatus == "ended") "" else mediaStatus,
                style = MaterialTheme.typography.labelSmall,
                color = if (mediaConnected) Color(0xFF6EE7B7) else Color(0xFFBAE6FD).copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(14.dp))
            LiveAudioWaveform(color = if (mediaConnected) Color(0xFF34D399) else Color(0xFF38BDF8), isActive = !micMuted && isConnected)
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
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
                    onClick = { onEndCall(elapsedSeconds) },
                    modifier = Modifier
                        .size(62.dp)
                        .bouncePressScale(0.88f)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                        .testTag("end_call_button")
                ) {
                    Icon(
                        Icons.Rounded.CallEnd,
                        contentDescription = "End call",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("End", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
    }
}

@Composable
private fun CallControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(56.dp)
                .bouncePressScale(0.9f)
                .clip(CircleShape)
                .background(if (active) Color(0xFF38BDF8).copy(alpha = 0.30f) else Color.White.copy(alpha = 0.12f))
        ) {
            Icon(icon, contentDescription = label, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE2E8F0))
    }
}

private fun formatDuration(seconds: Long): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

@Composable
fun ProfileSettingsScreen(
    profile: PublicProfile?,
    userEmail: String,
    settings: UserSettings,
    backgroundAlertsEnabled: Boolean = true,
    blocks: List<UserBlock>,
    strings: LocalizedCopy,
    onEditProfile: () -> Unit,
    onUpdateSettings: (UserSettings) -> Unit,
    onToggleBackgroundAlerts: (Boolean) -> Unit = {},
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

        item {
            AnimatedEntranceItem(index = 0) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth().bouncePressScale(0.98f)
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
                                userEmail.ifBlank { "Verified Google email" },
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
        }

        item {
            AnimatedEntranceItem(index = 1) {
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
                                        .bouncePressScale(0.92f)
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
        }

        item {
            AnimatedEntranceItem(index = 2) {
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
        }

        item {
            AnimatedEntranceItem(index = 3) {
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
                            icon = Icons.Rounded.PhoneInTalk,
                            title = "Background & Lockscreen Alerts",
                            checked = backgroundAlertsEnabled
                        ) { onToggleBackgroundAlerts(it) }
                        SettingsToggleRow(
                            icon = Icons.Rounded.Security,
                            title = "Show Read Receipts (Green Ticks)",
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
                            title = "Help, Verification & Service Notes",
                            subtitle = "Google email verification, WebRTC & storage info",
                            onClick = { showHelpDialog = true }
                        )
                    }
                }
            }
        }

        item {
            AnimatedEntranceItem(index = 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(50.dp).bouncePressScale().testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.signOut)
                    }
                    Button(
                        onClick = { showDeleteConfirm = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).height(50.dp).bouncePressScale()
                    ) {
                        Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Data")
                    }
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
                        "• Live two-way WebRTC voice & video calling with echo cancellation and ICE signaling\n" +
                        "• Lockscreen & background alerts for messages and incoming calls via foreground live sync\n" +
                        "• Single tick (sent), double tick (online/delivered), green double tick (read) & live typing popup\n" +
                        "• Real file & photo sharing (up to ~3 MB) with previews and tap-to-open\n" +
                        "• Google Sign-In & Gemini AI message translation\n\n" +
                        "Optional external server upgrades:\n" +
                        "• TURN relay server (if calls are blocked on strict mobile carrier NAT)\n" +
                        "• Firebase Cloud Messaging (FCM) server for wake-ups after Android force-stops the app\n" +
                        "• Firebase Storage for very large files & videos (> 3 MB)"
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
    icon: ImageVector,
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
    icon: ImageVector,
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
