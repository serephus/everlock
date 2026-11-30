package dev.serephus.everlock.data

import java.security.MessageDigest

/** TTLock expects the account password as a lowercase MD5 hex digest. */
fun md5Hex(value: String): String {
    val digest = MessageDigest.getInstance("MD5").digest(value.toByteArray(Charsets.UTF_8))
    return buildString(digest.size * 2) {
        digest.forEach { byte ->
            val unsigned = byte.toInt() and 0xFF
            append(HEX[unsigned ushr 4])
            append(HEX[unsigned and 0x0F])
        }
    }
}

private val HEX = "0123456789abcdef".toCharArray()
