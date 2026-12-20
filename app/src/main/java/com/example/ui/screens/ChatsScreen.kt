package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppNotification
import com.example.data.Conversation
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.data.isProfileOnline
import com.example.localization.LocalizedCopy
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.AvatarCircle
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.bouncePressScale
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.ChatThemes
import com.example.ui.theme.findChatTheme
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatsScreen(
    currentUserId: String,
    strings: LocalizedCopy,
    conversationsState: UiState<List<Conversation>>,
    publicProfiles: List<PublicProfile>,
    chatThemes: Map<String, String>,
    notifications: List<AppNotification>,
    unreadConversationIds: Set<String> = emptySet(),
    onOpenConversation: (Conversation) -> Unit,
    onStartDirectChat: (PublicProfile) -> Unit,
    onCreateGroup: (title: String, description: String, memberUids: List<String>, color: String, themeId: String) -> Unit,
    onTogglePin: (Conversation) -> Unit,
    onToggleMute: (Conversation) -> Unit,
    onToggleArchive: (Conversation) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onGoToDiscover: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("All") }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<Conversation?>(null) }

    val unreadNotifs = notifications.count { !it.read }
    val profileMap = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LumiChat",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.chats,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(
                onClick = { showNotificationsSheet = true },
                modifier = Modifier.testTag("notifications_button")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadNotifs > 0) {
                            Badge { Text("$unreadNotifs") }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Notifications",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            IconButton(
                onClick = { showCreateGroupDialog = true },
                modifier = Modifier.testTag("create_group_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.GroupAdd,
                    contentDescription = strings.newGroup,
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchChats) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("search_chats_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("All", "Direct", "Groups", "Pinned", "Archived")) { filter ->
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = { Text(filter) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (conversationsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                EmptyStateIllustration(
                    title = "Couldn't load conversations",
                    body = conversationsState.message,
                    actionLabel = "Discover Friends",
                    onAction = onGoToDiscover
                )
            }
            is UiState.Success -> {
                val allConvs = conversationsState.data
                val filtered = remember(allConvs, searchQuery, activeFilter, currentUserId, profileMap) {
                    allConvs.filter { conv ->
                        val isArchived = currentUserId in conv.archivedBy
                        val matchesTab = when (activeFilter) {
                            "Archived" -> isArchived
                            "Pinned" -> !isArchived && currentUserId in conv.pinnedBy
                            "Groups" -> !isArchived && conv.conversationType == "group"
                            "Direct" -> !isArchived && conv.conversationType == "direct"
                            else -> !isArchived
                        }
                        val peerUid = conv.memberUids.firstOrNull { it != currentUserId }
                        val peerName = if (conv.conversationType == "direct" && peerUid != null) {
                            profileMap[peerUid]?.fullName ?: conv.title
                        } else conv.title
                        val matchesQuery = searchQuery.isBlank() ||
                            peerName.contains(searchQuery, ignoreCase = true) ||
                            conv.lastMessageText.contains(searchQuery, ignoreCase = true)
                        matchesTab && matchesQuery
                    }
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyStateIllustration(
                            title = if (activeFilter == "Archived") "No archived chats" else strings.emptyChatsTitle,
                            body = if (activeFilter == "Archived") "Long-press any chat to archive it here." else strings.emptyChatsBody,
                            drawableRes = if (activeFilter == "All") R.drawable.img_empty_chats else null,
                            actionLabel = if (activeFilter == "All") strings.newChat else null,
                            onAction = if (activeFilter == "All") ({ showNewChatDialog = true }) else null
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(filtered, key = { _, it -> it.id }) { idx, conv ->
                            val peerUid = conv.memberUids.firstOrNull { it != currentUserId }
                            val peerProfile = if (conv.conversationType == "direct" && peerUid != null) {
                                profileMap[peerUid]
                            } else null
                            val displayTitle = peerProfile?.fullName?.ifBlank { conv.title } ?: conv.title
                            val avatarColor = peerProfile?.avatarColor ?: conv.avatarColor
                            val isPinned = currentUserId in conv.pinnedBy
                            val isMuted = currentUserId in conv.mutedBy
                            val isUnread = conv.id in unreadConversationIds
                            val activeTheme = findChatTheme(chatThemes[conv.id] ?: conv.themeId)

                            AnimatedEntranceItem(index = idx) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isUnread) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surface,
                                tonalElevation = if (isUnread) 3.dp else 1.dp,
                                border = when {
                                    isUnread -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                                    isPinned -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                    else -> null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncePressScale(0.97f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .combinedClickable(
                                        onClick = { onOpenConversation(conv) },
                                        onLongClick = { actionTarget = conv }
                                    )
                                    .testTag("conversation_card_${conv.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AvatarCircle(
                                        name = displayTitle,
                                        colorHex = avatarColor,
                                        size = 52.dp,
                                        photoUrl = if (peerProfile?.showPhoto == true) peerProfile.photoUrl else null,
                                        showOnline = conv.conversationType == "direct" && peerProfile?.showOnlineStatus == true,
                                        online = isProfileOnline(peerProfile)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = displayTitle,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (conv.conversationType == "group") {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = "${conv.memberUids.size}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val isPeerTyping = conv.typingUids.any { it != currentUserId }
                                        val isMyLastMsg = conv.lastMessageSenderId == currentUserId && conv.lastMessageText.isNotBlank()
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isPeerTyping) {
                                                Text(
                                                    text = "typing...",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color(0xFF34D399),
                                                    maxLines = 1
                                                )
                                            } else {
                                                if (isMyLastMsg) {
                                                    val peerOnline = isProfileOnline(peerProfile)
                                                    Icon(
                                                        imageVector = if (peerOnline) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                                        contentDescription = if (peerOnline) "Delivered" else "Sent",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                }
                                                Text(
                                                    text = conv.lastMessageText.ifBlank { "Tap to start chatting" },
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal
                                                    ),
                                                    color = if (isUnread) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = formatTimestamp(conv.lastMessageAt ?: conv.updatedAt),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (isUnread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isUnread) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.primary
                                                ) {
                                                    Text(
                                                        text = "NEW",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(activeTheme.outgoingStart, activeTheme.outgoingEnd)
                                                        )
                                                    )
                                            )
                                            if (isPinned) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PushPin,
                                                    contentDescription = "Pinned",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            if (isMuted) {
                                                Icon(
                                                    imageVector = Icons.Rounded.VolumeOff,
                                                    contentDescription = "Muted",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(14.dp)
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
        }
    }

    // Long-press actions sheet
    actionTarget?.let { conv ->
        val isPinned = currentUserId in conv.pinnedBy
        val isMuted = currentUserId in conv.mutedBy
        val isArchived = currentUserId in conv.archivedBy
        ModalBottomSheet(onDismissRequest = { actionTarget = null }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(conv.title, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                SheetActionRow(Icons.Rounded.PushPin, if (isPinned) "Unpin chat" else "Pin chat") {
                    onTogglePin(conv); actionTarget = null
                }
                SheetActionRow(Icons.Rounded.NotificationsOff, if (isMuted) "Unmute notifications" else "Mute notifications") {
                    onToggleMute(conv); actionTarget = null
                }
                SheetActionRow(
                    if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    if (isArchived) "Unarchive chat" else "Archive chat"
                ) {
                    onToggleArchive(conv); actionTarget = null
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // New Direct Chat picker
    if (showNewChatDialog) {
        val candidates = publicProfiles.filter { it.userId != currentUserId }
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text(strings.newChat) },
            text = {
                if (candidates.isEmpty()) {
                    Text(
                        "No other discoverable members yet. Once a friend joins LumiChat and sets up their profile, they will appear here.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(candidates, key = { it.userId }) { person ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showNewChatDialog = false
                                        onStartDirectChat(person)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AvatarCircle(person.fullName, person.avatarColor, size = 40.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(person.fullName, style = MaterialTheme.typography.titleSmall)
                                        Text("@${person.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewChatDialog = false }) { Text("Close") }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatDialog = false; onGoToDiscover() }) { Text("Discover") }
            }
        )
    }

    // Create Group Dialog
    if (showCreateGroupDialog) {
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var chosenColor by remember { mutableStateOf(AvatarPalette[1]) }
        var chosenTheme by remember { mutableStateOf("aurora_lights") }
        val chosenMembers = remember { mutableStateListOf<String>() }
        val others = publicProfiles.filter { it.userId != currentUserId }

        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text(strings.newGroup) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(100) },
                        label = { Text("Group name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(300) },
                        label = { Text("Description (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AvatarPalette.take(6).forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(if (chosenColor == hex) 2.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    .clickable { chosenColor = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (chosenColor == hex) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Text("Theme", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ChatThemes.take(8)) { theme ->
                            FilterChip(
                                selected = chosenTheme == theme.id,
                                onClick = { chosenTheme = theme.id },
                                label = { Text(theme.name.substringBefore(" ")) }
                            )
                        }
                    }
                    if (others.isNotEmpty()) {
                        Text("Add members", style = MaterialTheme.typography.labelMedium)
                        others.take(5).forEach { p ->
                            val checked = p.userId in chosenMembers
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) chosenMembers.remove(p.userId) else chosenMembers.add(p.userId)
                                    }
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    if (checked) chosenMembers.remove(p.userId) else chosenMembers.add(p.userId)
                                })
                                Text(p.fullName, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateGroup(title, description, chosenMembers.toList(), chosenColor, chosenTheme)
                            showCreateGroupDialog = false
                        }
                    },
                    enabled = title.isNotBlank()
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCreateGroupDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Notifications bottom sheet
    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Notifications", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                if (notifications.isEmpty()) {
                    Text(
                        "You're all caught up. Friend requests and activity updates will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    notifications.take(15).forEach { notif ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (notif.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onMarkNotificationRead(notif.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(notif.title, style = MaterialTheme.typography.titleSmall)
                                Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
