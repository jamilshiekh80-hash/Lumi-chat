package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.R
import com.example.data.LumiRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CallNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != LumiNotificationHelper.ACTION_DECLINE_CALL) return
        val signalId = intent.getStringExtra(LumiNotificationHelper.EXTRA_CALL_SIGNAL_ID) ?: return
        LumiNotificationHelper.cancelCallNotification(context, signalId)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
                LumiRepository(db).updateCallSignalStatus(signalId, "declined")
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }
    }
}
