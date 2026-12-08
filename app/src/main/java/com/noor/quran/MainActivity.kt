package com.noor.quran

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.feature.home.HomeScreen
import com.noor.quran.feature.home.HomeViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as NoorApplication).container

        // Fresh server settings for the next screens; failures keep the cached copy.
        lifecycleScope.launch { container.appConfig.refresh() }

        setContent {
            NoorTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    HomeScreen(
                        viewModel = viewModel { HomeViewModel(container.surahs) },
                        modifier = Modifier.padding(padding),
                    )
                }
            }
        }
    }
}
