package com.nuvio.app.features.downloads

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey
import com.nuvio.app.features.profiles.MAX_PROFILES

internal actual object DownloadsStorage {
    private val store = DesktopStorage.store("nuvio_downloads")

    actual fun loadPayload(): String? =
        store.getString(ProfileScopedKey.of("downloads"))

    actual fun savePayload(payload: String) {
        store.putString(ProfileScopedKey.of("downloads"), payload)
    }

    // Members our fork's shared code expects (not in NuvioDesktop). Kept out of settings sync.
    private val enhancedStore = DesktopStorage.store("nuvio_enhanced_downloads_storage")
    actual fun getDownloadLocationUri(): String? = enhancedStore.getString(ProfileScopedKey.of("download_location_uri"))
    actual fun setDownloadLocationUri(uri: String?) { enhancedStore.putString(ProfileScopedKey.of("download_location_uri"), uri) }

    actual fun loadOfflineMetadataPayload(): String? =
        enhancedStore.getString(ProfileScopedKey.of("downloads_offline_metadata"))

    actual fun saveOfflineMetadataPayload(payload: String) {
        enhancedStore.putString(ProfileScopedKey.of("downloads_offline_metadata"), payload)
    }

    // Same as Android: drop every profile's unfinished items and their partial files, keep completed ones.
    actual fun clearUnfinishedDownloads() {
        (1..MAX_PROFILES).forEach { profileId ->
            val key = ProfileScopedKey.of("downloads", profileId)
            val items = DownloadsCodec.decodePayload(store.getString(key) ?: return@forEach).items
            items.filter { it.status != DownloadStatus.Completed }
                .forEach { DownloadsPlatformDownloader.removePartialFile(it.fileName) }
            store.putString(key, DownloadsCodec.encodePayload(items.filter { it.status == DownloadStatus.Completed }))
        }
    }
}
