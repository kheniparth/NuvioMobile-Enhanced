package com.nuvio.app.core.storage

/**
 * One "profile.<id>" value per profile in its own DesktopStorage file, the same layout as the Android
 * SharedPreferences used by the AniList, PublicMetaDB and WeTrakr auth and sync stores.
 * shortcut: credentials are stored as plain text in the user's app-data folder (like the other desktop stores);
 * encrypt them with Windows DPAPI / the macOS keychain if this build is ever shared beyond a personal PC.
 */
internal class DesktopProfileBlobStore(name: String) {
    private val store = DesktopStorage.store(name)

    fun read(profileId: Int): String? = store.getString("profile.$profileId")

    fun write(profileId: Int, value: String?) = store.putString("profile.$profileId", value)

    fun clear() = store.clear()
}
