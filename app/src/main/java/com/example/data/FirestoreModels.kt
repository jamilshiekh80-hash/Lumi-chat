package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class PrivateUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val bio: String = "",
    val country: String = "",
    val preferredLanguage: String = "en",
    val interests: List<String> = emptyList(),
    val avatarColor: String = "#3B82F6",
    val photoUrl: String? = null,
    val online: Boolean = false,
    val showOnlineStatus: Boolean = true,
    val showPhoto: Boolean = true,
    val visibility: String = "public",
    @ServerTimestamp val lastSeen: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val globalThemeId: String = "ocean_blue",
    val darkMode: Boolean = true,
    val appLanguage: String = "en",
    val translationLanguage: String = "en",
    val notificationsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val showReadReceipts: Boolean = true,
    val showLastSeen: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThemePreference(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val themeId: String = "ocean_blue",
    val wallpaperStyle: String = "gradient",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val conversationType: String = "direct",
    val title: String = "",
    val description: String = "",
    val avatarColor: String = "#3B82F6",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val themeId: String = "ocean_blue",
    val pinnedBy: List<String> = emptyList(),
    val mutedBy: List<String> = emptyList(),
    val archivedBy: List<String> = emptyList(),
    val typingUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Message(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "text",
    val stickerId: String? = null,
    val stickerEmoji: String? = null,
    val stickerLabel: String? = null,
    val attachmentId: String? = null,
    val attachmentName: String? = null,
    val attachmentMime: String? = null,
    val attachmentSizeBytes: Long? = null,
    val attachmentChunkCount: Int? = null,
    val attachmentPreviewBase64: String? = null,
    val replyToId: String? = null,
    val replyToText: String? = null,
    val replyToSenderName: String? = null,
    val reactionEntries: List<String> = emptyList(),
    val pinned: Boolean = false,
    val starredBy: List<String> = emptyList(),
    val deliveredTo: List<String> = emptyList(),
    val readBy: List<String> = emptyList(),
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttachmentChunk(
    @DocumentId val id: String = "",
    val attachmentId: String = "",
    val chunkIndex: Int = 0,
    val totalChunks: Int = 1,
    val dataBase64: String = "",
    val fileName: String = "",
    val mimeType: String = "application/octet-stream",
    val sizeBytes: Long = 0L,
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromUsername: String = "",
    val fromAvatarColor: String = "#3B82F6",
    val toUid: String = "",
    val toName: String = "",
    val toUsername: String = "",
    val status: String = "pending",
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBlock(
    @DocumentId val id: String = "",
    val blockedUid: String = "",
    val blockedName: String = "",
    val blockedUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val peerUid: String = "",
    val peerName: String = "",
    val peerAvatarColor: String = "#3B82F6",
    val callType: String = "audio",
    val direction: String = "outgoing",
    val durationSeconds: Long = 0L,
    val status: String = "connected",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSignal(
    @DocumentId val id: String = "",
    val callerUid: String = "",
    val callerName: String = "",
    val callerAvatarColor: String = "#3B82F6",
    val calleeUid: String = "",
    val calleeName: String = "",
    val calleeAvatarColor: String = "#8B5CF6",
    val callType: String = "audio",
    val status: String = "ringing",
    val stunServer: String = "stun:stun.l.google.com:19302",
    val sdpOffer: String = "",
    val sdpAnswer: String = "",
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IceCandidateDoc(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0,
    val candidate: String = "",
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val notificationType: String = "system",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteSticker(
    @DocumentId val id: String = "",
    val stickerId: String = "",
    val emoji: String = "",
    val label: String = "",
    val category: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class StickerItem(
    val id: String,
    val emoji: String,
    val label: String,
    val category: String,
    val animated: Boolean = false
)

object StickerCatalog {
    val categories = listOf(
        "Funny", "Cute", "Love", "Friendship", "Birthday", "Celebration", "Reactions", "Animated"
    )

    val stickers = listOf(
        // Funny
        StickerItem("fun_laugh", "😂", "LOL", "Funny"),
        StickerItem("fun_rofl", "🤣", "Can't Stop", "Funny"),
        StickerItem("fun_clown", "🤪", "Goofy", "Funny"),
        StickerItem("fun_wink", "😜", "Tease", "Funny"),
        StickerItem("fun_skull", "💀", "Dead", "Funny"),
        StickerItem("fun_sunglass", "😎", "Too Cool", "Funny"),
        // Cute
        StickerItem("cute_bear", "🧸", "Warm Hug", "Cute"),
        StickerItem("cute_cat", "🐱", "Meow!", "Cute"),
        StickerItem("cute_sparkle", "🥺", "Please?", "Cute"),
        StickerItem("cute_panda", "🐼", "Panda Hi", "Cute"),
        StickerItem("cute_bunny", "🐰", "Hop In", "Cute"),
        StickerItem("cute_flower", "🌸", "Sweet", "Cute"),
        // Love
        StickerItem("love_heart", "❤️", "Love You", "Love"),
        StickerItem("love_eyes", "😍", "Obsessed", "Love"),
        StickerItem("love_kiss", "😘", "Muah!", "Love"),
        StickerItem("love_spark", "💖", "Glowing", "Love"),
        StickerItem("love_letter", "💌", "For You", "Love"),
        StickerItem("love_hands", "🫶", "Heart Hands", "Love"),
        // Friendship
        StickerItem("fr_wave", "👋", "Hey Friend!", "Friendship"),
        StickerItem("fr_hug", "🤗", "Big Hug", "Friendship"),
        StickerItem("fr_high5", "🙌", "High Five", "Friendship"),
        StickerItem("fr_coffee", "☕", "Catch Up?", "Friendship"),
        StickerItem("fr_globe", "🌍", "World Pal", "Friendship"),
        StickerItem("fr_fist", "🤜", "Respect", "Friendship"),
        // Birthday
        StickerItem("bd_cake", "🎂", "Happy B-Day!", "Birthday"),
        StickerItem("bd_gift", "🎁", "Surprise!", "Birthday"),
        StickerItem("bd_balloon", "🎈", "Make a Wish", "Birthday"),
        StickerItem("bd_crown", "👑", "Royalty", "Birthday"),
        // Celebration
        StickerItem("cel_party", "🎉", "Woohoo!", "Celebration"),
        StickerItem("cel_confetti", "🎊", "Congrats!", "Celebration"),
        StickerItem("cel_fire", "🔥", "On Fire!", "Celebration"),
        StickerItem("cel_trophy", "🏆", "Champion", "Celebration"),
        StickerItem("cel_rocket", "🚀", "Let's Go!", "Celebration"),
        StickerItem("cel_stars", "✨", "Amazing", "Celebration"),
        // Reactions
        StickerItem("rx_like", "👍", "Got It", "Reactions"),
        StickerItem("rx_clap", "👏", "Bravo", "Reactions"),
        StickerItem("rx_wow", "🤯", "Mind Blown", "Reactions"),
        StickerItem("rx_think", "🤔", "Thinking", "Reactions"),
        StickerItem("rx_100", "💯", "100%", "Reactions"),
        StickerItem("rx_salute", "🫡", "On It", "Reactions"),
        // Animated
        StickerItem("ani_bounce_hi", "👋", "Wave!", "Animated", animated = true),
        StickerItem("ani_pulse_love", "💖", "Heartbeat", "Animated", animated = true),
        StickerItem("ani_spin_party", "🎉", "Confetti!", "Animated", animated = true),
        StickerItem("ani_glow_fire", "🔥", "Lit!", "Animated", animated = true),
        StickerItem("ani_float_star", "🌟", "Starlight", "Animated", animated = true),
        StickerItem("ani_rocket_go", "🚀", "Blast Off", "Animated", animated = true)
    )

    val quickEmojis = listOf("😀", "😂", "❤️", "😍", "🔥", "👍", "🙌", "🎉", "🥺", "😎", "🫶", "🌍", "✨", "💯", "😢", "🤝", "☕", "🎶")
    val reactionEmojis = listOf("❤️", "😂", "👍", "🔥", "😮", "🙏")
}

val GlobalInterests = listOf(
    "Travel", "Music", "Coding", "Photography", "Gaming",
    "Movies", "Books", "Fitness", "Cooking", "Languages", "Art", "Coffee"
)

val GlobalCountries = listOf(
    "Pakistan", "United States", "United Kingdom", "UAE", "Saudi Arabia",
    "Turkey", "Japan", "South Korea", "India", "Bangladesh",
    "Germany", "France", "Spain", "Brazil", "Indonesia", "Canada"
)
