package com.nuvio.app.features.player

import androidx.compose.runtime.Composable
import com.nuvio.app.core.storage.DesktopStorage
import java.io.File
import java.lang.management.ManagementFactory

internal actual object IosExperimentalPictureInPictureSettingsStorage {
    actual val isAvailable: Boolean = false
    actual fun loadSinglePrimaryRendererEnabled(): Boolean = false
    actual fun saveSinglePrimaryRendererEnabled(enabled: Boolean) = Unit
}

internal actual object PlaybackMemoryInfo {
    actual fun deviceMemoryMb(): Int = runCatching {
        val os = ManagementFactory.getOperatingSystemMXBean() as com.sun.management.OperatingSystemMXBean
        (os.totalMemorySize / (1024L * 1024L)).toInt()
    }.getOrDefault(8192)

    actual fun javaHeapBufferLimitMb(): Int =
        (Runtime.getRuntime().maxMemory() / (4L * 1024L * 1024L)).toInt().coerceAtLeast(32)
}

internal actual object SubtitleDevicePreferencesStorage {
    private val store = DesktopStorage.store("nuvio_subtitle_device_preferences")
    private const val keyPrefix = "subtitle_device_preferences_v1_"
    actual fun load(profileId: Int): String? = store.getString("$keyPrefix$profileId")
    actual fun save(profileId: Int, value: String) = store.putString("$keyPrefix$profileId", value)
    actual fun saveForMigration(profileId: Int, value: String) = save(profileId, value)
    actual fun remove(profileId: Int) = store.remove("$keyPrefix$profileId")
}

// The video is drawn by libmpv in its own native window, so Compose can't sample frames for the glass.
@Composable
internal actual fun rememberVideoFrameBackdrop(enabled: Boolean): VideoFrameBackdrop? = null

@Composable
actual fun rememberPlayerOrientationToggleSupported(): Boolean = false

internal actual fun writeTemporaryHlsPlaylist(playlistText: String): String? = runCatching {
    val file = File.createTempFile("nuvio_player_quality_", ".m3u8")
    file.writeText(playlistText)
    file.deleteOnExit()
    file.toURI().toString()
}.getOrNull()

internal actual fun supportsNativeSubtitleBlur(): Boolean = false
