package com.nuvio.app.features.player.seekpreview

import androidx.compose.ui.graphics.ImageBitmap

// shortcut: no seek-bar thumbnails on desktop yet; add an ffmpeg/libmpv frame grabber to match Android.
internal actual fun openSeekPreviewFrameSource(
    url: String,
    headers: Map<String, String>,
): SeekPreviewFrameSource? = null

internal actual fun openSeekPreviewFeed(
    url: String,
    headers: Map<String, String>,
    onThumbnail: (positionMs: Long, bitmap: ImageBitmap?, error: String?) -> Unit,
): SeekPreviewFeed? = null
