package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.NewsViewModel
import com.example.ui.PulseApp
import com.example.ui.theme.GoogleAiPulseTheme

class MainActivity : ComponentActivity() {

    private val newsViewModel: NewsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or AI calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val uiState by newsViewModel.uiState.collectAsStateWithLifecycle()
            GoogleAiPulseTheme(themeMode = uiState.themeMode) {
                PulseApp(viewModel = newsViewModel)
            }
        }
    }
}
