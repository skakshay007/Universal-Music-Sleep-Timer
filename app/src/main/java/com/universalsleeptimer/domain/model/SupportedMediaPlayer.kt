package com.universalsleeptimer.domain.model

/**
 * Registry of officially supported third-party music applications.
 * Designed so additional MediaSession-compatible players can be added cleanly.
 */
enum class SupportedMediaPlayer(
    val packageName: String,
    val displayName: String,
    val shortDescription: String
) {
    SPOTIFY(
        packageName = "com.spotify.music",
        displayName = "Spotify",
        shortDescription = "Spotify Music and Podcasts"
    ),
    YOUTUBE_MUSIC(
        packageName = "com.google.android.apps.youtube.music",
        displayName = "YouTube Music",
        shortDescription = "Google YouTube Music"
    ),
    APPLE_MUSIC(
        packageName = "com.apple.android.music",
        displayName = "Apple Music",
        shortDescription = "Apple Music Streaming"
    ),
    SOUNDCLOUD(
        packageName = "com.soundcloud.android",
        displayName = "SoundCloud",
        shortDescription = "SoundCloud Audio & DJ Mixes"
    ),
    VLC(
        packageName = "org.videolan.vlc",
        displayName = "VLC",
        shortDescription = "VLC Media Player"
    );

    companion object {
        val PRIMARY_PACKAGES: Set<String> = entries.map { it.packageName }.toSet()

        fun fromPackage(packageName: String?): SupportedMediaPlayer? {
            if (packageName.isNullOrBlank()) return null
            return entries.firstOrNull { it.packageName == packageName }
        }

        fun isSupportedPackage(packageName: String?, allowOtherMediaApps: Boolean = false): Boolean {
            if (packageName.isNullOrBlank()) return false
            if (packageName == "com.universalsleeptimer") return false
            return if (allowOtherMediaApps) {
                true
            } else {
                PRIMARY_PACKAGES.contains(packageName)
            }
        }

        fun resolveDisplayName(packageName: String, fallbackLabel: String? = null): String {
            return fromPackage(packageName)?.displayName
                ?: fallbackLabel?.takeIf { it.isNotBlank() }
                ?: packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }
}
