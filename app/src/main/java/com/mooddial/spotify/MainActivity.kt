package com.mooddial.spotify

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.mooddial.spotify.model.MoodBucket
import com.mooddial.spotify.ui.MoodDialApp
import com.mooddial.spotify.ui.MoodDialViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MoodDialViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        setContent {
            MoodDialApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.data
        if (data != null && data.scheme == "mooddial" && data.host == "callback") {
            viewModel.handleOAuthCallback(data)
            return
        }
        val moodKey = intent?.getStringExtra(EXTRA_MOOD_KEY)
        val bucket = MoodBucket.fromKey(moodKey)
        if (bucket != null) {
            viewModel.refreshAndOpenMood(this, bucket, openSpotifyAfter = true)
        }
    }

    companion object {
        const val EXTRA_MOOD_KEY = "extra_mood_key"
    }
}
