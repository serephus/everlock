package dev.serephus.everlock.ui.screens

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.serephus.everlock.data.LockItem
import dev.serephus.everlock.data.LockStatus
import dev.serephus.everlock.ui.AppUiState
import dev.serephus.everlock.ui.components.BatteryLabel
import dev.serephus.everlock.ui.components.StatusLabel
import dev.serephus.everlock.ui.util.BluetoothPermissions

@Composable
fun LocksScreen(
    state: AppUiState,
    onUnlock: (LockItem) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    var lockAwaitingPermission by remember { mutableStateOf<LockItem?>(null) }
    var lockAwaitingBluetooth by remember { mutableStateOf<LockItem?>(null) }
    var lockAwaitingConfirmation by remember { mutableStateOf<LockItem?>(null) }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val lock = lockAwaitingBluetooth
        lockAwaitingBluetooth = null
        if (lock != null && BluetoothPermissions.isBluetoothEnabled(context)) {
            onUnlock(lock)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val lock = lockAwaitingPermission
        lockAwaitingPermission = null
        if (lock != null && grants.isNotEmpty() && grants.values.all { it }) {
            if (BluetoothPermissions.isBluetoothEnabled(context)) {
                onUnlock(lock)
            } else {
                lockAwaitingBluetooth = lock
                enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            }
        }
    }

    fun requestAccessThenUnlock(lock: LockItem) {
        val missing = BluetoothPermissions.missing(context)
        when {
            missing.isNotEmpty() -> {
                lockAwaitingPermission = lock
                permissionLauncher.launch(missing.toTypedArray())
            }

            !BluetoothPermissions.isBluetoothEnabled(context) -> {
                lockAwaitingBluetooth = lock
                enableBluetoothLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            }

            else -> onUnlock(lock)
        }
    }

    fun beginUnlock(lock: LockItem) {
        if (state.confirmUnlock) {
            lockAwaitingConfirmation = lock
        } else {
            requestAccessThenUnlock(lock)
        }
    }

    lockAwaitingConfirmation?.let { lock ->
        AlertDialog(
            onDismissRequest = { lockAwaitingConfirmation = null },
            title = { Text("Unlock ${lock.name}?") },
            text = { Text("Your phone will connect to the lock over Bluetooth.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        lockAwaitingConfirmation = null
                        requestAccessThenUnlock(lock)
                    },
                ) {
                    Text("Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { lockAwaitingConfirmation = null }) {
                    Text("Cancel")
                }
            },
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }

    LocksContent(
        state = state,
        onRequestUnlock = { lock -> beginUnlock(lock) },
        onRefresh = onRefresh,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
internal fun LocksContent(
    state: AppUiState,
    onRequestUnlock: (LockItem) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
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
                .padding(horizontal = horizontalPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EVERLOCK",
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.8.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Your locks",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !state.isLoadingLocks,
                ) {
                    if (state.isLoadingLocks && state.locks.isNotEmpty()) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh locks")
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            }

            Text(
                text = state.session?.account?.let { "Signed in as $it" } ?: "Signed in",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(12.dp))

            Box(modifier = Modifier.weight(1f)) {
                when {
                    state.isLoadingLocks && state.locks.isEmpty() -> LoadingLocks()
                    state.locksError != null && state.locks.isEmpty() -> LocksError(
                        message = state.locksError,
                        onRetry = onRefresh,
                    )

                    state.locks.isEmpty() -> NoLocks(onRefresh = onRefresh)
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (state.locksError != null) {
                            item {
                                InlineError(message = state.locksError)
                            }
                        }
                        items(state.locks, key = { it.id }) { lock ->
                            LockCard(
                                lock = lock,
                                unlocking = state.unlockingLockId == lock.id,
                                onClick = { onRequestUnlock(lock) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockCard(
    lock: LockItem,
    unlocking: Boolean,
    onClick: () -> Unit,
) {
    val status = lock.status()
    val ready = status == LockStatus.Ready || status == LockStatus.ExpiresSoon
    val expiringSoon = status == LockStatus.ExpiresSoon

    Card(
        onClick = onClick,
        enabled = ready && !unlocking,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (ready) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (ready) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lock.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BatteryLabel(battery = lock.battery)
                    Spacer(Modifier.width(10.dp))
                    StatusLabel(status = status)
                }
                if (expiringSoon) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        val days = lock.daysUntilExpiry() ?: 0L
                        Text(
                            text = "Access expires in $days ${if (days == 1L) "day" else "days"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            if (unlocking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = if (ready) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (ready) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ) {
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = if (ready) "Unlock ${lock.name}" else null,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingLocks() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Loading your keys",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NoLocks(onRefresh: () -> Unit) {
    EmptyState(
        icon = Icons.Rounded.VpnKey,
        title = "No locks yet",
        message = "Ask the lock owner to share a key with your TTLock account, then refresh.",
        actionLabel = "Refresh",
        onAction = onRefresh,
    )
}

@Composable
private fun LocksError(
    message: String,
    onRetry: () -> Unit,
) {
    EmptyState(
        icon = Icons.Rounded.ErrorOutline,
        title = "Could not load locks",
        message = message,
        actionLabel = "Try again",
        onAction = onRetry,
    )
}

@Composable
private fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun InlineError(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
