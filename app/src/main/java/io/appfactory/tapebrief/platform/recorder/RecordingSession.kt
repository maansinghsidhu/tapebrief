package io.appfactory.tapebrief.platform.recorder

import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.domain.model.TapeKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Live state observed by the Recorder screen and Quick Settings tile. */
data class RecordingState(
    val tapeId: Long? = null,
    val title: String = "",
    val kind: TapeKind = TapeKind.MEMO,
    val active: Boolean = false,
    val paused: Boolean = false,
    val elapsedMs: Long = 0L,
    val recentLevels: List<Float> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val isBench: Boolean = false,
    val errorMessage: String? = null,
)

/** In-memory state holder for the active foreground recording session. */
class RecordingSession {
    private val _state = MutableStateFlow(RecordingState())
    val state: StateFlow<RecordingState> = _state.asStateFlow()

    fun begin(tapeId: Long, title: String, kind: TapeKind, isBench: Boolean) {
        _state.value =
            RecordingState(
                tapeId = tapeId,
                title = title,
                kind = kind,
                active = true,
                paused = false,
                elapsedMs = 0L,
                recentLevels = emptyList(),
                bookmarks = emptyList(),
                isBench = isBench,
                errorMessage = null,
            )
    }

    fun setPaused(paused: Boolean) {
        _state.update { it.copy(paused = paused) }
    }

    fun updateMetadata(title: String, kind: TapeKind) {
        _state.update { it.copy(title = title, kind = kind) }
    }

    fun appendLevel(level: Float, elapsedMs: Long) {
        _state.update { current ->
            val updated =
                if (current.recentLevels.size >= MAX_RING_LEVELS) {
                    current.recentLevels.drop(current.recentLevels.size - MAX_RING_LEVELS + 1) + level
                } else {
                    current.recentLevels + level
                }
            current.copy(elapsedMs = elapsedMs, recentLevels = updated)
        }
    }

    fun addBookmark(bookmark: Bookmark) {
        _state.update { it.copy(bookmarks = it.bookmarks + bookmark) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun fail(message: String) {
        _state.update {
            it.copy(
                active = false,
                paused = false,
                errorMessage = message,
            )
        }
    }

    fun finish() {
        _state.value = RecordingState()
    }

    private companion object {
        const val MAX_RING_LEVELS = 120
    }
}
