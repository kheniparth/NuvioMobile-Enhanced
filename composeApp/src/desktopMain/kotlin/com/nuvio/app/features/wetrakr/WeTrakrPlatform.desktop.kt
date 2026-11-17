package com.nuvio.app.features.wetrakr

import com.nuvio.app.core.storage.DesktopProfileBlobStore

internal actual object PlatformWeTrakrAuthPersistence : WeTrakrAuthPersistence {
    private val store = DesktopProfileBlobStore("nuvio_wetrakr_auth")
    actual override fun read(profileId: Int): String? = store.read(profileId)
    actual override fun write(profileId: Int, value: String?) = store.write(profileId, value)
    actual override fun clear() = store.clear()
}

internal actual object PlatformWeTrakrSyncStorage : WeTrakrSyncStorage {
    private val store = DesktopProfileBlobStore("nuvio_wetrakr_sync")
    actual override suspend fun load(profileId: Int): String? = store.read(profileId)
    actual override suspend fun save(profileId: Int, payload: String, checkScope: () -> Unit) {
        checkScope()
        store.write(profileId, payload)
    }
    actual override suspend fun remove(profileId: Int, checkScope: () -> Unit) {
        checkScope()
        store.write(profileId, null)
    }
    actual fun clearAll() = store.clear()
}
