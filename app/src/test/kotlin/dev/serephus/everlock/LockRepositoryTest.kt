package dev.serephus.everlock

import dev.serephus.everlock.data.BleUnlockResult
import dev.serephus.everlock.data.BleUnlocker
import dev.serephus.everlock.data.KeyListResponse
import dev.serephus.everlock.data.LockItem
import dev.serephus.everlock.data.Session
import dev.serephus.everlock.data.SimpleResponse
import dev.serephus.everlock.data.TokenResponse
import dev.serephus.everlock.data.TtlockApi
import dev.serephus.everlock.data.TtlockException
import dev.serephus.everlock.data.TtlockRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LockRepositoryTest {

    @Test
    fun syncAfterUnlock_uploadsRecordsAndSetsLockTime() = runTest {
        val ble = FakeBleUnlocker().apply {
            logResult = Result.success("""[{"recordType":1,"recordId":7}]""")
        }
        val api = FakeTtlockApi()
        val repository = TtlockRepository(api, ble)

        val result = repository.syncAfterUnlock(Session("token", 1, "user"), sampleLock())

        assertTrue(result.isSuccess)
        assertEquals(1, ble.timeCalls.size)
        assertEquals(1, api.uploadCalls.size)
        assertEquals(42, api.uploadCalls.single().lockId)
        assertEquals("token", api.uploadCalls.single().accessToken)
        assertEquals("""[{"recordType":1,"recordId":7}]""", api.uploadCalls.single().records)
    }

    @Test
    fun syncAfterUnlock_skipsUploadWhenNoRecords() = runTest {
        val ble = FakeBleUnlocker().apply { logResult = Result.success("[]") }
        val api = FakeTtlockApi()
        val repository = TtlockRepository(api, ble)

        val result = repository.syncAfterUnlock(Session("token", 1, "user"), sampleLock())

        assertTrue(result.isSuccess)
        assertEquals(1, ble.timeCalls.size)
        assertTrue(api.uploadCalls.isEmpty())
    }

    @Test
    fun syncAfterUnlock_stillSetsTimeWhenLogReadFails() = runTest {
        val ble = FakeBleUnlocker().apply {
            logResult = Result.failure(TtlockException("Could not read log."))
        }
        val api = FakeTtlockApi()
        val repository = TtlockRepository(api, ble)

        val result = repository.syncAfterUnlock(Session("token", 1, "user"), sampleLock())

        assertTrue(result.isFailure)
        assertEquals(1, ble.timeCalls.size)
        assertTrue(api.uploadCalls.isEmpty())
    }
}

private class FakeBleUnlocker : BleUnlocker {
    var logResult: Result<String> = Result.success("[]")
    val timeCalls = mutableListOf<Long>()

    override suspend fun unlock(lockData: String): Result<BleUnlockResult> =
        Result.success(BleUnlockResult(80, 0, 0))

    override suspend fun readOperationLog(lockData: String): Result<String> = logResult

    override suspend fun setLockTime(lockData: String, timestamp: Long): Result<Unit> {
        timeCalls += timestamp
        return Result.success(Unit)
    }
}

private class FakeTtlockApi : TtlockApi {
    data class UploadCall(
        val accessToken: String,
        val lockId: Int,
        val records: String,
    )

    val uploadCalls = mutableListOf<UploadCall>()

    override suspend fun login(
        clientId: String,
        clientSecret: String,
        username: String,
        password: String,
    ): TokenResponse = TokenResponse(accessToken = "token")

    override suspend fun keyList(
        clientId: String,
        accessToken: String,
        pageNo: Int,
        pageSize: Int,
        date: Long,
    ): KeyListResponse = KeyListResponse()

    override suspend fun updateElectricQuantity(
        clientId: String,
        accessToken: String,
        lockId: Int,
        electricQuantity: Int,
        date: Long,
    ): SimpleResponse = SimpleResponse()

    override suspend fun uploadRecords(
        clientId: String,
        accessToken: String,
        lockId: Int,
        records: String,
        date: Long,
    ): SimpleResponse {
        uploadCalls += UploadCall(accessToken, lockId, records)
        return SimpleResponse()
    }
}

private fun sampleLock() = LockItem(
    id = 1,
    lockId = 42,
    name = "Front door",
    mac = "AA:BB:CC:DD:EE:FF",
    battery = 80,
    lockData = "lock-data",
    startDate = 0,
    endDate = 0,
)
