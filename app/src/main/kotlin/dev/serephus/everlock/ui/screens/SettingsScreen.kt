package dev.serephus.everlock.ui.screens

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.serephus.everlock.data.ThemeMode
import dev.serephus.everlock.ui.AppUiState
import dev.serephus.everlock.ui.components.SectionLabel
import dev.serephus.everlock.ui.components.SettingsCard
import dev.serephus.everlock.ui.components.SettingsRow
import dev.serephus.everlock.ui.components.ThemeModeSelector

@Composable
fun SettingsScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onThemeMode: (ThemeMode) -> Unit,
    onConfirmUnlock: (Boolean) -> Unit,
    onHapticOnSuccess: (Boolean) -> Unit,
    onLogout: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val horizontalPadding = if (maxWidth < 400.dp) 16.dp else 24.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                    )
                }
                Spacer(Modifier.size(4.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            Spacer(Modifier.height(8.dp))
            SectionLabel("Appearance")
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Follow the system or pin an Everforest palette.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    ThemeModeSelector(
                        selected = state.themeMode,
                        onSelect = onThemeMode,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Behaviour")
            SettingsCard {
                SettingsRow(
                    title = "Confirm before unlocking",
                    subtitle = "Ask before connecting over Bluetooth.",
                    trailing = {
                        Switch(
                            checked = state.confirmUnlock,
                            onCheckedChange = onConfirmUnlock,
                        )
                    },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                SettingsRow(
                    title = "Haptic feedback",
                    subtitle = "Vibrate after a successful unlock.",
                    trailing = {
                        Switch(
                            checked = state.hapticOnSuccess,
                            onCheckedChange = onHapticOnSuccess,
                        )
                    },
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("Account")
            SettingsCard {
                SettingsRow(
                    title = "Signed in",
                    subtitle = state.session?.account?.takeIf { it.isNotBlank() } ?: "Not signed in",
                    trailing = {
                        val uid = state.session?.uid ?: 0
                        if (uid > 0) {
                            Text(
                                text = "UID $uid",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                SettingsRow(
                    title = "Log out",
                    subtitle = "Forget this session on this device.",
                    onClick = onLogout,
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("About")
            SettingsCard {
                SettingsRow(
                    title = "Everlock",
                    subtitle = "Version 0.1.0",
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                SettingsRow(
                    title = "TTLock",
                    subtitle = "Open Platform + Bluetooth SDK",
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "Keys stay on your TTLock account. Everlock never stores your password.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}
