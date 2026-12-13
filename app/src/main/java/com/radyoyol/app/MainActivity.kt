package com.radyoyol.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.radyoyol.app.ui.RadioViewModel
import com.radyoyol.app.ui.RadyoYolScreen
import com.radyoyol.app.ui.theme.RadyoYolTheme

class MainActivity : ComponentActivity() {

    private val viewModel: RadioViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        setContent {
            val state by viewModel.uiState.collectAsState()
            RadyoYolTheme(darkTheme = state.isDarkTheme) {
                RadyoYolScreen(
                    state = state,
                    onPlayStation = viewModel::playStation,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSkipNext = viewModel::skipNext,
                    onSkipPrevious = viewModel::skipPrevious,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onSelectCategory = viewModel::selectCategory,
                    onSelectCity = viewModel::selectCity,
                    onSearchChange = viewModel::updateSearch,
                    onSetSleepTimer = viewModel::setSleepTimer,
                    onToggleTheme = viewModel::toggleTheme,
                    onToggleAutoScan = viewModel::toggleAutoScan,
                    onPlayShuffle = viewModel::playShuffle,
                    onSubmitFeedback = viewModel::submitFeedback,
                    onToggleSort = viewModel::toggleSort,
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
