package com.factory.driftlybabysleepsounds.audio

import android.os.SystemClock
import com.factory.driftlybabysleepsounds.data.model.SleepTimerOption
import com.factory.driftlybabysleepsounds.data.model.Sound
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** How long before the sleep timer ends that playback starts fading out. */
const val FADE_WINDOW_MS = 60_000L

/**
 * Volume multiplier for the sleep-timer fade-out: 1 until the last [windowMs] of the timer,
 * then falling linearly to 0 as [remainingMs] reaches 0.
 */
fun sleepTimerFadeFactor(remainingMs: Long, windowMs: Long = FADE_WINDOW_MS): Float {
    if (windowMs <= 0L || remainingMs >= windowMs) return 1f
    return (remainingMs.toFloat() / windowMs).coerceIn(0f, 1f)
}

/** Volume multiplier while another app holds transient focus and lets us keep playing quietly. */
const val FOCUS_DUCK_FACTOR = 0.3f

/** Volume actually sent to a player: the user's chosen volume scaled by the fade and focus factors. */
fun playerVolume(userVolume: Float, fadeFactor: Float, focusFactor: Float): Float =
    (userVolume * fadeFactor * focusFactor).coerceIn(0f, 1f)

/**
 * Application-wide singleton owning every currently playing [SoundPlayer]. Kept independent of
 * any Android [android.content.Context] or [android.app.Service] lifecycle so the UI and the
 * playback service can both drive it directly; the service exists only to keep the process
 * alive and show a notification while sounds are active.
 */
object AudioEngine {
    private val players = mutableMapOf<String, SoundPlayer>()
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _activeVolumes = MutableStateFlow<Map<String, Float>>(emptyMap())
    val activeVolumes: StateFlow<Map<String, Float>> = _activeVolumes.asStateFlow()

    private val _remainingTimerMillis = MutableStateFlow<Long?>(null)
    val remainingTimerMillis: StateFlow<Long?> = _remainingTimerMillis.asStateFlow()

    private val _activeTimerOption = MutableStateFlow<SleepTimerOption?>(null)
    val activeTimerOption: StateFlow<SleepTimerOption?> = _activeTimerOption.asStateFlow()

    private var timerJob: Job? = null

    /** Monotonic [clock] time at which the running sleep timer ends; read by the timer loop. */
    @Volatile
    private var timerDeadline = 0L

    /** Current sleep-timer fade multiplier; user volumes in [_activeVolumes] stay unscaled. */
    @Volatile
    internal var fadeFactor = 1f
        private set

    /** Audio-focus multiplier: 0 while muted for a call, [FOCUS_DUCK_FACTOR] while ducked, else 1. */
    @Volatile
    internal var focusFactor = 1f
        private set

    private const val TICK_MILLIS = 1000L

    /** Monotonic clock used for the sleep timer deadline; replaceable in tests. */
    internal var clock: () -> Long = { SystemClock.elapsedRealtime() }

    /** Scope the sleep timer runs in; replaceable in tests. */
    internal var timerScope: CoroutineScope = engineScope

    /** Invoked whenever the active-sound set transitions to empty, so the host service can stop. */
    var onAllStopped: (() -> Unit)? = null

    fun isActive(soundId: String): Boolean = _activeVolumes.value.containsKey(soundId)

    fun toggleSound(sound: Sound, defaultVolume: Float = 0.8f) {
        if (isActive(sound.id)) {
            stopSound(sound.id)
        } else {
            startSound(sound, defaultVolume)
        }
    }

    fun startSound(sound: Sound, volume: Float) {
        val player = players.getOrPut(sound.id) { SoundPlayer(GeneratorFactory.create(sound.generatorType)) }
        player.start(playerVolume(volume, fadeFactor, focusFactor))
        _activeVolumes.update { it + (sound.id to volume) }
    }

    fun setVolume(soundId: String, volume: Float) {
        players[soundId]?.setVolume(playerVolume(volume, fadeFactor, focusFactor))
        if (_activeVolumes.value.containsKey(soundId)) {
            _activeVolumes.update { it + (soundId to volume) }
        }
    }

    fun stopSound(soundId: String) {
        players[soundId]?.stop {
            players.remove(soundId)
        }
        _activeVolumes.update { current ->
            val updated = current - soundId
            if (updated.isEmpty()) {
                cancelTimer()
                onAllStopped?.invoke()
            }
            updated
        }
    }

    fun stopAll() {
        players.keys.toList().forEach { id -> players[id]?.stop { players.remove(id) } }
        _activeVolumes.value = emptyMap()
        cancelTimer()
        onAllStopped?.invoke()
    }

    /** Replaces whatever is currently playing with the given set of sounds and volumes. */
    fun applyMix(soundsWithVolumes: List<Pair<Sound, Float>>) {
        val keepIds = soundsWithVolumes.map { it.first.id }.toSet()
        players.keys.filter { it !in keepIds }.forEach { id -> players[id]?.stop { players.remove(id) } }
        soundsWithVolumes.forEach { (sound, volume) -> startSound(sound, volume) }
        _activeVolumes.value = soundsWithVolumes.associate { it.first.id to it.second }
    }

    fun startTimer(option: SleepTimerOption) {
        if (option == SleepTimerOption.OFF || option.minutes <= 0) {
            cancelTimer()
            return
        }
        startTimerMillis(option.minutes * 60_000L)
        _activeTimerOption.value = option
    }

    /**
     * Starts a sleep timer of [totalMillis], replacing any running one. Used directly for custom
     * lengths, which leave [activeTimerOption] null; a non-positive length just cancels.
     */
    fun startTimerMillis(totalMillis: Long) {
        cancelTimer()
        if (totalMillis <= 0L) return
        _remainingTimerMillis.value = totalMillis
        timerDeadline = clock() + totalMillis
        timerJob = timerScope.launch {
            // Measure against a fixed deadline so late or throttled ticks never stretch the timer.
            // The deadline is re-read every tick so extendTimer can move it later.
            var remaining = totalMillis
            while (remaining > 0) {
                delay(remaining.coerceAtMost(TICK_MILLIS))
                remaining = timerDeadline - clock()
                _remainingTimerMillis.value = remaining.coerceAtLeast(0)
                applyFadeFactor(sleepTimerFadeFactor(remaining))
            }
            _remainingTimerMillis.value = null
            _activeTimerOption.value = null
            stopAll()
        }
    }

    /**
     * Moves the running timer's deadline [extraMs] later without restarting it. If
     * [maxRemainingMs] is given, the time left is never pushed above it (an already longer
     * timer is left unchanged). Does nothing when no timer is running.
     */
    fun extendTimer(extraMs: Long, maxRemainingMs: Long? = null) {
        if (timerJob?.isActive != true || extraMs <= 0L) return
        val now = clock()
        val remaining = timerDeadline - now
        val target = (remaining + extraMs).let { if (maxRemainingMs != null) it.coerceAtMost(maxRemainingMs) else it }
        if (target <= remaining) return
        timerDeadline = now + target
        _remainingTimerMillis.value = target
        applyFadeFactor(sleepTimerFadeFactor(target))
    }

    fun cancelTimer() {
        timerJob?.cancel()
        timerJob = null
        _remainingTimerMillis.value = null
        _activeTimerOption.value = null
        applyFadeFactor(1f)
    }

    /**
     * Scales every player for audio focus (0 = muted, [FOCUS_DUCK_FACTOR] = ducked, 1 = normal).
     * User volumes and the sleep timer are left untouched, so sounds resume at their old levels.
     */
    fun setFocusFactor(factor: Float) {
        if (factor == focusFactor) return
        focusFactor = factor
        applyPlayerVolumes()
    }

    private fun applyFadeFactor(factor: Float) {
        if (factor == fadeFactor) return
        fadeFactor = factor
        applyPlayerVolumes()
    }

    private fun applyPlayerVolumes() {
        _activeVolumes.value.forEach { (id, volume) ->
            players[id]?.setVolume(playerVolume(volume, fadeFactor, focusFactor))
        }
    }
}
