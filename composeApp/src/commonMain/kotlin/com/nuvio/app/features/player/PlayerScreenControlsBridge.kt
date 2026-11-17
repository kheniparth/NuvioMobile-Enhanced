package com.nuvio.app.features.player

/**
 * Feeds the player screen's state and handlers to a surface that draws its own controls (desktop:
 * HTML over the native mpv window, where Compose can't draw). Android and iOS ignore it.
 * shortcut: covers the transport bar (play/pause, seek, scrub, back, lock, resize, speed) with the
 * model's default English labels; the subtitle/audio/source/episode panels still need their item lists
 * mapped in (see NuvioDesktop's PlayerScreenRuntimeUi.playerControlsState) for full desktop parity.
 */
internal fun PlayerScreenRuntime.playerControlsBridge(): PlayerControlsBridge {
    val snapshot = playbackSnapshot
    val state = PlayerControlsState(
        title = title,
        episodeText = listOfNotNull(
            activeSeasonNumber?.let { s -> args.episodeNumber?.let { e -> "S${s}E$e" } },
            args.episodeTitle,
        ).joinToString(" · "),
        streamTitle = activeStreamTitle,
        providerName = activeProviderName,
        isPlaying = snapshot.isPlaying,
        isLoading = snapshot.isLoading,
        isLocked = playerControlsLocked,
        controlsVisible = controlsVisible,
        durationMs = snapshot.durationMs,
        positionMs = scrubbingPositionMs ?: snapshot.positionMs,
        bufferedPositionMs = snapshot.bufferedPositionMs,
        playbackSpeedLabel = "${snapshot.playbackSpeed}x",
        playbackErrorMessage = errorMessage.orEmpty(),
    )
    return PlayerControlsBridge(
        state = state,
        onAction = { action -> handlePlayerControlsAction(action) },
        onEvent = { type, value -> handlePlayerControlsEvent(type, value) },
        onScrubChange = { positionMs ->
            scrubbingPositionMs = positionMs
            controlsActivityTick += 1
            true
        },
        onScrubFinished = { positionMs ->
            scrubbingPositionMs = null
            playerController?.seekTo(positionMs)
            true
        },
    )
}

private fun PlayerScreenRuntime.handlePlayerControlsAction(action: PlayerControlsAction): Boolean {
    when (action) {
        PlayerControlsAction.ToggleChrome -> controlsVisible = !controlsVisible
        PlayerControlsAction.Back -> {
            flushWatchProgress()
            args.onBack()
        }
        PlayerControlsAction.TogglePlayback, PlayerControlsAction.KeyboardTogglePlayback -> togglePlayback()
        PlayerControlsAction.SeekBack, PlayerControlsAction.KeyboardSeekBack -> seekBy(-10_000L)
        PlayerControlsAction.SeekForward, PlayerControlsAction.KeyboardSeekForward -> seekBy(10_000L)
        PlayerControlsAction.ResizeMode -> cycleResizeMode()
        PlayerControlsAction.Speed -> cyclePlaybackSpeed()
        PlayerControlsAction.LockToggle -> if (playerControlsLocked) unlockPlayerControls() else lockPlayerControls()
        else -> return false // not mapped yet: the native surface falls back to its own handling
    }
    return true
}

private fun PlayerScreenRuntime.handlePlayerControlsEvent(type: String, value: Double): Boolean {
    when (type) {
        "cursorActivity", "keepChromeVisible" -> if (!playerControlsLocked) {
            controlsVisible = true
            controlsActivityTick += 1
        }
        "hideChrome" -> controlsVisible = false
        "setPlaybackState", "setPlaybackStateQuiet" -> {
            setPlaybackPlaying(value >= 0.5)
            if (type == "setPlaybackState") controlsVisible = true
        }
        else -> return false
    }
    return true
}
