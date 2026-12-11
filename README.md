# MoodDial for Galaxy S23 Ultra (GitHub Actions Cloud APK Build)

Native Android (Kotlin + Jetpack Compose) app + One UI 4x2 Home Screen Widget that curates fresh, non-repeating Spotify playlists across **Bhajans & Stutis**, **Western Classical**, **Energetic Hits**, **Odia**, **Hindi**, and **English**.

## Build Your APK on GitHub (No Android Studio Needed)

1. **Create a new GitHub repository** (e.g., `MoodDial`) and push/upload the contents of this folder to `main`.
2. **Download your APK**: Open the **Actions** tab on GitHub -> click the **Build MoodDial APK** run (starts automatically on push) -> download **MoodDial-S23Ultra-APK** from Artifacts and install `app-debug.apk` on your Galaxy S23 Ultra.
3. **Connect Spotify**:
   - In the [Spotify Developer Dashboard](https://developer.spotify.com/dashboard), add `mooddial://callback` under **Settings -> Redirect URIs** and click **Save**.
   - Open **MoodDial** on your S23 Ultra, paste your **Client ID**, and tap **Connect Spotify & Start**.
   - Long-press your Home Screen -> **Widgets -> MoodDial** to pin the 6-mood dock.
