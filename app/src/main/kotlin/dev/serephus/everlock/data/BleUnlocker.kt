package dev.serephus.everlock.data

import com.ttlock.bl.sdk.api.TTLockClient
import com.ttlock.bl.sdk.callback.ControlLockCallback
import com.ttlock.bl.sdk.callback.GetOperationLogCallback
import com.ttlock.bl.sdk.callback.SetLockTimeCallback
import com.ttlock.bl.sdk.constant.ControlAction
import com.ttlock.bl.sdk.constant.LogType
import com.ttlock.bl.sdk.entity.ControlLockResult
import com.ttlock.bl.sdk.entity.LockError
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class BleUnlockResult(
    val battery: Int,
    val lockTime: Long,
    val uniqueId: Int,
)

interface BleUnlocker {
    suspend fun unlock(lockData: String): Result<BleUnlockResult>
    suspend fun readOperationLog(lockData: String): Result<String>
    suspend fun setLockTime(lockData: String, timestamp: Long): Result<Unit>
}

/**
 * Thin suspending wrapper around the TTLock BLE SDK.
 *
 * The SDK must be prepared once per process (`prepareBTService`), which is done
 * in [dev.serephus.everlock.EverlockApplication]. TTLock delivers its callbacks on
 * the main thread, so the request is launched there and the caller's coroutine
 * context is restored afterwards.
 */
class TtlockBleUnlocker : BleUnlocker {

    override suspend fun unlock(lockData: String): Result<BleUnlockResult> {
        if (lockData.isBlank()) {
            return failure("This key has no lock data. Refresh and try again.")
        }

        return sdkCall("The lock did not respond. Move closer and try again.") { onSuccess, onFail ->
            TTLockClient.getDefault().controlLock(
                ControlAction.UNLOCK,
                lockData,
                object : ControlLockCallback {
                    override fun onControlLockSuccess(result: ControlLockResult) {
                        onSuccess(
                            BleUnlockResult(
                                battery = result.battery.coerceIn(0, 100),
                                lockTime = result.lockTime,
                                uniqueId = result.uniqueid,
                            ),
                        )
                    }

                    override fun onFail(error: LockError) = onFail(error)
                },
            )
        }
    }

    override suspend fun readOperationLog(lockData: String): Result<String> {
        if (lockData.isBlank()) {
            return failure("This key has no lock data. Refresh and try again.")
        }

        return sdkCall("The lock did not return its operation log.") { onSuccess, onFail ->
            TTLockClient.getDefault().getOperationLog(
                LogType.NEW,
                lockData,
                object : GetOperationLogCallback {
                    override fun onGetLogSuccess(log: String) = onSuccess(log)
                    override fun onFail(error: LockError) = onFail(error)
                },
            )
        }
    }

    override suspend fun setLockTime(lockData: String, timestamp: Long): Result<Unit> {
        if (lockData.isBlank()) {
            return failure("This key has no lock data. Refresh and try again.")
        }

        return sdkCall("The lock did not accept the time update.") { onSuccess, onFail ->
            TTLockClient.getDefault().setLockTime(
                timestamp,
                lockData,
                object : SetLockTimeCallback {
                    override fun onSetTimeSuccess() = onSuccess(Unit)
                    override fun onFail(error: LockError) = onFail(error)
                },
            )
        }
    }

    private suspend fun <T> sdkCall(
        timeoutMessage: String,
        start: (onSuccess: (T) -> Unit, onFail: (LockError) -> Unit) -> Unit,
    ): Result<T> {
        val outcome = try {
            withContext(Dispatchers.Main.immediate) {
                withTimeoutOrNull(REQUEST_TIMEOUT_MS) {
                    suspendCancellableCoroutine<Result<T>> { continuation ->
                        val onSuccess: (T) -> Unit = { value ->
                            if (continuation.isActive) {
                                continuation.resume(Result.success(value))
                            }
                        }
                        val onFail: (LockError) -> Unit = { error ->
                            if (continuation.isActive) {
                                continuation.resume(failure(errorMessage(error)))
                            }
                        }
                        start(onSuccess, onFail)
                    }
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            return failure(throwable.message ?: "Unlock failed.")
        }

        return outcome ?: failure(timeoutMessage)
    }

    private fun <T> failure(message: String): Result<T> =
        Result.failure(TtlockException(message))

    private fun errorMessage(error: LockError): String = when (error) {
        LockError.LOCK_USER_TIME_EXPIRED -> "This key has expired."
        LockError.LOCK_USER_TIME_INEFFECTIVE -> "This key is not active yet."
        LockError.LOCK_NO_PERMISSION,
        LockError.LOCK_ADMIN_CHECK_ERROR,
        -> "You do not have permission to unlock this lock."

        LockError.LOCK_FROZEN -> "This lock is frozen."
        LockError.LOCK_NO_POWER -> "The lock battery is too low."
        LockError.LOCK_CONNECT_FAIL,
        LockError.DEVICE_CONNECT_FAILED,
        -> "Could not reach the lock. Move closer and try again."

        LockError.BLE_SERVER_NOT_INIT -> "Bluetooth is not ready yet. Try again in a moment."
        LockError.LOCK_IS_BUSY -> "The lock is busy. Try again in a moment."
        LockError.DATA_FORMAT_ERROR,
        LockError.KEY_INVALID,
        LockError.AES_PARSE_ERROR,
        -> "The key data is invalid. Refresh your locks."

        else -> error.description?.takeIf { it.isNotBlank() }
            ?: error.errorMsg?.takeIf { it.isNotBlank() }
            ?: "Unlock failed."
    }

    private companion object {
        const val REQUEST_TIMEOUT_MS = 35_000L
    }
}
