package com.example

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.example.data.LumiRepository
import com.example.data.configureAppCheck
import com.example.notifications.AppVisibilityTracker
import com.example.notifications.LumiNotificationHelper
import com.example.ui.LumiChatRoot
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

data class NotificationDeepLink(
    val conversationId: String? = null,
    val callSignalId: String? = null,
    val autoAcceptCall: Boolean = false,
    val nonce: Long = System.currentTimeMillis()
)

class MainActivity : ComponentActivity() {
    private val presenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val deepLinkState = mutableStateOf<NotificationDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)
        LumiNotificationHelper.ensureChannels(this)
        handleIncomingIntent(intent)

        enableEdgeToEdge()
        setContent {
            LumiChatRoot(
                deepLink = deepLinkState.value,
                onDeepLinkConsumed = { deepLinkState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val convId = intent.getStringExtra(LumiNotificationHelper.EXTRA_CONVERSATION_ID)
        val signalId = intent.getStringExtra(LumiNotificationHelper.EXTRA_CALL_SIGNAL_ID)
        val autoAccept = intent.getBooleanExtra(LumiNotificationHelper.EXTRA_AUTO_ACCEPT_CALL, false)

        if (!signalId.isNullOrBlank()) {
            wakeScreenForCall()
            LumiNotificationHelper.cancelCallNotification(this, signalId)
        }

        if (!convId.isNullOrBlank() || !signalId.isNullOrBlank()) {
            deepLinkState.value = NotificationDeepLink(
                conversationId = convId,
                callSignalId = signalId,
                autoAcceptCall = autoAccept
            )
            intent.removeExtra(LumiNotificationHelper.EXTRA_CONVERSATION_ID)
            intent.removeExtra(LumiNotificationHelper.EXTRA_CALL_SIGNAL_ID)
            intent.removeExtra(LumiNotificationHelper.EXTRA_AUTO_ACCEPT_CALL)
        }
    }

    private fun wakeScreenForCall() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(true)
                setTurnScreenOn(true)
                val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                km?.requestDismissKeyguard(this, null)
            } else {
                @Suppress("DEPRECATION")
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                )
            }
        } catch (_: Exception) {
        }
    }

    override fun onStart() {
        super.onStart()
        AppVisibilityTracker.isForeground = true
        updatePresence(true)
    }

    override fun onStop() {
        AppVisibilityTracker.isForeground = false
        super.onStop()
        updatePresence(false)
    }

    override fun onDestroy() {
        if (isFinishing) {
            AppVisibilityTracker.isForeground = false
            updatePresence(false)
        }
        super.onDestroy()
    }

    private fun updatePresence(online: Boolean) {
        if (Firebase.auth.currentUser == null) return
        val dbId = getString(R.string.firestore_database_id)
        presenceScope.launch {
            try {
                val db = FirebaseFirestore.getInstance(dbId)
                LumiRepository(db).setOnlineStatus(online)
            } catch (_: Exception) {
            }
        }
    }
}
