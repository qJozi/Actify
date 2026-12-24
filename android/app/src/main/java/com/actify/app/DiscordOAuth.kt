package com.actify.app

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Discord OAuth2 Authorization Code + PKCE client. No client secret is stored in the APK. */
class DiscordOAuth(private val context: Context, private val clientId: String, private val redirectUri: String) {
    companion object { const val REDIRECT_URI = "actify://discord-callback" }
    private val prefs: SharedPreferences = context.getSharedPreferences("actify_discord_oauth", Context.MODE_PRIVATE)
    private val vault = TokenVault(context)

    data class Result(val ok: Boolean, val message: String)

    fun authorizationUri(): Uri {
        require(clientId.isNotBlank() && !clientId.startsWith("YOUR_")) { "Add your Discord Application ID in android/local.properties first." }
        val verifier = randomUrlSafe(64)
        val state = randomUrlSafe(32)
        val challenge = Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        prefs.edit().putString("pkce_verifier", verifier).putString("oauth_state", state).apply()
        return Uri.parse("https://discord.com/oauth2/authorize").buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("scope", "identify")
            .appendQueryParameter("state", state)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .build()
    }

    fun completeCallback(uri: Uri): Result {
        val returnedIssuer = uri.getQueryParameter("iss")
        if (returnedIssuer != null && returnedIssuer != "https://discord.com") return Result(false, "Discord issuer validation failed.")
        val expectedState = prefs.getString("oauth_state", null)
        val returnedState = uri.getQueryParameter("state")
        if (expectedState.isNullOrBlank() || returnedState != expectedState) {
            clearPending(); return Result(false, "OAuth state did not match. Please try connecting again.")
        }
        val error = uri.getQueryParameter("error")
        if (error != null) { clearPending(); return Result(false, "Discord authorization was not completed: $error") }
        val code = uri.getQueryParameter("code")
        val verifier = prefs.getString("pkce_verifier", null)
        if (code.isNullOrBlank() || verifier.isNullOrBlank()) { clearPending(); return Result(false, "Discord did not return a valid authorization code.") }
        return try {
            val token = exchangeCode(code, verifier)
            val me = discordGet("/users/@me", token.getString("access_token"))
            val expiresAt = System.currentTimeMillis() + token.optLong("expires_in", 0L) * 1000L
            val saved = JSONObject().put("access_token", token.getString("access_token"))
                .put("refresh_token", token.optString("refresh_token", ""))
                .put("expires_at", expiresAt).put("user", me)
            vault.write(saved.toString())
            clearPending()
            val display = me.optString("global_name").takeIf { it.isNotBlank() } ?: me.optString("username", "Discord user")
            Result(true, "Connected as $display")
        } catch (e: Exception) {
            clearPending(); Result(false, "Discord connection failed: ${e.message ?: "network error"}")
        }
    }

    fun status(): JSONObject {
        val saved = try { vault.read()?.let { JSONObject(it) } } catch (_: Exception) { null }
        val user = saved?.optJSONObject("user")
        return JSONObject().put("connected", user != null)
            .put("username", user?.optString("global_name")?.takeIf { it.isNotBlank() } ?: user?.optString("username", "") ?: "")
            .put("userId", user?.optString("id") ?: "")
            .put("avatar", user?.optString("avatar") ?: "")
    }

    /** Returns a usable user token, refreshing it shortly before expiry when possible. */
    fun validAccessToken(): String? {
        val saved = try { vault.read()?.let { JSONObject(it) } } catch (_: Exception) { null } ?: return null
        val expiresAt = saved.optLong("expires_at", 0L)
        if (expiresAt > System.currentTimeMillis() + 60_000L) return saved.optString("access_token").takeIf { it.isNotBlank() }
        val refreshToken = saved.optString("refresh_token")
        if (refreshToken.isBlank()) return null
        return try {
            val refreshed = postForm("https://discord.com/api/v10/oauth2/token", mapOf(
                "client_id" to clientId, "grant_type" to "refresh_token", "refresh_token" to refreshToken
            ))
            saved.put("access_token", refreshed.getString("access_token"))
                .put("refresh_token", refreshed.optString("refresh_token", refreshToken))
                .put("expires_at", System.currentTimeMillis() + refreshed.optLong("expires_in", 0L) * 1000L)
            vault.write(saved.toString())
            saved.optString("access_token").takeIf { it.isNotBlank() }
        } catch (_: Exception) { null }
    }

    fun disconnect(): Result {
        val saved = try { vault.read()?.let { JSONObject(it) } } catch (_: Exception) { null }
        val token = saved?.optString("access_token", "") ?: ""
        try { if (token.isNotBlank()) revoke(token) } catch (_: Exception) { /* Local disconnect still succeeds. */ }
        vault.clear(); clearPending()
        return Result(true, "Discord disconnected from Actify.")
    }

    private fun exchangeCode(code: String, verifier: String): JSONObject = postForm("https://discord.com/api/v10/oauth2/token", mapOf(
        "client_id" to clientId, "grant_type" to "authorization_code", "code" to code,
        "redirect_uri" to redirectUri, "code_verifier" to verifier
    ))

    private fun revoke(token: String) {
        postForm("https://discord.com/api/v10/oauth2/token/revoke", mapOf("client_id" to clientId, "token" to token, "token_type_hint" to "access_token"))
    }

    private fun discordGet(path: String, accessToken: String): JSONObject {
        val connection = (URL("https://discord.com/api/v10$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"; connectTimeout = 15000; readTimeout = 15000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("User-Agent", "Actify-Android/1.0.1")
        }
        val code = connection.responseCode
        val body = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (code !in 200..299) throw IllegalStateException("Discord profile request returned HTTP $code")
        return JSONObject(body)
    }

    private fun postForm(url: String, fields: Map<String, String>): JSONObject {
        val body = fields.entries.joinToString("&") { enc(it.key) + "=" + enc(it.value) }
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 15000; readTimeout = 15000
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("Accept", "application/json")
        }
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val response = (if (code in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (code !in 200..299) throw IllegalStateException("Discord token endpoint returned HTTP $code: ${try { JSONObject(response).optString("error_description", JSONObject(response).optString("error")) } catch (_: Exception) { "request rejected" }}")
        return JSONObject(response)
    }

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")
    private fun clearPending() { prefs.edit().remove("pkce_verifier").remove("oauth_state").apply() }
    private fun randomUrlSafe(length: Int): String {
        val bytes = ByteArray(length); SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING).take(length)
    }

    /** Small Android Keystore AES/GCM vault for OAuth tokens and profile snapshot. */
    private class TokenVault(context: Context) {
        private val prefs = context.getSharedPreferences("actify_discord_secure", Context.MODE_PRIVATE)
        private val alias = "actify_discord_oauth_v1"
        private fun key(): SecretKey {
            val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            (store.getKey(alias, null) as? SecretKey)?.let { return it }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            generator.init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
            return generator.generateKey()
        }
        fun write(value: String) {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE, key())
            val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            val packed = cipher.iv + encrypted
            prefs.edit().putString("vault", Base64.encodeToString(packed, Base64.NO_WRAP)).apply()
        }
        fun read(): String? {
            val encoded = prefs.getString("vault", null) ?: return null
            val packed = Base64.decode(encoded, Base64.NO_WRAP)
            if (packed.size <= 12) return null
            val iv = packed.copyOfRange(0, 12); val ciphertext = packed.copyOfRange(12, packed.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }
        fun clear() {
            prefs.edit().clear().apply()
            try { KeyStore.getInstance("AndroidKeyStore").apply { load(null); deleteEntry(alias) } } catch (_: Exception) { }
        }
    }
}
