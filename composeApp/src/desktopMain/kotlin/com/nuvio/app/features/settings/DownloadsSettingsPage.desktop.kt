package com.nuvio.app.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.nuvio.app.core.ui.pickDesktopDirectory
import java.io.File
import java.net.URI

@Composable
internal actual fun DownloadLocationPicker(
    onLocationSelected: (uri: String) -> Unit,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(Unit) {
        val folder = pickDesktopDirectory("Choose download folder")
        if (folder != null) onLocationSelected(folder.toURI().toString()) else onDismiss()
    }
}

internal actual fun formatUriForDisplay(uri: String): String =
    runCatching { File(URI(uri)).path }.getOrDefault(uri)
