package com.nuvio.app.features.library

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey

actual object LibraryReleaseScheduleStorage {
    private val store = DesktopStorage.store("nuvio_library_release_schedule")
    actual fun loadPayload(): String? = store.getString(ProfileScopedKey.of("library_release_schedule_payload"))
    actual fun savePayload(payload: String) =
        store.putString(ProfileScopedKey.of("library_release_schedule_payload"), payload)
}
