package com.actify.app

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebChromeClient.FileChooserParams
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.webkit.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.discord.socialsdk.DiscordSocialSdkInit
import com.actify.app.data.ActifyDatabase
import com.actify.app.data.UserPreferences
import com.actify.app.ude.DetectionService
import com.actify.app.ude.ActivityAnalyzer
import com.actify.app.ude.PresenceBuilder
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import android.graphics.Bitmap
import android.graphics.Canvas
import java.io.ByteArrayOutputStream
import android.util.Base64
import android.content.ContentValues
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private var uploadCallback: ValueCallback<Array<Uri>>? = null
    private val imagePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri -> uploadCallback?.onReceiveValue(uri?.let { arrayOf(it) }); uploadCallback = null }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val notifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private lateinit var discordOAuth: DiscordOAuth
    private var pendingDiscordCallback: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        discordOAuth = DiscordOAuth(this, BuildConfig.DISCORD_CLIENT_ID, DiscordOAuth.REDIRECT_URI)
        try {
            DiscordSocialSdkInit.setEngineActivity(this)
            DiscordRpc.start(BuildConfig.DISCORD_CLIENT_ID.toLongOrNull() ?: 0L)
        } catch (_: Throwable) { /* OAuth/dashboard remain usable if native SDK is unavailable. */ }
        pendingDiscordCallback = intent?.data
        window.statusBarColor = android.graphics.Color.rgb(17,19,22)
        window.navigationBarColor = android.graphics.Color.rgb(17,19,22)
        window.decorView.systemUiVisibility = 0
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            addJavascriptInterface(ActifyBridge(this@MainActivity), "Actify")
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(view: WebView?, callback: ValueCallback<Array<Uri>>?, params: FileChooserParams?): Boolean {
                    uploadCallback?.onReceiveValue(null)
                    uploadCallback = callback
                    imagePicker.launch("image/*")
                    return true
                }
            }
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) { refreshDashboard(); publishDiscordStatus(); processDiscordCallback() }
            }
            setBackgroundColor(android.graphics.Color.rgb(17,19,22))
            loadUrl("file:///android_asset/www/index.html")
        }
        setContentView(web)
        if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDiscordCallback = intent.data
        if (::web.isInitialized) processDiscordCallback()
    }

    override fun onResume() {
        super.onResume()
        if (hasUsageAccess()) startDetection() else {
            stopService(Intent(this, DetectionService::class.java))
            scope.launch(Dispatchers.IO) { ActifyDatabase.get(this@MainActivity).sessions().active()?.let { ActifyDatabase.get(this@MainActivity).sessions().close(it.id, System.currentTimeMillis()) } }
        }
        refreshDashboard()
        publishDiscordStatus()
    }
    override fun onDestroy() { scope.cancel(); web.destroy(); super.onDestroy() }

    private fun publishDiscordStatus() {
        if (!::discordOAuth.isInitialized || !::web.isInitialized) return
        scope.launch(Dispatchers.IO) {
            val status = discordOAuth.status().toString()
            val dao = ActifyDatabase.get(this@MainActivity).sessions()
            val active = dao.active()?.takeUnless { it.packageName == packageName || it.packageName == "com.discord" }
                ?: dao.recent().firstOrNull { it.packageName != packageName && it.packageName != "com.discord" }
            val platform = UserPreferences(this@MainActivity).platform.first()
            withContext(Dispatchers.Main) {
                if (active != null) {
                    val details = if (active.category.equals("Games", true)) "Playing on $platform" else active.category
                    DiscordRpc.update(active.appName, details, active.startedAt)
                }
                else DiscordRpc.clear()
                if (::web.isInitialized) web.evaluateJavascript("window.ActifyDiscordStatus && window.ActifyDiscordStatus(${JSONObject.quote(status)})", null)
            }
        }
    }

    private fun processDiscordCallback() {
        val callback = pendingDiscordCallback ?: return
        if (callback.scheme != "actify" || callback.host != "discord-callback") return
        pendingDiscordCallback = null
        scope.launch(Dispatchers.IO) {
            val result = discordOAuth.completeCallback(callback)
            val status = discordOAuth.status().toString()
            withContext(Dispatchers.Main) {
                if (::web.isInitialized) {
                    web.evaluateJavascript("window.ActifyDiscordResult && window.ActifyDiscordResult(${result.ok}, ${JSONObject.quote(result.message)})", null)
                    web.evaluateJavascript("window.ActifyDiscordStatus && window.ActifyDiscordStatus(${JSONObject.quote(status)})", null)
                }
            }
        }
    }

    private fun hasUsageAccess(): Boolean {
        val ops = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }
    private fun startDetection() {
        val i = Intent(this, DetectionService::class.java)
        if (Build.VERSION.SDK_INT >= 26) ContextCompat.startForegroundService(this, i) else startService(i)
    }
    private fun refreshDashboard() {
        if (!::web.isInitialized) return
        scope.launch {
            val snapshot = withContext(Dispatchers.IO) { buildSnapshot() }
            val js = "window.ActifyNativeSnapshot && window.ActifyNativeSnapshot(${JSONObject.quote(snapshot.toString())});"
            web.evaluateJavascript(js, null)
        }
    }
    private suspend fun buildSnapshot(): JSONObject {
        val db = ActifyDatabase.get(this)
        val fromTime = System.currentTimeMillis() - 24L*60*60*1000
        val sessions = db.sessions().since(fromTime)
        val now = System.currentTimeMillis()
        fun clippedDuration(session: com.actify.app.data.ActivitySession): Long =
            ((session.endedAt ?: now).coerceAtMost(now) - session.startedAt.coerceAtLeast(fromTime)).coerceAtLeast(0L)
        val totals = sessions.groupBy { it.packageName }.mapValues { (_, rows) -> rows.sumOf { clippedDuration(it) } }.filterValues { it > 0L }.toList().sortedByDescending { it.second }
        val apps = JSONArray()
        val pm = packageManager
        totals.forEach { (pkg, duration) ->
            val row = sessions.first { it.packageName == pkg }
            val icon = try {
                val drawable = pm.getApplicationIcon(pkg)
                val bitmap = Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap); drawable.setBounds(0,0,96,96); drawable.draw(canvas)
                val out = ByteArrayOutputStream(); bitmap.compress(Bitmap.CompressFormat.PNG,85,out)
                "data:image/png;base64," + Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)
            } catch (_: Exception) { "" }
            apps.put(JSONObject().put("packageName",pkg).put("name",row.appName).put("category",row.category).put("duration",duration).put("icon",icon))
        }
        val history = JSONArray()
        sessions.sortedByDescending { it.startedAt }.take(100).forEach { s ->
            history.put(JSONObject().put("name",s.appName).put("category",s.category).put("startedAt",s.startedAt).put("endedAt",s.endedAt ?: JSONObject.NULL).put("duration",clippedDuration(s)))
        }
        val total = sessions.sumOf { clippedDuration(it) }
        val active = db.sessions().active() ?: sessions.firstOrNull { it.packageName != packageName && it.packageName != "com.discord" }
        return JSONObject().put("state",if (hasUsageAccess()) "active" else "inactive")
            .put("totalDuration",total).put("appCount",totals.size).put("sessionCount",sessions.size)
            .put("current",active?.let { val presence = PresenceBuilder.build(it); JSONObject().put("name",presence.title).put("category",it.category).put("state",if (it.endedAt == null) presence.state else "Recently active · Last used app").put("startedAt",it.startedAt).put("iconPackage",it.packageName) } ?: JSONObject.NULL)
            .put("apps",apps).put("sessions",history).put("platform",UserPreferences(this).platform.first()).put("updatedAt",now)
    }

    inner class ActifyBridge(private val ctx: Context) {
        @JavascriptInterface fun hasUsageAccess() = this@MainActivity.hasUsageAccess()
        @JavascriptInterface fun requestUsageAccess() {
            runOnUiThread { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
        @JavascriptInterface fun refresh() { runOnUiThread { refreshDashboard() } }
        @JavascriptInterface fun getMotionEnabled(): Boolean = runBlocking(Dispatchers.IO) { UserPreferences(ctx).motion.first() }
        @JavascriptInterface fun setMotionEnabled(enabled: Boolean) { scope.launch(Dispatchers.IO) { UserPreferences(ctx).setMotionEnabled(enabled) } }
        @JavascriptInterface fun getPlatform(): String = runBlocking(Dispatchers.IO) { UserPreferences(ctx).platform.first() }
        @JavascriptInterface fun setPlatform(platform: String) {
            val allowed = setOf("PlayStation", "Xbox", "Nintendo", "PC", "Android", "iOS", "Steam Deck", "Medal")
            if (platform !in allowed) return
            scope.launch(Dispatchers.IO) { UserPreferences(ctx).setPlatform(platform); publishDiscordStatus(); refreshDashboard() }
        }
        @JavascriptInterface fun deleteActivityData() { scope.launch(Dispatchers.IO) { ActifyDatabase.get(ctx).sessions().clear(); withContext(Dispatchers.Main) { refreshDashboard(); web.evaluateJavascript("window.ActifyDataDeleted && window.ActifyDataDeleted()",null) } } }
        @JavascriptInterface fun connectDiscord() {
            runOnUiThread {
                try { startActivity(Intent(Intent.ACTION_VIEW, discordOAuth.authorizationUri())) }
                catch (e: Exception) { web.evaluateJavascript("window.ActifyDiscordResult && window.ActifyDiscordResult(false, ${JSONObject.quote(e.message ?: "Could not open Discord authorization")})", null) }
            }
        }
        @JavascriptInterface fun disconnectDiscord() {
            scope.launch(Dispatchers.IO) {
                val result = discordOAuth.disconnect()
                val status = discordOAuth.status().toString()
                withContext(Dispatchers.Main) {
                    web.evaluateJavascript("window.ActifyDiscordResult && window.ActifyDiscordResult(${result.ok}, ${JSONObject.quote(result.message)})", null)
                    web.evaluateJavascript("window.ActifyDiscordStatus && window.ActifyDiscordStatus(${JSONObject.quote(status)})", null)
                }
            }
        }
        @JavascriptInterface fun getDiscordStatus(): String = discordOAuth.status().toString()
        @JavascriptInterface fun exportData(json: String) {
            scope.launch(Dispatchers.IO) {
                try {
                    val name = "actify-backup-${System.currentTimeMillis()}.json"
                    if (Build.VERSION.SDK_INT >= 29) {
                        val values = ContentValues().apply { put(MediaStore.Downloads.DISPLAY_NAME,name); put(MediaStore.Downloads.MIME_TYPE,"application/json"); put(MediaStore.Downloads.RELATIVE_PATH,"Download/Actify") }
                        val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values)
                        if (uri != null) contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    } else {
                        val dir = getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: filesDir
                        FileOutputStream(File(dir,name)).use { it.write(json.toByteArray()) }
                    }
                    withContext(Dispatchers.Main) { web.evaluateJavascript("window.ActifyExportDone && window.ActifyExportDone(true)",null) }
                } catch (_: Exception) { withContext(Dispatchers.Main) { web.evaluateJavascript("window.ActifyExportDone && window.ActifyExportDone(false)",null) } }
            }
        }
    }
}
