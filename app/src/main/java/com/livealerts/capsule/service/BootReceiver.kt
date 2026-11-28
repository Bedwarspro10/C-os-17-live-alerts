package com.livealerts.capsule.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.livealerts.capsule.util.OverlayStarter

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) OverlayStarter.start(context)
    }
}
