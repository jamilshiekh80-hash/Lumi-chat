package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.LumiRepository
import com.example.data.configureAppCheck
import com.example.ui.LumiChatRoot
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val presenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            LumiChatRoot()
        }
    }

    override fun onStart() {
        super.onStart()
        updatePresence(true)
    }

    override fun onStop() {
        super.onStop()
        updatePresence(false)
    }

    override fun onDestroy() {
        if (isFinishing) {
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
