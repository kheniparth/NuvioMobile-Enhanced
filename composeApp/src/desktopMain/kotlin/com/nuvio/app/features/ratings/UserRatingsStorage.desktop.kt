package com.nuvio.app.features.ratings

import com.nuvio.app.core.storage.DesktopStorage

internal actual object UserRatingsStorage {
    private val store = DesktopStorage.store("nuvio_user_ratings")
    actual fun loadDisabledProviders(profileId: Int): String? = store.getString("disabled_providers_$profileId")
    actual fun saveDisabledProviders(profileId: Int, value: String) =
        store.putString("disabled_providers_$profileId", value)
    actual fun loadInAppRatingEnabled(profileId: Int): Boolean? = store.getBoolean("in_app_rating_enabled_$profileId")
    actual fun saveInAppRatingEnabled(profileId: Int, enabled: Boolean) =
        store.putBoolean("in_app_rating_enabled_$profileId", enabled)
}
