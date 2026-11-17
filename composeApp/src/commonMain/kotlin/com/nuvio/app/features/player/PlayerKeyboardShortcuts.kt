package com.nuvio.app.features.player

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import com.nuvio.app.core.ui.LocalIsTv
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * A hardware-keyboard action the player understands, independent of which layer recognised the
 * key. Compose maps key events to these directly; on iOS the mpv view controller maps its own
 * `UIPress` events to [wireCode] and hands them back, so both paths end up in the same runtime
 * actions instead of each driving the player on its own.
 */
enum class PlayerKeyboardShortcut(val wireCode: String) {
    TogglePlayback("toggle_playback"),
    SeekBackward("seek_backward"),
    SeekForward("seek_forward"),
    VolumeUp("volume_up"),
    VolumeDown("volume_down"),
    Exit("exit"),
    ShowControls("show_controls"),
    ;

    companion object {
        fun fromWireCode(code: String): PlayerKeyboardShortcut? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * Handles hardware-keyboard shortcuts on the player surface.
 *
 * The modifier makes the node focusable and holds [focusRequester], because Compose only delivers
 * key events to the focused subtree and overlays take focus away while they are open.
 *
 * [enabledState] is read inside the handler rather than captured, so toggling it never rebuilds
 * the modifier chain — a rebuild would drop focus mid-playback. While it is false the handler
 * returns false, leaving the keys to whatever overlay currently owns them (a subtitle search
 * field, for instance).
 */
@Composable
internal fun Modifier.playerKeyboardShortcuts(
    focusRequester: FocusRequester,
    enabledState: State<Boolean>,
    onShortcutState: State<(PlayerKeyboardShortcut) -> Unit>,
    controlsVisibleState: State<Boolean>,
    onControlsActivity: () -> Unit,
    playPauseRequester: FocusRequester? = null,
): Modifier {
    val isTv = LocalIsTv.current
    val focusManager = LocalFocusManager.current
    var surfaceFocused by remember { mutableStateOf(false) }
    return focusRequester(focusRequester)
        .onFocusChanged { surfaceFocused = it.isFocused }
        .focusable()
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown || !enabledState.value) return@onPreviewKeyEvent false
            // On TV the visible controls own the D-pad: the first press steps from the surface into them,
            // later presses are left to normal focus traversal and the focused button's click.
            // Any key while the controls show counts as activity, so they don't hide mid-navigation.
            if (controlsVisibleState.value) onControlsActivity()
            if (isTv && controlsVisibleState.value && event.key in TvDpadKeys) {
                if (!surfaceFocused) return@onPreviewKeyEvent false
                val onPlayPause = playPauseRequester?.let { runCatching { it.requestFocus() }.getOrDefault(false) } == true
                if (onPlayPause || focusManager.moveFocus(FocusDirection.Enter)) return@onPreviewKeyEvent true
            }
            val shortcut = event.key.toPlayerKeyboardShortcut(isTv) ?: return@onPreviewKeyEvent false
            onShortcutState.value(shortcut)
            true
        }
}

/** TV: the play/pause button, so the first remote press lands on it rather than the top-left control. */
internal val LocalTvPlayPauseRequester = staticCompositionLocalOf<FocusRequester?> { null }

private val TvDpadKeys = setOf(
    Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight,
    Key.DirectionCenter, Key.Enter, Key.NumPadEnter,
)

private fun Key.toPlayerKeyboardShortcut(isTv: Boolean): PlayerKeyboardShortcut? = when (this) {
    Key.Spacebar -> PlayerKeyboardShortcut.TogglePlayback
    Key.DirectionLeft -> PlayerKeyboardShortcut.SeekBackward
    Key.DirectionRight -> PlayerKeyboardShortcut.SeekForward
    // TV remotes have their own volume keys, so up/down bring up the controls instead.
    Key.DirectionUp -> if (isTv) PlayerKeyboardShortcut.ShowControls else PlayerKeyboardShortcut.VolumeUp
    Key.DirectionDown -> if (isTv) PlayerKeyboardShortcut.ShowControls else PlayerKeyboardShortcut.VolumeDown
    Key.Escape -> PlayerKeyboardShortcut.Exit
    Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.MediaPlayPause ->
        if (isTv) PlayerKeyboardShortcut.TogglePlayback else null
    Key.MediaFastForward -> if (isTv) PlayerKeyboardShortcut.SeekForward else null
    Key.MediaRewind -> if (isTv) PlayerKeyboardShortcut.SeekBackward else null
    else -> null
}
