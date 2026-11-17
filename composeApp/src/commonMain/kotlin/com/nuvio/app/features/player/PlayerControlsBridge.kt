package com.nuvio.app.features.player

import androidx.compose.runtime.compositionLocalOf

/**
 * Hands the player screen's overlay state and handlers to a platform surface that draws its own
 * controls (the desktop player renders them as HTML over the native mpv window). Android and iOS
 * draw the Compose overlay and never read it.
 */
class PlayerControlsBridge(
    val state: PlayerControlsState = PlayerControlsState(),
    val onAction: (PlayerControlsAction) -> Boolean = { false },
    val onEvent: (String, Double) -> Boolean = { _, _ -> false },
    val onScrubChange: (Long) -> Boolean = { false },
    val onScrubFinished: (Long) -> Boolean = { false },
)

val LocalPlayerControlsBridge = compositionLocalOf { PlayerControlsBridge() }
