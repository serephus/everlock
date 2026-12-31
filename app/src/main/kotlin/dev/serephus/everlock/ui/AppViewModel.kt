package dev.serephus.everlock.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import dev.serephus.everlock.data.LockItem
import dev.serephus.everlock.data.LockRepository
import dev.serephus.everlock.data.PrefsSessionStore
import dev.serephus.everlock.data.PrefsSettingsStore
import dev.serephus.everlock.data.Session
import dev.serephus.everlock.data.SessionStore
import dev.serephus.everlock.data.SettingsStore
import dev.serephus.everlock.data.ThemeMode
import dev.serephus.everlock.data.TtlockRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Route {
    Login,
    Locks,
    Settings,
}

data class AppUiState(
    val route: Route = Route.Login,
    val session: Session? = null,
    val locks: List<LockItem> = emptyList(),
    val isLoggingIn: Boolean = false,
    val isLoadingLocks: Boolean = false,
    val unlockingLockId: Int? = null,
    val loginError: String? = null,
    val locksError: String? = null,
    val message: String? = null,
    val themeMode: ThemeMode = ThemeMode.System,
    val confirmUnlock: Boolean = false,
    val hapticOnSuccess: Boolean = true,
    val unlockSuccessSequence: Long = 0,
)

class AppViewModel(
    private val repository: LockRepository,
    private val sessionStore: SessionStore,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val _state = MutableStateFlow(
        AppUiState(
            themeMode = settingsStore.themeMode(),
            confirmUnlock = settingsStore.confirmUnlock(),
            hapticOnSuccess = settingsStore.hapticOnSuccess(),
        ),
    )

    val state: StateFlow<AppUiState> = _state.asStateFlow()

    init {
        sessionStore.load()?.let { session ->
            _state.update { it.copy(session = session, route = Route.Locks) }
            refreshLocks()
        }
    }

    fun login(account: String, password: String) {
        val trimmedAccount = account.trim()
        if (trimmedAccount.isBlank() || password.isBlank()) {
            _state.update { it.copy(loginError = "Enter your TTLock account and password.") }
            return
        }
        if (_state.value.isLoggingIn) return

        _state.update { it.copy(isLoggingIn = true, loginError = null) }
        viewModelScope.launch {
            repository.login(trimmedAccount, password)
                .onSuccess { session ->
                    sessionStore.save(session)
                    _state.update {
                        it.copy(
                            session = session,
                            route = Route.Locks,
                            isLoggingIn = false,
                            loginError = null,
                        )
                    }
                    refreshLocks()
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isLoggingIn = false,
                            loginError = error.userMessage(),
                        )
                    }
                }
        }
    }

    fun refreshLocks() {
        val session = _state.value.session ?: return
        if (_state.value.isLoadingLocks) return

        _state.update { it.copy(isLoadingLocks = true, locksError = null) }
        viewModelScope.launch {
            repository.loadLocks(session)
                .onSuccess { locks ->
                    _state.update {
                        it.copy(
                            isLoadingLocks = false,
                            locks = locks,
                            locksError = null,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isLoadingLocks = false,
                            locksError = error.userMessage(),
                        )
                    }
                }
        }
    }

    fun unlock(lock: LockItem) {
        if (_state.value.unlockingLockId != null) return

        _state.update { it.copy(unlockingLockId = lock.id, message = null) }
        viewModelScope.launch {
            repository.unlock(lock)
                .onSuccess { result ->
                    _state.update { current ->
                        current.copy(
                            unlockingLockId = null,
                            locks = current.locks.map { item ->
                                if (item.id == lock.id) item.copy(battery = result.battery) else item
                            },
                            message = "Unlocked ${lock.name}",
                            unlockSuccessSequence = current.unlockSuccessSequence + 1,
                        )
                    }
                    _state.value.session?.let { session ->
                        viewModelScope.launch {
                            repository.reportBattery(session, lock, result.battery)
                        }
                        viewModelScope.launch {
                            repository.syncAfterUnlock(session, lock)
                        }
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            unlockingLockId = null,
                            message = error.userMessage(),
                        )
                    }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun clearLoginError() {
        _state.update { it.copy(loginError = null) }
    }

    fun openSettings() {
        _state.update { it.copy(route = Route.Settings) }
    }

    fun closeSettings() {
        _state.update {
            it.copy(route = if (it.session != null) Route.Locks else Route.Login)
        }
    }

    fun logout() {
        sessionStore.clear()
        _state.update {
            it.copy(
                session = null,
                locks = emptyList(),
                route = Route.Login,
                loginError = null,
                locksError = null,
                message = null,
                unlockingLockId = null,
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        settingsStore.setThemeMode(mode)
        _state.update { it.copy(themeMode = mode) }
    }

    fun setConfirmUnlock(value: Boolean) {
        settingsStore.setConfirmUnlock(value)
        _state.update { it.copy(confirmUnlock = value) }
    }

    fun setHapticOnSuccess(value: Boolean) {
        settingsStore.setHapticOnSuccess(value)
        _state.update { it.copy(hapticOnSuccess = value) }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AppViewModel(
                        repository = TtlockRepository(),
                        sessionStore = PrefsSessionStore(appContext),
                        settingsStore = PrefsSettingsStore(appContext),
                    ) as T
                }
            }
        }
    }
}

private fun Throwable.userMessage(): String =
    message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Try again."
