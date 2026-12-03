package io.appfactory.tapebrief.data.preferences

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.domain.model.TapeKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefs by preferencesDataStore(name = "tapebrief_prefs")

enum class StudioThemeMode(val label: String) {
    DARK("Obsidian Dark"),
    LIGHT("Studio Daylight"),
    SYSTEM("Follow System"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                DARK -> R.string.theme_dark
                LIGHT -> R.string.theme_light
                SYSTEM -> R.string.theme_system
            }
}

data class UserPreferences(
    val themeMode: StudioThemeMode = StudioThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val skipSilence: Boolean = true,
    val overnightQueue: Boolean = false,
    val activeModelId: String? = null,
    val autoTranscribe: Boolean = true,
    val demoBenchLoaded: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val defaultKind: TapeKind = TapeKind.MEMO,
    val lastSyncedAtMs: Long = 0L,
    val lastSyncSummary: String? = null,
)

class UserPreferencesRepository(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
    private val skipSilenceKey = booleanPreferencesKey("skip_silence")
    private val overnightKey = booleanPreferencesKey("overnight_queue")
    private val modelKey = stringPreferencesKey("active_model")
    private val autoTranscribeKey = booleanPreferencesKey("auto_transcribe")
    private val demoKey = booleanPreferencesKey("demo_loaded")
    private val hapticsKey = booleanPreferencesKey("haptics_enabled")
    private val defaultKindKey = stringPreferencesKey("default_kind")
    private val lastSyncedAtKey = longPreferencesKey("last_synced_at_ms")
    private val lastSyncSummaryKey = stringPreferencesKey("last_sync_summary")

    val preferences: Flow<UserPreferences> =
        context.userPrefs.data.map { p ->
            val mode =
                runCatching { StudioThemeMode.valueOf(p[themeModeKey] ?: StudioThemeMode.DARK.name) }
                    .getOrDefault(StudioThemeMode.DARK)
            val kind =
                runCatching { TapeKind.valueOf(p[defaultKindKey] ?: TapeKind.MEMO.name) }
                    .getOrDefault(TapeKind.MEMO)
            UserPreferences(
                themeMode = mode,
                dynamicColor = p[dynamicColorKey] ?: false,
                skipSilence = p[skipSilenceKey] ?: true,
                overnightQueue = p[overnightKey] ?: false,
                activeModelId = p[modelKey],
                autoTranscribe = p[autoTranscribeKey] ?: true,
                demoBenchLoaded = p[demoKey] ?: false,
                hapticsEnabled = p[hapticsKey] ?: true,
                defaultKind = kind,
                lastSyncedAtMs = p[lastSyncedAtKey] ?: 0L,
                lastSyncSummary = p[lastSyncSummaryKey],
            )
        }

    suspend fun setThemeMode(mode: StudioThemeMode) = context.userPrefs.edit { it[themeModeKey] = mode.name }

    suspend fun setDynamicColor(enabled: Boolean) = context.userPrefs.edit { it[dynamicColorKey] = enabled }

    suspend fun setSkipSilence(enabled: Boolean) = context.userPrefs.edit { it[skipSilenceKey] = enabled }

    suspend fun setOvernightQueue(enabled: Boolean) = context.userPrefs.edit { it[overnightKey] = enabled }

    suspend fun setAutoTranscribe(enabled: Boolean) = context.userPrefs.edit { it[autoTranscribeKey] = enabled }

    suspend fun setDemoBenchLoaded(loaded: Boolean) = context.userPrefs.edit { it[demoKey] = loaded }

    suspend fun setHapticsEnabled(enabled: Boolean) = context.userPrefs.edit { it[hapticsKey] = enabled }

    suspend fun setDefaultKind(kind: TapeKind) = context.userPrefs.edit { it[defaultKindKey] = kind.name }

    suspend fun setSyncStatus(syncedAtMs: Long, summary: String?) = context.userPrefs.edit {
        if (syncedAtMs <= 0L) it.remove(lastSyncedAtKey) else it[lastSyncedAtKey] = syncedAtMs
        if (summary.isNullOrBlank()) it.remove(lastSyncSummaryKey) else it[lastSyncSummaryKey] = summary
    }

    suspend fun setActiveModel(id: String?) = context.userPrefs.edit {
        if (id == null) it.remove(modelKey) else it[modelKey] = id
    }
}
