package com.example.ui

import android.Manifest
import android.media.RingtoneManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.NotificationDeepLink
import com.example.R
import com.example.data.Conversation
import com.example.data.LocalAppearancePrefs
import com.example.data.LumiRepository
import com.example.data.PreferencesStore
import com.example.data.TranslationRepository
import com.example.data.UiState
import com.example.data.UserSettings
import com.example.data.signOutUser
import com.example.localization.findLanguage
import com.example.localization.localizedStrings
import com.example.notifications.LumiBackgroundSyncService
import com.example.notifications.LumiNotificationHelper
import com.example.ui.components.FloatingPopupToast
import com.example.ui.components.Lumi3DIntroOverlay
import com.example.ui.screens.ActiveCallSession
import com.example.ui.screens.CallSessionScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.IncomingCallPopupDialog
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.ProfileSetupOrEditScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.theme.LumiChatTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun LumiChatRoot(
    deepLink: NotificationDeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefsStore = remember { PreferencesStore(context) }
    val localPrefs by prefsStore.appearanceFlow.collectAsStateWithLifecycle(
        initialValue = LocalAppearancePrefs()
    )

    var showIntroSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val langOption = findLanguage(localPrefs.appLanguage)
    val strings = localizedStrings(localPrefs.appLanguage)
    val layoutDir = if (langOption.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        LumiChatTheme(
            globalThemeId = localPrefs.globalThemeId,
            darkTheme = localPrefs.darkMode
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (currentUser == null) {
                    WelcomeAuthScreen(
                        strings = strings,
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                    )
                } else {
                    val user = currentUser!!
                    key(user.uid) {
                        val vm: MainViewModel = viewModel(
                            key = user.uid,
                            factory = viewModelFactory {
                                initializer {
                                    val db = FirebaseFirestore.getInstance(
                                        context.applicationContext.getString(R.string.firestore_database_id)
                                    )
                                    MainViewModel(
                                        currentUserId = user.uid,
                                        userEmail = user.email.orEmpty(),
                                        userDisplayName = user.displayName.orEmpty(),
                                        userPhotoUrl = user.photoUrl?.toString(),
                                        repository = LumiRepository(db),
                                        translationRepository = TranslationRepository(),
                                        preferencesStore = prefsStore
                                    )
                                }
                            }
                        )
                        AuthenticatedShell(
                            viewModel = vm,
                            localPrefs = localPrefs,
                            userEmail = user.email.orEmpty(),
                            userDisplayName = user.displayName.orEmpty(),
                            userPhotoUrl = user.photoUrl?.toString(),
                            deepLink = deepLink,
                            onDeepLinkConsumed = onDeepLinkConsumed
                        )
                    }
                }

                // Cinematic 3D Intro & Opening Logo Visual
                AnimatedVisibility(
                    visible = showIntroSplash,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(520)) + scaleOut(targetScale = 1.12f, animationSpec = tween(520))
                ) {
                    Lumi3DIntroOverlay(onFinished = { showIntroSplash = false })
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    viewModel: MainViewModel,
    localPrefs: LocalAppearancePrefs,
    userEmail: String,
    userDisplayName: String,
    userPhotoUrl: String?,
    deepLink: NotificationDeepLink?,
    onDeepLinkConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val profileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val publicProfilesState by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val settingsState by viewModel.settings.collectAsStateWithLifecycle()
    val chatThemes by viewModel.chatThemes.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversations.collectAsStateWithLifecycle()
    val friendRequestsState by viewModel.friendRequests.collectAsStateWithLifecycle()
    val blocks by viewModel.blocks.collectAsStateWithLifecycle()
    val callsState by viewModel.calls.collectAsStateWithLifecycle()
    val callSignals by viewModel.callSignals.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val favoriteStickers by viewModel.favoriteStickers.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessages.collectAsStateWithLifecycle()
    val translations by viewModel.translations.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val unreadConversationIds by viewModel.unreadConversationIds.collectAsStateWithLifecycle()

    val settings = (settingsState as? UiState.Success)?.data ?: UserSettings(userId = viewModel.currentUserId)
    val langOption = findLanguage(settings.appLanguage)
    val strings = localizedStrings(settings.appLanguage)
    val layoutDir = if (langOption.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingProfile by remember { mutableStateOf(false) }
    var activeCall by remember { mutableStateOf<ActiveCallSession?>(null) }
    var popupMessage by remember { mutableStateOf<String?>(null) }
    var incomingBannerConv by remember { mutableStateOf<Conversation?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !LumiNotificationHelper.hasNotificationPermission(context)
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(localPrefs.backgroundAlertsEnabled) {
        if (localPrefs.backgroundAlertsEnabled) {
            LumiBackgroundSyncService.start(context)
        } else {
            LumiBackgroundSyncService.stop(context)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            popupMessage = msg
        }
    }

    LaunchedEffect(viewModel, settings.soundEnabled) {
        viewModel.incomingMessageBanner.collect { conv ->
            incomingBannerConv = conv
            if (settings.soundEnabled) {
                try {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    RingtoneManager.getRingtone(context, uri)?.play()
                } catch (_: Exception) {
                }
            }
        }
    }

    LaunchedEffect(incomingBannerConv) {
        if (incomingBannerConv != null) {
            delay(3800)
            incomingBannerConv = null
        }
    }

    val nowMs = System.currentTimeMillis()
    val incomingSignal = callSignals.firstOrNull {
        val ageMs = nowMs - (it.createdAt?.toDate()?.time ?: nowMs)
        it.calleeUid == viewModel.currentUserId &&
            it.status == "ringing" &&
            ageMs <= 90_000L &&
            activeCall == null
    }
    val activeLiveSignal = activeCall?.signalId?.let { id -> callSignals.firstOrNull { it.id == id } }

    val publicProfiles = (publicProfilesState as? UiState.Success)?.data ?: emptyList()
    val profileMap = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val conversations = (conversationsState as? UiState.Success)?.data ?: emptyList()
    val activeConversation: Conversation? = conversations.firstOrNull { it.id == activeConversationId }

    LaunchedEffect(deepLink, callSignals) {
        val link = deepLink ?: return@LaunchedEffect
        if (!link.conversationId.isNullOrBlank()) {
            viewModel.selectConversation(link.conversationId)
            onDeepLinkConsumed()
        } else if (!link.callSignalId.isNullOrBlank()) {
            val sig = callSignals.firstOrNull { it.id == link.callSignalId }
            if (sig != null && sig.status == "ringing") {
                val photo = profileMap[sig.callerUid]?.takeIf { it.showPhoto }?.photoUrl
                if (link.autoAcceptCall) {
                    viewModel.respondToCallSignal(sig, true) {
                        activeCall = ActiveCallSession(
                            peerUid = sig.callerUid,
                            peerName = sig.callerName,
                            peerColor = sig.callerAvatarColor,
                            callType = sig.callType,
                            signalId = sig.id,
                            isIncoming = true,
                            peerPhotoUrl = photo
                        )
                    }
                }
                onDeepLinkConsumed()
            }
        }
    }

    fun launchCall(peerUid: String, peerName: String, peerColor: String, callType: String) {
        val photo = profileMap[peerUid]?.takeIf { it.showPhoto }?.photoUrl
        viewModel.startCallSignal(
            peerUid = peerUid,
            peerName = peerName,
            peerColor = peerColor,
            callType = callType,
            stunServer = localPrefs.stunServerUrl
        ) { signalId ->
            activeCall = ActiveCallSession(
                peerUid = peerUid,
                peerName = peerName,
                peerColor = peerColor,
                callType = callType,
                signalId = signalId,
                isIncoming = false,
                peerPhotoUrl = photo
            )
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        LumiChatTheme(
            globalThemeId = settings.globalThemeId,
            darkTheme = settings.darkMode
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    activeCall != null -> {
                        val session = activeCall!!
                        CallSessionScreen(
                            session = session,
                            liveSignal = activeLiveSignal,
                            repository = viewModel.repository,
                            currentUserId = viewModel.currentUserId,
                            stunServer = localPrefs.stunServerUrl,
                            turnServer = localPrefs.turnServerUrl,
                            onEndCall = { duration ->
                                viewModel.endCallSignal(
                                    signalId = session.signalId,
                                    peerUid = session.peerUid,
                                    peerName = session.peerName,
                                    peerColor = session.peerColor,
                                    callType = session.callType,
                                    durationSeconds = duration
                                )
                                activeCall = null
                            }
                        )
                    }

                    profileState is UiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    (profileState as? UiState.Success)?.data == null || editingProfile -> {
                        val existing = (profileState as? UiState.Success)?.data
                        ProfileSetupOrEditScreen(
                            existingProfile = existing,
                            defaultName = userDisplayName,
                            photoUrl = userPhotoUrl,
                            isSaving = isSaving,
                            isFirstTime = existing == null,
                            onSave = { name, username, bio, country, lang, interests, color, visibility ->
                                viewModel.saveProfile(
                                    fullName = name,
                                    username = username,
                                    bio = bio,
                                    country = country,
                                    preferredLanguage = lang,
                                    interests = interests,
                                    avatarColor = color,
                                    visibility = visibility,
                                    onSaved = { editingProfile = false }
                                )
                            },
                            onCancel = if (existing != null) ({ editingProfile = false }) else null
                        )
                    }

                    activeConversation != null -> {
                        val conv = activeConversation
                        ChatDetailScreen(
                            conversation = conv,
                            currentUserId = viewModel.currentUserId,
                            strings = strings,
                            translationLangCode = settings.translationLanguage,
                            activeThemeId = chatThemes[conv.id] ?: conv.themeId,
                            messagesState = activeMessagesState,
                            translations = translations,
                            publicProfiles = publicProfiles,
                            favoriteStickers = favoriteStickers,
                            onBack = { viewModel.selectConversation(null) },
                            onSendText = { text, replyTo -> viewModel.sendTextMessage(conv, text, replyTo) },
                            onSendSticker = { sticker -> viewModel.sendSticker(conv, sticker) },
                            onSendAttachment = { name, mime, size -> viewModel.sendAttachment(conv, name, mime, size) },
                            onSendAttachmentUri = { uri, name, mime -> viewModel.sendAttachmentUri(context, conv, uri, name, mime) },
                            onOpenAttachment = { msg, onImageReady -> viewModel.openAttachment(context, conv.id, msg, onImageReady) },
                            onTypingChanged = { typing -> viewModel.setTyping(conv.id, typing) },
                            onToggleReaction = { msg, emoji -> viewModel.toggleReaction(conv.id, msg, emoji) },
                            onTogglePin = { msg -> viewModel.togglePinMessage(conv.id, msg) },
                            onToggleStar = { msg -> viewModel.toggleStarMessage(conv.id, msg) },
                            onEditMessage = { msg, newText -> viewModel.editMessage(conv.id, msg.id, newText) },
                            onDeleteMessage = { msg -> viewModel.deleteMessage(conv.id, msg.id) },
                            onTranslateMessage = { msg -> viewModel.translateOrToggleMessage(msg, settings.translationLanguage) },
                            onSelectChatTheme = { themeId -> viewModel.setChatTheme(conv.id, themeId) },
                            onToggleFavoriteSticker = { sticker -> viewModel.toggleFavoriteSticker(sticker) },
                            onStartCall = { peerUid, peerName, peerColor, type ->
                                launchCall(peerUid, peerName, peerColor, type)
                            },
                            onLeaveGroup = { viewModel.leaveGroup(conv) {} },
                            onCopyFeedback = { viewModel.emitMessage(it) }
                        )
                    }

                    else -> {
                        val tabs = listOf(
                            NavTab(strings.chats, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
                            NavTab(strings.friends, Icons.Rounded.Group, Icons.Outlined.Group),
                            NavTab(strings.discover, Icons.Rounded.Explore, Icons.Outlined.Explore),
                            NavTab(strings.calls, Icons.Rounded.Call, Icons.Outlined.Call),
                            NavTab(strings.profile, Icons.Rounded.Person, Icons.Outlined.Person)
                        )

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useRail = maxWidth >= 600.dp

                            Scaffold(
                                contentWindowInsets = WindowInsets.navigationBars,
                                bottomBar = {
                                    if (!useRail) {
                                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                            tabs.forEachIndexed { idx, tab ->
                                                val selected = selectedTab == idx
                                                NavigationBarItem(
                                                    selected = selected,
                                                    onClick = { selectedTab = idx },
                                                    icon = {
                                                        BadgedBox(
                                                            badge = {
                                                                if (idx == 0 && unreadConversationIds.isNotEmpty()) {
                                                                    Badge { Text("${unreadConversationIds.size}") }
                                                                }
                                                            }
                                                        ) {
                                                            Icon(
                                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                                contentDescription = tab.label,
                                                                modifier = Modifier.scale(if (selected) 1.12f else 1f)
                                                            )
                                                        }
                                                    },
                                                    label = { Text(tab.label, maxLines = 1) }
                                                )
                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                        .padding(innerPadding)
                                ) {
                                    if (useRail) {
                                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                            tabs.forEachIndexed { idx, tab ->
                                                val selected = selectedTab == idx
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { selectedTab = idx },
                                                    icon = {
                                                        BadgedBox(
                                                            badge = {
                                                                if (idx == 0 && unreadConversationIds.isNotEmpty()) {
                                                                    Badge { Text("${unreadConversationIds.size}") }
                                                                }
                                                            }
                                                        ) {
                                                            Icon(
                                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                                contentDescription = tab.label
                                                            )
                                                        }
                                                    },
                                                    label = { Text(tab.label) }
                                                )
                                            }
                                        }
                                    }

                                    AnimatedContent(
                                        targetState = selectedTab,
                                        transitionSpec = {
                                            val dir = if (targetState > initialState) 1 else -1
                                            (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { dir * it / 8 } +
                                                fadeIn(tween(220)) +
                                                scaleIn(initialScale = 0.96f)) togetherWith
                                                (slideOutHorizontally(tween(180)) { -dir * it / 12 } + fadeOut(tween(160)))
                                        },
                                        modifier = Modifier.weight(1f),
                                        label = "mainTabContent"
                                    ) { tab ->
                                        when (tab) {
                                            0 -> ChatsScreen(
                                                currentUserId = viewModel.currentUserId,
                                                strings = strings,
                                                conversationsState = conversationsState,
                                                publicProfiles = publicProfiles,
                                                chatThemes = chatThemes,
                                                notifications = notifications,
                                                unreadConversationIds = unreadConversationIds,
                                                onOpenConversation = { viewModel.selectConversation(it.id) },
                                                onStartDirectChat = { peer -> viewModel.openDirectChat(peer) {} },
                                                onCreateGroup = { title, desc, members, color, themeId ->
                                                    viewModel.createGroup(title, desc, members, color, themeId) {}
                                                },
                                                onTogglePin = { viewModel.toggleConversationFlag(it, "pinnedBy") },
                                                onToggleMute = { viewModel.toggleConversationFlag(it, "mutedBy") },
                                                onToggleArchive = { viewModel.toggleConversationFlag(it, "archivedBy") },
                                                onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                                                onGoToDiscover = { selectedTab = 2 }
                                            )
                                            1 -> FriendsScreen(
                                                currentUserId = viewModel.currentUserId,
                                                strings = strings,
                                                requestsState = friendRequestsState,
                                                publicProfiles = publicProfiles,
                                                blocks = blocks,
                                                onAcceptRequest = { viewModel.respondToRequest(it, true) },
                                                onRejectRequest = { viewModel.respondToRequest(it, false) },
                                                onRemoveFriend = { viewModel.removeFriend(it) },
                                                onMessageUser = { peer -> viewModel.openDirectChat(peer) {} },
                                                onCallUser = { peer ->
                                                    launchCall(peer.userId, peer.fullName, peer.avatarColor, "audio")
                                                },
                                                onGoToDiscover = { selectedTab = 2 }
                                            )
                                            2 -> DiscoverScreen(
                                                currentUserId = viewModel.currentUserId,
                                                strings = strings,
                                                publicProfilesState = publicProfilesState,
                                                friendRequests = (friendRequestsState as? UiState.Success)?.data ?: emptyList(),
                                                blocks = blocks,
                                                onSendRequest = { viewModel.sendFriendRequest(it) },
                                                onMessageUser = { peer -> viewModel.openDirectChat(peer) {} },
                                                onBlockUser = { viewModel.blockUser(it) },
                                                onReportUser = { uid, reason, details -> viewModel.reportUser(uid, reason, details) }
                                            )
                                            3 -> CallsScreen(
                                                strings = strings,
                                                callsState = callsState,
                                                callingPrefs = localPrefs,
                                                onSaveCallingConfig = { stun, turn, enabled ->
                                                    viewModel.saveCallingConfig(stun, turn, enabled)
                                                },
                                                onCallAgain = { call ->
                                                    launchCall(call.peerUid, call.peerName, call.peerAvatarColor, call.callType)
                                                }
                                            )
                                            4 -> ProfileSettingsScreen(
                                                profile = (profileState as? UiState.Success)?.data,
                                                userEmail = userEmail,
                                                settings = settings,
                                                backgroundAlertsEnabled = localPrefs.backgroundAlertsEnabled,
                                                blocks = blocks,
                                                strings = strings,
                                                onEditProfile = { editingProfile = true },
                                                onUpdateSettings = { viewModel.updateSettings(it) },
                                                onToggleBackgroundAlerts = { enabled ->
                                                    viewModel.setBackgroundAlertsEnabled(enabled)
                                                },
                                                onUnblockUser = { viewModel.unblockUser(it) },
                                                onDeleteAccountData = {
                                                    LumiBackgroundSyncService.stop(context)
                                                    viewModel.deleteAccountData {
                                                        signOutUser(credentialManager, scope)
                                                    }
                                                },
                                                onSignOut = {
                                                    LumiBackgroundSyncService.stop(context)
                                                    signOutUser(credentialManager, scope)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Incoming Call Popup anywhere in the app
                incomingSignal?.let { signal ->
                    IncomingCallPopupDialog(
                        signal = signal,
                        onAccept = {
                            val photo = profileMap[signal.callerUid]?.takeIf { it.showPhoto }?.photoUrl
                            viewModel.respondToCallSignal(signal, true) {
                                activeCall = ActiveCallSession(
                                    peerUid = signal.callerUid,
                                    peerName = signal.callerName,
                                    peerColor = signal.callerAvatarColor,
                                    callType = signal.callType,
                                    signalId = signal.id,
                                    isIncoming = true,
                                    peerPhotoUrl = photo
                                )
                            }
                        },
                        onDecline = {
                            viewModel.respondToCallSignal(signal, false)
                        }
                    )
                }

                // Live Clickable Incoming Message Banner
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    AnimatedVisibility(
                        visible = incomingBannerConv != null && activeCall == null,
                        enter = slideInVertically(initialOffsetY = { -it * 2 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
                    ) {
                        incomingBannerConv?.let { conv ->
                            val sender = profileMap[conv.lastMessageSenderId]
                            val senderName = sender?.fullName ?: conv.title
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color(0xFF0E1B36).copy(alpha = 0.96f),
                                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.65f)),
                                shadowElevation = 14.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        incomingBannerConv = null
                                        viewModel.selectConversation(conv.id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    com.example.ui.components.AvatarCircle(
                                        name = senderName,
                                        colorHex = sender?.avatarColor ?: conv.avatarColor,
                                        size = 40.dp,
                                        photoUrl = sender?.takeIf { it.showPhoto }?.photoUrl
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = senderName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = conv.lastMessageText.ifBlank { "New message" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFBAE6FD),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "Reply",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF38BDF8)
                                    )
                                }
                            }
                        }
                    }
                }

                // Animated Floating Popup Toast
                FloatingPopupToast(
                    message = popupMessage,
                    onDismiss = { popupMessage = null },
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}
