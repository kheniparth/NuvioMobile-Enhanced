package com.nuvio.app.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.nuvio.app.core.ui.pickDesktopFile
import com.nuvio.app.core.ui.saveDesktopFile

@Composable
internal actual fun rememberSettingsConfigFileLauncher(
    onSaved: () -> Unit,
    onSaveFailed: () -> Unit,
    onLoaded: (content: String) -> Unit,
    onLoadFailed: () -> Unit,
): SettingsConfigFileLauncher {
    val saved = rememberUpdatedState(onSaved)
    val saveFailed = rememberUpdatedState(onSaveFailed)
    val loaded = rememberUpdatedState(onLoaded)
    val loadFailed = rememberUpdatedState(onLoadFailed)
    return remember {
        SettingsConfigFileLauncher(
            launchSaver = { fileName, content ->
                val file = saveDesktopFile("Export settings", fileName)
                if (file != null) {
                    if (runCatching { file.writeText(content) }.isSuccess) saved.value() else saveFailed.value()
                }
            },
            launchPicker = {
                val file = pickDesktopFile("Import settings", listOf("json"))
                if (file != null) {
                    runCatching { file.readText() }.onSuccess { loaded.value(it) }.onFailure { loadFailed.value() }
                }
            },
        )
    }
}
