package com.mooddial.spotify.model

import androidx.compose.ui.graphics.Color

enum class MoodBucket(
    val key: String,
    val label: String,
    val subtitle: String,
    val playlistName: String,
    val playlistDescription: String,
    val accentColor: Color,
    val queries: List<String>
) {
    BHAJANS(
        key = "bhajans",
        label = "Bhajans & Stutis",
        subtitle = "Morning devotion & Sanskrit stotras",
        playlistName = "Fresh Bhajans & Stutis",
        playlistDescription = "Auto-refreshed morning Bhajans, Stutis, and Stotras by MoodDial.",
        accentColor = Color(0xFFFFB74D),
        queries = listOf(
            "Sanskrit stotram",
            "Shiva stuti bhajan",
            "Vishnu sahasranamam stuti",
            "Devi stotram devotional",
            "Krishna bhajan soulful",
            "Ram bhajan classical",
            "Hanuman stuti devotional",
            "Jagannath bhajan odia",
            "morning aarti bhajan",
            "Hindustani classical bhajan"
        )
    ),
    CLASSICAL(
        key = "classical",
        label = "Western Classical",
        subtitle = "Piano, strings & deep focus",
        playlistName = "Fresh Western Classical",
        playlistDescription = "Auto-refreshed Western Classical masterpieces by MoodDial.",
        accentColor = Color(0xFF64B5F6),
        queries = listOf(
            "Beethoven piano sonata",
            "Mozart concerto allegro",
            "Bach cello suite",
            "Chopin nocturne piano",
            "Vivaldi violin concerto",
            "Debussy clair piano",
            "Tchaikovsky symphony",
            "Rachmaninoff piano concerto",
            "Schubert string quartet",
            "Brahms symphony orchestral"
        )
    ),
    ENERGETIC(
        key = "energetic",
        label = "Energetic Hits",
        subtitle = "Workout, drive & adrenaline",
        playlistName = "Fresh Energetic Hits",
        playlistDescription = "Auto-refreshed high-energy English and Hindi tracks by MoodDial.",
        accentColor = Color(0xFFFF6E6E),
        queries = listOf(
            "energetic workout hits",
            "high energy edm pop",
            "upbeat running songs",
            "Bollywood party dance energetic",
            "Punjabi upbeat workout",
            "energetic rock anthem",
            "synthpop dance upbeat",
            "Hindi gym motivation song",
            "power pop energetic"
        )
    ),
    ODIA(
        key = "odia",
        label = "Odia Mix",
        subtitle = "Odia melodies, indie & classics",
        playlistName = "Fresh Odia Mix",
        playlistDescription = "Auto-refreshed Odia melodies, indie, and classics by MoodDial.",
        accentColor = Color(0xFFBA68C8),
        queries = listOf(
            "Odia romantic song",
            "Odia new song",
            "Odia modern song",
            "Odia indie acoustic",
            "Odia movie hit song",
            "Odia classic melody",
            "Sambalpuri folk fusion",
            "Odia soulful song",
            "Odia evergreen hits"
        )
    ),
    HINDI(
        key = "hindi",
        label = "Hindi Mix",
        subtitle = "Indie, Sufi & soulful Bollywood",
        playlistName = "Fresh Hindi Mix",
        playlistDescription = "Auto-refreshed Hindi indie, Sufi, and soulful tracks by MoodDial.",
        accentColor = Color(0xFF4DD0E1),
        queries = listOf(
            "Hindi indie acoustic",
            "new Hindi song",
            "Hindi Sufi soulful",
            "Hindi unplugged cover",
            "Bollywood romantic melody",
            "Hindi chill lofi",
            "Hindi ghazal modern",
            "Bollywood feel good song",
            "Hindi retro classic melody"
        )
    ),
    ENGLISH(
        key = "english",
        label = "English Mix",
        subtitle = "Fresh pop, indie & feel-good",
        playlistName = "Fresh English Mix",
        playlistDescription = "Auto-refreshed English indie, pop, and alt discoveries by MoodDial.",
        accentColor = Color(0xFF81C784),
        queries = listOf(
            "indie pop fresh",
            "feel good english song",
            "alternative rock melodic",
            "acoustic indie folk",
            "modern synthwave pop",
            "soul R&B smooth",
            "classic rock upbeat",
            "new english pop",
            "chill electronic vocal"
        )
    );

    companion object {
        fun fromKey(key: String?): MoodBucket? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }

        fun recommendedForHour(hour24: Int): MoodBucket = when (hour24) {
            in 5..8 -> BHAJANS
            in 9..12 -> CLASSICAL
            in 13..16 -> ODIA
            in 17..19 -> ENERGETIC
            in 20..22 -> HINDI
            else -> ENGLISH
        }
    }
}

data class TrackItem(
    val id: String,
    val uri: String,
    val name: String,
    val artist: String
)
