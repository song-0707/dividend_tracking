package com.divitrack.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.divitrack.app.ui.navigation.DiviTrackRoot
import com.divitrack.app.ui.theme.DiviTrackTheme
import com.divitrack.app.ui.viewmodel.DiviTrackViewModel

class MainActivity : AppCompatActivity() {

    private val viewModel: DiviTrackViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            DiviTrackTheme(themeMode = state.settings.themeMode) {
                DiviTrackRoot(viewModel = viewModel)
            }
        }
    }
}
