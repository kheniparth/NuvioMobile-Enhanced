package com.nuvio.app.features.details

import com.nuvio.app.core.storage.DesktopStorage

actual object OmdbEpisodeRatingsStorage {
    private val store = DesktopStorage.store("nuvio_omdb_episode_ratings")
    actual fun loadPayload(): String? = store.getString("omdb_episode_ratings_cache")
    actual fun savePayload(payload: String) = store.putString("omdb_episode_ratings_cache", payload)
}

actual object OmdbSettingsStorage {
    private val store = DesktopStorage.store("nuvio_omdb_settings")
    actual fun loadApiKey(): String? = store.getString("omdb_api_key")
    actual fun saveApiKey(apiKey: String) = store.putString("omdb_api_key", apiKey)
}
