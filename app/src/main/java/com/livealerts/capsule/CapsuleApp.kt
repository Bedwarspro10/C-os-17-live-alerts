package com.livealerts.capsule

import android.app.Application
import com.livealerts.capsule.data.SettingsStore
import com.livealerts.capsule.util.AppInfo

class CapsuleApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.livealerts.capsule.util.BackdropBlur.init()
        SettingsStore.init(this)
        AppInfo.init(this)
    }
}
