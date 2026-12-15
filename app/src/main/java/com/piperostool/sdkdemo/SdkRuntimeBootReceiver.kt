package com.piperostool.sdkdemo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Restore the audit schedule without starting a foreground service at boot. */
class SdkRuntimeBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED || intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            SdkHealthAuditWork.schedule(context.applicationContext)
        }
    }
}
