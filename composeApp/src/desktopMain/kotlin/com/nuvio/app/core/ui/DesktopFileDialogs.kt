package com.nuvio.app.core.ui

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.JFileChooser

/** Shared native file dialogs for every desktop picker (playlists, backgrounds, settings import/export). */
internal fun pickDesktopFile(title: String, extensions: List<String> = emptyList()): File? {
    val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
    if (extensions.isNotEmpty()) {
        dialog.setFilenameFilter { _, name -> extensions.any { name.endsWith(".$it", ignoreCase = true) } }
        // Windows ignores FilenameFilter; a wildcard file name filters there instead.
        dialog.file = extensions.joinToString(";") { "*.$it" }
    }
    dialog.isVisible = true
    val name = dialog.file ?: return null
    return File(dialog.directory, name).takeIf { it.isFile }
}

internal fun saveDesktopFile(title: String, defaultName: String): File? {
    val dialog = FileDialog(null as Frame?, title, FileDialog.SAVE)
    dialog.file = defaultName
    dialog.isVisible = true
    val name = dialog.file ?: return null
    return File(dialog.directory, name)
}

internal fun pickDesktopDirectory(title: String, start: File? = null): File? {
    val chooser = JFileChooser(start).apply {
        dialogTitle = title
        fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
    }
    return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
}
