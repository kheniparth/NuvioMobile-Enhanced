package com.nuvio.app.core.network

import com.nuvio.app.core.storage.DesktopStorage

// shortcut: custom DNS (DoH) is Android-only for now; desktop uses the OS resolver and hides the setting.
internal actual object DnsPlatform {
    private val store = DesktopStorage.store("nuvio_network")
    actual val isSupported: Boolean = false
    actual fun load(): String? = store.getString("dns_provider")
    actual fun save(storageId: String) = store.putString("dns_provider", storageId)
    actual fun apply(provider: DnsProvider) = Unit
}

// null keeps Ktor's default engine (CIO on desktop).
internal actual fun platformHttpEngine(): io.ktor.client.engine.HttpClientEngine? = null
