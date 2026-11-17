package com.nuvio.app.features.discord

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nuvio.app.core.storage.DesktopStorage
import io.ktor.client.HttpClient

// The phone's Discord gateway login is hidden on desktop: the desktop build talks to the local
// Discord client over IPC instead (features/discordrpc, "Discord Rich Presence" in Advanced settings).
internal actual object DiscordRpcPlatform {
    actual val isSupported: Boolean = false
    actual fun clearLoginSession() = Unit
}

internal actual fun createDiscordGatewayHttpClient(): HttpClient = HttpClient()

@Composable
internal actual fun DiscordLoginWebView(
    modifier: Modifier,
    onLoginCompleted: (String) -> Unit,
) = Unit

internal actual object DiscordRpcStorage {
    private val store = DesktopStorage.store("nuvio_discord_rpc")
    actual fun loadSettingsPayload(): String? = store.getString("settings_payload")
    actual fun saveSettingsPayload(payload: String) = store.putString("settings_payload", payload)
    actual fun loadUserPayload(): String? = store.getString("user_payload")
    actual fun saveUserPayload(payload: String?) = store.putString("user_payload", payload)
    actual fun loadToken(): String? = store.getString("token")
    actual fun saveToken(token: String?) = store.putString("token", token?.takeIf { it.isNotBlank() })
}
