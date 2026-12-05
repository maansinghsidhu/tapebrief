package io.appfactory.tapebrief.platform.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import io.appfactory.tapebrief.domain.audio.SilenceSkipper
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.model.SilenceSpan
import io.appfactory.tapebrief.domain.model.Tape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PlaybackState(
    val tapeId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val skipSilence: Boolean = true,
    val silences: List<SilenceSpan> = emptyList(),
    val speed: Float = 1.0f,
    val isAudioReady: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * Local MediaPlayer transport with real-time position tracking and [SilenceSkipper] jumps.
 * Designed to fail gracefully under Robolectric or when audio files are unavailable.
 */
class TapePlayer(
    private val context: Context,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) {
    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var player: MediaPlayer? = null
    private var pollJob: Job? = null

    suspend fun load(tape: Tape, levels: List<Float>, skipSilence: Boolean) {
        val current = _state.value
        if (current.tapeId == tape.id && player != null && current.isAudioReady) {
            _state.update {
                it.copy(
                    durationMs = tape.durationMs,
                    skipSilence = skipSilence,
                    silences = WaveformMath.detectSilence(levels),
                )
            }
            return
        }
        releasePlayerOnly()
        val silences = WaveformMath.detectSilence(levels)
        val prepResult =
            withContext(Dispatchers.IO) {
                val audioFile = tape.audioPath?.let(::File)
                if (audioFile == null || !audioFile.exists()) {
                    return@withContext Triple<MediaPlayer?, Boolean, String?>(null, false, null)
                }
                var errorMsg: String? = null
                val created = MediaPlayer()
                val ready =
                    runCatching {
                        created.setDataSource(context, android.net.Uri.fromFile(audioFile))
                        created.prepare()
                        created.setOnCompletionListener {
                            pollJob?.cancel()
                            _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                        }
                        true
                    }.onFailure { err ->
                        runCatching { created.release() }
                        errorMsg = err.message
                    }.getOrDefault(false)
                Triple(if (ready) created else null, ready, errorMsg)
            }

        val (createdPlayer, ready, errorMsg) = prepResult
        player = createdPlayer
        val resolvedDuration =
            if (ready && createdPlayer != null) {
                runCatching { createdPlayer.duration.toLong() }
                    .getOrDefault(tape.durationMs)
                    .coerceAtLeast(tape.durationMs)
            } else {
                tape.durationMs
            }

        _state.value =
            PlaybackState(
                tapeId = tape.id,
                isPlaying = false,
                positionMs = 0L,
                durationMs = resolvedDuration,
                skipSilence = skipSilence,
                silences = silences,
                isAudioReady = ready,
                errorMessage = if (ready) null else errorMsg,
            )
    }

    fun togglePlayPause() {
        if (_state.value.isPlaying) pause() else play()
    }

    fun play() {
        val current = _state.value
        val activePlayer = player
        if (activePlayer == null || !current.isAudioReady) {
            _state.update { it.copy(isPlaying = false) }
            return
        }
        runCatching {
            if (current.positionMs >= current.durationMs && current.durationMs > 0L) {
                activePlayer.seekTo(0)
                _state.update { it.copy(positionMs = 0L) }
            }
            applySpeedToPlayer(activePlayer, current.speed)
            activePlayer.start()
            _state.update { it.copy(isPlaying = true, errorMessage = null) }
            startPolling()
        }.onFailure { err ->
            _state.update { it.copy(isPlaying = false, errorMessage = err.message) }
        }
    }

    fun pause() {
        pollJob?.cancel()
        runCatching {
            if (player?.isPlaying == true) {
                player?.pause()
            }
        }
        _state.update { it.copy(isPlaying = false) }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = clamped) }
        runCatching {
            player?.seekTo(clamped.toInt())
        }
    }

    fun setSkipSilence(enabled: Boolean) {
        _state.update { it.copy(skipSilence = enabled) }
    }

    fun cycleSpeed() {
        val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f)
        val currentIdx = speeds.indexOfFirst { kotlin.math.abs(it - _state.value.speed) < 0.05f }
        val next = speeds[(currentIdx + 1) % speeds.size]
        _state.update { it.copy(speed = next) }
        player?.let { applySpeedToPlayer(it, next) }
    }

    fun release() {
        releasePlayerOnly()
        _state.value = PlaybackState()
    }

    private fun releasePlayerOnly() {
        pollJob?.cancel()
        pollJob = null
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob =
            scope.launch {
                while (isActive && _state.value.isPlaying) {
                    val active = player
                    val pos = active?.let { runCatching { it.currentPosition.toLong() }.getOrNull() }
                    if (pos == null) {
                        _state.update { it.copy(isPlaying = false) }
                    } else {
                        val currentState = _state.value
                        val skipTarget =
                            if (currentState.skipSilence) {
                                SilenceSkipper.skipTarget(pos, currentState.silences)
                            } else {
                                null
                            }
                        if (skipTarget != null && skipTarget > pos + MIN_SKIP_JUMP_MS) {
                            seekTo(skipTarget)
                        } else {
                            _state.update { it.copy(positionMs = pos) }
                        }
                        delay(POLL_INTERVAL_MS)
                    }
                }
            }
    }
}

private fun applySpeedToPlayer(activePlayer: MediaPlayer, speed: Float) {
    runCatching {
        val wasPlaying = activePlayer.isPlaying
        val params = PlaybackParams().setSpeed(speed)
        activePlayer.playbackParams = params
        if (!wasPlaying && activePlayer.isPlaying) {
            activePlayer.pause()
        }
    }
}

private const val POLL_INTERVAL_MS = 70L
private const val MIN_SKIP_JUMP_MS = 160L
