package com.mooddial.spotify.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mooddial.spotify.config.SpotifyConfig
import com.mooddial.spotify.model.MoodBucket

private val BgDark = Color(0xFF090B10)
private val CardDark = Color(0xFF131823)
private val SpotifyGreen = Color(0xFF1DB954)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodDialApp(viewModel: MoodDialViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showSettings by remember { mutableStateOf(false) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = BgDark,
            surface = CardDark,
            primary = SpotifyGreen
        )
    ) {
        Scaffold(
            containerColor = BgDark,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("MoodDial", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text(
                                "Zero-repeat Spotify curator",
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark),
                    actions = {
                        if (state.isConnected) {
                            IconButton(onClick = { showSettings = true }) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Settings")
                            }
                        }
                    }
                )
            }
        ) { padding ->
            if (!state.isConnected) {
                ConnectScreen(
                    modifier = Modifier.padding(padding),
                    initialClientId = state.clientId,
                    isLoading = state.isLoading,
                    errorMessage = state.errorMessage,
                    onConnect = { key -> viewModel.connectSpotify(context, key) }
                )
            } else {
                DashboardScreen(
                    modifier = Modifier.padding(padding),
                    state = state,
                    onMoodClick = { mood -> viewModel.refreshAndOpenMood(context, mood) },
                    onRefreshAll = { viewModel.refreshAllSix() },
                    onOpenLastPlaylist = { id -> viewModel.openSpotifyPlaylist(context, id) }
                )
            }
        }

        if (showSettings) {
            SettingsDialog(
                cooldownDays = state.cooldownDays,
                tracksPerPlaylist = state.tracksPerPlaylist,
                onDismiss = { showSettings = false },
                onSave = { cooldown, tracks ->
                    viewModel.updateSettings(cooldown, tracks)
                    showSettings = false
                },
                onDisconnect = {
                    viewModel.disconnect()
                    showSettings = false
                }
            )
        }
    }
}

@Composable
private fun ConnectScreen(
    modifier: Modifier,
    initialClientId: String,
    isLoading: Boolean,
    errorMessage: String?,
    onConnect: (String) -> Unit
) {
    val context = LocalContext.current
    var clientId by remember { mutableStateOf(initialClientId) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            "Paste Your Spotify Client ID",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            "In your Spotify Developer Dashboard app settings, add this exact Redirect URI first:",
            color = Color(0xFFCBD5E1),
            fontSize = 14.sp
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CardDark)
                .border(1.dp, Color(0xFF283244), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                SpotifyConfig.REDIRECT_URI,
                color = SpotifyGreen,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            TextButton(onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Redirect URI", SpotifyConfig.REDIRECT_URI))
                Toast.makeText(context, "Copied Redirect URI", Toast.LENGTH_SHORT).show()
            }) {
                Text("Copy", color = Color.White)
            }
        }

        OutlinedTextField(
            value = clientId,
            onValueChange = { clientId = it },
            label = { Text("Spotify Client ID") },
            placeholder = { Text("e.g. 4f8a9c...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (!errorMessage.isNullOrBlank()) {
            Text(errorMessage, color = Color(0xFFFF6E6E), fontSize = 13.sp)
        }

        Button(
            onClick = { onConnect(clientId) },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.Black)
            } else {
                Text("Connect Spotify & Start", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    modifier: Modifier,
    state: MoodDialUiState,
    onMoodClick: (MoodBucket) -> Unit,
    onRefreshAll: () -> Unit,
    onOpenLastPlaylist: (String) -> Unit
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Smart Time-of-Day Hero Card
        item {
            val rec = state.recommendedMood
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(rec.accentColor.copy(alpha = 0.25f), CardDark)
                        )
                    )
                    .border(1.dp, rec.accentColor.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                    .clickable(enabled = !state.isLoading) { onMoodClick(rec) }
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "RECOMMENDED RIGHT NOW",
                        color = rec.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        rec.label,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(rec.subtitle, color = Color(0xFFCBD5E1), fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SpotifyGreen)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                "Refresh & Play in Spotify",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Status / Error Banner
        if (state.isLoading || !state.statusMessage.isNullOrBlank() || !state.errorMessage.isNullOrBlank()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardDark)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SpotifyGreen, strokeWidth = 2.dp)
                    }
                    Text(
                        text = state.errorMessage ?: state.statusMessage.orEmpty(),
                        color = if (state.errorMessage != null) Color(0xFFFF6E6E) else Color(0xFFE2E8F0),
                        fontSize = 13.sp
                    )
                }
            }
        }

        // 2x3 Mood Grid
        item {
            Text("Pick Any Mood", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
        }
        val rows = MoodBucket.entries.chunked(2)
        items(rows) { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { mood ->
                    MoodTile(
                        mood = mood,
                        enabled = !state.isLoading,
                        modifier = Modifier.weight(1f),
                        onClick = { onMoodClick(mood) }
                    )
                }
            }
        }

        // Batch Refresh for Samsung Modes & Routines
        item {
            OutlinedButton(
                onClick = onRefreshAll,
                enabled = !state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Refresh All 6 Playlists for Samsung Routines")
            }
        }

        // Recently Curated Tracks Preview
        if (state.lastTracks.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Just Curated (${state.lastTracks.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                    state.lastPlaylistId?.let { plId ->
                        TextButton(onClick = { onOpenLastPlaylist(plId) }) {
                            Text("Open in Spotify", color = SpotifyGreen)
                        }
                    }
                }
            }
            items(state.lastTracks.take(10)) { track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardDark)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            track.name,
                            color = Color.White,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            track.artist,
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodTile(
    mood: MoodBucket,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(CardDark)
            .border(1.dp, mood.accentColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(mood.accentColor)
        )
        Spacer(Modifier.height(2.dp))
        Text(mood.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            mood.subtitle,
            color = Color(0xFF94A3B8),
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsDialog(
    cooldownDays: Int,
    tracksPerPlaylist: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit,
    onDisconnect: () -> Unit
) {
    var days by remember { mutableStateOf(cooldownDays.toFloat()) }
    var count by remember { mutableStateOf(tracksPerPlaylist.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Freshness Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("No-repeat cooldown: ${days.toInt()} days")
                Slider(value = days, onValueChange = { days = it }, valueRange = 7f..60f)
                Text("Tracks per playlist: ${count.toInt()}")
                Slider(value = count, onValueChange = { count = it }, valueRange = 10f..50f)
                TextButton(onClick = onDisconnect) {
                    Text("Disconnect Spotify Account", color = Color(0xFFFF6E6E))
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(days.toInt(), count.toInt()) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
