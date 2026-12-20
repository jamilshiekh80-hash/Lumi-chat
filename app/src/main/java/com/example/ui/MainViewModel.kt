package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.CallRecord
import com.example.data.CallSignal
import com.example.data.Conversation
import com.example.data.FavoriteSticker
import com.example.data.FileShareHelper
import com.example.data.FriendRequest
import com.example.data.LumiRepository
import com.example.data.Message
import com.example.data.PreferencesStore
import com.example.data.PublicProfile
import com.example.data.StickerItem
import com.example.data.TranslationRepository
import com.example.data.UiState
import com.example.data.UserBlock
import com.example.data.UserSettings
import com.example.localization.findLanguage
import com.example.notifications.AppVisibilityTracker
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface TranslationUiState {
    data object Loading : TranslationUiState
    data class Done(val translatedText: String, val targetLanguage: String, val showingTranslated: Boolean = true) : TranslationUiState
    data class Error(val message: String) : TranslationUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    val currentUserId: String,
    private val userEmail: String,
    private val userDisplayName: String,
    private val userPhotoUrl: String?,
    val repository: LumiRepository,
    private val translationRepository: TranslationRepository,
    private val preferencesStore: PreferencesStore
) : ViewModel() {

    private fun <T> Flow<T>.toSafeUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val myProfile: StateFlow<UiState<PublicProfile?>> =
        repository.observeMyProfile().toSafeUiState("Failed to load profile.")

    val publicProfiles: StateFlow<UiState<List<PublicProfile>>> =
        repository.observePublicProfiles().toSafeUiState("Failed to load directory.")

    val settings: StateFlow<UiState<UserSettings?>> =
        repository.observeSettings().toSafeUiState("Failed to load settings.")

    val chatThemes: StateFlow<Map<String, String>> =
        repository.observeChatThemes()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyMap())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val conversations: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations().toSafeUiState("Failed to load conversations.")

    val friendRequests: StateFlow<UiState<List<FriendRequest>>> =
        repository.observeFriendRequests().toSafeUiState("Failed to load friend requests.")

    val blocks: StateFlow<List<UserBlock>> =
        repository.observeBlocks()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val calls: StateFlow<UiState<List<CallRecord>>> =
        repository.observeCalls().toSafeUiState("Failed to load call history.")

    val callSignals: StateFlow<List<CallSignal>> =
        repository.observeCallSignals()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                _events.tryEmit(fsError?.message ?: error.message ?: "Call signaling error")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<AppNotification>> =
        repository.observeNotifications()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val favoriteStickers: StateFlow<List<FavoriteSticker>> =
        repository.observeFavoriteStickers()
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeMessages: StateFlow<UiState<List<Message>>> =
        _activeConversationId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(id)
        }.toSafeUiState("Failed to load messages.")

    private val _translations = MutableStateFlow<Map<String, TranslationUiState>>(emptyMap())
    val translations: StateFlow<Map<String, TranslationUiState>> = _translations.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _unreadConversationIds = MutableStateFlow<Set<String>>(emptySet())
    val unreadConversationIds: StateFlow<Set<String>> = _unreadConversationIds.asStateFlow()

    private val _incomingMessageBanner = MutableSharedFlow<Conversation>(extraBufferCapacity = 8)
    val incomingMessageBanner: SharedFlow<Conversation> = _incomingMessageBanner.asSharedFlow()

    private val seenLastMessageMs = mutableMapOf<String, Long>()
    private var hasSeededSeenMessages = false

    init {
        viewModelScope.launch {
            repository.ensureAccountInitialized(userEmail, userDisplayName, userPhotoUrl)
            // Keep online timestamp fresh while app is open
            while (true) {
                delay(60_000L)
                repository.setOnlineStatus(true)
            }
        }
        viewModelScope.launch {
            conversations.collect { state ->
                if (state is UiState.Success) {
                    val list = state.data
                    if (!hasSeededSeenMessages) {
                        list.forEach { conv ->
                            seenLastMessageMs[conv.id] = conv.lastMessageAt?.toDate()?.time ?: 0L
                        }
                        hasSeededSeenMessages = true
                    } else {
                        list.forEach { conv ->
                            val ts = conv.lastMessageAt?.toDate()?.time ?: 0L
                            val prev = seenLastMessageMs[conv.id]
                            if ((prev == null || ts > prev) &&
                                conv.lastMessageSenderId.isNotBlank() &&
                                conv.lastMessageSenderId != currentUserId &&
                                _activeConversationId.value != conv.id
                            ) {
                                _unreadConversationIds.update { it + conv.id }
                                _incomingMessageBanner.tryEmit(conv)
                            }
                            seenLastMessageMs[conv.id] = ts
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            activeMessages.collect { state ->
                val convId = _activeConversationId.value
                if (!convId.isNullOrBlank() && state is UiState.Success) {
                    val unreadIds = state.data
                        .filter { it.senderId != currentUserId && currentUserId !in it.readBy }
                        .map { it.id }
                    if (unreadIds.isNotEmpty()) {
                        val sendReceipt = (settings.value as? UiState.Success)?.data?.showReadReceipts ?: true
                        repository.markMessagesRead(convId, unreadIds, sendReceipt)
                    }
                }
            }
        }
    }

    fun selectConversation(conversationId: String?) {
        val prev = _activeConversationId.value
        if (!prev.isNullOrBlank() && prev != conversationId) {
            viewModelScope.launch { repository.setTypingStatus(prev, false) }
        }
        _activeConversationId.value = conversationId
        AppVisibilityTracker.activeConversationId = conversationId
        if (!conversationId.isNullOrBlank()) {
            _unreadConversationIds.update { it - conversationId }
        }
    }

    fun setTyping(conversationId: String, isTyping: Boolean) {
        viewModelScope.launch {
            repository.setTypingStatus(conversationId, isTyping)
        }
    }

    fun emitMessage(msg: String) {
        _events.tryEmit(msg)
    }

    fun saveProfile(
        fullName: String,
        username: String,
        bio: String,
        country: String,
        preferredLanguage: String,
        interests: List<String>,
        avatarColor: String,
        showOnlineStatus: Boolean = true,
        showPhoto: Boolean = true,
        visibility: String = "public",
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveProfile(
                fullName = fullName,
                username = username,
                bio = bio,
                country = country,
                preferredLanguage = preferredLanguage,
                interests = interests,
                avatarColor = avatarColor,
                photoUrl = userPhotoUrl,
                showOnlineStatus = showOnlineStatus,
                showPhoto = showPhoto,
                visibility = visibility
            )
            _isSaving.value = false
            res.onSuccess {
                _events.tryEmit("Profile saved")
                onSaved()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to save profile")
            }
        }
    }

    fun updateSettings(updated: UserSettings) {
        viewModelScope.launch {
            preferencesStore.saveAppearance(
                globalThemeId = updated.globalThemeId,
                darkMode = updated.darkMode,
                appLanguage = updated.appLanguage,
                translationLanguage = updated.translationLanguage
            )
            repository.updateSettings(updated).onFailure { err ->
                _events.tryEmit(err.message ?: "Could not sync settings")
            }
        }
    }

    fun setChatTheme(conversationId: String, themeId: String) {
        viewModelScope.launch {
            repository.saveChatTheme(conversationId, themeId).onSuccess {
                _events.tryEmit("Chat theme updated")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not update theme")
            }
        }
    }

    fun openDirectChat(peer: PublicProfile, onReady: (String) -> Unit) {
        viewModelScope.launch {
            repository.createDirectConversation(peer).onSuccess { id ->
                _activeConversationId.value = id
                onReady(id)
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Could not open chat")
            }
        }
    }

    fun createGroup(
        title: String,
        description: String,
        memberUids: List<String>,
        avatarColor: String,
        themeId: String,
        onReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.createGroupConversation(title, description, memberUids, avatarColor, themeId)
                .onSuccess { id ->
                    _activeConversationId.value = id
                    _events.tryEmit("Group created")
                    onReady(id)
                }.onFailure { err ->
                    _events.tryEmit(err.message ?: "Could not create group")
                }
        }
    }

    fun toggleConversationFlag(conversation: Conversation, field: String) {
        viewModelScope.launch {
            repository.toggleConversationListFlag(conversation, field)
                .onFailure { _events.tryEmit(it.message ?: "Update failed") }
        }
    }

    fun updateGroup(conversationId: String, title: String, description: String, memberUids: List<String>, adminUids: List<String>) {
        viewModelScope.launch {
            repository.updateGroupInfo(conversationId, title, description, memberUids, adminUids)
                .onSuccess { _events.tryEmit("Group updated") }
                .onFailure { _events.tryEmit(it.message ?: "Could not update group") }
        }
    }

    fun leaveGroup(conversation: Conversation, onLeft: () -> Unit) {
        viewModelScope.launch {
            repository.leaveGroup(conversation)
                .onSuccess {
                    _activeConversationId.value = null
                    _events.tryEmit("Left group")
                    onLeft()
                }.onFailure { _events.tryEmit(it.message ?: "Failed to leave group") }
        }
    }

    fun sendTextMessage(conversation: Conversation, text: String, replyTo: Message? = null) {
        if (text.isBlank()) return
        val senderName = (myProfile.value as? UiState.Success)?.data?.fullName
            ?.ifBlank { userDisplayName.ifBlank { "Member" } } ?: userDisplayName.ifBlank { "Member" }
        viewModelScope.launch {
            repository.sendMessage(
                conversation = conversation,
                senderName = senderName,
                text = text,
                messageType = "text",
                replyTo = replyTo
            ).onFailure { _events.tryEmit(it.message ?: "Failed to send message") }
        }
    }

    fun sendSticker(conversation: Conversation, sticker: StickerItem) {
        val senderName = (myProfile.value as? UiState.Success)?.data?.fullName
            ?.ifBlank { userDisplayName.ifBlank { "Member" } } ?: userDisplayName.ifBlank { "Member" }
        viewModelScope.launch {
            repository.sendMessage(
                conversation = conversation,
                senderName = senderName,
                text = sticker.label,
                messageType = "sticker",
                sticker = sticker
            ).onFailure { _events.tryEmit(it.message ?: "Failed to send sticker") }
        }
    }

    fun sendAttachmentUri(
        context: Context,
        conversation: Conversation,
        uri: Uri,
        fileName: String,
        mimeType: String
    ) {
        val senderName = (myProfile.value as? UiState.Success)?.data?.fullName
            ?.ifBlank { userDisplayName.ifBlank { "Member" } } ?: userDisplayName.ifBlank { "Member" }
        viewModelScope.launch {
            _events.tryEmit("Preparing $fileName...")
            val preparedRes = withContext(Dispatchers.IO) {
                FileShareHelper.prepareAttachment(context, uri, fileName, mimeType)
            }
            val prepared = preparedRes.getOrElse { err ->
                _events.tryEmit(err.message ?: "Could not read file")
                return@launch
            }
            val attId = "att_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            _events.tryEmit("Sending ${prepared.fileName}...")
            val uploadRes = repository.uploadAttachmentChunks(
                conversation = conversation,
                attachmentId = attId,
                fileName = prepared.fileName,
                mimeType = prepared.mimeType,
                sizeBytes = prepared.sizeBytes,
                chunks = prepared.chunksBase64
            )
            uploadRes.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to upload file")
                return@launch
            }
            val previewText = when {
                prepared.mimeType.startsWith("image/") -> "Shared photo: ${prepared.fileName}"
                prepared.mimeType.startsWith("video/") -> "Shared video: ${prepared.fileName}"
                prepared.mimeType.startsWith("audio/") -> "Shared audio: ${prepared.fileName}"
                else -> "Shared file: ${prepared.fileName}"
            }
            repository.sendMessage(
                conversation = conversation,
                senderName = senderName,
                text = previewText,
                messageType = "attachment",
                attachmentId = attId,
                attachmentName = prepared.fileName,
                attachmentMime = prepared.mimeType,
                attachmentSizeBytes = prepared.sizeBytes,
                attachmentChunkCount = prepared.chunksBase64.size,
                attachmentPreviewBase64 = prepared.previewBase64
            ).onSuccess {
                _events.tryEmit("Sent ${prepared.fileName}!")
            }.onFailure { _events.tryEmit(it.message ?: "Failed to share file") }
        }
    }

    fun openAttachment(
        context: Context,
        conversationId: String,
        message: Message,
        onImageReady: (File, String, String) -> Unit
    ) {
        val attId = message.attachmentId
        val fileName = message.attachmentName ?: "shared_file"
        val mime = message.attachmentMime ?: "application/octet-stream"
        if (attId.isNullOrBlank()) {
            _events.tryEmit("This older file was shared before real file transfer was enabled.")
            return
        }
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) {
                FileShareHelper.getCachedAttachmentFile(context, attId, fileName)
            }
            val file = cached ?: run {
                _events.tryEmit("Downloading $fileName...")
                val chunksRes = repository.downloadAttachmentChunks(conversationId, attId)
                val chunks = chunksRes.getOrElse { err ->
                    _events.tryEmit(err.message ?: "Download failed")
                    return@launch
                }
                if (chunks.isEmpty()) {
                    _events.tryEmit("File data not found.")
                    return@launch
                }
                withContext(Dispatchers.IO) {
                    FileShareHelper.writeChunksToCacheFile(context, attId, fileName, chunks)
                }
            }
            if (mime.startsWith("image/")) {
                onImageReady(file, fileName, mime)
            } else {
                FileShareHelper.openFileWithSystemViewer(context, file, mime).onFailure {
                    _events.tryEmit("No app found to open this file type.")
                }
            }
        }
    }

    fun sendAttachment(conversation: Conversation, fileName: String, mimeType: String, sizeBytes: Long) {
        val senderName = (myProfile.value as? UiState.Success)?.data?.fullName
            ?.ifBlank { userDisplayName.ifBlank { "Member" } } ?: userDisplayName.ifBlank { "Member" }
        viewModelScope.launch {
            repository.sendMessage(
                conversation = conversation,
                senderName = senderName,
                text = "Shared file: $fileName",
                messageType = "attachment",
                attachmentName = fileName,
                attachmentMime = mimeType,
                attachmentSizeBytes = sizeBytes
            ).onSuccess {
                _events.tryEmit("File shared in chat")
            }.onFailure { _events.tryEmit(it.message ?: "Failed to share file") }
        }
    }

    fun toggleReaction(conversationId: String, message: Message, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(conversationId, message, emoji)
                .onFailure { _events.tryEmit(it.message ?: "Failed to react") }
        }
    }

    fun togglePinMessage(conversationId: String, message: Message) {
        viewModelScope.launch {
            repository.togglePinMessage(conversationId, message)
                .onFailure { _events.tryEmit(it.message ?: "Failed to pin message") }
        }
    }

    fun toggleStarMessage(conversationId: String, message: Message) {
        viewModelScope.launch {
            repository.toggleStarMessage(conversationId, message)
                .onFailure { _events.tryEmit(it.message ?: "Failed to star message") }
        }
    }

    fun editMessage(conversationId: String, messageId: String, newText: String) {
        if (newText.isBlank()) return
        viewModelScope.launch {
            repository.editMessage(conversationId, messageId, newText)
                .onSuccess { _events.tryEmit("Message edited") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to edit message") }
        }
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            repository.softDeleteMessage(conversationId, messageId)
                .onSuccess { _events.tryEmit("Message deleted") }
                .onFailure { _events.tryEmit(it.message ?: "Failed to delete message") }
        }
    }

    fun translateOrToggleMessage(message: Message, targetLangCode: String) {
        val current = _translations.value[message.id]
        if (current is TranslationUiState.Done) {
            _translations.update {
                it + (message.id to current.copy(showingTranslated = !current.showingTranslated))
            }
            return
        }
        val targetLang = findLanguage(targetLangCode)
        viewModelScope.launch {
            _translations.update { it + (message.id to TranslationUiState.Loading) }
            val result = translationRepository.translateMessage(message.text, targetLang.name)
            result.onSuccess { translated ->
                _translations.update {
                    it + (message.id to TranslationUiState.Done(translated, targetLang.name, true))
                }
            }.onFailure { err ->
                _translations.update {
                    it + (message.id to TranslationUiState.Error(err.message ?: "Translation failed"))
                }
                _events.tryEmit(err.message ?: "Translation failed")
            }
        }
    }

    fun sendFriendRequest(peer: PublicProfile) {
        val me = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.sendFriendRequest(me, peer)
                .onSuccess { _events.tryEmit("Friend request sent to ${peer.fullName}") }
                .onFailure { _events.tryEmit(it.message ?: "Could not send request") }
        }
    }

    fun respondToRequest(requestId: String, accept: Boolean) {
        viewModelScope.launch {
            repository.respondToFriendRequest(requestId, accept)
                .onSuccess { _events.tryEmit(if (accept) "Friend request accepted" else "Request declined") }
                .onFailure { _events.tryEmit(it.message ?: "Could not update request") }
        }
    }

    fun removeFriend(requestId: String) {
        viewModelScope.launch {
            repository.removeFriendRequest(requestId)
                .onSuccess { _events.tryEmit("Friend removed") }
                .onFailure { _events.tryEmit(it.message ?: "Could not remove friend") }
        }
    }

    fun blockUser(peer: PublicProfile) {
        viewModelScope.launch {
            repository.blockUser(peer)
                .onSuccess { _events.tryEmit("${peer.fullName} blocked") }
                .onFailure { _events.tryEmit(it.message ?: "Could not block user") }
        }
    }

    fun unblockUser(blockedUid: String) {
        viewModelScope.launch {
            repository.unblockUser(blockedUid)
                .onSuccess { _events.tryEmit("User unblocked") }
                .onFailure { _events.tryEmit(it.message ?: "Could not unblock user") }
        }
    }

    fun reportUser(reportedUid: String, reason: String, details: String) {
        viewModelScope.launch {
            repository.submitReport(reportedUid, reason, details)
                .onSuccess { _events.tryEmit("Report submitted") }
                .onFailure { _events.tryEmit(it.message ?: "Could not submit report") }
        }
    }

    fun logCallAttempt(peerUid: String, peerName: String, peerColor: String, callType: String) {
        viewModelScope.launch {
            repository.logCall(peerUid, peerName, peerColor, callType, "signaled")
        }
    }

    fun startCallSignal(
        peerUid: String,
        peerName: String,
        peerColor: String,
        callType: String,
        stunServer: String,
        onSignalReady: (String?) -> Unit
    ) {
        val me = (myProfile.value as? UiState.Success)?.data
        viewModelScope.launch {
            val res = repository.createCallSignal(
                caller = me,
                callerFallbackName = userDisplayName.ifBlank { "Member" },
                calleeUid = peerUid,
                calleeName = peerName,
                calleeColor = peerColor,
                callType = callType,
                stunServer = stunServer
            )
            res.onSuccess { signalId ->
                repository.logCall(peerUid, peerName, peerColor, callType, "signaled", direction = "outgoing")
                _events.tryEmit("Ringing $peerName via live signaling...")
                onSignalReady(signalId)
            }.onFailure { err ->
                repository.logCall(peerUid, peerName, peerColor, callType, "setup_required", direction = "outgoing")
                _events.tryEmit(err.message ?: "Opened local call preview")
                onSignalReady(null)
            }
        }
    }

    fun respondToCallSignal(signal: CallSignal, accept: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val status = if (accept) "connected" else "declined"
            val sdpAnswer = if (accept) "lumichat-webrtc-answer-accepted" else ""
            repository.updateCallSignalStatus(signal.id, status, sdpAnswer)
                .onSuccess {
                    if (!accept) {
                        repository.logCall(
                            signal.callerUid,
                            signal.callerName,
                            signal.callerAvatarColor,
                            signal.callType,
                            "declined",
                            direction = "incoming"
                        )
                    }
                    _events.tryEmit(if (accept) "Connected to ${signal.callerName}" else "Call declined")
                    onDone()
                }.onFailure {
                    _events.tryEmit(it.message ?: "Could not update call")
                }
        }
    }

    fun endCallSignal(
        signalId: String?,
        peerUid: String,
        peerName: String,
        peerColor: String,
        callType: String,
        durationSeconds: Long
    ) {
        viewModelScope.launch {
            if (!signalId.isNullOrBlank()) {
                repository.updateCallSignalStatus(signalId, "ended")
            }
            if (durationSeconds > 0L) {
                repository.logCall(peerUid, peerName, peerColor, callType, "ended", durationSeconds, "outgoing")
            }
            _events.tryEmit("Call ended")
        }
    }

    fun saveCallingConfig(stunUrl: String, turnUrl: String, enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.saveCallingConfig(stunUrl, turnUrl, enabled)
            _events.tryEmit("Live WebRTC calling setup saved!")
        }
    }

    fun setBackgroundAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.saveBackgroundAlerts(enabled)
            _events.tryEmit(
                if (enabled) "Background & lockscreen alerts enabled"
                else "Background alerts turned off"
            )
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun toggleFavoriteSticker(sticker: StickerItem) {
        val isFav = favoriteStickers.value.any { it.stickerId == sticker.id }
        viewModelScope.launch {
            repository.toggleFavoriteSticker(sticker, isFav)
        }
    }

    fun deleteAccountData(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAccountData()
                .onSuccess {
                    _events.tryEmit("Account profile data removed")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.message ?: "Could not delete data") }
        }
    }

    override fun onCleared() {
        super.onCleared()
    }
}
