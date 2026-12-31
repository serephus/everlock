package dev.serephus.everlock.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface LockRepository {
    suspend fun login(account: String, password: String): Result<Session>
    suspend fun loadLocks(session: Session): Result<List<LockItem>>
    suspend fun unlock(lock: LockItem): Result<BleUnlockResult>
    suspend fun reportBattery(session: Session, lock: LockItem, battery: Int): Result<Unit>
    suspend fun syncAfterUnlock(session: Session, lock: LockItem): Result<Unit>
}

class TtlockRepository(
    private val api: TtlockApi = TtlockApiFactory.create(),
    private val ble: BleUnlocker = TtlockBleUnlocker(),
) : LockRepository {

    override suspend fun login(account: String, password: String): Result<Session> =
        withContext(Dispatchers.IO) {
            resultOf {
                if (!TtlockConfig.isConfigured) {
                    throw TtlockException(
                        "TTLock credentials are not configured. Build with " +
                            "TTLOCK_CLIENT_ID and TTLOCK_CLIENT_SECRET, or add them to local.properties.",
                    )
                }

                val response = api.login(
                    clientId = TtlockConfig.CLIENT_ID,
                    clientSecret = TtlockConfig.CLIENT_SECRET,
                    username = account,
                    password = md5Hex(password),
                )

                val token = response.accessToken
                if (response.errcode != 0 || token.isNullOrBlank()) {
                    throw TtlockException(
                        response.errmsg?.takeIf { it.isNotBlank() }
                            ?: "Could not sign in. Check your account and password.",
                    )
                }

                Session(
                    accessToken = token,
                    uid = response.uid,
                    account = account,
                )
            }
        }

    override suspend fun loadLocks(session: Session): Result<List<LockItem>> =
        withContext(Dispatchers.IO) {
            resultOf {
                val response = api.keyList(
                    clientId = TtlockConfig.CLIENT_ID,
                    accessToken = session.accessToken,
                    pageNo = 1,
                    pageSize = 100,
                    date = System.currentTimeMillis(),
                )

                if (response.errcode != 0) {
                    throw TtlockException(
                        response.errmsg?.takeIf { it.isNotBlank() }
                            ?: "Could not load your locks.",
                    )
                }

                val now = System.currentTimeMillis()
                response.list
                    .mapNotNull { it.toLockItem() }
                    .sortedWith(
                        compareBy<LockItem> {
                            when (it.status(now)) {
                                LockStatus.Ready -> 0
                                LockStatus.ExpiresSoon -> 1
                                LockStatus.StartsSoon -> 2
                                LockStatus.Expired -> 3
                            }
                        }.thenBy { it.name.lowercase() },
                    )
            }
        }

    override suspend fun unlock(lock: LockItem): Result<BleUnlockResult> {
        val status = lock.status()
        if (status == LockStatus.Expired) {
            return Result.failure(TtlockException("This key has expired."))
        }
        if (status == LockStatus.StartsSoon) {
            return Result.failure(TtlockException("This key is not active yet."))
        }
        return ble.unlock(lock.lockData)
    }

    override suspend fun reportBattery(
        session: Session,
        lock: LockItem,
        battery: Int,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        resultOf {
            val response = api.updateElectricQuantity(
                clientId = TtlockConfig.CLIENT_ID,
                accessToken = session.accessToken,
                lockId = lock.lockId,
                electricQuantity = battery,
                date = System.currentTimeMillis(),
            )
            if (response.errcode != 0) {
                throw TtlockException(
                    response.errmsg?.takeIf { it.isNotBlank() }
                        ?: "Could not report the lock battery.",
                )
            }
        }
    }

    override suspend fun syncAfterUnlock(
        session: Session,
        lock: LockItem,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var firstError: Throwable? = null

        val logResult = ble.readOperationLog(lock.lockData)
        val records = logResult.getOrNull()?.trim()
        logResult.exceptionOrNull()?.let { firstError = it }

        ble.setLockTime(lock.lockData, System.currentTimeMillis())
            .exceptionOrNull()
            ?.let { if (firstError == null) firstError = it }

        if (!records.isNullOrBlank() && records != "[]") {
            resultOf {
                val response = api.uploadRecords(
                    clientId = TtlockConfig.CLIENT_ID,
                    accessToken = session.accessToken,
                    lockId = lock.lockId,
                    records = records,
                    date = System.currentTimeMillis(),
                )
                if (response.errcode != 0) {
                    throw TtlockException(
                        response.errmsg?.takeIf { it.isNotBlank() }
                            ?: "Could not upload the lock records.",
                    )
                }
            }.exceptionOrNull()?.let { if (firstError == null) firstError = it }
        }

        firstError?.let { Result.failure(it) } ?: Result.success(Unit)
    }
}

private inline fun <T> resultOf(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        Result.failure(throwable)
    }
