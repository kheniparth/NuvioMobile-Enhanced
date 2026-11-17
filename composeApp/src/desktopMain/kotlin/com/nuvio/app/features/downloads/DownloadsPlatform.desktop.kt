package com.nuvio.app.features.downloads

import com.nuvio.app.core.storage.DesktopStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// A PC has no metered/cellular link to guard against, so downloads always count as on Wi-Fi.
internal actual object DownloadNetworkGuard {
    actual fun isOnWifi(): Boolean = true
    actual val transportState: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()
}

actual object DownloadsSettingsStorage {
    private val store = DesktopStorage.store("nuvio_downloads_settings")
    actual fun loadAllowMobileDataDownloads(): Boolean? = store.getBoolean("allow_mobile_data_downloads")
    actual fun saveAllowMobileDataDownloads(enabled: Boolean) = store.putBoolean("allow_mobile_data_downloads", enabled)
    actual fun loadShowDownloadButton(): Boolean? = store.getBoolean("show_download_button")
    actual fun saveShowDownloadButton(enabled: Boolean) = store.putBoolean("show_download_button", enabled)
    actual fun loadString(key: String): String? = store.getString(key)
    actual fun saveString(key: String, value: String) = store.putString(key, value)
    actual fun loadInt(key: String): Int? = store.getInt(key)
    actual fun saveInt(key: String, value: Int) = store.putInt(key, value)
}

actual object DownloadsStoragePlatform {
    actual fun getDeviceStorageStats(): DeviceStorageStats {
        val dir = DownloadsPlatformDownloader.currentDownloadsDir()
        return DeviceStorageStats(totalBytes = dir.totalSpace, freeBytes = dir.usableSpace)
    }
}
