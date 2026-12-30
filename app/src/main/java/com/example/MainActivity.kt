package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.PulseWaveRoot
import com.example.ui.theme.PulseWaveTheme
import com.example.ui.viewmodel.MusicViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        val app = application as PulseWaveApp
        val viewModelFactory = MusicViewModel.Factory(
            repository = app.musicRepository,
            playerController = app.playerController,
            audioFxController = app.audioFxController,
        )

        setContent {
            PulseWaveTheme {
                val musicViewModel: MusicViewModel = viewModel(factory = viewModelFactory)
                PulseWaveRoot(viewModel = musicViewModel)
            }
        }
    }
}
