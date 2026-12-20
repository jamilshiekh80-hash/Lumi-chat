package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

fun isProfileOnline(profile: PublicProfile?): Boolean {
    if (profile == null || !profile.online) return false
    val lastSeenMs = profile.lastSeen?.toDate()?.time ?: return true
    val ageMs = System.currentTimeMillis() - lastSeenMs
    return ageMs <= 180_000L
}

class LumiRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Account & Profile ---
    suspend fun ensureAccountInitialized(
        email: String,
        displayName: String,
        photoUrl: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val safeEmail = email.ifBlank { "hidden@account.local" }.take(254)
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to safeEmail,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val settingsRef = db.collection("user_settings").document(uid)
            if (!settingsRef.get().await().exists()) {
                settingsRef.set(
                    mapOf(
                        "userId" to uid,
                        "globalThemeId" to "ocean_blue",
                        "darkMode" to true,
                        "appLanguage" to "en",
                        "translationLanguage" to "en",
                        "notificationsEnabled" to true,
                        "vibrationEnabled" to true,
                        "soundEnabled" to true,
                        "showReadReceipts" to true,
                        "showLastSeen" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val profileRef = db.collection("public_profiles").document(uid)
            if (profileRef.get().await().exists()) {
                profileRef.update(
                    mapOf(
                        "online" to true,
                        "lastSeen" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    fun observeMyProfile(): Flow<PublicProfile?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("public_profiles").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .logFirestoreErrors(OperationType.GET, "public_profiles/$uid", uid)
        )
    }

    fun observePublicProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("public_profiles")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "public_profiles", uid)
        )
    }

    suspend fun saveProfile(
        fullName: String,
        username: String,
        bio: String,
        country: String,
        preferredLanguage: String,
        interests: List<String>,
        avatarColor: String,
        photoUrl: String?,
        showOnlineStatus: Boolean,
        showPhoto: Boolean,
        visibility: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "public_profiles/$uid"
        return try {
            val cleanName = fullName.trim().take(80)
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(32)
            require(cleanName.isNotBlank()) { "Full name is required." }
            require(cleanUsername.length >= 3) { "Username must be at least 3 characters." }

            val docRef = db.collection("public_profiles").document(uid)
            val exists = docRef.get().await().exists()
            val cleanPhoto = photoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000)
            val cleanVisibility = if (visibility == "private") "private" else "public"
            val boundedInterests = interests.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)

            if (!exists) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("fullName", cleanName)
                    put("username", cleanUsername)
                    put("bio", bio.trim().take(240))
                    put("country", country.trim().take(64))
                    put("preferredLanguage", preferredLanguage.trim().ifBlank { "en" }.take(16))
                    put("interests", boundedInterests)
                    put("avatarColor", avatarColor.take(20))
                    if (cleanPhoto != null) put("photoUrl", cleanPhoto)
                    put("online", true)
                    put("showOnlineStatus", showOnlineStatus)
                    put("showPhoto", showPhoto)
                    put("visibility", cleanVisibility)
                    put("lastSeen", FieldValue.serverTimestamp())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("fullName", cleanName)
                    put("username", cleanUsername)
                    put("bio", bio.trim().take(240))
                    put("country", country.trim().take(64))
                    put("preferredLanguage", preferredLanguage.trim().ifBlank { "en" }.take(16))
                    put("interests", boundedInterests)
                    put("avatarColor", avatarColor.take(20))
                    if (cleanPhoto != null) put("photoUrl", cleanPhoto)
                    put("online", true)
                    put("showOnlineStatus", showOnlineStatus)
                    put("showPhoto", showPhoto)
                    put("visibility", cleanVisibility)
                    put("lastSeen", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setOnlineStatus(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val docRef = db.collection("public_profiles").document(uid)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "online" to online,
                        "lastSeen" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "public_profiles/$uid")
            Result.failure(e)
        }
    }

    // --- Settings & Per-Chat Themes ---
    fun observeSettings(): Flow<UserSettings?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("user_settings").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .logFirestoreErrors(OperationType.GET, "user_settings/$uid", uid)
        )
    }

    suspend fun updateSettings(settings: UserSettings): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "user_settings/$uid"
        return try {
            val docRef = db.collection("user_settings").document(uid)
            val exists = docRef.get().await().exists()
            if (!exists) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "globalThemeId" to settings.globalThemeId.take(40),
                        "darkMode" to settings.darkMode,
                        "appLanguage" to settings.appLanguage.take(16),
                        "translationLanguage" to settings.translationLanguage.take(16),
                        "notificationsEnabled" to settings.notificationsEnabled,
                        "vibrationEnabled" to settings.vibrationEnabled,
                        "soundEnabled" to settings.soundEnabled,
                        "showReadReceipts" to settings.showReadReceipts,
                        "showLastSeen" to settings.showLastSeen,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "globalThemeId" to settings.globalThemeId.take(40),
                        "darkMode" to settings.darkMode,
                        "appLanguage" to settings.appLanguage.take(16),
                        "translationLanguage" to settings.translationLanguage.take(16),
                        "notificationsEnabled" to settings.notificationsEnabled,
                        "vibrationEnabled" to settings.vibrationEnabled,
                        "soundEnabled" to settings.soundEnabled,
                        "showReadReceipts" to settings.showReadReceipts,
                        "showLastSeen" to settings.showLastSeen,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeChatThemes(): Flow<Map<String, String>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("user_settings").document(uid).collection("chat_themes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThemePreference::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associate { it.conversationId to it.themeId }
                }
                .logFirestoreErrors(OperationType.LIST, "user_settings/$uid/chat_themes", uid)
        )
    }

    suspend fun saveChatTheme(conversationId: String, themeId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "user_settings/$uid/chat_themes/$conversationId"
        return try {
            val docRef = db.collection("user_settings").document(uid).collection("chat_themes").document(conversationId)
            val exists = docRef.get().await().exists()
            if (!exists) {
                docRef.set(
                    mapOf(
                        "conversationId" to conversationId,
                        "themeId" to themeId.take(40),
                        "wallpaperStyle" to "gradient",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "themeId" to themeId.take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            // Also sync conversation default theme for both participants
            val convRef = db.collection("conversations").document(conversationId)
            if (convRef.get().await().exists()) {
                convRef.update(
                    mapOf(
                        "themeId" to themeId.take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Conversations ---
    fun observeConversations(): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Conversation> { uid in it.pinnedBy }
                                .thenByDescending { it.lastMessageAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L }
                        )
                }
                .logFirestoreErrors(OperationType.LIST, "conversations", uid)
        )
    }

    suspend fun createDirectConversation(peer: PublicProfile): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val sorted = listOf(uid, peer.userId).sorted()
            val convId = "dm_${sorted[0].take(16)}_${sorted[1].take(16)}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val docRef = db.collection("conversations").document(convId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "creatorId" to uid,
                        "conversationType" to "direct",
                        "title" to peer.fullName.ifBlank { peer.username }.take(100),
                        "description" to peer.country.take(300),
                        "avatarColor" to peer.avatarColor.take(20),
                        "memberUids" to sorted.distinct().take(50),
                        "adminUids" to sorted.distinct().take(20),
                        "lastMessageText" to "",
                        "lastMessageSenderId" to "",
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "themeId" to "ocean_blue",
                        "pinnedBy" to emptyList<String>(),
                        "mutedBy" to emptyList<String>(),
                        "archivedBy" to emptyList<String>(),
                        "typingUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun createGroupConversation(
        title: String,
        description: String,
        memberUids: List<String>,
        avatarColor: String,
        themeId: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotBlank()) { "Group name is required." }
            val convId = "grp_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            val members = (memberUids + uid).distinct().take(50)
            db.collection("conversations").document(convId).set(
                mapOf(
                    "creatorId" to uid,
                    "conversationType" to "group",
                    "title" to cleanTitle,
                    "description" to description.trim().take(300),
                    "avatarColor" to avatarColor.take(20),
                    "memberUids" to members,
                    "adminUids" to listOf(uid),
                    "lastMessageText" to "Group created",
                    "lastMessageSenderId" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "themeId" to themeId.take(40),
                    "pinnedBy" to emptyList<String>(),
                    "mutedBy" to emptyList<String>(),
                    "archivedBy" to emptyList<String>(),
                    "typingUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun toggleConversationListFlag(
        conversation: Conversation,
        field: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "conversations/${conversation.id}"
        return try {
            val currentList = when (field) {
                "pinnedBy" -> conversation.pinnedBy
                "mutedBy" -> conversation.mutedBy
                "archivedBy" -> conversation.archivedBy
                else -> return Result.failure(IllegalArgumentException("Unsupported flag"))
            }
            val updated = if (uid in currentList) currentList - uid else (currentList + uid).distinct().take(50)
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "pinnedBy" to if (field == "pinnedBy") updated else conversation.pinnedBy,
                    "mutedBy" to if (field == "mutedBy") updated else conversation.mutedBy,
                    "archivedBy" to if (field == "archivedBy") updated else conversation.archivedBy,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroupInfo(
        conversationId: String,
        title: String,
        description: String,
        memberUids: List<String>,
        adminUids: List<String>
    ): Result<Unit> {
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "title" to title.trim().take(100),
                    "description" to description.trim().take(300),
                    "memberUids" to memberUids.distinct().take(50),
                    "adminUids" to adminUids.distinct().take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(conversation: Conversation): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val remaining = conversation.memberUids.filter { it != uid }
            if (remaining.isEmpty()) {
                db.collection("conversations").document(conversation.id).delete().await()
            } else {
                db.collection("conversations").document(conversation.id).update(
                    mapOf(
                        "memberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}")
            Result.failure(e)
        }
    }

    // --- Messages ---
    fun observeMessages(conversationId: String): Flow<List<Message>> = flow {
        val uid = requireUserId()
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Message::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun setTypingStatus(conversationId: String, isTyping: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val op = if (isTyping) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "typingUids" to op,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markMessagesDelivered(conversationId: String, messageIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (messageIds.isEmpty()) return Result.success(Unit)
        return try {
            val batch = db.batch()
            val col = db.collection("conversations").document(conversationId).collection("messages")
            messageIds.distinct().take(40).forEach { msgId ->
                batch.update(
                    col.document(msgId),
                    mapOf(
                        "deliveredTo" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markMessagesRead(
        conversationId: String,
        messageIds: List<String>,
        sendReadReceipt: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (messageIds.isEmpty()) return Result.success(Unit)
        return try {
            val batch = db.batch()
            val col = db.collection("conversations").document(conversationId).collection("messages")
            messageIds.distinct().take(40).forEach { msgId ->
                val updates = buildMap<String, Any> {
                    put("deliveredTo", FieldValue.arrayUnion(uid))
                    if (sendReadReceipt) put("readBy", FieldValue.arrayUnion(uid))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(col.document(msgId), updates)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        messageType: String = "text",
        sticker: StickerItem? = null,
        attachmentId: String? = null,
        attachmentName: String? = null,
        attachmentMime: String? = null,
        attachmentSizeBytes: Long? = null,
        attachmentChunkCount: Int? = null,
        attachmentPreviewBase64: String? = null,
        replyTo: Message? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "conversations/${conversation.id}/messages"
        return try {
            val msgId = "m_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            val cleanText = text.trim().take(2000)
            val members = (conversation.memberUids + uid).distinct().take(50)
            val payload = buildMap<String, Any> {
                put("senderId", uid)
                put("senderName", senderName.ifBlank { "Member" }.take(80))
                put("text", cleanText)
                put("messageType", messageType)
                if (sticker != null) {
                    put("stickerId", sticker.id.take(64))
                    put("stickerEmoji", sticker.emoji.take(16))
                    put("stickerLabel", sticker.label.take(64))
                }
                if (!attachmentId.isNullOrBlank()) put("attachmentId", attachmentId.take(128))
                if (!attachmentName.isNullOrBlank()) put("attachmentName", attachmentName.take(200))
                if (!attachmentMime.isNullOrBlank()) put("attachmentMime", attachmentMime.take(120))
                if (attachmentSizeBytes != null && attachmentSizeBytes >= 0L) {
                    put("attachmentSizeBytes", attachmentSizeBytes.coerceAtMost(Int.MAX_VALUE.toLong()))
                }
                if (attachmentChunkCount != null && attachmentChunkCount in 1..8) {
                    put("attachmentChunkCount", attachmentChunkCount)
                }
                if (!attachmentPreviewBase64.isNullOrBlank() && attachmentPreviewBase64.length <= 80000) {
                    put("attachmentPreviewBase64", attachmentPreviewBase64)
                }
                if (replyTo != null) {
                    put("replyToId", replyTo.id.take(128))
                    put("replyToText", (replyTo.text.ifBlank { replyTo.stickerLabel ?: "Attachment" }).take(300))
                    put("replyToSenderName", replyTo.senderName.take(80))
                }
                put("reactionEntries", emptyList<String>())
                put("pinned", false)
                put("starredBy", emptyList<String>())
                put("deliveredTo", listOf(uid))
                put("readBy", listOf(uid))
                put("edited", false)
                put("deleted", false)
                put("memberUids", members)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("conversations").document(conversation.id)
                .collection("messages").document(msgId)
                .set(payload).await()

            val preview = when (messageType) {
                "sticker" -> "${sticker?.emoji.orEmpty()} ${sticker?.label ?: "Sticker"}"
                "attachment" -> {
                    val mime = attachmentMime.orEmpty()
                    val label = when {
                        mime.startsWith("image/") -> "📷 ${attachmentName ?: "Photo"}"
                        mime.startsWith("video/") -> "🎬 ${attachmentName ?: "Video"}"
                        mime.startsWith("audio/") -> "🎵 ${attachmentName ?: "Audio"}"
                        mime == "application/pdf" -> "📄 ${attachmentName ?: "PDF"}"
                        else -> "📎 ${attachmentName ?: "File"}"
                    }
                    label
                }
                "voice" -> "🎤 Voice note"
                else -> cleanText
            }.take(500)

            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "lastMessageText" to preview,
                    "lastMessageSenderId" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadAttachmentChunks(
        conversation: Conversation,
        attachmentId: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
        chunks: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "conversations/${conversation.id}/attachments"
        return try {
            require(chunks.isNotEmpty() && chunks.size <= 8) { "File exceeds relay limit." }
            val members = (conversation.memberUids + uid).distinct().take(50)
            val col = db.collection("conversations").document(conversation.id).collection("attachments")
            chunks.forEachIndexed { idx, base64 ->
                require(base64.length <= 750_000) { "Chunk too large." }
                val chunkDocId = "${attachmentId}_c$idx"
                col.document(chunkDocId).set(
                    mapOf(
                        "attachmentId" to attachmentId.take(128),
                        "chunkIndex" to idx,
                        "totalChunks" to chunks.size,
                        "dataBase64" to base64,
                        "fileName" to fileName.ifBlank { "shared_file" }.take(200),
                        "mimeType" to mimeType.ifBlank { "application/octet-stream" }.take(120),
                        "sizeBytes" to sizeBytes.coerceIn(0L, Int.MAX_VALUE.toLong()),
                        "senderId" to uid,
                        "memberUids" to members,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun downloadAttachmentChunks(
        conversationId: String,
        attachmentId: String
    ): Result<List<AttachmentChunk>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "conversations/$conversationId/attachments"
        return try {
            val snap = db.collection("conversations").document(conversationId)
                .collection("attachments")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val chunks = snap.toObjects(AttachmentChunk::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.attachmentId == attachmentId }
                .sortedBy { it.chunkIndex }
            Result.success(chunks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(conversationId: String, message: Message, emoji: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val entry = "$emoji:$uid"
        val updated = if (entry in message.reactionEntries) {
            message.reactionEntries - entry
        } else {
            (message.reactionEntries + entry).distinct().take(100)
        }
        return updateMessageMeta(conversationId, message.id, updated, message.pinned, message.starredBy)
    }

    suspend fun togglePinMessage(conversationId: String, message: Message): Result<Unit> =
        updateMessageMeta(conversationId, message.id, message.reactionEntries, !message.pinned, message.starredBy)

    suspend fun toggleStarMessage(conversationId: String, message: Message): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val updated = if (uid in message.starredBy) message.starredBy - uid else (message.starredBy + uid).distinct().take(50)
        return updateMessageMeta(conversationId, message.id, message.reactionEntries, message.pinned, updated)
    }

    private suspend fun updateMessageMeta(
        conversationId: String,
        messageId: String,
        reactions: List<String>,
        pinned: Boolean,
        starredBy: List<String>
    ): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "reactionEntries" to reactions,
                    "pinned" to pinned,
                    "starredBy" to starredBy,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun editMessage(conversationId: String, messageId: String, newText: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "text" to newText.trim().take(2000),
                    "edited" to true,
                    "deleted" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun softDeleteMessage(conversationId: String, messageId: String): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "text" to "This message was deleted",
                    "edited" to false,
                    "deleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Friends & Requests ---
    fun observeFriendRequests(): Flow<List<FriendRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("friend_requests")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "friend_requests", uid)
        )
    }

    suspend fun sendFriendRequest(me: PublicProfile, peer: PublicProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val sorted = listOf(uid, peer.userId).sorted()
            val reqId = "fr_${sorted[0].take(16)}_${sorted[1].take(16)}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val docRef = db.collection("friend_requests").document(reqId)
            if (docRef.get().await().exists()) {
                return Result.success(Unit)
            }
            docRef.set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to me.fullName.ifBlank { me.username }.take(80),
                    "fromUsername" to me.username.ifBlank { "user" }.take(32),
                    "fromAvatarColor" to me.avatarColor.take(20),
                    "toUid" to peer.userId,
                    "toName" to peer.fullName.ifBlank { peer.username }.take(80),
                    "toUsername" to peer.username.ifBlank { "user" }.take(32),
                    "status" to "pending",
                    "participantUids" to listOf(uid, peer.userId),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addNotification("Friend Request Sent", "You sent a request to ${peer.fullName}.", "friend_request")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friend_requests")
            Result.failure(e)
        }
    }

    suspend fun respondToFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection("friend_requests").document(requestId).update(
                mapOf(
                    "status" to if (accept) "accepted" else "rejected",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (accept) {
                addNotification("New Friend Added", "Friend request accepted! Start chatting anytime.", "accepted")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friend_requests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun removeFriendRequest(requestId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("friend_requests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "friend_requests/$requestId")
            Result.failure(e)
        }
    }

    // --- Blocks & Reports ---
    fun observeBlocks(): Flow<List<UserBlock>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid).collection("blocks")
                .snapshots()
                .map { it.toObjects(UserBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "users/$uid/blocks", uid)
        )
    }

    suspend fun blockUser(peer: PublicProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("blocks").document(peer.userId).set(
                mapOf(
                    "blockedUid" to peer.userId,
                    "blockedName" to peer.fullName.ifBlank { peer.username }.take(80),
                    "blockedUsername" to peer.username.ifBlank { "user" }.take(32),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/blocks/${peer.userId}")
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("blocks").document(blockedUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/blocks/$blockedUid")
            Result.failure(e)
        }
    }

    suspend fun submitReport(reportedUid: String, reason: String, details: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val id = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            db.collection("reports").document(id).set(
                mapOf(
                    "reporterUid" to uid,
                    "reportedUid" to reportedUid.take(128),
                    "reason" to reason.trim().ifBlank { "Safety concern" }.take(100),
                    "details" to details.trim().take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    // --- Calls, Notifications & Favorite Stickers ---
    fun observeCalls(): Flow<List<CallRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid).collection("calls")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "users/$uid/calls", uid)
        )
    }

    suspend fun logCall(
        peerUid: String,
        peerName: String,
        peerColor: String,
        callType: String,
        status: String,
        durationSeconds: Long = 0L,
        direction: String = "outgoing"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val id = "c_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            db.collection("users").document(uid).collection("calls").document(id).set(
                mapOf(
                    "peerUid" to peerUid.take(128),
                    "peerName" to peerName.ifBlank { "Contact" }.take(80),
                    "peerAvatarColor" to peerColor.take(20),
                    "callType" to if (callType == "video") "video" else "audio",
                    "direction" to direction,
                    "durationSeconds" to durationSeconds.coerceIn(0L, 86400L),
                    "status" to status,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/calls")
            Result.failure(e)
        }
    }

    fun observeCallSignals(): Flow<List<CallSignal>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("call_signals")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallSignal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "call_signals", uid)
        )
    }

    suspend fun createCallSignal(
        caller: PublicProfile?,
        callerFallbackName: String,
        calleeUid: String,
        calleeName: String,
        calleeColor: String,
        callType: String,
        stunServer: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val signalId = "sig_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            val safeCallee = if (calleeUid == uid || calleeUid.isBlank()) "peer_unavailable" else calleeUid
            if (safeCallee == "peer_unavailable") {
                return Result.failure(IllegalArgumentException("Cannot call yourself."))
            }
            val payload = mapOf(
                "callerUid" to uid,
                "callerName" to (caller?.fullName?.ifBlank { callerFallbackName } ?: callerFallbackName).ifBlank { "Member" }.take(80),
                "callerAvatarColor" to (caller?.avatarColor ?: "#3B82F6").take(20),
                "calleeUid" to safeCallee.take(128),
                "calleeName" to calleeName.ifBlank { "Contact" }.take(80),
                "calleeAvatarColor" to calleeColor.take(20),
                "callType" to if (callType == "video") "video" else "audio",
                "status" to "ringing",
                "stunServer" to stunServer.trim().ifBlank { "stun:stun.l.google.com:19302" }.take(256),
                "sdpOffer" to "",
                "sdpAnswer" to "",
                "participantUids" to listOf(uid, safeCallee),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("call_signals").document(signalId).set(payload).await()
            Result.success(signalId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "call_signals")
            Result.failure(e)
        }
    }

    suspend fun updateCallSignalStatus(
        signalId: String,
        status: String,
        sdpAnswer: String? = null
    ): Result<Unit> {
        return try {
            requireUserId()
            val updateMap = buildMap<String, Any> {
                put("status", status)
                if (sdpAnswer != null) put("sdpAnswer", sdpAnswer.take(24000))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("call_signals").document(signalId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "call_signals/$signalId")
            Result.failure(e)
        }
    }

    suspend fun updateCallSdpOffer(signalId: String, sdpOffer: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("call_signals").document(signalId).update(
                mapOf(
                    "sdpOffer" to sdpOffer.take(24000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "call_signals/$signalId")
            Result.failure(e)
        }
    }

    suspend fun updateCallSdpAnswer(signalId: String, sdpAnswer: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("call_signals").document(signalId).update(
                mapOf(
                    "sdpAnswer" to sdpAnswer.take(24000),
                    "status" to "connected",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "call_signals/$signalId")
            Result.failure(e)
        }
    }

    suspend fun addIceCandidate(
        signalId: String,
        peerUid: String,
        sdpMid: String,
        sdpMLineIndex: Int,
        candidate: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val id = "ice_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            db.collection("call_signals").document(signalId)
                .collection("ice_candidates").document(id)
                .set(
                    mapOf(
                        "senderUid" to uid,
                        "sdpMid" to sdpMid.take(64),
                        "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 16),
                        "candidate" to candidate.take(2000),
                        "participantUids" to listOf(uid, peerUid),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeIceCandidates(signalId: String): Flow<List<IceCandidateDoc>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("call_signals").document(signalId)
                .collection("ice_candidates")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(IceCandidateDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "call_signals/$signalId/ice_candidates", uid)
        )
    }

    fun observeCallSignal(signalId: String): Flow<CallSignal?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("call_signals").document(signalId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(CallSignal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else null
                }
                .logFirestoreErrors(OperationType.GET, "call_signals/$signalId", uid)
        )
    }

    fun observeNotifications(): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "users/$uid/notifications", uid)
        )
    }

    suspend fun addNotification(title: String, body: String, type: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val id = "n_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            db.collection("users").document(uid).collection("notifications").document(id).set(
                mapOf(
                    "title" to title.take(120),
                    "body" to body.take(400),
                    "notificationType" to type,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/notifications")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(id: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("notifications").document(id).update(
                mapOf("read" to true)
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications/$id")
            Result.failure(e)
        }
    }

    fun observeFavoriteStickers(): Flow<List<FavoriteSticker>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid).collection("favorite_stickers")
                .snapshots()
                .map { it.toObjects(FavoriteSticker::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, "users/$uid/favorite_stickers", uid)
        )
    }

    suspend fun toggleFavoriteSticker(sticker: StickerItem, isFavorite: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val ref = db.collection("users").document(uid).collection("favorite_stickers").document(sticker.id)
        return try {
            if (isFavorite) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "stickerId" to sticker.id.take(64),
                        "emoji" to sticker.emoji.take(16),
                        "label" to sticker.label.take(64),
                        "category" to sticker.category.take(40),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/favorite_stickers/${sticker.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("public_profiles").document(uid).delete().await()
            db.collection("user_settings").document(uid).delete().await()
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
