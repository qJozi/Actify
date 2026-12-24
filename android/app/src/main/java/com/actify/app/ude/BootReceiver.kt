package com.actify.app.ude

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.AppOpsManager
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val allowed = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
        if (allowed) {
            val service = Intent(context, DetectionService::class.java)
            try { if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service) else context.startService(service) } catch (_: IllegalStateException) { /* Android may defer background FGS starts under OEM/system policy. */ }
        }
    }
}
