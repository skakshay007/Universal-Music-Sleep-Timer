# Universal Music Sleep Timer — Native Android Application

**Universal Music Sleep Timer** is a native Android application built with **Kotlin**, **Jetpack Compose**, **iOS-inspired Liquid Glass UI**, **Android MediaSession APIs**, **NotificationListenerService**, **Quick Settings TileService**, **AlarmManager**, and **Jetpack DataStore**.

It allows users to play music in third-party apps such as **Spotify** (`com.spotify.music`), **YouTube Music** (`com.google.android.apps.youtube.music`), **Apple Music**, **SoundCloud**, **VLC** (or any compatible MediaSession app), start a sleep countdown (or **End of track** timer), lock their phone or leave the app, and automatically pause the target music player when the countdown expires.

## Highlights & Features

- **iOS Midnight Aurora & Liquid Glass UI**: Translucent frosted glass cards with specular rim borders, luminous radial aurora backdrop, spring-animated iPhone-style switches, and 1-tap Control Center quick-start pills (`15m`, `30m`, `45m`, `Track End`).
- **Quick Settings Tile (`SleepTimerTileService`)**: Add the **Sleep Timer** tile to Android's Quick Settings shade for 1-tap timer start/cancel without opening the app.
- **Smart Sleep Automations**:
  - **Volume Fade-Out**: Optional gradual fade-out (`5s`–`30s`) with safe original volume restoration.
  - **Do Not Disturb on Finish**: Optionally activates Priority DND (keeping morning alarms active) when playback pauses.
  - **Shake to Add +5 Mins**: Gently shake your phone while the timer screen is active to extend the countdown by 5 minutes.
- **End of Track Mode**: Computes exact remaining track time from `MediaMetadata` and `PlaybackState`.
- **Reliable Background Execution**: Persisted in Jetpack DataStore, scheduled with Doze-aware `AlarmManager`, and recovered automatically after device reboot (`BootCompletedReceiver`).
- **GitHub Actions CI**: Automated unit tests and Debug APK builds via [`.github/workflows/android.yml`](.github/workflows/android.yml).

---

## 1. Architecture & Key Components

```text
app/src/main/java/com/universalsleeptimer/
├── MainActivity.kt                        # Single-activity Compose entry point & lifecycle permission checks
├── SleepTimerApplication.kt               # Application-scoped dependency container
├── data/
│   └── SleepTimerRepository.kt            # Jetpack DataStore persistence for timer state & settings
├── domain/
│   ├── logic/
│   │   └── TimerCalculator.kt             # Pure domain logic: deadline math, target selection, safeguards
│   └── model/
│       ├── AppSettings.kt                 # User preferences (Volume Fade-Out, duration, compatibility)
│       ├── DetectedMediaSession.kt        # Snapshot of an active MediaSession
│       ├── SupportedMediaPlayer.kt        # Registry for Spotify, YouTube Music, and extensible players
│       ├── TimerPreset.kt                 # Exact ordered presets for the Sleep Timer bottom sheet
│       └── TimerState.kt                  # Persisted timer status, mode, and pause verification result
├── media/
│   └── MediaSessionController.kt          # MediaSessionManager + MediaController.TransportControls integration
├── receiver/
│   ├── BootCompletedReceiver.kt           # Restores future alarms or expires past deadlines after reboot
│   └── TimerCompletionReceiver.kt         # Handles AlarmManager expiration, fade start, +5m & Cancel actions
├── service/
│   ├── MusicNotificationListenerService.kt# Bound NotificationListenerService required for getActiveSessions()
│   └── SleepTimerTileService.kt           # Android Quick Settings Tile for 1-tap timer toggle
├── system/
│   ├── AlarmScheduler.kt                  # Exact & fallback Doze-aware AlarmManager scheduling
│   ├── DndController.kt                   # Optional Priority Do Not Disturb activation on expiry
│   ├── NotificationHelper.kt              # Efficient chronometer ongoing notification & completion report
│   ├── PermissionHelper.kt                # Runtime & system Settings permission checks + intents
│   ├── ShakeDetector.kt                   # Accelerometer shake-to-extend (+5m) detector
│   ├── TimerCoordinator.kt                # Mutex-protected lifecycle coordinator for start/extend/cancel/expire
│   └── VolumeFadeController.kt            # Gradual AudioManager.STREAM_MUSIC fade-out & safe restoration
└── ui/
    ├── TimerViewModel.kt                  # Lifecycle-aware MVVM state holder
    ├── components/
    │   ├── CustomTimeDialog.kt            # Liquid Glass hours & minutes selector with validation
    │   ├── GlassComponents.kt             # Midnight aurora backdrop, frosted glass cards & iOS switches
    │   └── TimerBottomSheet.kt            # Grouped inset Liquid Glass "Sleep Timer" sheet
    ├── screens/
    │   ├── HomeScreen.kt                  # Circular countdown, player detector, controls & permissions
    │   └── SettingsScreen.kt              # Volume fade-out, supported apps & reliability documentation
    └── theme/
        ├── Color.kt
        └── Theme.kt
```

---

## 2. Permission Setup Instructions

### A. Notification Access (`BIND_NOTIFICATION_LISTENER_SERVICE`) — **Required**
- **Why it is required**: Android restricts `MediaSessionManager.getActiveSessions(ComponentName)` to apps that provide an enabled `NotificationListenerService`. Without this permission, Android blocks third-party apps from inspecting or pausing active Spotify and YouTube Music media sessions.
- **Privacy guarantee**: `MusicNotificationListenerService` never reads, logs, stores, or uploads personal notification text, chat messages, or listening history.
- **How to enable**:
  1. Open **Universal Music Sleep Timer**.
  2. In the **Permissions & Setup Status** section on the Home Screen, tap **Enable in Settings** (or **Grant Notification Access**).
  3. Find **Universal Music Sleep Timer** in the system **Notification access** list and toggle it **ON**.
  4. Return to the app — the status automatically updates to **Active**.
  *(Note: On Android 13+ when sideloading an APK, if Android shows "Restricted setting", open **Settings → Apps → Universal Music Sleep Timer → ⋮ (top-right menu) → Allow restricted settings**, then enable Notification Access.)*

### B. Alarms & Reminders (`SCHEDULE_EXACT_ALARM`) — **Recommended (Android 12+)**
- **Why it is used**: Allows `AlarmManager.setExactAndAllowWhileIdle` to trigger the sleep timer at the exact deadline even when the screen is off and the device is in Doze mode.
- **Fallback**: If exact alarm permission is denied, the app clearly informs the user and falls back to `AlarmManager.setAndAllowWhileIdle`, which may be deferred by Android's battery optimizer.

### C. Post Notifications (`POST_NOTIFICATIONS`) — **Recommended (Android 13+)**
- **Why it is used**: Displays the ongoing countdown notification (with **Add +5 Mins** and **Cancel Timer** quick actions) and the completion report notification.
- **Behavior if denied**: Background timer scheduling and media-session playback pausing still operate normally; only the visual status-bar notifications are suppressed.

---

## 3. Step-by-Step Build & Test Instructions

### Prerequisites
- **JDK 17** (`OpenJDK 17`)
- **Android SDK Platform 34** (`platforms;android-34`) and **Android SDK Build-Tools 34.0.0** (`build-tools;34.0.0`)
- Ensure `local.properties` points to your Android SDK location (or set `ANDROID_HOME`).

### Run Unit Tests
From the project root directory:
```powershell
.\gradlew.bat test
```
*(Or `./gradlew test` on macOS/Linux)*

### Build the Debug APK
From the project root directory:
```powershell
.\gradlew.bat assembleDebug
```
The compiled, installable Debug APK is generated at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### Build the Signed Production Release APK
1. Ensure your untracked `keystore.properties` (see [`keystore.properties.example`](keystore.properties.example)) and release keystore (`keystore/universal-sleep-timer-release.jks`) are present locally (or set `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD` environment variables).
2. Run:
   ```powershell
   .\gradlew.bat assembleRelease
   ```
3. The signed, R8-optimized production Release APK is generated at:
   ```text
   app/build/outputs/apk/release/app-release.apk
   ```
4. Verify the signature with Android SDK `apksigner`:
   ```powershell
   D:\Android\Sdk\build-tools\34.0.0\apksigner.bat verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk
   ```

---

## 4. Installing the APK on an Android Phone

> **Important**: For sharing or installing on physical devices (such as via GitHub Releases), always distribute the signed production release APK (`app/build/outputs/apk/release/app-release.apk`), never `app-debug.apk`.

### Method 1: Download from GitHub Releases or Direct APK Transfer
1. Download `app-release.apk` from the repository's **GitHub Releases** page (or transfer `app/build/outputs/apk/release/app-release.apk` to your phone).
2. Open the `.apk` file using your phone's **Files** app or browser downloads list.
3. If prompted, allow **Install unknown apps** for your browser or file manager, then tap **Install**.

### Method 2: Install via ADB (USB Debugging)
1. Enable **Developer options** and **USB debugging** on your Android phone.
2. Connect the phone to your computer via USB and accept the debugging prompt.
3. Run:
   ```powershell
   adb install -r app\build\outputs\apk\release\app-release.apk
   ```

---

## 5. Technical Notes & Safeguards

- **External Media Control**: Targets **Spotify** (`com.spotify.music`) and **YouTube Music** (`com.google.android.apps.youtube.music`) via `MediaController.TransportControls.pause()` and checks the resulting `PlaybackState` to verify whether playback actually transitioned to `STATE_PAUSED`/`STATE_STOPPED`. Unrelated media apps are ignored by default.
- **End of Track Mode**: Uses `MediaMetadata.METADATA_KEY_DURATION`, `PlaybackState.position`, `PlaybackState.lastPositionUpdateTime`, and `PlaybackState.playbackSpeed` to compute the remaining duration of the current song. If the active player does not expose valid duration/position metadata, the option is disabled with a clear explanation.
- **Optional Volume Fade-Out**: Disabled by default (`10s` default fade duration when enabled). Saves the pre-fade `STREAM_MUSIC` volume and restores it after pausing **only** if the current volume still matches the last fade-set volume (respecting any manual volume button adjustments made by the user). Automatically disabled on fixed-volume devices (`AudioManager.isVolumeFixed`).
- **Process Termination, Reboot & Force-Stop**:
  - Timer state is persisted in Jetpack DataStore and remaining time is always computed from `deadlineEpochMillis - System.currentTimeMillis()`.
  - `BootCompletedReceiver` reschedules pending future timers after a reboot and safely marks past deadlines as expired during reboot without assuming music is still playing.
  - **Force-Stop Note**: Swiping the app away from Recent Apps works under ordinary Android conditions, whereas explicitly clicking **Force Stop** in Android System Settings places the app in the system stopped state and blocks all alarms until the user reopens the app.
