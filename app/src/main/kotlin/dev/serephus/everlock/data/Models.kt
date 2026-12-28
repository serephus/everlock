package dev.serephus.everlock.data

import com.google.gson.annotations.SerializedName

data class TokenResponse(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    val uid: Int = 0,
    val scope: String? = null,
    @SerializedName("token_type") val tokenType: String? = null,
    @SerializedName("expires_in") val expiresIn: Long = 0,
    val errcode: Int = 0,
    val errmsg: String? = null,
)

data class KeyListResponse(
    val list: List<KeyDto> = emptyList(),
    val pageNo: Int = 1,
    val pageSize: Int = 0,
    val pages: Int = 0,
    val total: Int = 0,
    val errcode: Int = 0,
    val errmsg: String? = null,
)

data class KeyDto(
    val keyId: Int = 0,
    val lockId: Int = 0,
    val keyStatus: String? = null,
    val lockName: String? = null,
    val lockAlias: String? = null,
    val lockData: String? = null,
    val lockMac: String? = null,
    val lockFlagPos: Int = 0,
    val electricQuantity: Int = 0,
    val userType: String? = null,
    val keyRight: Int = 0,
    val startDate: Long = 0,
    val endDate: Long = 0,
    val remoteEnable: Int = 0,
    val featureValue: String? = null,
    val specialValue: Int = 0,
    val timezoneRawOffset: Long = 0,
)

data class Session(
    val accessToken: String,
    val uid: Int,
    val account: String,
)

const val EXPIRY_WARNING_DAYS = 5L
private const val DAY_MS = 24L * 60 * 60 * 1000
private const val EXPIRY_WARNING_MS = EXPIRY_WARNING_DAYS * DAY_MS

enum class LockStatus {
    Ready,
    ExpiresSoon,
    StartsSoon,
    Expired,
}

data class LockItem(
    val id: Int,
    val name: String,
    val mac: String?,
    val battery: Int,
    val lockData: String,
    val startDate: Long,
    val endDate: Long,
) {
    fun status(now: Long = System.currentTimeMillis()): LockStatus = when {
        startDate > 0 && now < startDate -> LockStatus.StartsSoon
        endDate > 0 && now > endDate -> LockStatus.Expired
        endDate > 0 && endDate - now <= EXPIRY_WARNING_MS -> LockStatus.ExpiresSoon
        else -> LockStatus.Ready
    }

    fun daysUntilExpiry(now: Long = System.currentTimeMillis()): Long? {
        if (endDate <= 0 || now > endDate) return null
        val remaining = endDate - now
        return (remaining + DAY_MS - 1) / DAY_MS
    }
}

fun KeyDto.toLockItem(): LockItem? {
    val data = lockData?.takeIf { it.isNotBlank() } ?: return null
    val displayName = lockAlias?.takeIf { it.isNotBlank() }
        ?: lockName?.takeIf { it.isNotBlank() }
        ?: "Lock $lockId"
    return LockItem(
        id = keyId,
        name = displayName,
        mac = lockMac?.takeIf { it.isNotBlank() },
        battery = electricQuantity.coerceIn(0, 100),
        lockData = data,
        startDate = startDate,
        endDate = endDate,
    )
}
