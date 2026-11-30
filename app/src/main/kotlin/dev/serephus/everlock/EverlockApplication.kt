package dev.serephus.everlock

import android.app.Application
import com.ttlock.bl.sdk.api.TTLockClient

class EverlockApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        TTLockClient.getDefault().prepareBTService(this)
    }

    override fun onTerminate() {
        TTLockClient.getDefault().stopBTService()
        super.onTerminate()
    }
}
