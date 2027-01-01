package com.alisalah.player.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class SleepTimerMode {
    OFF,
    DURATION,
    END_OF_ITEM
}

data class SleepTimerState(
    val mode: SleepTimerMode = SleepTimerMode.OFF,
    val remainingMs: Long = 0L,
    val totalMs: Long = 0L,
    val fadeOutEnabled: Boolean = true,
    /** يزداد عند اكتمال المؤقت لإظهار تنبيه للمستخدم. */
    val finishedEvent: Long = 0L
) {
    val isActive: Boolean get() = mode != SleepTimerMode.OFF
}

object SleepTimerMath {
    const val DEFAULT_FADE_WINDOW_MS = 30_000L

    /** معامل الصوت (0..1) أثناء نافذة الخفت التدريجي في نهاية مؤقت النوم. */
    fun fadeVolumeMultiplier(
        remainingMs: Long,
        fadeWindowMs: Long = DEFAULT_FADE_WINDOW_MS,
        fadeEnabled: Boolean = true
    ): Float {
        if (!fadeEnabled || fadeWindowMs <= 0L) return 1f
        if (remainingMs >= fadeWindowMs) return 1f
        if (remainingMs <= 0L) return 0f
        return (remainingMs.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
    }
}

/**
 * مؤقت نوم مشترك على مستوى التطبيق مع خفت تدريجي للصوت في آخر 30 ثانية.
 */
object SleepTimer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()
    private var job: Job? = null
    private var savedBaseVolume: Float? = null

    fun startDuration(minutes: Int, fadeOutEnabled: Boolean = true) {
        if (minutes <= 0) return
        restoreVolume()
        job?.cancel()
        val total = minutes * 60_000L
        _state.value = SleepTimerState(
            mode = SleepTimerMode.DURATION,
            remainingMs = total,
            totalMs = total,
            fadeOutEnabled = fadeOutEnabled,
            finishedEvent = _state.value.finishedEvent
        )
        job = scope.launch {
            while (isActive) {
                delay(1000L)
                val current = _state.value
                if (current.mode != SleepTimerMode.DURATION) break
                val next = (current.remainingMs - 1000L).coerceAtLeast(0L)
                if (next == 0L) {
                    PlayerHolder.getExistingPlayer()?.let { player ->
                        if (player.isPlaying) player.pause()
                    }
                    restoreVolume()
                    _state.value = SleepTimerState(
                        fadeOutEnabled = current.fadeOutEnabled,
                        finishedEvent = current.finishedEvent + 1L
                    )
                    break
                }
                if (current.fadeOutEnabled && next <= SleepTimerMath.DEFAULT_FADE_WINDOW_MS) {
                    PlayerHolder.getExistingPlayer()?.let { player ->
                        if (savedBaseVolume == null) savedBaseVolume = player.volume
                        val base = savedBaseVolume ?: 1f
                        player.volume = base * SleepTimerMath.fadeVolumeMultiplier(
                            remainingMs = next,
                            fadeEnabled = true
                        )
                    }
                }
                _state.value = current.copy(remainingMs = next)
            }
        }
    }

    fun startEndOfItem() {
        restoreVolume()
        job?.cancel()
        job = null
        _state.value = _state.value.copy(
            mode = SleepTimerMode.END_OF_ITEM,
            remainingMs = 0L,
            totalMs = 0L
        )
        PlayerHolder.syncRepeatModeFromCurrent()
    }

    fun cancel() {
        restoreVolume()
        job?.cancel()
        job = null
        _state.value = _state.value.copy(
            mode = SleepTimerMode.OFF,
            remainingMs = 0L,
            totalMs = 0L
        )
        PlayerHolder.syncRepeatModeFromCurrent()
    }

    private fun restoreVolume() {
        val base = savedBaseVolume ?: return
        savedBaseVolume = null
        PlayerHolder.getExistingPlayer()?.let { player ->
            player.volume = base
        }
    }

    /**
     * يُستدعى عند انتهاء العنصر الحالي.
     * @return true إذا كان مؤقت النوم مضبوطاً على «نهاية الحلقة» فيجب إيقاف التشغيل بدل الانتقال التلقائي.
     */
    fun onItemEnded(): Boolean {
        val current = _state.value
        if (current.mode != SleepTimerMode.END_OF_ITEM) return false
        restoreVolume()
        _state.value = SleepTimerState(
            fadeOutEnabled = current.fadeOutEnabled,
            finishedEvent = current.finishedEvent + 1L
        )
        PlayerHolder.syncRepeatModeFromCurrent()
        return true
    }
}
