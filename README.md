# MoodDial for Galaxy S23 Ultra (Spotify 2026 Web API)

A native Android (Kotlin + Jetpack Compose) app and One UI 4x2 Home Screen Widget that curates fresh, non-repeating Spotify playlists across **Bhajans & Stutis**, **Western Classical**, **Energetic Hits**, **Odia**, **Hindi**, and **English**, and opens playback directly in Spotify.

## 3-Step Run Guide

1. **Add the Android Redirect URI in Spotify Developer Dashboard**
   - Open your app at https://developer.spotify.com/dashboard
   - Under **Settings -> Redirect URIs**, add:
     `mooddial://callback`
   - Click **Save**.

2. **Open & Run in Android Studio**
   - Unzip `MoodDial_Android.zip` and open the `MoodDial` folder in Android Studio.
   - Connect your Galaxy S23 Ultra (USB debugging on) and click **Run**.

3. **Paste Your Client ID & Go**
   - On first launch, paste your Spotify **Client ID** right inside the app (or hardcode it in `SpotifyConfig.kt`) and tap **Connect Spotify & Start**.
   - Long-press your S23 Ultra Home Screen -> **Widgets -> MoodDial** to add the 1-tap 6-mood dock.
