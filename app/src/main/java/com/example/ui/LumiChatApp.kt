package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.Conversation
import com.example.data.LumiRepository
import com.example.data.PreferencesStore
import com.example.data.TranslationRepository
import com.example.data.UiState
import com.example.data.UserSettings
import com.example.data.signOutUser
import com.example.localization.findLanguage
import com.example.localization.localizedStrings
import com.example.ui.screens.ActiveCallSession
import com.example.ui.screens.CallSessionScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.FriendsScreen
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
fun LumiChatRoot() {
    val context = LocalContext.current
    val prefsStore = remember { PreferencesStore(context) }
    val localPrefs by prefsStore.appearanceFlow.collectAsStateWithLifecycle(
        initialValue = com.example.data.LocalAppearancePrefs()
    )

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
                        userEmail = user.email.orEmpty(),
                        userDisplayName = user.displayName.orEmpty(),
                        userPhotoUrl = user.photoUrl?.toString()
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedShell(
    viewModel: MainViewModel,
    userEmail: String,
    userDisplayName: String,
    userPhotoUrl: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val publicProfilesState by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val settingsState by viewModel.settings.collectAsStateWithLifecycle()
    val chatThemes by viewModel.chatThemes.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversations.collectAsStateWithLifecycle()
    val friendRequestsState by viewModel.friendRequests.collectAsStateWithLifecycle()
    val blocks by viewModel.blocks.collectAsStateWithLifecycle()
    val callsState by viewModel.calls.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val favoriteStickers by viewModel.favoriteStickers.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessages.collectAsStateWithLifecycle()
    val translations by viewModel.translations.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val settings = (settingsState as? UiState.Success)?.data ?: UserSettings(userId = viewModel.currentUserId)
    val langOption = findLanguage(settings.appLanguage)
    val strings = localizedStrings(settings.appLanguage)
    val layoutDir = if (langOption.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingProfile by remember { mutableStateOf(false) }
    var activeCall by remember { mutableStateOf<ActiveCallSession?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val publicProfiles = (publicProfilesState as? UiState.Success)?.data ?: emptyList()
    val conversations = (conversationsState as? UiState.Success)?.data ?: emptyList()
    val activeConversation: Conversation? = conversations.firstOrNull { it.id == activeConversationId }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        LumiChatTheme(
            globalThemeId = settings.globalThemeId,
            darkTheme = settings.darkMode
        ) {
            when {
                activeCall != null -> {
                    CallSessionScreen(
                        session = activeCall!!,
                        onEndCall = { activeCall = null }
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
                        onToggleReaction = { msg, emoji -> viewModel.toggleReaction(conv.id, msg, emoji) },
                        onTogglePin = { msg -> viewModel.togglePinMessage(conv.id, msg) },
                        onToggleStar = { msg -> viewModel.toggleStarMessage(conv.id, msg) },
                        onEditMessage = { msg, newText -> viewModel.editMessage(conv.id, msg.id, newText) },
                        onDeleteMessage = { msg -> viewModel.deleteMessage(conv.id, msg.id) },
                        onTranslateMessage = { msg -> viewModel.translateOrToggleMessage(msg, settings.translationLanguage) },
                        onSelectChatTheme = { themeId -> viewModel.setChatTheme(conv.id, themeId) },
                        onToggleFavoriteSticker = { sticker -> viewModel.toggleFavoriteSticker(sticker) },
                        onStartCall = { peerUid, peerName, peerColor, type ->
                            viewModel.logCallAttempt(peerUid, peerName, peerColor, type)
                            activeCall = ActiveCallSession(peerUid, peerName, peerColor, type)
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
                            snackbarHost = { SnackbarHost(snackbarHostState) },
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
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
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
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label) }
                                            )
                                        }
                                    }
                                }

                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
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
                                                viewModel.logCallAttempt(peer.userId, peer.fullName, peer.avatarColor, "audio")
                                                activeCall = ActiveCallSession(peer.userId, peer.fullName, peer.avatarColor, "audio")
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
                                            onCallAgain = { call ->
                                                viewModel.logCallAttempt(call.peerUid, call.peerName, call.peerAvatarColor, call.callType)
                                                activeCall = ActiveCallSession(call.peerUid, call.peerName, call.peerAvatarColor, call.callType)
                                            }
                                        )
                                        4 -> ProfileSettingsScreen(
                                            profile = (profileState as? UiState.Success)?.data,
                                            userEmail = userEmail,
                                            settings = settings,
                                            blocks = blocks,
                                            strings = strings,
                                            onEditProfile = { editingProfile = true },
                                            onUpdateSettings = { viewModel.updateSettings(it) },
                                            onUnblockUser = { viewModel.unblockUser(it) },
                                            onDeleteAccountData = {
                                                viewModel.deleteAccountData {
                                                    signOutUser(credentialManager, scope)
                                                }
                                            },
                                            onSignOut = {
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
        }
    }
}
