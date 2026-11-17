package com.nuvio.app.features.plugins.runtime

import com.dokar.quickjs.QuickJs
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal val pluginDispatcher: CoroutineDispatcher = Dispatchers.Default

internal suspend fun <T> withPluginThread(block: suspend () -> T): T = block()

internal fun QuickJs.configurePluginRuntime() = Unit
