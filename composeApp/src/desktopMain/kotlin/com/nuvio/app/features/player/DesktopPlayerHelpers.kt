package com.nuvio.app.features.player

import androidx.compose.ui.graphics.Color

// Helpers the NuvioDesktop player uses that live in its commonMain but not in our fork's.

// Players report ISO 639-2 tags such as "cze" or "slo"; preferences are stored as ISO 639-1.
internal fun findPreferredAudioTrackIndex(
    tracks: List<AudioTrack>,
    languages: List<String>,
): Int {
    for (language in languages) {
        val index = tracks.indexOfFirst { languageMatchesPreference(it.language, language) }
        if (index >= 0) return index
        val byLabel = tracks.indexOfFirst {
            normalizeLanguageCode(it.language) == null && audioTrackMatchesLanguage(it, language)
        }
        if (byLabel >= 0) return byLabel
    }
    return -1
}

internal val SubtitleOutlineColorSwatches = listOf(
    Color.Black,
    Color.White,
    Color(0xFF00E5FF),
    Color(0xFFFF5C5C),
)
