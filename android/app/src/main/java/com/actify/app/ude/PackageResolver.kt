package com.actify.app.ude

import android.content.Context
import android.content.pm.PackageManager

class PackageResolver(private val context: Context) {
    data class AppInfo(val packageName: String, val name: String, val category: String)
    fun resolve(packageName: String): AppInfo? = try {
        val pm = context.packageManager
        val info = pm.getApplicationInfo(packageName, 0)
        val label = pm.getApplicationLabel(info).toString()
        AppInfo(packageName, label, AppClassifier.classify(label, packageName))
    } catch (_: Exception) { null }
}
