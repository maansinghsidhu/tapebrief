package io.appfactory.tapebrief.ui.viewmodels

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.tapebrief.AppContainer
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.data.local.SegmentHit
import io.appfactory.tapebrief.data.preferences.UserPreferences
import io.appfactory.tapebrief.domain.demo.DemoScripts
import io.appfactory.tapebrief.domain.model.Tape
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.platform.AppLocaleManager
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.recorder.RecorderService
import io.appfactory.tapebrief.platform.recorder.RecordingState
import io.appfactory.tapebrief.platform.widget.BriefBoardWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DeckUiState(
    val tapes: List<Tape> = emptyList(),
    val kindFilter: TapeKind? = null,
    val searchQuery: String = "",
    val searchHits: List<SegmentHit> = emptyList(),
    val recording: RecordingState = RecordingState(),
    val preferences: UserPreferences = UserPreferences(),
    val tier: AppTier = AppTier.FREE,
    val recoveredIds: List<Long> = emptyList(),
    val queuedCount: Int = 0,
    val isBusy: Boolean = false,
    val message: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudioDeckViewModel(private val container: AppContainer) : ViewModel() {
    private val kindFilter = MutableStateFlow<TapeKind?>(null)
    private val searchQuery = MutableStateFlow("")
    private val isBusy = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val searchHits =
        searchQuery
            .debounce(SEARCH_DEBOUNCE_MS)
            .mapLatest { q ->
                if (q.isBlank()) emptyList() else container.vaultSearchRepository.search(q)
            }

    private val baseDataFlow =
        combine(
            container.tapeRepository.observeTapes(),
            kindFilter,
            searchQuery,
            searchHits,
            container.recordingSession.state,
        ) { tapes, filter, query, hits, rec ->
            DeckBaseSnapshot(tapes, filter, query, hits, rec)
        }

    private val metaDataFlow =
        combine(
            container.preferencesRepository.preferences,
            container.entitlementRepository.tier,
            container.recoveredTapeIds,
            isBusy,
            message,
        ) { prefs, tier, recovered, busy, msg ->
            DeckMetaSnapshot(prefs, tier, recovered, busy, msg)
        }

    val uiState: StateFlow<DeckUiState> =
        combine(baseDataFlow, metaDataFlow) { base, meta ->
            val filtered =
                if (base.filter == null) base.tapes else base.tapes.filter { it.kind == base.filter }
            DeckUiState(
                tapes = filtered,
                kindFilter = base.filter,
                searchQuery = base.searchQuery,
                searchHits = base.searchHits,
                recording = base.recording,
                preferences = meta.prefs,
                tier = meta.tier,
                recoveredIds = meta.recovered,
                queuedCount = base.tapes.count { it.status == TapeStatus.QUEUED },
                isBusy = meta.busy,
                message = meta.message,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DeckUiState())

    fun setKindFilter(kind: TapeKind?) {
        kindFilter.value = kind
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun loadDemoBench(onOpened: (Long) -> Unit = {}) {
        viewModelScope.launch {
            isBusy.value = true
            runCatching {
                val ids = container.demoBenchSeeder.loadDemoBench()
                container.preferencesRepository.setDemoBenchLoaded(true)
                BriefBoardWidgetUpdater.refreshAll(container.appContext)
                ids.firstOrNull()?.let(onOpened)
                message.value = AppLocaleManager.getString(container.appContext, R.string.msg_demo_loaded_deck)
            }.onFailure { err ->
                message.value =
                    err.message ?: AppLocaleManager.getString(container.appContext, R.string.msg_demo_load_failed)
            }
            isBusy.value = false
        }
    }

    fun importAudio(uri: Uri, kind: TapeKind = TapeKind.LECTURE, onImported: (Long) -> Unit = {}) {
        viewModelScope.launch {
            isBusy.value = true
            container.audioImporter
                .importUri(uri, kind)
                .onSuccess { tapeId ->
                    container.workScheduler.enqueueTranscription(
                        tapeId = tapeId,
                        recordingStore = container.recordingStore,
                        prefsRepo = container.preferencesRepository,
                        entitlementRepo = container.entitlementRepository,
                    )
                    BriefBoardWidgetUpdater.refreshAll(container.appContext)
                    message.value = AppLocaleManager.getString(container.appContext, R.string.msg_audio_imported)
                    onImported(tapeId)
                }.onFailure { err ->
                    message.value =
                        err.message
                            ?: AppLocaleManager.getString(container.appContext, R.string.msg_audio_decode_failed)
                }
            isBusy.value = false
        }
    }

    fun startRecording(
        kind: TapeKind,
        title: String = "",
        isBench: Boolean = false,
        benchKey: String = DemoScripts.lecture.key,
    ) {
        if (isBench) {
            container.benchCaptureRunner.start(kind = kind, rawTitle = title, benchKey = benchKey)
            return
        }
        val intent = RecorderService.startIntent(context = container.appContext, kind = kind, title = title)
        runCatching {
            ContextCompat.startForegroundService(container.appContext, intent)
        }.onFailure { err ->
            message.value =
                err.message ?: AppLocaleManager.getString(container.appContext, R.string.msg_recorder_start_failed)
        }
    }

    fun sendRecorderCommand(action: String, bookmarkLabel: String? = null) {
        if (container.recordingSession.state.value.isBench) {
            when (action) {
                RecorderService.ACTION_PAUSE_RESUME -> container.benchCaptureRunner.togglePauseResume()
                RecorderService.ACTION_BOOKMARK -> container.benchCaptureRunner.addBookmark(bookmarkLabel)
                RecorderService.ACTION_STOP -> container.benchCaptureRunner.stop()
            }
            return
        }
        val intent =
            RecorderService.commandIntent(container.appContext, action).apply {
                if (!bookmarkLabel.isNullOrBlank()) {
                    putExtra(RecorderService.EXTRA_BOOKMARK_LABEL, bookmarkLabel)
                }
            }
        runCatching {
            container.appContext.startService(intent)
        }.onFailure { err ->
            message.value =
                err.message ?: AppLocaleManager.getString(container.appContext, R.string.msg_recorder_command_failed)
        }
    }

    fun updateLiveMetadata(title: String, kind: TapeKind) {
        container.recordingSession.updateMetadata(title, kind)
    }

    fun processQueuedNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val queued = uiState.value.tapes.filter { it.status == TapeStatus.QUEUED }
            if (queued.isEmpty()) {
                message.value = AppLocaleManager.getString(container.appContext, R.string.msg_no_queued_tapes)
                return@launch
            }
            queued.forEach { tape ->
                container.workScheduler.enqueueImmediateTranscription(tape.id, container.recordingStore)
            }
            message.value =
                AppLocaleManager.getString(container.appContext, R.string.msg_started_queued_deck, queued.size)
        }
    }

    fun dismissRecovered() {
        container.dismissRecoveredNotice()
    }

    fun consumeMessage() {
        message.value = null
    }

    private data class DeckBaseSnapshot(
        val tapes: List<Tape>,
        val filter: TapeKind?,
        val searchQuery: String,
        val searchHits: List<SegmentHit>,
        val recording: RecordingState,
    )

    private data class DeckMetaSnapshot(
        val prefs: UserPreferences,
        val tier: AppTier,
        val recovered: List<Long>,
        val busy: Boolean,
        val message: String?,
    )

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 180L
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

class StudioViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(StudioDeckViewModel::class.java) -> StudioDeckViewModel(container) as T
        modelClass.isAssignableFrom(TapeDetailViewModel::class.java) -> TapeDetailViewModel(container) as T
        modelClass.isAssignableFrom(VoiceVaultViewModel::class.java) -> VoiceVaultViewModel(container) as T
        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(container) as T
        else -> error("Unknown ViewModel class: ${modelClass.name}")
    }
}

fun deviceTotalRamMb(context: Context): Long {
    val am = context.getSystemService(ActivityManager::class.java) ?: return 4_096L
    val info = ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)
    return info.totalMem / (1_024L * 1_024L)
}
