package com.mooddial.spotify.data

import com.mooddial.spotify.config.SpotifyConfig
import com.mooddial.spotify.model.MoodBucket
import com.mooddial.spotify.model.TrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class RefreshResult(
    val bucket: MoodBucket,
    val playlistId: String,
    val tracks: List<TrackItem>
)

class SpotifyApiClient(
    private val prefs: PrefsStore,
    private val auth: SpotifyAuthManager,
    private val http: OkHttpClient
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun refreshMoodPlaylist(bucket: MoodBucket): RefreshResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val history = prefs.loadActiveHistory()

        // Pull Spotify's live recently-played tracks and merge into local cooldown
        fetchRecentlyPlayedIds().forEach { history[it] = now }
        val blockedIds = history.keys.toMutableSet()

        val tracks = pickFreshTracks(bucket, blockedIds, prefs.tracksPerPlaylist)
        if (tracks.isEmpty()) {
            throw IllegalStateException("No fresh tracks found for ${bucket.label}. Try lowering cooldown days.")
        }

        val playlists = fetchUserPlaylistsByName()
        val key = bucket.playlistName.lowercase()
        val playlistId = playlists[key] ?: createPlaylist(
            name = bucket.playlistName,
            description = bucket.playlistDescription
        )

        replacePlaylistItems(playlistId, tracks.map { it.uri })

        tracks.forEach { history[it.id] = now }
        prefs.saveHistory(history)

        RefreshResult(bucket = bucket, playlistId = playlistId, tracks = tracks)
    }

    private suspend fun fetchRecentlyPlayedIds(): Set<String> {
        val url = "${SpotifyConfig.API_BASE}/me/player/recently-played?limit=50"
        val json = executeJson("GET", url) ?: return emptySet()
        val items = json.optJSONArray("items") ?: return emptySet()
        val ids = mutableSetOf<String>()
        for (i in 0 until items.length()) {
            val id = items.optJSONObject(i)?.optJSONObject("track")?.optString("id")
            if (!id.isNullOrBlank()) ids.add(id)
        }
        return ids
    }

    private suspend fun fetchUserPlaylistsByName(): Map<String, String> {
        val map = mutableMapOf<String, String>()
        var nextUrl: String? = "${SpotifyConfig.API_BASE}/me/playlists?limit=50"
        while (!nextUrl.isNullOrBlank()) {
            val json = executeJson("GET", nextUrl) ?: break
            val items = json.optJSONArray("items")
            if (items != null) {
                for (i in 0 until items.length()) {
                    val pl = items.optJSONObject(i) ?: continue
                    val name = pl.optString("name").trim().lowercase()
                    val id = pl.optString("id")
                    if (name.isNotBlank() && id.isNotBlank()) {
                        map[name] = id
                    }
                }
            }
            nextUrl = if (json.isNull("next")) null else json.optString("next", "")
        }
        return map
    }

    private suspend fun createPlaylist(name: String, description: String): String {
        val payload = JSONObject()
            .put("name", name)
            .put("description", description)
            .put("public", false)
        // 2026 endpoint: POST /v1/me/playlists
        val json = executeJson("POST", "${SpotifyConfig.API_BASE}/me/playlists", payload)
            ?: throw IllegalStateException("Could not create playlist $name")
        return json.getString("id")
    }

    private suspend fun replacePlaylistItems(playlistId: String, uris: List<String>) {
        val payload = JSONObject().put("uris", JSONArray(uris.take(100)))
        val token = auth.getValidAccessToken()
        val req = Request.Builder()
            .url("${SpotifyConfig.API_BASE}/playlists/$playlistId/items")
            .header("Authorization", "Bearer $token")
            .put(payload.toString().toRequestBody(jsonMedia))
            .build()

        http.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) return
            if (resp.code == 404) {
                // Fallback for legacy dev-mode apps still using /tracks
                val fallback = Request.Builder()
                    .url("${SpotifyConfig.API_BASE}/playlists/$playlistId/tracks")
                    .header("Authorization", "Bearer $token")
                    .put(payload.toString().toRequestBody(jsonMedia))
                    .build()
                http.newCall(fallback).execute().use { fbResp ->
                    if (!fbResp.isSuccessful) {
                        throw IllegalStateException("Failed to update playlist (${fbResp.code})")
                    }
                }
                return
            }
            throw IllegalStateException("Failed to update playlist (${resp.code})")
        }
    }

    private suspend fun pickFreshTracks(
        bucket: MoodBucket,
        blockedIds: Set<String>,
        targetCount: Int
    ): List<TrackItem> {
        val queries = bucket.queries.shuffled()
        val offsets = listOf(0, 10, 20, 30, 40, 50, 60)

        val candidates = mutableListOf<TrackItem>()
        val seenIds = mutableSetOf<String>()
        val seenSigs = mutableSetOf<Pair<String, String>>()
        val artistCounts = mutableMapOf<String, Int>()

        for (query in queries) {
            if (candidates.size >= targetCount * 2) break
            val offset = offsets.random()
            var items = searchTracks(query, offset)
            if (items.isEmpty() && offset > 0) {
                items = searchTracks(query, 0)
            }

            for (track in items.shuffled()) {
                if (track.id in blockedIds || track.id in seenIds) continue
                val sig = normalizeSignature(track.name, track.artist)
                if (sig in seenSigs) continue
                val count = artistCounts[sig.second] ?: 0
                if (sig.second.isNotBlank() && count >= SpotifyConfig.MAX_TRACKS_PER_ARTIST) continue

                seenIds.add(track.id)
                seenSigs.add(sig)
                if (sig.second.isNotBlank()) artistCounts[sig.second] = count + 1
                candidates.add(track)
            }
        }
        return candidates.shuffled().take(targetCount)
    }

    private suspend fun searchTracks(query: String, offset: Int): List<TrackItem> {
        val url = "${SpotifyConfig.API_BASE}/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("type", "track")
            .addQueryParameter("market", "IN")
            .addQueryParameter("limit", SpotifyConfig.SEARCH_LIMIT.toString())
            .addQueryParameter("offset", offset.toString())
            .build()
            .toString()

        val json = executeJson("GET", url) ?: return emptyList()
        val items = json.optJSONObject("tracks")?.optJSONArray("items") ?: return emptyList()
        val result = mutableListOf<TrackItem>()
        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            if (obj.optBoolean("is_local", false)) continue
            val id = obj.optString("id")
            val uri = obj.optString("uri")
            val name = obj.optString("name")
            val artists = obj.optJSONArray("artists")
            val artistName = if (artists != null && artists.length() > 0) {
                artists.optJSONObject(0)?.optString("name").orEmpty()
            } else ""
            if (id.isNotBlank() && uri.isNotBlank() && name.isNotBlank()) {
                result.add(TrackItem(id = id, uri = uri, name = name, artist = artistName))
            }
        }
        return result
    }

    private suspend fun executeJson(
        method: String,
        url: String,
        body: JSONObject? = null
    ): JSONObject? {
        val token = auth.getValidAccessToken()
        val builder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")

        when (method) {
            "POST" -> builder.post((body?.toString() ?: "{}").toRequestBody(jsonMedia))
            "PUT" -> builder.put((body?.toString() ?: "{}").toRequestBody(jsonMedia))
            else -> builder.get()
        }

        http.newCall(builder.build()).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) return null
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        }
    }

    private fun normalizeSignature(title: String, artist: String): Pair<String, String> {
        val cleanTitle = title.lowercase()
            .replace(Regex("\\(.*?\\)|\\[.*?\\]|-.*"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
        return cleanTitle to artist.lowercase().trim()
    }
}
