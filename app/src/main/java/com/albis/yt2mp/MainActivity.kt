package com.albis.yt2mp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.albis.yt2mp.ui.screens.HomeScreen

class MainActivity : ComponentActivity() {

    // Held in state so a link arriving while the app is open lands too.
    private var shared by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) shared = sharedLink(intent)

        setContent {
            HomeScreen(initialUrl = shared)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        sharedLink(intent)?.let { shared = it }
    }

    private fun sharedLink(intent: Intent?): String? = when {
        intent?.action == Intent.ACTION_SEND && intent.type == "text/plain" ->
            intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
        intent?.action == Intent.ACTION_VIEW -> intent.dataString
        else -> null
    }
}
