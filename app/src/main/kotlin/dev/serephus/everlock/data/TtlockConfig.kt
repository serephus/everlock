package dev.serephus.everlock.data

import dev.serephus.everlock.BuildConfig

/**
 * TTLock Open Platform configuration.
 *
 * Credentials are injected at build time and are never stored in the repository.
 * Provide them as environment variables, Gradle properties, or in the
 * gitignored `local.properties`:
 *
 *   TTLOCK_CLIENT_ID=...
 *   TTLOCK_CLIENT_SECRET=...
 *
 * `TtlockConfig` intentionally keeps the TTLock name because it describes the
 * TTLock platform, not the Everlock app.
 *
 * The "回调地址" on cnopen is a server-side webhook for lock-record/event push
 * notifications; it is NOT an OAuth redirect URI and is not needed for this
 * mobile-only app.
 */
object TtlockConfig {
    val CLIENT_ID: String = BuildConfig.TTLOCK_CLIENT_ID
    val CLIENT_SECRET: String = BuildConfig.TTLOCK_CLIENT_SECRET
    val BASE_URL: String = BuildConfig.TTLOCK_BASE_URL

    val isConfigured: Boolean =
        CLIENT_ID.isNotBlank() &&
            CLIENT_SECRET.isNotBlank() &&
            !CLIENT_ID.startsWith("dummy_") &&
            !CLIENT_SECRET.startsWith("dummy_")
}
