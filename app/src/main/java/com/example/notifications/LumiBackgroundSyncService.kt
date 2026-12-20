package com.example.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.LumiRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class LumiBackgroundSyncService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var conversationsJob: Job? = null
    private var callsJob: Job? = null

    private val lastSeenMessageMs = mutableMapOf<String, Long>()
    private var seededMessages = false
    private val notifiedCallIds = mutableSetOf<String>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val currentUser = Firebase.auth.currentUser
        if (currentUser == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = LumiNotificationHelper.buildSyncServiceNotification(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                LumiNotificationHelper.SYNC_NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                } else {
                    0
                }
            )
        } else {
            startForeground(LumiNotificationHelper.SYNC_NOTIFICATION_ID, notification)
        }

        startListeners(currentUser.uid)
        return START_STICKY
    }

    private fun startListeners(uid: String) {
        if (conversationsJob?.isActive == true && callsJob?.isActive == true) return
        val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
        val repo = LumiRepository(db)

        conversationsJob?.cancel()
        conversationsJob = serviceScope.launch {
            repo.observeConversations()
                .catch { }
                .collect { list ->
                    if (!seededMessages) {
                        list.forEach { conv ->
                            lastSeenMessageMs[conv.id] = conv.lastMessageAt?.toDate()?.time ?: 0L
                        }
                        seededMessages = true
                        return@collect
                    }
                    list.forEach { conv ->
                        val ts = conv.lastMessageAt?.toDate()?.time ?: 0L
                        val prev = lastSeenMessageMs[conv.id]
                        val isNewFromOther = (prev == null || ts > prev) &&
                            conv.lastMessageSenderId.isNotBlank() &&
                            conv.lastMessageSenderId != uid

                        if (isNewFromOther) {
                            val suppressedByActiveChat = AppVisibilityTracker.isForeground &&
                                AppVisibilityTracker.activeConversationId == conv.id
                            val isMuted = uid in conv.mutedBy
                            if (!suppressedByActiveChat && !isMuted) {
                                LumiNotificationHelper.showIncomingMessageNotification(
                                    context = this@LumiBackgroundSyncService,
                                    conversationId = conv.id,
                                    senderName = conv.title.ifBlank { "New message" },
                                    previewText = conv.lastMessageText.ifBlank { "Sent you a message" }
                                )
                            }
                        }
                        lastSeenMessageMs[conv.id] = ts
                    }
                }
        }

        callsJob?.cancel()
        callsJob = serviceScope.launch {
            repo.observeCallSignals()
                .catch { }
                .collect { signals ->
                    val nowMs = System.currentTimeMillis()
                    signals.forEach { sig ->
                        val ageMs = nowMs - (sig.createdAt?.toDate()?.time ?: nowMs)
                        val isIncomingRing = sig.calleeUid == uid &&
                            sig.status == "ringing" &&
                            ageMs <= 90_000L

                        if (isIncomingRing && notifiedCallIds.add(sig.id)) {
                            if (!AppVisibilityTracker.isForeground) {
                                LumiNotificationHelper.showIncomingCallNotification(
                                    context = this@LumiBackgroundSyncService,
                                    signalId = sig.id,
                                    callerName = sig.callerName,
                                    callType = sig.callType
                                )
                            }
                        } else if (sig.status != "ringing" && sig.id in notifiedCallIds) {
                            LumiNotificationHelper.cancelCallNotification(this@LumiBackgroundSyncService, sig.id)
                            notifiedCallIds.remove(sig.id)
                        }
                    }
                }
        }
    }

    override fun onDestroy() {
        conversationsJob?.cancel()
        callsJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) {
            if (Firebase.auth.currentUser == null) return
            val intent = Intent(context, LumiBackgroundSyncService::class.java)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, LumiBackgroundSyncService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
