package io.appfactory.tapebrief.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Flavor-isolated bridge for optional Play-only BYOK cloud brief synthesis.
 * FOSS always reports [isSupported] = false and keeps 100% of brief logic on-device.
 */
interface ByokBriefConfigRepository {
    val isSupported: Boolean
    val isEnabled: StateFlow<Boolean>
    val hasApiKey: StateFlow<Boolean>

    suspend fun setEnabled(enabled: Boolean)

    suspend fun setApiKey(apiKey: String)
}

class NoOpByokBriefConfigRepository : ByokBriefConfigRepository {
    private val disabled = MutableStateFlow(false)
    override val isSupported: Boolean = false
    override val isEnabled: StateFlow<Boolean> = disabled.asStateFlow()
    override val hasApiKey: StateFlow<Boolean> = disabled.asStateFlow()

    override suspend fun setEnabled(enabled: Boolean) = Unit

    override suspend fun setApiKey(apiKey: String) = Unit
}
