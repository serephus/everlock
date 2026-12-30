package dev.serephus.everlock

import dev.serephus.everlock.data.KeyDto
import dev.serephus.everlock.data.LockItem
import dev.serephus.everlock.data.LockStatus
import dev.serephus.everlock.data.toLockItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModelsTest {

    @Test
    fun keyWithoutLockData_isNotShown() {
        assertNull(KeyDto(lockId = 1, lockData = null).toLockItem())
        assertNull(KeyDto(lockId = 1, lockData = "  ").toLockItem())
    }

    @Test
    fun mapping_prefersAliasThenNameThenFallback() {
        val aliased = KeyDto(
            keyId = 10,
            lockId = 99,
            lockAlias = "Rental door",
            lockName = "Lock name",
            lockData = "data",
            electricQuantity = 120,
        ).toLockItem()!!

        assertEquals("Rental door", aliased.name)
        assertEquals(10, aliased.id)
        assertEquals(99, aliased.lockId)
        assertEquals(100, aliased.battery)

        val fallback = KeyDto(lockId = 42, lockData = "data").toLockItem()!!
        assertEquals("Lock 42", fallback.name)
    }

    @Test
    fun unlimitedKey_isReady() {
        assertEquals(LockStatus.Ready, lock().status(now = 5_000))
    }

    @Test
    fun futureKey_startsSoon() {
        assertEquals(LockStatus.StartsSoon, lock(startDate = 10_000).status(now = 5_000))
    }

    @Test
    fun pastKey_isExpired() {
        assertEquals(LockStatus.Expired, lock(endDate = 4_000).status(now = 5_000))
    }

    @Test
    fun keyExpiringWithinFiveDays_expiresSoon() {
        val day = 24L * 60 * 60 * 1000
        assertEquals(LockStatus.ExpiresSoon, lock(endDate = 5_000 + 3 * day).status(now = 5_000))
        assertEquals(LockStatus.ExpiresSoon, lock(endDate = 5_000 + 5 * day).status(now = 5_000))
        assertEquals(LockStatus.Ready, lock(endDate = 5_000 + 5 * day + 1).status(now = 5_000))
    }

    @Test
    fun activeWindow_isReady() {
        assertEquals(
            LockStatus.Ready,
            lock(startDate = 1_000, endDate = 5_000 + 6 * 24 * 60 * 60 * 1000).status(now = 5_000),
        )
    }

    private fun lock(
        startDate: Long = 0,
        endDate: Long = 0,
    ) = LockItem(
        id = 1,
        lockId = 11,
        name = "Test",
        mac = null,
        battery = 50,
        lockData = "data",
        startDate = startDate,
        endDate = endDate,
    )
}
