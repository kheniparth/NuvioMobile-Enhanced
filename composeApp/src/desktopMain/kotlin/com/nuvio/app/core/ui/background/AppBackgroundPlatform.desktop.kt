package com.nuvio.app.core.ui.background

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import coil3.request.ImageRequest
import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey
import com.nuvio.app.core.ui.pickDesktopFile
import java.io.File

internal actual object AppBackgroundStorage {
    private val store = DesktopStorage.store("nuvio_app_background")
    private const val configKey = "enhanced_local_app_background"

    internal val directory: File get() = DesktopStorage.rootDir.resolve("app_background").toFile()

    actual fun load(): String? = store.getString(ProfileScopedKey.of(configKey))
    actual fun save(value: String) = store.putString(ProfileScopedKey.of(configKey), value)
    actual fun localFilePath(fileName: String): String = File(directory, fileName).absolutePath
    actual fun deleteLocalFile(fileName: String) {
        File(directory, fileName).delete()
    }
}

// Desktop Skia bitmaps are already CPU-side.
internal actual fun ImageRequest.Builder.softwareBitmap(): ImageRequest.Builder = this

@Composable
internal actual fun rememberAppBackgroundImagePicker(
    onPicked: (fileName: String) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    val picked = rememberUpdatedState(onPicked)
    val failed = rememberUpdatedState(onError)
    return remember {
        {
            val source = pickDesktopFile("Choose background image", listOf("jpg", "jpeg", "png", "webp", "gif"))
            if (source != null) {
                runCatching {
                    val directory = AppBackgroundStorage.directory.apply { mkdirs() }
                    val name = "bg-${System.currentTimeMillis()}.${source.extension.ifBlank { "jpg" }}"
                    source.copyTo(File(directory, name))
                    name
                }
                    .onSuccess { picked.value(it) }
                    .onFailure { failed.value(it.message ?: "Failed to load the selected image") }
            }
        }
    }
}
