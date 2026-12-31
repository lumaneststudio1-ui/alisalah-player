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
    /** يزداد عند اكتمال المؤقت لإظهار تنبيه للمستخدم. */
    val finishedEvent: Long = 0L
) {
    val isActive: Boolean get() = mode != SleepTimerMode.OFF
}

/**
 * مؤقت نوم مشترك على مستوى التطبيق حتى يستمر العدّاد أثناء التنقل بين الشاشات.
 */
object SleepTimer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(SleepTimerState())
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()
    private var job: Job? = null

    fun startDuration(minutes: Int) {
        if (minutes <= 0) return
        job?.cancel()
        val total = minutes * 60_000L
        _state.value = SleepTimerState(
            mode = SleepTimerMode.DURATION,
            remainingMs = total,
            totalMs = total,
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
                    _state.value = SleepTimerState(finishedEvent = current.finishedEvent + 1L)
                    break
                }
                _state.value = current.copy(remainingMs = next)
            }
        }
    }

    fun startEndOfItem() {
        job?.cancel()
        job = null
        _state.value = _state.value.copy(
            mode = SleepTimerMode.END_OF_ITEM,
            remainingMs = 0L,
            totalMs = 0L
        )
    }

    fun cancel() {
        job?.cancel()
        job = null
        _state.value = _state.value.copy(
            mode = SleepTimerMode.OFF,
            remainingMs = 0L,
            totalMs = 0L
        )
    }

    /**
     * يُستدعى عند انتهاء العنصر الحالي.
     * @return true إذا كان مؤقت النوم مضبوطاً على «نهاية الحلقة» فيجب إيقاف التشغيل بدل الانتقال التلقائي.
     */
    fun onItemEnded(): Boolean {
        val current = _state.value
        if (current.mode != SleepTimerMode.END_OF_ITEM) return false
        _state.value = SleepTimerState(finishedEvent = current.finishedEvent + 1L)
        return true
    }
}
