package com.mooddial.spotify.data

import android.content.Context
import com.mooddial.spotify.config.SpotifyConfig
import org.json.JSONObject

class PrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("mooddial_prefs", Context.MODE_PRIVATE)

    var clientId: String
        get() {
            val saved = prefs.getString("client_id", null)
            if (!saved.isNullOrBlank()) return saved
            return if (SpotifyConfig.DEFAULT_CLIENT_ID != "PASTE_YOUR_SPOTIFY_CLIENT_ID_HERE") {
                SpotifyConfig.DEFAULT_CLIENT_ID
            } else {
                ""
            }
        }
        set(value) = prefs.edit().putString("client_id", value.trim()).apply()

    var accessToken: String?
        get() = prefs.getString("access_token", null)
        set(value) = prefs.edit().putString("access_token", value).apply()

    var refreshToken: String?
        get() = prefs.getString("refresh_token", null)
        set(value) = prefs.edit().putString("refresh_token", value).apply()

    var expiresAtMillis: Long
        get() = prefs.getLong("expires_at", 0L)
        set(value) = prefs.edit().putLong("expires_at", value).apply()

    var pkceVerifier: String?
        get() = prefs.getString("pkce_verifier", null)
        set(value) = prefs.edit().putString("pkce_verifier", value).apply()

    var oauthState: String?
        get() = prefs.getString("oauth_state", null)
        set(value) = prefs.edit().putString("oauth_state", value).apply()

    var cooldownDays: Int
        get() = prefs.getInt("cooldown_days", 21)
        set(value) = prefs.edit().putInt("cooldown_days", value.coerceIn(1, 90)).apply()

    var tracksPerPlaylist: Int
        get() = prefs.getInt("tracks_per_playlist", 25)
        set(value) = prefs.edit().putInt("tracks_per_playlist", value.coerceIn(10, 50)).apply()

    fun isLoggedIn(): Boolean = !accessToken.isNullOrBlank() && !refreshToken.isNullOrBlank()

    fun clearTokens() {
        prefs.edit()
            .remove("access_token")
            .remove("refresh_token")
            .remove("expires_at")
            .apply()
    }

    fun loadActiveHistory(): MutableMap<String, Long> {
        val raw = prefs.getString("played_history_json", "{}") ?: "{}"
        val cutoff = System.currentTimeMillis() - (cooldownDays * 86_400_000L)
        val result = mutableMapOf<String, Long>()
        runCatching {
            val json = JSONObject(raw)
            val keys = json.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val ts = json.optLong(id, 0L)
                if (ts >= cutoff) {
                    result[id] = ts
                }
            }
        }
        return result
    }

    fun saveHistory(history: Map<String, Long>) {
        val json = JSONObject()
        history.forEach { (id, ts) -> json.put(id, ts) }
        prefs.edit().putString("played_history_json", json.toString()).apply()
    }
}
