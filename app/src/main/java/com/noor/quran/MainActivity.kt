package com.noor.quran

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val container: AppContainer
        get() = (application as NoorApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Fresh server settings off the main thread; reading never waits for it.
        lifecycleScope.launch { container.appConfig.refresh() }
        // A tapped Verse of the Day that launched the app must not be lost.
        container.reminderScheduler.handleIntent(intent)

        setContent { NoorRoot(container) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        container.reminderScheduler.handleIntent(intent)
    }
}
