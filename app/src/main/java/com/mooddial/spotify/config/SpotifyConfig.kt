package com.mooddial.spotify.config

object SpotifyConfig {
    /**
     * Optional: paste your Spotify Client ID here, OR leave as-is and paste it
     * directly inside the app on first launch.
     */
    const val DEFAULT_CLIENT_ID = "PASTE_YOUR_SPOTIFY_CLIENT_ID_HERE"

    /**
     * Add this exact Redirect URI in your Spotify Developer Dashboard app settings.
     */
    const val REDIRECT_URI = "mooddial://callback"

    const val AUTH_URL = "https://accounts.spotify.com/authorize"
    const val TOKEN_URL = "https://accounts.spotify.com/api/token"
    const val API_BASE = "https://api.spotify.com/v1"

    val SCOPES = listOf(
        "user-read-recently-played",
        "playlist-read-private",
        "playlist-modify-private",
        "playlist-modify-public"
    ).joinToString(" ")

    const val SEARCH_LIMIT = 10 // Spotify Feb 2026 dev-mode search limit cap
    const val MAX_TRACKS_PER_ARTIST = 2
}
