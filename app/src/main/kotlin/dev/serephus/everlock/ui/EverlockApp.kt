package dev.serephus.everlock.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import dev.serephus.everlock.data.LockItem
import dev.serephus.everlock.data.ThemeMode
import dev.serephus.everlock.ui.screens.LocksScreen
import dev.serephus.everlock.ui.screens.LoginScreen
import dev.serephus.everlock.ui.screens.SettingsScreen

@Composable
fun EverlockApp(
    state: AppUiState,
    onLogin: (account: String, password: String) -> Unit,
    onClearLoginError: () -> Unit,
    onUnlock: (LockItem) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onConfirmUnlock: (Boolean) -> Unit,
    onHapticOnSuccess: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onMessageConsumed: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onMessageConsumed()
    }

    LaunchedEffect(state.unlockSuccessSequence) {
        if (state.unlockSuccessSequence > 0 && state.hapticOnSuccess) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Crossfade(
            targetState = state.route,
            animationSpec = tween(180),
            label = "route",
        ) { route ->
            when (route) {
                Route.Login -> LoginScreen(
                    state = state,
                    onLogin = onLogin,
                    onClearError = onClearLoginError,
                )

                Route.Locks -> LocksScreen(
                    state = state,
                    onUnlock = onUnlock,
                    onRefresh = onRefresh,
                    onOpenSettings = onOpenSettings,
                )

                Route.Settings -> SettingsScreen(
                    state = state,
                    onBack = onCloseSettings,
                    onThemeMode = onThemeMode,
                    onConfirmUnlock = onConfirmUnlock,
                    onHapticOnSuccess = onHapticOnSuccess,
                    onLogout = onLogout,
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
                ),
            snackbar = { data ->
                Snackbar(
                    snackbarData = data,
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            },
        )
    }
}
