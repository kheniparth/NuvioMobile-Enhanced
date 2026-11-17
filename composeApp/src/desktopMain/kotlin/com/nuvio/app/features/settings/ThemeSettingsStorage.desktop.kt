package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.DesktopStorage
import com.nuvio.app.core.storage.ProfileScopedKey
import com.nuvio.app.core.sync.decodeSyncBoolean
import com.nuvio.app.core.sync.decodeSyncString
import com.nuvio.app.core.sync.encodeSyncBoolean
import com.nuvio.app.core.sync.encodeSyncString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale

internal fun resolveDesktopAppLocale(
    languageCode: String,
    deviceLocale: Locale,
): Locale = if (languageCode.equals(AppLanguage.DEVICE.code, ignoreCase = true)) {
    deviceLocale
} else {
    Locale.forLanguageTag(languageCode)
}

internal actual object ThemeSettingsStorage {
    private const val selectedThemeKey = "selected_theme"
    private const val customThemeColorsKey = "custom_theme_colors"
    private const val amoledEnabledKey = "amoled_enabled"
    private const val liquidGlassNativeTabBarEnabledKey = "liquid_glass_native_tab_bar_enabled"
    private const val desktopNavigationLayoutKey = "desktop_navigation_layout"
    private const val selectedAppLanguageKey = "selected_app_language"
    private const val navBarStyleKey = "nav_bar_style"
    private const val navBarGlowEnabledKey = "nav_bar_glow_enabled"
    private val profileScopedSyncKeys = listOf(
        selectedThemeKey,
        customThemeColorsKey,
        amoledEnabledKey,
        liquidGlassNativeTabBarEnabledKey,
        desktopNavigationLayoutKey,
        navBarStyleKey,
        navBarGlowEnabledKey,
    )
    private val deviceLocale = Locale.getDefault()
    private val store = DesktopStorage.store("nuvio_theme_settings")

    actual fun loadSelectedTheme(): String? =
        store.getString(ProfileScopedKey.of(selectedThemeKey))

    actual fun saveSelectedTheme(themeName: String) {
        store.putString(ProfileScopedKey.of(selectedThemeKey), themeName)
    }

    actual fun loadCustomThemeColors(): String? =
        store.getString(ProfileScopedKey.of(customThemeColorsKey))

    actual fun saveCustomThemeColors(colors: String) {
        store.putString(ProfileScopedKey.of(customThemeColorsKey), colors)
    }

    actual fun loadAmoledEnabled(): Boolean? =
        store.getBoolean(ProfileScopedKey.of(amoledEnabledKey))

    actual fun saveAmoledEnabled(enabled: Boolean) {
        store.putBoolean(ProfileScopedKey.of(amoledEnabledKey), enabled)
    }

    actual fun loadLiquidGlassNativeTabBarEnabled(): Boolean? =
        store.getBoolean(ProfileScopedKey.of(liquidGlassNativeTabBarEnabledKey))

    actual fun saveLiquidGlassNativeTabBarEnabled(enabled: Boolean) {
        store.putBoolean(ProfileScopedKey.of(liquidGlassNativeTabBarEnabledKey), enabled)
    }

    fun loadDesktopNavigationLayout(): String? =
        store.getString(ProfileScopedKey.of(desktopNavigationLayoutKey))

    fun saveDesktopNavigationLayout(layoutName: String) {
        store.putString(ProfileScopedKey.of(desktopNavigationLayoutKey), layoutName)
    }

    actual fun loadSelectedAppLanguage(): String? =
        store.getString(selectedAppLanguageKey)
            ?: Locale.getDefault().toLanguageTag().takeIf { it.isNotBlank() }

    actual fun saveSelectedAppLanguage(languageCode: String) {
        store.putString(selectedAppLanguageKey, languageCode)
    }

    actual fun applySelectedAppLanguage(languageCode: String) {
        Locale.setDefault(resolveDesktopAppLocale(languageCode, deviceLocale))
    }

    actual fun loadNavBarStyle(): String? =
        store.getString(ProfileScopedKey.of(navBarStyleKey))

    actual fun saveNavBarStyle(styleKey: String) {
        store.putString(ProfileScopedKey.of(navBarStyleKey), styleKey)
    }

    actual fun loadNavBarGlowEnabled(): Boolean? =
        store.getBoolean(ProfileScopedKey.of(navBarGlowEnabledKey))

    actual fun saveNavBarGlowEnabled(enabled: Boolean) {
        store.putBoolean(ProfileScopedKey.of(navBarGlowEnabledKey), enabled)
    }

    actual fun exportToSyncPayload(): JsonObject = buildJsonObject {
        loadSelectedTheme()?.let { put(selectedThemeKey, encodeSyncString(it)) }
        loadCustomThemeColors()?.let { put(customThemeColorsKey, encodeSyncString(it)) }
        loadAmoledEnabled()?.let { put(amoledEnabledKey, encodeSyncBoolean(it)) }
        loadLiquidGlassNativeTabBarEnabled()?.let { put(liquidGlassNativeTabBarEnabledKey, encodeSyncBoolean(it)) }
        loadDesktopNavigationLayout()?.let { put(desktopNavigationLayoutKey, encodeSyncString(it)) }
        loadNavBarStyle()?.let { put(navBarStyleKey, encodeSyncString(it)) }
        loadNavBarGlowEnabled()?.let { put(navBarGlowEnabledKey, encodeSyncBoolean(it)) }
    }

    actual fun replaceFromSyncPayload(payload: JsonObject) {
        store.removeAll(profileScopedSyncKeys.map(ProfileScopedKey::of))
        payload.decodeSyncString(selectedThemeKey)?.let(::saveSelectedTheme)
        payload.decodeSyncString(customThemeColorsKey)?.let(::saveCustomThemeColors)
        payload.decodeSyncBoolean(amoledEnabledKey)?.let(::saveAmoledEnabled)
        payload.decodeSyncBoolean(liquidGlassNativeTabBarEnabledKey)?.let(::saveLiquidGlassNativeTabBarEnabled)
        payload.decodeSyncString(desktopNavigationLayoutKey)?.let(::saveDesktopNavigationLayout)
        payload.decodeSyncString(navBarStyleKey)?.let(::saveNavBarStyle)
        payload.decodeSyncBoolean(navBarGlowEnabledKey)?.let(::saveNavBarGlowEnabled)
        applySelectedAppLanguage(loadSelectedAppLanguage() ?: AppLanguage.ENGLISH.code)
    }

    // Members our fork's shared code expects (not in NuvioDesktop). Kept out of settings sync.
    private val enhancedStore = DesktopStorage.store("nuvio_enhanced_theme_settings_storage")
    actual fun loadTabBarBehavior(): String? = enhancedStore.getString(ProfileScopedKey.of("tab_bar_behavior"))
    actual fun saveTabBarBehavior(behaviorKey: String) { enhancedStore.putString(ProfileScopedKey.of("tab_bar_behavior"), behaviorKey) }
    actual fun loadDynamicArtworkBackgroundEnabled(): Boolean? = enhancedStore.getBoolean(ProfileScopedKey.of("dynamic_artwork_background_enabled"))
    actual fun saveDynamicArtworkBackgroundEnabled(enabled: Boolean) { enhancedStore.putBoolean(ProfileScopedKey.of("dynamic_artwork_background_enabled"), enabled) }
    actual fun loadShowCatalogAccentEnabled(): Boolean? = enhancedStore.getBoolean(ProfileScopedKey.of("show_catalog_accent_enabled"))
    actual fun saveShowCatalogAccentEnabled(enabled: Boolean) { enhancedStore.putBoolean(ProfileScopedKey.of("show_catalog_accent_enabled"), enabled) }
    actual fun loadNavBarPosition(): String? = enhancedStore.getString(ProfileScopedKey.of("nav_bar_position"))
    actual fun saveNavBarPosition(positionKey: String) { enhancedStore.putString(ProfileScopedKey.of("nav_bar_position"), positionKey) }
    actual fun loadNavBarDefaultIconColorEnabled(): Boolean? = enhancedStore.getBoolean(ProfileScopedKey.of("nav_bar_default_icon_color_enabled"))
    actual fun saveNavBarDefaultIconColorEnabled(enabled: Boolean) { enhancedStore.putBoolean(ProfileScopedKey.of("nav_bar_default_icon_color_enabled"), enabled) }
    actual fun loadNavBarDefaultIconColor(): String? = enhancedStore.getString(ProfileScopedKey.of("nav_bar_default_icon_color"))
    actual fun saveNavBarDefaultIconColor(color: String) { enhancedStore.putString(ProfileScopedKey.of("nav_bar_default_icon_color"), color) }
    actual fun loadNavBarLiquidGlassBarEffects(): String? = enhancedStore.getString(ProfileScopedKey.of("nav_bar_liquid_glass_bar_effects"))
    actual fun saveNavBarLiquidGlassBarEffects(settings: String) { enhancedStore.putString(ProfileScopedKey.of("nav_bar_liquid_glass_bar_effects"), settings) }
    actual fun loadNavBarLiquidGlassSelectionEffects(): String? = enhancedStore.getString(ProfileScopedKey.of("nav_bar_liquid_glass_selection_effects"))
    actual fun saveNavBarLiquidGlassSelectionEffects(settings: String) { enhancedStore.putString(ProfileScopedKey.of("nav_bar_liquid_glass_selection_effects"), settings) }
    actual fun loadNavBarGlass(): String? = enhancedStore.getString(ProfileScopedKey.of("nav_bar_glass"))
    actual fun saveNavBarGlass(value: String) { enhancedStore.putString(ProfileScopedKey.of("nav_bar_glass"), value) }
    actual fun loadLiquidGlassEffectsEnabled(): Boolean? = enhancedStore.getBoolean(ProfileScopedKey.of("liquid_glass_effects_enabled"))
    actual fun saveLiquidGlassEffectsEnabled(enabled: Boolean) { enhancedStore.putBoolean(ProfileScopedKey.of("liquid_glass_effects_enabled"), enabled) }
    actual fun isTabBarBehaviorDeviceLocal(): Boolean = false  // shortcut: no desktop behaviour yet
}
