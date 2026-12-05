package io.appfactory.tapebrief.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.tapebrief.AppContainer
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.domain.export.ExportFormat
import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.domain.model.LectureBrief
import io.appfactory.tapebrief.domain.model.Tape
import io.appfactory.tapebrief.domain.model.TapeTranscript
import io.appfactory.tapebrief.domain.model.TranscriptSegment
import io.appfactory.tapebrief.platform.AppLocaleManager
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.audio.PlaybackState
import io.appfactory.tapebrief.platform.audio.TapePlayer
import io.appfactory.tapebrief.platform.export.ShareExportHelper
import io.appfactory.tapebrief.platform.widget.BriefBoardWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TapeDetailUiState(
    val tape: Tape? = null,
    val segments: List<TranscriptSegment> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val brief: LectureBrief? = null,
    val levels: List<Float> = emptyList(),
    val playback: PlaybackState = PlaybackState(),
    val tier: AppTier = AppTier.FREE,
    val inTapeFilter: String = "",
    val hasInstalledModel: Boolean = false,
    val isBriefBusy: Boolean = false,
    val message: String? = null,
)

// Public ViewModel state, playback, transcript, brief generation, and lifecycle cleanup handlers.
@Suppress("TooManyFunctions")
@OptIn(ExperimentalCoroutinesApi::class)
class TapeDetailViewModel(private val container: AppContainer) : ViewModel() {
    val player: TapePlayer = container.tapePlayer

    private val activeTapeId = MutableStateFlow<Long?>(null)
    private val inTapeFilter = MutableStateFlow("")
    private val fullLevels = MutableStateFlow<List<Float>>(emptyList())
    private val hasInstalledModel = MutableStateFlow(false)
    private val isBriefBusy = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val tapeFlow =
        activeTapeId.flatMapLatest { id ->
            if (id == null) flowOf(null) else container.tapeRepository.observeTape(id)
        }
    private val segmentsFlow =
        activeTapeId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else container.tapeRepository.observeSegments(id)
        }
    private val bookmarksFlow =
        activeTapeId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else container.tapeRepository.observeBookmarks(id)
        }
    private val briefFlow =
        activeTapeId.flatMapLatest { id ->
            if (id == null) flowOf(null) else container.briefRepository.observeBrief(id)
        }

    private val detailCoreFlow =
        combine(tapeFlow, segmentsFlow, bookmarksFlow, briefFlow, fullLevels) { tape, segs, marks, brief, lvls ->
            DetailCore(tape, segs, marks, brief, lvls)
        }

    private val detailControlsFlow =
        combine(
            player.state,
            container.entitlementRepository.tier,
            inTapeFilter,
            isBriefBusy,
            message,
        ) { playback, tier, filter, busy, msg ->
            DetailControls(playback, tier, filter, busy, msg)
        }

    val uiState: StateFlow<TapeDetailUiState> =
        combine(detailCoreFlow, detailControlsFlow, hasInstalledModel) { core, ctrl, installed ->
            TapeDetailUiState(
                tape = core.tape,
                segments = core.segments,
                bookmarks = core.bookmarks,
                brief = core.brief,
                levels = core.levels,
                playback = ctrl.playback,
                tier = ctrl.tier,
                inTapeFilter = ctrl.filter,
                hasInstalledModel = installed,
                isBriefBusy = ctrl.busy,
                message = ctrl.msg,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TapeDetailUiState())

    fun openTape(tapeId: Long, seekToMs: Long? = null) {
        val isNewTape = activeTapeId.value != tapeId
        activeTapeId.value = tapeId
        if (isNewTape) {
            inTapeFilter.value = ""
        }
        viewModelScope.launch {
            val installed = withContext(Dispatchers.IO) { container.modelStore.installed().isNotEmpty() }
            hasInstalledModel.value = installed
            val loaded = withContext(Dispatchers.IO) { container.tapeRepository.tape(tapeId) } ?: return@launch
            val levels = withContext(Dispatchers.IO) { container.tapeRepository.levelsFor(loaded) }
            val prefs = container.preferencesRepository.preferences.first()
            fullLevels.value = levels
            player.load(loaded, levels, prefs.skipSilence)
            if (seekToMs != null) {
                player.seekTo(seekToMs)
            }
        }
    }

    fun setInTapeFilter(query: String) {
        inTapeFilter.value = query
    }

    fun mutateBookmark(tapeId: Long, positionMs: Long = 0L, label: String = "", deleteId: Long? = null) {
        viewModelScope.launch {
            if (deleteId != null) {
                container.recordingStore.deleteBookmark(deleteId)
            } else {
                val count = uiState.value.bookmarks.size + 1
                val finalLabel =
                    label.trim().ifBlank {
                        AppLocaleManager.getString(container.appContext, R.string.msg_bookmark_default, count)
                    }
                container.recordingStore.addBookmark(tapeId, positionMs, finalLabel)
                val ts = io.appfactory.tapebrief.domain.time.TimeCodes.clock(positionMs)
                message.value = AppLocaleManager.getString(container.appContext, R.string.msg_bookmark_dropped, ts)
            }
        }
    }

    fun renameTape(tapeId: Long, newTitle: String) {
        viewModelScope.launch {
            container.tapeRepository.rename(tapeId, newTitle)
            BriefBoardWidgetUpdater.refreshAll(container.appContext)
        }
    }

    fun deleteTape(tapeId: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            if (player.state.value.tapeId == tapeId) player.release()
            container.tapeRepository.delete(tapeId)
            BriefBoardWidgetUpdater.refreshAll(container.appContext)
            activeTapeId.value = null
            onDeleted()
        }
    }

    fun enqueueTranscription(tapeId: Long, overnight: Boolean) {
        viewModelScope.launch {
            if (overnight) {
                container.workScheduler.enqueueOvernightTranscription(tapeId, container.recordingStore)
                message.value = AppLocaleManager.getString(container.appContext, R.string.msg_queued_overnight)
            } else {
                container.workScheduler.enqueueImmediateTranscription(tapeId, container.recordingStore)
                message.value = AppLocaleManager.getString(container.appContext, R.string.msg_transcription_started)
            }
        }
    }

    @Suppress("TooGenericExceptionCaught")
    fun generateOrToggleBrief(tapeId: Long, toggleActionIndex: Int? = null) {
        viewModelScope.launch {
            if (toggleActionIndex != null) {
                runCatching {
                    container.briefRepository.toggleAction(tapeId, toggleActionIndex)
                    BriefBoardWidgetUpdater.refreshAll(container.appContext)
                }.onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) throw err
                    message.value =
                        err.message ?: AppLocaleManager.getString(container.appContext, R.string.msg_export_failed)
                }
                return@launch
            }
            isBriefBusy.value = true
            try {
                val result = container.briefRepository.generateBrief(tapeId)
                BriefBoardWidgetUpdater.refreshAll(container.appContext)
                message.value =
                    if (result != null) {
                        AppLocaleManager.getString(
                            container.appContext,
                            R.string.msg_brief_generated,
                            result.engineLabel,
                        )
                    } else {
                        AppLocaleManager.getString(container.appContext, R.string.msg_brief_needs_transcript)
                    }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (err: Exception) {
                message.value =
                    err.message ?: AppLocaleManager.getString(container.appContext, R.string.msg_brief_needs_transcript)
            } finally {
                isBriefBusy.value = false
            }
        }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    fun shareExport(format: ExportFormat?) {
        val state = uiState.value
        val tape = state.tape ?: return
        viewModelScope.launch {
            val result =
                withContext(Dispatchers.IO) {
                    if (format == null) {
                        ShareExportHelper.shareActionItemsIcs(
                            container.appContext,
                            container.tapeFiles,
                            tape.title,
                            state.brief?.actionItems.orEmpty(),
                        )
                    } else {
                        ShareExportHelper.shareTranscript(
                            container.appContext,
                            container.tapeFiles,
                            TapeTranscript(tape, state.segments, state.bookmarks),
                            format,
                            state.brief,
                        )
                    }
                }
            result.onFailure { err ->
                message.value =
                    err.message ?: AppLocaleManager.getString(container.appContext, R.string.msg_export_failed)
            }
        }
    }

    fun enableProPreview() {
        viewModelScope.launch {
            container.entitlementRepository.setPreviewTier(AppTier.PRO)
            message.value = AppLocaleManager.getString(container.appContext, R.string.msg_pro_preview_enabled)
        }
    }

    fun notifyAnkiCopied(count: Int) {
        message.value = AppLocaleManager.getString(container.appContext, R.string.msg_anki_copied, count)
    }

    fun consumeMessage() {
        message.value = null
    }

    private data class DetailCore(
        val tape: Tape?,
        val segments: List<TranscriptSegment>,
        val bookmarks: List<Bookmark>,
        val brief: LectureBrief?,
        val levels: List<Float>,
    )

    private data class DetailControls(
        val playback: PlaybackState,
        val tier: AppTier,
        val filter: String,
        val busy: Boolean,
        val msg: String?,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
