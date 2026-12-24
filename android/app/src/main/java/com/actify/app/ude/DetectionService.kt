package com.actify.app.ude

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.actify.app.MainActivity
import com.actify.app.DiscordRpc
import com.actify.app.data.ActifyDatabase
import kotlinx.coroutines.*

class DetectionService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: ActifyDatabase
    private lateinit var resolver: PackageResolver
    private lateinit var observer: AppObserver
    private lateinit var coordinator: DetectionCoordinator
    @Volatile private var lastPackage: String? = null
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) scope.launch {
                val now = System.currentTimeMillis()
                db.sessions().active()?.let { db.sessions().close(it.id, now) }
                DiscordRpc.clear()
                lastPackage = null
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onCreate() {
        super.onCreate()
        db = ActifyDatabase.get(this); resolver = PackageResolver(this); observer = AppObserver(this); coordinator = DetectionCoordinator(db, resolver)
        createChannel()
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setContentTitle("Actify detection is active")
            .setContentText("Tracking app sessions on this device")
            .setOngoing(true).setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .build()
        startForeground(42, notification)
        val screenFilter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenReceiver, screenFilter, Context.RECEIVER_NOT_EXPORTED) else registerReceiver(screenReceiver, screenFilter)
        scope.launch { restoreAndObserve() }
    }

    private suspend fun restoreAndObserve() {
        observer.poll()?.let { (pkg, at) -> if (pkg != packageName) begin(pkg, at) else { coordinator.onBackground(at); lastPackage = null; DiscordRpc.clear() } }
        db.sessions().active()?.let { DiscordRpc.update(it.appName, it.category, it.startedAt) }
        while (currentCoroutineContext().isActive) {
            delay(15_000)
            observe()
            val t = System.currentTimeMillis(); db.sessions().prune(t - 24L*60*60*1000, t)
        }
    }

    private suspend fun observe() {
        val foreground = observer.poll() ?: return
        val (pkg, at) = foreground
        if (pkg == packageName) { coordinator.onBackground(at); lastPackage = null; DiscordRpc.clear(); return }
        if (pkg != lastPackage) begin(pkg, at)
    }

    private suspend fun begin(pkg: String, at: Long) {
        if (pkg == lastPackage) return
        coordinator.onForeground(pkg, at)
        lastPackage = pkg
        db.sessions().active()?.let { DiscordRpc.update(it.appName, it.category, it.startedAt) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { try { unregisterReceiver(screenReceiver) } catch (_: Exception) {}; DiscordRpc.clear(); scope.cancel(); super.onDestroy() }
    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Actify detection", NotificationManager.IMPORTANCE_LOW))
    }
    companion object { const val CHANNEL = "actify_detection" }
}
