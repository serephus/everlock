package dev.serephus.everlock.data

import android.content.Context
import androidx.core.content.edit

interface SessionStore {
    fun load(): Session?
    fun save(session: Session)
    fun clear()
}

class PrefsSessionStore(context: Context) : SessionStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): Session? {
        val token = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() } ?: return null
        val account = prefs.getString(KEY_ACCOUNT, null).orEmpty()
        val uid = prefs.getInt(KEY_UID, 0)
        return Session(accessToken = token, uid = uid, account = account)
    }

    override fun save(session: Session) {
        prefs.edit {
            putString(KEY_TOKEN, session.accessToken)
            putString(KEY_ACCOUNT, session.account)
            putInt(KEY_UID, session.uid)
        }
    }

    override fun clear() {
        prefs.edit {
            remove(KEY_TOKEN)
            remove(KEY_ACCOUNT)
            remove(KEY_UID)
        }
    }

    private companion object {
        const val PREFS_NAME = "everlock_session"
        const val KEY_TOKEN = "access_token"
        const val KEY_ACCOUNT = "account"
        const val KEY_UID = "uid"
    }
}
