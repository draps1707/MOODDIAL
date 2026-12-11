package com.mooddial.spotify.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import com.mooddial.spotify.config.SpotifyConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

class SpotifyAuthManager(
    private val prefs: PrefsStore,
    private val httpClient: OkHttpClient
) {
    fun launchLogin(context: Context, clientId: String) {
        prefs.clientId = clientId.trim()
        val verifier = randomBase64Url(64)
        val challenge = sha256Base64Url(verifier)
        val state = randomBase64Url(16)

        prefs.pkceVerifier = verifier
        prefs.oauthState = state

        val authUri = Uri.parse(SpotifyConfig.AUTH_URL).buildUpon()
            .appendQueryParameter("client_id", prefs.clientId)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", SpotifyConfig.REDIRECT_URI)
            .appendQueryParameter("scope", SpotifyConfig.SCOPES)
            .appendQueryParameter("state", state)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .build()

        CustomTabsIntent.Builder().build().launchUrl(context, authUri)
    }

    suspend fun handleCallbackUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("Spotify login error: $error"))
        }
        val state = uri.getQueryParameter("state")
        if (state.isNullOrBlank() || state != prefs.oauthState) {
            return@withContext Result.failure(IllegalStateException("OAuth state mismatch."))
        }
        val code = uri.getQueryParameter("code")
            ?: return@withContext Result.failure(IllegalStateException("Missing authorization code."))
        val verifier = prefs.pkceVerifier
            ?: return@withContext Result.failure(IllegalStateException("Missing PKCE verifier."))

        val form = FormBody.Builder()
            .add("client_id", prefs.clientId)
            .add("grant_type", "authorization_code")
            .add("code", code)
            .add("redirect_uri", SpotifyConfig.REDIRECT_URI)
            .add("code_verifier", verifier)
            .build()

        val req = Request.Builder().url(SpotifyConfig.TOKEN_URL).post(form).build()
        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return@withContext Result.failure(
                    IllegalStateException("Token exchange failed (${resp.code}): $body")
                )
            }
            saveTokenResponse(JSONObject(body))
            Result.success(Unit)
        }
    }

    suspend fun getValidAccessToken(): String = withContext(Dispatchers.IO) {
        val current = prefs.accessToken
        if (!current.isNullOrBlank() && System.currentTimeMillis() < prefs.expiresAtMillis) {
            return@withContext current
        }
        val refresh = prefs.refreshToken
            ?: throw IllegalStateException("Session expired. Please reconnect Spotify.")

        val form = FormBody.Builder()
            .add("client_id", prefs.clientId)
            .add("grant_type", "refresh_token")
            .add("refresh_token", refresh)
            .build()

        val req = Request.Builder().url(SpotifyConfig.TOKEN_URL).post(form).build()
        httpClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                prefs.clearTokens()
                throw IllegalStateException("Token refresh failed (${resp.code}). Please reconnect.")
            }
            val json = JSONObject(body)
            saveTokenResponse(json, fallbackRefresh = refresh)
            prefs.accessToken ?: throw IllegalStateException("No access token received.")
        }
    }

    private fun saveTokenResponse(json: JSONObject, fallbackRefresh: String? = null) {
        prefs.accessToken = json.getString("access_token")
        val newRefresh = json.optString("refresh_token", "")
        prefs.refreshToken = if (newRefresh.isNotBlank()) newRefresh else fallbackRefresh
        val expiresIn = json.optLong("expires_in", 3600L)
        prefs.expiresAtMillis = System.currentTimeMillis() + (expiresIn - 60L) * 1000L
    }

    private fun randomBase64Url(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun sha256Base64Url(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
}
