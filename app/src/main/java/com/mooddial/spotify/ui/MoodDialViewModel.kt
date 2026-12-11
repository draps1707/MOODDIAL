package com.mooddial.spotify.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mooddial.spotify.data.PrefsStore
import com.mooddial.spotify.data.SpotifyApiClient
import com.mooddial.spotify.data.SpotifyAuthManager
import com.mooddial.spotify.model.MoodBucket
import com.mooddial.spotify.model.TrackItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.Calendar

data class MoodDialUiState(
    val clientId: String = "",
    val isConnected: Boolean = false,
    val recommendedMood: MoodBucket = MoodBucket.BHAJANS,
    val activeMood: MoodBucket? = null,
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastTracks: List<TrackItem> = emptyList(),
    val lastPlaylistId: String? = null,
    val cooldownDays: Int = 21,
    val tracksPerPlaylist: Int = 25
)

class MoodDialViewModel(application: Application) : AndroidViewModel(application) {
    private val httpClient = OkHttpClient()
    private val prefs = PrefsStore(application)
    private val auth = SpotifyAuthManager(prefs, httpClient)
    private val api = SpotifyApiClient(prefs, auth, httpClient)

    private val _uiState = MutableStateFlow(
        MoodDialUiState(
            clientId = prefs.clientId,
            isConnected = prefs.isLoggedIn(),
            recommendedMood = currentRecommendedMood(),
            cooldownDays = prefs.cooldownDays,
            tracksPerPlaylist = prefs.tracksPerPlaylist
        )
    )
    val uiState: StateFlow<MoodDialUiState> = _uiState

    fun connectSpotify(context: Context, enteredClientId: String) {
        val cleaned = enteredClientId.trim()
        if (cleaned.length < 16) {
            _uiState.update { it.copy(errorMessage = "Please paste a valid Spotify Client ID.") }
            return
        }
        _uiState.update { it.copy(clientId = cleaned, errorMessage = null) }
        auth.launchLogin(context, cleaned)
    }

    fun handleOAuthCallback(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = "Connecting to Spotify...") }
            val result = auth.handleCallbackUri(uri)
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isConnected = true,
                        isLoading = false,
                        statusMessage = "Connected! Tap any mood to play fresh tracks."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.message ?: "Login failed."
                    )
                }
            }
        }
    }

    fun refreshAndOpenMood(context: Context, bucket: MoodBucket, openSpotifyAfter: Boolean = true) {
        if (!prefs.isLoggedIn()) {
            _uiState.update { it.copy(errorMessage = "Connect your Spotify account first.") }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    activeMood = bucket,
                    errorMessage = null,
                    statusMessage = "Curating fresh ${bucket.label}..."
                )
            }
            runCatching { api.refreshMoodPlaylist(bucket) }
                .onSuccess { res ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastTracks = res.tracks,
                            lastPlaylistId = res.playlistId,
                            statusMessage = "Updated ${bucket.playlistName} with ${res.tracks.size} fresh tracks."
                        )
                    }
                    if (openSpotifyAfter) {
                        openSpotifyPlaylist(context, res.playlistId)
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Could not refresh playlist."
                        )
                    }
                }
        }
    }

    fun refreshAllSix() {
        if (!prefs.isLoggedIn()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            var refreshed = 0
            for (bucket in MoodBucket.entries) {
                _uiState.update { it.copy(statusMessage = "Refreshing ${bucket.label} (${refreshed + 1}/6)...") }
                val ok = runCatching { api.refreshMoodPlaylist(bucket) }
                if (ok.isSuccess) refreshed++
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = "Refreshed $refreshed of 6 playlists. Ready for Samsung Routines!"
                )
            }
        }
    }

    fun updateSettings(cooldownDays: Int, tracksPerPlaylist: Int) {
        prefs.cooldownDays = cooldownDays
        prefs.tracksPerPlaylist = tracksPerPlaylist
        _uiState.update {
            it.copy(
                cooldownDays = prefs.cooldownDays,
                tracksPerPlaylist = prefs.tracksPerPlaylist,
                statusMessage = "Saved: ${prefs.tracksPerPlaylist} tracks, ${prefs.cooldownDays}-day no-repeat window."
            )
        }
    }

    fun disconnect() {
        prefs.clearTokens()
        _uiState.update {
            it.copy(
                isConnected = false,
                lastTracks = emptyList(),
                lastPlaylistId = null,
                statusMessage = "Disconnected from Spotify."
            )
        }
    }

    fun openSpotifyPlaylist(context: Context, playlistId: String) {
        val spotifyIntent = Intent(Intent.ACTION_VIEW, Uri.parse("spotify:playlist:$playlistId")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(spotifyIntent) }.onFailure {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://open.spotify.com/playlist/$playlistId")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
        }
    }

    private fun currentRecommendedMood(): MoodBucket {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return MoodBucket.recommendedForHour(hour)
    }
}
