package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.AppFileCache

internal actual object ProfileTitleFactsStorage {
    // Android keeps this file in the cache dir; AppFileCache is the desktop cache dir.
    actual fun load(): String? = AppFileCache.read("profile_insight/title_facts.json")
    actual fun save(payload: String) = AppFileCache.write("profile_insight/title_facts.json", payload)
}
