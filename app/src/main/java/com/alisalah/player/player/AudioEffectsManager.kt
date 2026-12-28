package com.alisalah.player.player

import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import androidx.media3.common.C
import com.alisalah.player.data.settings.EqPreset

class AudioEffectsManager {
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var equalizer: Equalizer? = null
    private var currentSessionId: Int = C.AUDIO_SESSION_ID_UNSET

    private var boostPercent: Int = 100
    private var eqEnabled: Boolean = false
    private var eqBandsMb: List<Int> = EqPreset.NORMAL.bandsMb

    fun attachToSession(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        if (sessionId == currentSessionId) return
        release()
        currentSessionId = sessionId

        runCatching {
            loudnessEnhancer = LoudnessEnhancer(sessionId)
            applyBoost()
        }
        runCatching {
            equalizer = Equalizer(0, sessionId)
            applyEqualizer()
        }
    }

    fun setVolumeBoostPercent(percent: Int) {
        boostPercent = percent.coerceIn(0, 200)
        applyBoost()
    }

    fun setEqualizer(enabled: Boolean, bandsMb: List<Int>) {
        eqEnabled = enabled
        eqBandsMb = bandsMb
        applyEqualizer()
    }

    fun getBandLabelsHz(): List<String> {
        val eq = equalizer ?: return listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
        return runCatching {
            val count = minOf(eq.numberOfBands.toInt(), 5)
            List(count) { i ->
                val hz = eq.getCenterFreq(i.toShort()) / 1000
                if (hz >= 1000) "${hz / 1000}kHz" else "${hz}Hz"
            }
        }.getOrDefault(listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz"))
    }

    fun getBandLevelRange(): Pair<Int, Int> {
        val eq = equalizer ?: return -1500 to 1500
        return runCatching {
            val range = eq.bandLevelRange
            range[0].toInt() to range[1].toInt()
        }.getOrDefault(-1500 to 1500)
    }

    private fun applyBoost() {
        val enhancer = loudnessEnhancer ?: return
        runCatching {
            val extraPercent = (boostPercent - 100).coerceAtLeast(0)
            if (extraPercent > 0) {
                // Up to +1800 mB (+18 dB) at 200% boost for strong, clear volume lift
                val targetGainMb = (extraPercent * 18).coerceIn(0, 1800)
                enhancer.setTargetGain(targetGainMb)
                enhancer.enabled = true
            } else {
                enhancer.setTargetGain(0)
                enhancer.enabled = false
            }
        }
    }

    private fun applyEqualizer() {
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = eqEnabled
            if (eqEnabled) {
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                val count = minOf(eq.numberOfBands.toInt(), eqBandsMb.size)
                for (i in 0 until count) {
                    val level = eqBandsMb[i].coerceIn(minLevel, maxLevel).toShort()
                    eq.setBandLevel(i.toShort(), level)
                }
            }
        }
    }

    fun release() {
        runCatching { loudnessEnhancer?.release() }
        runCatching { equalizer?.release() }
        loudnessEnhancer = null
        equalizer = null
        currentSessionId = C.AUDIO_SESSION_ID_UNSET
    }
}
