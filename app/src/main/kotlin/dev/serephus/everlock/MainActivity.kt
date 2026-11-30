package dev.serephus.everlock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.serephus.everlock.ui.AppViewModel
import dev.serephus.everlock.ui.EverlockApp
import dev.serephus.everlock.ui.theme.EverlockTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AppViewModel = viewModel(
                factory = AppViewModel.factory(applicationContext),
            )
            val state by viewModel.state.collectAsStateWithLifecycle()

            EverlockTheme(themeMode = state.themeMode) {
                EverlockApp(
                    state = state,
                    onLogin = viewModel::login,
                    onClearLoginError = viewModel::clearLoginError,
                    onUnlock = viewModel::unlock,
                    onRefresh = viewModel::refreshLocks,
                    onOpenSettings = viewModel::openSettings,
                    onCloseSettings = viewModel::closeSettings,
                    onThemeMode = viewModel::setThemeMode,
                    onConfirmUnlock = viewModel::setConfirmUnlock,
                    onHapticOnSuccess = viewModel::setHapticOnSuccess,
                    onLogout = viewModel::logout,
                    onMessageConsumed = viewModel::consumeMessage,
                )
            }
        }
    }
}
