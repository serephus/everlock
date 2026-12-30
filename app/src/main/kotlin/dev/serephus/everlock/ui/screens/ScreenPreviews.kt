package dev.serephus.everlock.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import dev.serephus.everlock.data.LockItem
import dev.serephus.everlock.data.Session
import dev.serephus.everlock.data.ThemeMode
import dev.serephus.everlock.ui.AppUiState
import dev.serephus.everlock.ui.Route
import dev.serephus.everlock.ui.theme.EverlockTheme

private val previewSession = Session(
    accessToken = "preview",
    uid = 42,
    account = "renter@example.com",
)

private val previewLocks = listOf(
    LockItem(
        id = 1,
        lockId = 101,
        name = "Front door",
        mac = "AA:BB:CC:DD:EE:FF",
        battery = 82,
        lockData = "data",
        startDate = 0,
        endDate = 0,
    ),
    LockItem(
        id = 2,
        lockId = 102,
        name = "Bike shed",
        mac = "11:22:33:44:55:66",
        battery = 18,
        lockData = "data",
        startDate = 0,
        endDate = 0,
    ),
    LockItem(
        id = 3,
        lockId = 103,
        name = "Storage unit",
        mac = "77:88:99:AA:BB:CC",
        battery = 64,
        lockData = "data",
        startDate = 0,
        endDate = System.currentTimeMillis() + 2L * 24 * 60 * 60 * 1000,
    ),
)

@Preview(name = "Login", widthDp = 400, heightDp = 860, showBackground = true)
@Composable
private fun LoginPreview() {
    EverlockTheme(themeMode = ThemeMode.Dark) {
        LoginScreen(
            state = AppUiState(),
            onLogin = { _, _ -> },
            onClearError = {},
        )
    }
}

@Preview(name = "Locks", widthDp = 400, heightDp = 860, showBackground = true)
@Composable
private fun LocksPreview() {
    EverlockTheme(themeMode = ThemeMode.Dark) {
        LocksContent(
            state = AppUiState(
                route = Route.Locks,
                session = previewSession,
                locks = previewLocks,
            ),
            onRequestUnlock = {},
            onRefresh = {},
            onOpenSettings = {},
        )
    }
}

@Preview(name = "Cover screen", widthDp = 360, heightDp = 380, showBackground = true)
@Composable
private fun CoverScreenPreview() {
    EverlockTheme(themeMode = ThemeMode.Dark) {
        LocksContent(
            state = AppUiState(
                route = Route.Locks,
                session = previewSession,
                locks = previewLocks,
            ),
            onRequestUnlock = {},
            onRefresh = {},
            onOpenSettings = {},
        )
    }
}

@Preview(name = "Settings", widthDp = 400, heightDp = 860, showBackground = true)
@Composable
private fun SettingsPreview() {
    EverlockTheme(themeMode = ThemeMode.Light) {
        SettingsScreen(
            state = AppUiState(
                route = Route.Settings,
                session = previewSession,
                themeMode = ThemeMode.Light,
            ),
            onBack = {},
            onThemeMode = {},
            onConfirmUnlock = {},
            onHapticOnSuccess = {},
            onLogout = {},
        )
    }
}
