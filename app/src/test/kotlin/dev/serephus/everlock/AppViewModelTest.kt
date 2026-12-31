package dev.serephus.everlock

import dev.serephus.everlock.data.BleUnlockResult
import dev.serephus.everlock.data.LockItem
import dev.serephus.everlock.data.LockRepository
import dev.serephus.everlock.data.Session
import dev.serephus.everlock.data.SessionStore
import dev.serephus.everlock.data.SettingsStore
import dev.serephus.everlock.data.ThemeMode
import dev.serephus.everlock.data.TtlockException
import dev.serephus.everlock.ui.AppViewModel
import dev.serephus.everlock.ui.Route
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun blankCredentials_areRejectedWithoutCallingRepository() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeRepository()
        val viewModel = AppViewModel(repository, InMemorySessionStore(), InMemorySettingsStore())

        viewModel.login("  ", "")

        assertEquals("Enter your TTLock account and password.", viewModel.state.value.loginError)
        assertTrue(repository.loginCalls.isEmpty())
    }

    @Test
    fun successfulLogin_savesSessionAndLoadsLocks() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeRepository()
        val sessionStore = InMemorySessionStore()
        val viewModel = AppViewModel(repository, sessionStore, InMemorySettingsStore())

        viewModel.login("renter@example.com", "secret")
        advanceUntilIdle()

        assertEquals(Route.Locks, viewModel.state.value.route)
        assertEquals("renter@example.com", viewModel.state.value.session?.account)
        assertEquals("renter@example.com", sessionStore.session?.account)
        assertEquals(listOf(sampleLock()), viewModel.state.value.locks)
        assertEquals(1, repository.loadLocksCalls)
    }

    @Test
    fun failedLogin_showsErrorAndStaysOnLogin() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeRepository().apply {
            loginResult = Result.failure(TtlockException("Invalid credentials"))
        }
        val viewModel = AppViewModel(repository, InMemorySessionStore(), InMemorySettingsStore())

        viewModel.login("renter@example.com", "wrong")
        advanceUntilIdle()

        assertEquals(Route.Login, viewModel.state.value.route)
        assertEquals("Invalid credentials", viewModel.state.value.loginError)
        assertNull(viewModel.state.value.session)
    }

    @Test
    fun existingSession_restoresLocksOnStart() = runTest(mainDispatcherRule.dispatcher) {
        val session = Session("token", 7, "renter@example.com")
        val repository = FakeRepository()
        val viewModel = AppViewModel(
            repository,
            InMemorySessionStore(session),
            InMemorySettingsStore(),
        )

        advanceUntilIdle()

        assertEquals(Route.Locks, viewModel.state.value.route)
        assertEquals(listOf(sampleLock()), viewModel.state.value.locks)
    }

    @Test
    fun unlockSuccess_updatesBatteryAndEmitsHapticEvent() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeRepository().apply {
            unlockResult = Result.success(BleUnlockResult(battery = 61, lockTime = 1L, uniqueId = 9))
        }
        val viewModel = AppViewModel(
            repository,
            InMemorySessionStore(Session("token", 7, "renter@example.com")),
            InMemorySettingsStore(),
        )
        advanceUntilIdle()

        viewModel.unlock(sampleLock())
        advanceUntilIdle()

        assertEquals(61, viewModel.state.value.locks.first().battery)
        assertEquals(listOf(Triple(sampleLock().lockId, 61, "token")), repository.batteryReports)
        assertEquals(listOf(sampleLock().lockId to "token"), repository.syncCalls)
        assertEquals("Unlocked Front door", viewModel.state.value.message)
        assertEquals(1L, viewModel.state.value.unlockSuccessSequence)
        assertNull(viewModel.state.value.unlockingLockId)
    }

    @Test
    fun unlockFailure_keepsLockAndShowsError() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeRepository().apply {
            unlockResult = Result.failure(TtlockException("This key has expired."))
        }
        val viewModel = AppViewModel(
            repository,
            InMemorySessionStore(Session("token", 7, "renter@example.com")),
            InMemorySettingsStore(),
        )
        advanceUntilIdle()

        viewModel.unlock(sampleLock())
        advanceUntilIdle()

        assertEquals("This key has expired.", viewModel.state.value.message)
        assertEquals(0L, viewModel.state.value.unlockSuccessSequence)
        assertNull(viewModel.state.value.unlockingLockId)
        assertTrue(repository.batteryReports.isEmpty())
        assertTrue(repository.syncCalls.isEmpty())
    }

    @Test
    fun refreshFailure_keepsExistingLocks() = runTest(mainDispatcherRule.dispatcher) {
        val session = Session("token", 7, "renter@example.com")
        val repository = FakeRepository()
        val viewModel = AppViewModel(
            repository,
            InMemorySessionStore(session),
            InMemorySettingsStore(),
        )
        advanceUntilIdle()

        repository.locksResult = Result.failure(TtlockException("Network unavailable"))
        viewModel.refreshLocks()
        advanceUntilIdle()

        assertEquals("Network unavailable", viewModel.state.value.locksError)
        assertEquals(listOf(sampleLock()), viewModel.state.value.locks)
    }

    @Test
    fun logout_clearsSessionAndReturnsToLogin() = runTest(mainDispatcherRule.dispatcher) {
        val session = Session("token", 7, "renter@example.com")
        val sessionStore = InMemorySessionStore(session)
        val viewModel = AppViewModel(FakeRepository(), sessionStore, InMemorySettingsStore())
        advanceUntilIdle()

        viewModel.logout()

        assertEquals(Route.Login, viewModel.state.value.route)
        assertNull(viewModel.state.value.session)
        assertNull(sessionStore.session)
        assertTrue(viewModel.state.value.locks.isEmpty())
    }

    @Test
    fun settings_areAppliedAndPersisted() = runTest(mainDispatcherRule.dispatcher) {
        val settings = InMemorySettingsStore(ThemeMode.System)
        val viewModel = AppViewModel(FakeRepository(), InMemorySessionStore(), settings)

        viewModel.setThemeMode(ThemeMode.Dark)
        viewModel.setConfirmUnlock(true)
        viewModel.setHapticOnSuccess(false)

        assertEquals(ThemeMode.Dark, viewModel.state.value.themeMode)
        assertEquals(ThemeMode.Dark, settings.themeMode())
        assertTrue(settings.confirmUnlock())
        assertEquals(false, settings.hapticOnSuccess())
    }
}

private class FakeRepository : LockRepository {
    var loginResult: Result<Session> =
        Result.success(Session("token", 1, "renter@example.com"))
    var locksResult: Result<List<LockItem>> = Result.success(listOf(sampleLock()))
    var unlockResult: Result<BleUnlockResult> =
        Result.success(BleUnlockResult(80, 0, 0))
    var reportBatteryResult: Result<Unit> = Result.success(Unit)

    val loginCalls = mutableListOf<Pair<String, String>>()
    var loadLocksCalls = 0
    val unlockCalls = mutableListOf<LockItem>()
    val batteryReports = mutableListOf<Triple<Int, Int, String>>()
    val syncCalls = mutableListOf<Pair<Int, String>>()

    override suspend fun login(account: String, password: String): Result<Session> {
        loginCalls += account to password
        return loginResult
    }

    override suspend fun loadLocks(session: Session): Result<List<LockItem>> {
        loadLocksCalls += 1
        return locksResult
    }

    override suspend fun unlock(lock: LockItem): Result<BleUnlockResult> {
        unlockCalls += lock
        return unlockResult
    }

    override suspend fun reportBattery(
        session: Session,
        lock: LockItem,
        battery: Int,
    ): Result<Unit> {
        batteryReports += Triple(lock.lockId, battery, session.accessToken)
        return reportBatteryResult
    }

    override suspend fun syncAfterUnlock(
        session: Session,
        lock: LockItem,
    ): Result<Unit> {
        syncCalls += lock.lockId to session.accessToken
        return Result.success(Unit)
    }
}

private class InMemorySessionStore(
    var session: Session? = null,
) : SessionStore {
    override fun load(): Session? = session

    override fun save(session: Session) {
        this.session = session
    }

    override fun clear() {
        session = null
    }
}

private class InMemorySettingsStore(
    private var storedThemeMode: ThemeMode = ThemeMode.System,
    private var storedConfirmUnlock: Boolean = false,
    private var storedHapticOnSuccess: Boolean = true,
) : SettingsStore {
    override fun themeMode(): ThemeMode = storedThemeMode

    override fun setThemeMode(mode: ThemeMode) {
        storedThemeMode = mode
    }

    override fun confirmUnlock(): Boolean = storedConfirmUnlock

    override fun setConfirmUnlock(value: Boolean) {
        storedConfirmUnlock = value
    }

    override fun hapticOnSuccess(): Boolean = storedHapticOnSuccess

    override fun setHapticOnSuccess(value: Boolean) {
        storedHapticOnSuccess = value
    }
}

private fun sampleLock(
    id: Int = 1,
    battery: Int = 80,
) = LockItem(
    id = id,
    lockId = id + 100,
    name = "Front door",
    mac = "AA:BB:CC:DD:EE:FF",
    battery = battery,
    lockData = "lock-data",
    startDate = 0,
    endDate = 0,
)
