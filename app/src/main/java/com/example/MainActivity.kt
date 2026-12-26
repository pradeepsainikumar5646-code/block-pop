package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.UnityAdsManager
import com.example.game.GameViewModel
import com.example.ui.screens.BlockPopApp
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UnityAdsManager.initialize(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            MyApplicationTheme(skin = uiState.skin) {
                BlockPopApp(
                    state = uiState,
                    viewModel = viewModel,
                    onExitApp = { finishAffinity() },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.feedback.setForeground(true)
    }

    override fun onStop() {
        super.onStop()
        viewModel.feedback.setForeground(false)
    }
}
