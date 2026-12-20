package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Conversation
import com.example.data.FavoriteSticker
import com.example.data.Message
import com.example.data.PublicProfile
import com.example.data.StickerCatalog
import com.example.data.StickerItem
import com.example.data.UiState
import com.example.data.isProfileOnline
import com.example.localization.LocalizedCopy
import com.example.localization.findLanguage
import com.example.ui.TranslationUiState
import com.example.ui.components.AnimatedStickerBadge
import com.example.ui.components.AvatarCircle
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.EmojiReactionBurstOverlay
import com.example.ui.components.bouncePressScale
import com.example.ui.components.formatFileSize
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ChatThemeSpec
import com.example.ui.theme.ChatThemes
import com.example.ui.theme.findChatTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(
    conversation: Conversation,
    currentUserId: String,
    strings: LocalizedCopy,
    translationLangCode: String,
    activeThemeId: String,
    messagesState: UiState<List<Message>>,
    translations: Map<String, TranslationUiState>,
    publicProfiles: List<PublicProfile>,
    favoriteStickers: List<FavoriteSticker>,
    onBack: () -> Unit,
    onSendText: (text: String, replyTo: Message?) -> Unit,
    onSendSticker: (StickerItem) -> Unit,
    onSendAttachment: (fileName: String, mimeType: String, sizeBytes: Long) -> Unit,
    onToggleReaction: (Message, String) -> Unit,
    onTogglePin: (Message) -> Unit,
    onToggleStar: (Message) -> Unit,
    onEditMessage: (Message, String) -> Unit,
    onDeleteMessage: (Message) -> Unit,
    onTranslateMessage: (Message) -> Unit,
    onSelectChatTheme: (String) -> Unit,
    onToggleFavoriteSticker: (StickerItem) -> Unit,
    onStartCall: (peerUid: String, peerName: String, peerColor: String, callType: String) -> Unit,
    onLeaveGroup: () -> Unit,
    onCopyFeedback: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val chatTheme = findChatTheme(activeThemeId)
    val profileMap = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val peerUid = conversation.memberUids.firstOrNull { it != currentUserId }
    val peerProfile = if (conversation.conversationType == "direct" && peerUid != null) profileMap[peerUid] else null
    val headerTitle = peerProfile?.fullName?.ifBlank { conversation.title } ?: conversation.title
    val headerColor = peerProfile?.avatarColor ?: conversation.avatarColor

    var inputText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<Message?>(null) }
    var editTarget by remember { mutableStateOf<Message?>(null) }
    var selectedMessage by remember { mutableStateOf<Message?>(null) }
    var showStickerPanel by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showGroupInfo by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var stickerCategory by remember { mutableStateOf("Funny") }
    var stickerSearch by remember { mutableStateOf("") }
    var burstEmoji by remember { mutableStateOf<String?>(null) }
    var burstKey by remember { mutableIntStateOf(0) }

    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val (name, size) = queryUriMetadata(context, uri, "photo.jpg")
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            onSendAttachment(name, mime, size)
        }
    }

    // Zero-permission SAF Document Picker
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val (name, size) = queryUriMetadata(context, uri, "document.pdf")
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            onSendAttachment(name, mime, size)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ChatWallpaperBackground(theme = chatTheme, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Glassmorphic Chat Header
            Surface(
                color = chatTheme.headerBg,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = chatTheme.headerText)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { if (conversation.conversationType == "group") showGroupInfo = true }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarCircle(
                            name = headerTitle,
                            colorHex = headerColor,
                            size = 40.dp,
                            photoUrl = if (peerProfile?.showPhoto == true) peerProfile.photoUrl else null,
                            showOnline = conversation.conversationType == "direct" && peerProfile?.showOnlineStatus == true,
                            online = isProfileOnline(peerProfile)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = chatTheme.headerText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (conversation.conversationType == "group") {
                                    "${conversation.memberUids.size} members • ${chatTheme.name}"
                                } else {
                                    "${if (isProfileOnline(peerProfile)) strings.online else strings.offline} • ${chatTheme.name}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = chatTheme.headerText.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = { showThemePicker = true },
                        modifier = Modifier.testTag("chat_theme_button")
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = strings.chatTheme, tint = chatTheme.accent)
                    }
                    IconButton(
                        onClick = {
                            onStartCall(peerUid ?: conversation.id, headerTitle, headerColor, "audio")
                        }
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Audio call", tint = chatTheme.headerText)
                    }
                    IconButton(
                        onClick = {
                            onStartCall(peerUid ?: conversation.id, headerTitle, headerColor, "video")
                        }
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = "Video call", tint = chatTheme.headerText)
                    }
                }
            }

            // Pinned message strip
            val pinnedMessage = messages.lastOrNull { it.pinned && !it.deleted }
            if (pinnedMessage != null) {
                Surface(
                    color = chatTheme.headerBg.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PushPin, null, tint = chatTheme.accent, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = pinnedMessage.text.ifBlank { pinnedMessage.stickerLabel ?: "Pinned message" },
                            style = MaterialTheme.typography.bodySmall,
                            color = chatTheme.headerText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Message timeline
            when (messagesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = chatTheme.accent)
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(messagesState.message, color = chatTheme.headerText)
                    }
                }
                is UiState.Success -> {
                    if (messages.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = chatTheme.incomingBg.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "Say hello in any language, drop a sticker, or tap the palette icon to customize this chat's theme.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = chatTheme.incomingText,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                MessageBubbleRow(
                                    message = msg,
                                    isMine = msg.senderId == currentUserId,
                                    isGroup = conversation.conversationType == "group",
                                    chatTheme = chatTheme,
                                    strings = strings,
                                    translationState = translations[msg.id],
                                    currentUserId = currentUserId,
                                    onLongPress = { selectedMessage = msg },
                                    onTranslateClick = { onTranslateMessage(msg) },
                                    onReactionClick = { emoji ->
                                        burstEmoji = emoji
                                        burstKey += 1
                                        onToggleReaction(msg, emoji)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Reply / Edit preview banner
            AnimatedVisibility(visible = replyTarget != null || editTarget != null) {
                Surface(
                    color = chatTheme.headerBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (editTarget != null) Icons.Rounded.Edit else Icons.Rounded.Reply,
                            contentDescription = null,
                            tint = chatTheme.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (editTarget != null) "Editing message" else "Replying to ${replyTarget?.senderName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = chatTheme.accent
                            )
                            Text(
                                text = editTarget?.text ?: replyTarget?.text.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = chatTheme.headerText.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { replyTarget = null; editTarget = null; inputText = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = chatTheme.headerText)
                        }
                    }
                }
            }

            // Composer bar
            Surface(
                color = chatTheme.headerBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        onClick = { showStickerPanel = !showStickerPanel },
                        modifier = Modifier.testTag("sticker_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEmotions,
                            contentDescription = strings.stickers,
                            tint = if (showStickerPanel) chatTheme.accent else chatTheme.headerText.copy(alpha = 0.85f)
                        )
                    }
                    IconButton(
                        onClick = { showAttachmentSheet = true },
                        modifier = Modifier.testTag("attach_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AttachFile,
                            contentDescription = "Attach file",
                            tint = chatTheme.headerText.copy(alpha = 0.85f)
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it.take(2000) },
                        placeholder = {
                            Text(
                                strings.messageHint,
                                color = chatTheme.incomingText.copy(alpha = 0.55f)
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = chatTheme.incomingBg,
                            unfocusedContainerColor = chatTheme.incomingBg,
                            focusedTextColor = chatTheme.incomingText,
                            unfocusedTextColor = chatTheme.incomingText,
                            focusedBorderColor = chatTheme.accent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("message_input")
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = {
                            val trimmed = inputText.trim()
                            if (trimmed.isNotEmpty()) {
                                val editing = editTarget
                                if (editing != null) {
                                    onEditMessage(editing, trimmed)
                                    editTarget = null
                                } else {
                                    onSendText(trimmed, replyTarget)
                                    replyTarget = null
                                }
                                inputText = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .bouncePressScale(0.88f)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(chatTheme.outgoingStart, chatTheme.outgoingEnd)
                                )
                            )
                            .testTag("send_message_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.send,
                            tint = chatTheme.outgoingText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Expandable Sticker & Emoji Panel
            AnimatedVisibility(
                visible = showStickerPanel,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                StickerPanel(
                    chatTheme = chatTheme,
                    selectedCategory = stickerCategory,
                    searchQuery = stickerSearch,
                    favoriteStickers = favoriteStickers,
                    onCategoryChange = { stickerCategory = it },
                    onSearchChange = { stickerSearch = it },
                    onQuickEmoji = { emoji -> inputText += emoji },
                    onSendSticker = { sticker ->
                        burstEmoji = sticker.emoji
                        burstKey += 1
                        onSendSticker(sticker)
                        showStickerPanel = false
                    },
                    onToggleFavorite = onToggleFavoriteSticker
                )
            }
        }

        // Animated floating emoji burst overlay
        EmojiReactionBurstOverlay(
            emoji = burstEmoji,
            burstKey = burstKey,
            onDone = { burstEmoji = null }
        )
    }

    // Message Action Bottom Sheet
    selectedMessage?.let { msg ->
        val isMine = msg.senderId == currentUserId
        val isStarred = currentUserId in msg.starredBy
        ModalBottomSheet(onDismissRequest = { selectedMessage = null }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                // Quick reactions strip
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StickerCatalog.reactionEmojis.forEach { emoji ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable {
                                    burstEmoji = emoji
                                    burstKey += 1
                                    onToggleReaction(msg, emoji)
                                    selectedMessage = null
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }

                if (!msg.deleted && msg.messageType == "text") {
                    MessageActionItem(Icons.Rounded.Translate, "${strings.translate} → ${findLanguage(translationLangCode).name}") {
                        onTranslateMessage(msg); selectedMessage = null
                    }
                    MessageActionItem(Icons.Rounded.ContentCopy, "Copy text") {
                        clipboard.setText(AnnotatedString(msg.text))
                        onCopyFeedback("Message copied")
                        selectedMessage = null
                    }
                }
                MessageActionItem(Icons.Rounded.Reply, "Reply") {
                    replyTarget = msg; editTarget = null; selectedMessage = null
                }
                MessageActionItem(Icons.Rounded.PushPin, if (msg.pinned) "Unpin" else "Pin message") {
                    onTogglePin(msg); selectedMessage = null
                }
                MessageActionItem(
                    if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    if (isStarred) "Remove star" else "Star message"
                ) {
                    onToggleStar(msg); selectedMessage = null
                }
                if (isMine && !msg.deleted && msg.messageType == "text") {
                    MessageActionItem(Icons.Rounded.Edit, "Edit message") {
                        editTarget = msg; replyTarget = null; inputText = msg.text; selectedMessage = null
                    }
                }
                if (isMine && !msg.deleted) {
                    MessageActionItem(Icons.Rounded.Delete, "Delete message") {
                        onDeleteMessage(msg); selectedMessage = null
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Individual Chat Theme Picker (15 Themes!)
    if (showThemePicker) {
        ModalBottomSheet(onDismissRequest = { showThemePicker = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text("Chat Theme (${ChatThemes.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Applies to this conversation independently and syncs across your devices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(340.dp)
                ) {
                    items(ChatThemes, key = { it.id }) { theme ->
                        val selected = theme.id == activeThemeId
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                if (selected) 2.5.dp else 1.dp,
                                if (selected) theme.accent else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .height(86.dp)
                                .clickable {
                                    onSelectChatTheme(theme.id)
                                    showThemePicker = false
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.linearGradient(listOf(theme.bgStart, theme.bgEnd)))
                                    .padding(8.dp)
                            ) {
                                // Mini bubble preview
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .width(34.dp)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(Brush.linearGradient(listOf(theme.outgoingStart, theme.outgoingEnd)))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .width(30.dp)
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(theme.incomingBg)
                                )
                                Row(
                                    modifier = Modifier.align(Alignment.BottomStart),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = theme.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.headerText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = theme.accent,
                                        modifier = Modifier.align(Alignment.TopStart).size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Attachment Picker Sheet (zero-permission Photo Picker & SAF)
    if (showAttachmentSheet) {
        ModalBottomSheet(onDismissRequest = { showAttachmentSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text("Share Media or File", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Uses Android's zero-permission Photo & Document pickers. File details sync in chat; binary cloud storage requires Firebase Storage setup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                MessageActionItem(Icons.Rounded.Image, "Photo or Video (Gallery)") {
                    showAttachmentSheet = false
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                }
                MessageActionItem(Icons.Rounded.InsertDriveFile, "Document / Audio / File") {
                    showAttachmentSheet = false
                    docPicker.launch(arrayOf("*/*"))
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Group Info Dialog
    if (showGroupInfo) {
        AlertDialog(
            onDismissRequest = { showGroupInfo = false },
            title = { Text(conversation.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (conversation.description.isNotBlank()) {
                        Text(conversation.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("Members (${conversation.memberUids.size})", style = MaterialTheme.typography.titleSmall)
                    conversation.memberUids.forEach { uid ->
                        val p = profileMap[uid]
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Group, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = p?.fullName ?: if (uid == currentUserId) "You" else uid.take(12),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (uid in conversation.adminUids) {
                                Text("  • Admin", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupInfo = false }) { Text("Close") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showGroupInfo = false
                    onLeaveGroup()
                }) { Text("Leave Group", color = MaterialTheme.colorScheme.error) }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleRow(
    message: Message,
    isMine: Boolean,
    isGroup: Boolean,
    chatTheme: ChatThemeSpec,
    strings: LocalizedCopy,
    translationState: TranslationUiState?,
    currentUserId: String,
    onLongPress: () -> Unit,
    onTranslateClick: () -> Unit,
    onReactionClick: (String) -> Unit
) {
    val groupedReactions = remember(message.reactionEntries) {
        message.reactionEntries
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) parts[0] to parts[1] else null
            }
            .groupBy({ it.first }, { it.second })
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        if (isGroup && !isMine) {
            Text(
                text = message.senderName,
                style = MaterialTheme.typography.labelSmall,
                color = chatTheme.accent,
                modifier = Modifier.padding(start = 10.dp, bottom = 2.dp)
            )
        }

        if (message.messageType == "sticker" && !message.deleted) {
            val sticker = StickerCatalog.stickers.firstOrNull { it.id == message.stickerId }
                ?: StickerItem(message.stickerId ?: "s", message.stickerEmoji ?: "✨", message.stickerLabel ?: "", "Reactions")
            Column(
                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                modifier = Modifier
                    .combinedClickable(onClick = {}, onLongClick = onLongPress)
                    .padding(horizontal = 6.dp)
            ) {
                AnimatedStickerBadge(sticker = sticker, fontSizeSp = 64f)
                Text(
                    text = formatTimestamp(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = chatTheme.headerText.copy(alpha = 0.65f)
                )
            }
        } else {
            val bubbleShape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isMine) 20.dp else 6.dp,
                bottomEnd = if (isMine) 6.dp else 20.dp
            )

            Box(
                modifier = Modifier
                    .widthIn(max = 290.dp)
                    .clip(bubbleShape)
                    .then(
                        if (isMine) {
                            Modifier.background(
                                Brush.linearGradient(listOf(chatTheme.outgoingStart, chatTheme.outgoingEnd))
                            )
                        } else {
                            Modifier.background(chatTheme.incomingBg)
                        }
                    )
                    .combinedClickable(
                        onClick = {},
                        onLongClick = onLongPress
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column {
                    // Reply reference
                    if (!message.replyToText.isNullOrBlank() && !message.deleted) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = (if (isMine) chatTheme.outgoingText else chatTheme.accent).copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = message.replyToSenderName ?: "Reply",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) chatTheme.outgoingText else chatTheme.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = message.replyToText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = (if (isMine) chatTheme.outgoingText else chatTheme.incomingText).copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (message.messageType == "attachment" && !message.deleted) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.InsertDriveFile,
                                contentDescription = null,
                                tint = if (isMine) chatTheme.outgoingText else chatTheme.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = message.attachmentName ?: "Shared file",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isMine) chatTheme.outgoingText else chatTheme.incomingText
                                )
                                val meta = listOfNotNull(
                                    message.attachmentMime?.takeIf { it.isNotBlank() },
                                    formatFileSize(message.attachmentSizeBytes).takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = (if (isMine) chatTheme.outgoingText else chatTheme.incomingText).copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }
                    } else {
                        val displayText = when {
                            message.deleted -> "This message was deleted"
                            translationState is TranslationUiState.Done && translationState.showingTranslated ->
                                translationState.translatedText
                            else -> message.text
                        }
                        Text(
                            text = displayText,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontStyle = if (message.deleted) FontStyle.Italic else FontStyle.Normal
                            ),
                            color = (if (isMine) chatTheme.outgoingText else chatTheme.incomingText)
                                .copy(alpha = if (message.deleted) 0.65f else 1f)
                        )
                    }

                    if (translationState is TranslationUiState.Loading) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.5.dp,
                                color = if (isMine) chatTheme.outgoingText else chatTheme.accent
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Translating...",
                                style = MaterialTheme.typography.labelSmall,
                                color = (if (isMine) chatTheme.outgoingText else chatTheme.incomingText).copy(alpha = 0.7f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatTimestamp(message.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = (if (isMine) chatTheme.outgoingText else chatTheme.incomingText).copy(alpha = 0.68f)
                        )
                        if (message.edited) {
                            Text(
                                "edited",
                                style = MaterialTheme.typography.labelSmall,
                                color = (if (isMine) chatTheme.outgoingText else chatTheme.incomingText).copy(alpha = 0.68f)
                            )
                        }
                        if (currentUserId in message.starredBy) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = "Starred",
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        if (!message.deleted && message.messageType == "text") {
                            val label = if (translationState is TranslationUiState.Done && translationState.showingTranslated) {
                                strings.showOriginal
                            } else strings.translate
                            Text(
                                text = "· $label",
                                style = MaterialTheme.typography.labelSmall,
                                color = (if (isMine) chatTheme.outgoingText else chatTheme.accent).copy(alpha = 0.92f),
                                modifier = Modifier.clickable { onTranslateClick() }
                            )
                        }
                    }
                }
            }
        }

        // Reaction chips
        if (groupedReactions.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 3.dp, start = 6.dp, end = 6.dp)
            ) {
                groupedReactions.forEach { (emoji, users) ->
                    val reactedByMe = currentUserId in users
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (reactedByMe) chatTheme.accent.copy(alpha = 0.25f) else chatTheme.incomingBg,
                        border = BorderStroke(
                            1.dp,
                            if (reactedByMe) chatTheme.accent else Color.Transparent
                        ),
                        modifier = Modifier.clickable { onReactionClick(emoji) }
                    ) {
                        Text(
                            text = "$emoji ${users.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = chatTheme.incomingText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StickerPanel(
    chatTheme: ChatThemeSpec,
    selectedCategory: String,
    searchQuery: String,
    favoriteStickers: List<FavoriteSticker>,
    onCategoryChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onQuickEmoji: (String) -> Unit,
    onSendSticker: (StickerItem) -> Unit,
    onToggleFavorite: (StickerItem) -> Unit
) {
    val favIds = remember(favoriteStickers) { favoriteStickers.map { it.stickerId }.toSet() }
    val shownStickers = remember(selectedCategory, searchQuery, favIds) {
        StickerCatalog.stickers.filter { sticker ->
            val catMatch = when {
                searchQuery.isNotBlank() -> sticker.label.contains(searchQuery, ignoreCase = true) ||
                    sticker.category.contains(searchQuery, ignoreCase = true)
                selectedCategory == "Favorites" -> sticker.id in favIds
                else -> sticker.category == selectedCategory
            }
            catMatch
        }
    }

    Surface(
        color = chatTheme.headerBg,
        modifier = Modifier.fillMaxWidth().height(260.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
            // Quick emojis row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(StickerCatalog.quickEmojis) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onQuickEmoji(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 22.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            // Category chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("Favorites") + StickerCatalog.categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat && searchQuery.isBlank(),
                        onClick = { onSearchChange(""); onCategoryChange(cat) },
                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(shownStickers, key = { it.id }) { sticker ->
                    val isFav = sticker.id in favIds
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = chatTheme.incomingBg.copy(alpha = 0.72f),
                        modifier = Modifier
                            .height(84.dp)
                            .clickable { onSendSticker(sticker) }
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable { onToggleFavorite(sticker) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite sticker",
                                    tint = if (isFav) Color(0xFFEC4899) else chatTheme.incomingText.copy(alpha = 0.5f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AnimatedStickerBadge(sticker, fontSizeSp = 28f)
                                Text(
                                    sticker.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = chatTheme.incomingText,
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
}

@Composable
private fun MessageActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

private fun queryUriMetadata(
    context: android.content.Context,
    uri: Uri,
    fallbackName: String
): Pair<String, Long> {
    var name = fallbackName
    var size = 0L
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: fallbackName
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
    } catch (_: Exception) {
    }
    return name to size
}
