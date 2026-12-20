package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FriendRequest
import com.example.data.GlobalCountries
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.data.UserBlock
import com.example.data.isProfileOnline
import com.example.localization.LocalizedCopy
import com.example.localization.findLanguage
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.AvatarCircle
import com.example.ui.components.EmptyStateIllustration
import com.example.ui.components.bouncePressScale

@Composable
fun FriendsScreen(
    currentUserId: String,
    strings: LocalizedCopy,
    requestsState: UiState<List<FriendRequest>>,
    publicProfiles: List<PublicProfile>,
    blocks: List<UserBlock>,
    onAcceptRequest: (String) -> Unit,
    onRejectRequest: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onMessageUser: (PublicProfile) -> Unit,
    onCallUser: (PublicProfile) -> Unit,
    onGoToDiscover: () -> Unit
) {
    val profileMap = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val blockedIds = remember(blocks) { blocks.map { it.blockedUid }.toSet() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(strings.friends, style = MaterialTheme.typography.headlineLarge)
            Text(
                "Manage global connections and incoming requests",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when (requestsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> EmptyStateIllustration(
                title = "Couldn't load friends",
                body = requestsState.message
            )
            is UiState.Success -> {
                val all = requestsState.data
                val incoming = all.filter { it.status == "pending" && it.toUid == currentUserId && it.fromUid !in blockedIds }
                val outgoing = all.filter { it.status == "pending" && it.fromUid == currentUserId && it.toUid !in blockedIds }
                val accepted = all.filter { it.status == "accepted" }

                if (incoming.isEmpty() && outgoing.isEmpty() && accepted.isEmpty()) {
                    EmptyStateIllustration(
                        title = "Build your global circle",
                        body = "Find people by country, language, or interests in Discover.",
                        actionLabel = strings.discover,
                        onAction = onGoToDiscover
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (incoming.isNotEmpty()) {
                            item {
                                Text(
                                    "Incoming Requests (${incoming.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                )
                            }
                            items(incoming, key = { it.id }) { req ->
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
                                        AvatarCircle(req.fromName, req.fromAvatarColor, size = 48.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(req.fromName, style = MaterialTheme.typography.titleMedium)
                                            Text("@${req.fromUsername}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onRejectRequest(req.id) }) {
                                            Icon(Icons.Rounded.Close, contentDescription = strings.reject, tint = MaterialTheme.colorScheme.error)
                                        }
                                        IconButton(onClick = { onAcceptRequest(req.id) }) {
                                            Icon(Icons.Rounded.Check, contentDescription = strings.accept, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }

                        if (accepted.isNotEmpty()) {
                            item {
                                Text(
                                    "${strings.friends} (${accepted.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                )
                            }
                            items(accepted, key = { it.id }) { req ->
                                val peerUid = if (req.fromUid == currentUserId) req.toUid else req.fromUid
                                val fallbackName = if (req.fromUid == currentUserId) req.toName else req.fromName
                                val fallbackUsername = if (req.fromUid == currentUserId) req.toUsername else req.fromUsername
                                val peerProfile = profileMap[peerUid] ?: PublicProfile(
                                    userId = peerUid,
                                    fullName = fallbackName,
                                    username = fallbackUsername,
                                    avatarColor = req.fromAvatarColor
                                )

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
                                        AvatarCircle(
                                            name = peerProfile.fullName,
                                            colorHex = peerProfile.avatarColor,
                                            size = 48.dp,
                                            showOnline = peerProfile.showOnlineStatus,
                                            online = isProfileOnline(peerProfile)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(peerProfile.fullName, style = MaterialTheme.typography.titleMedium)
                                            val meta = listOfNotNull(
                                                peerProfile.country.takeIf { it.isNotBlank() },
                                                findLanguage(peerProfile.preferredLanguage).name
                                            ).joinToString(" • ")
                                            Text(
                                                meta.ifBlank { "@${peerProfile.username}" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { onMessageUser(peerProfile) }) {
                                            Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Message", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = { onCallUser(peerProfile) }) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Call", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onRemoveFriend(req.id) }) {
                                            Icon(Icons.Rounded.PersonRemove, contentDescription = "Remove friend", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }

                        if (outgoing.isNotEmpty()) {
                            item {
                                Text(
                                    "Sent Requests (${outgoing.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                )
                            }
                            items(outgoing, key = { it.id }) { req ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AvatarCircle(req.toName, "#6366F1", size = 42.dp)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(req.toName, style = MaterialTheme.typography.titleSmall)
                                            Text("Pending approval", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        TextButton(onClick = { onRemoveFriend(req.id) }) {
                                            Text("Cancel")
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    currentUserId: String,
    strings: LocalizedCopy,
    publicProfilesState: UiState<List<PublicProfile>>,
    friendRequests: List<FriendRequest>,
    blocks: List<UserBlock>,
    onSendRequest: (PublicProfile) -> Unit,
    onMessageUser: (PublicProfile) -> Unit,
    onBlockUser: (PublicProfile) -> Unit,
    onReportUser: (peerUid: String, reason: String, details: String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf("All") }
    var selectedProfile by remember { mutableStateOf<PublicProfile?>(null) }
    var reportTarget by remember { mutableStateOf<PublicProfile?>(null) }

    val blockedIds = remember(blocks) { blocks.map { it.blockedUid }.toSet() }
    val requestMap = remember(friendRequests, currentUserId) {
        friendRequests.associateBy { req ->
            if (req.fromUid == currentUserId) req.toUid else req.fromUid
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(152.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_discover_banner),
                    contentDescription = "Global friendship discovery banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xCC060C1A))
                            )
                        )
                        .padding(18.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Public, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                strings.discover,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                        Text(
                            "Meet real people across countries & languages",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search by name, @username, or interest...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("discover_search_input")
            )
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("All") + GlobalCountries.take(8)) { country ->
                    FilterChip(
                        selected = selectedCountry == country,
                        onClick = { selectedCountry = country },
                        label = { Text(country) }
                    )
                }
            }
        }

        when (publicProfilesState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                EmptyStateIllustration("Discovery unavailable", publicProfilesState.message)
            }
            is UiState.Success -> {
                val filtered = publicProfilesState.data.filter { profile ->
                    profile.userId != currentUserId &&
                        profile.userId !in blockedIds &&
                        (selectedCountry == "All" || profile.country.equals(selectedCountry, ignoreCase = true)) &&
                        (search.isBlank() ||
                            profile.fullName.contains(search, ignoreCase = true) ||
                            profile.username.contains(search, ignoreCase = true) ||
                            profile.interests.any { it.contains(search, ignoreCase = true) })
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateIllustration(
                            title = "No matching members yet",
                            body = "When other LumiChat users create public profiles matching your filters, they'll appear here for real global connections."
                        )
                    }
                } else {
                    itemsIndexed(filtered, key = { _, it -> it.userId }) { idx, person ->
                        val req = requestMap[person.userId]
                        val lang = findLanguage(person.preferredLanguage)
                        AnimatedEntranceItem(index = idx) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .bouncePressScale(0.97f)
                                .clickable { selectedProfile = person }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AvatarCircle(
                                        name = person.fullName,
                                        colorHex = person.avatarColor,
                                        size = 54.dp,
                                        photoUrl = if (person.showPhoto) person.photoUrl else null,
                                        showOnline = person.showOnlineStatus,
                                        online = isProfileOnline(person)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(person.fullName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "@${person.username} • ${person.country.ifBlank { "Global" }} • ${lang.flag}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (person.bio.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        person.bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (person.interests.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        person.interests.take(4).forEach { tag ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            ) {
                                                Text(
                                                    tag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onMessageUser(person) },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.ChatBubbleOutline, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Message")
                                    }
                                    OutlinedButton(
                                        onClick = { if (req == null) onSendRequest(person) },
                                        enabled = req == null,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            when (req?.status) {
                                                "accepted" -> "Friends"
                                                "pending" -> strings.requested
                                                else -> strings.addFriend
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

    selectedProfile?.let { person ->
        ModalBottomSheet(onDismissRequest = { selectedProfile = null }) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AvatarCircle(person.fullName, person.avatarColor, size = 76.dp, showOnline = person.showOnlineStatus, online = isProfileOnline(person))
                Spacer(modifier = Modifier.height(12.dp))
                Text(person.fullName, style = MaterialTheme.typography.headlineMedium)
                Text("@${person.username}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Text(person.bio.ifBlank { "No bio added yet." }, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { onBlockUser(person); selectedProfile = null },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Block, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Block")
                    }
                    OutlinedButton(
                        onClick = { reportTarget = person; selectedProfile = null },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Flag, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Report")
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    reportTarget?.let { target ->
        var reason by remember { mutableStateOf("Spam or unwanted messages") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text("Report ${target.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it.take(100) }, label = { Text("Reason") })
                    OutlinedTextField(value = details, onValueChange = { details = it.take(1000) }, label = { Text("Details (optional)") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReportUser(target.userId, reason, details)
                    reportTarget = null
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) { Text("Cancel") }
            }
        )
    }
}
