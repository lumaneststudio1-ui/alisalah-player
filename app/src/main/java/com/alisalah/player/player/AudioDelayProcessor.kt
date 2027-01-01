package com.alisalah.player.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.min

/**
 * معالج صوت لتأخير مسار الصوت (0..2000 مللي ثانية) لمزامنته مع الصورة، يعمل مباشرةً أثناء التشغيل.
 */
@OptIn(UnstableApi::class)
class AudioDelayProcessor : BaseAudioProcessor() {
    @Volatile
    var delayMs: Int = 0
        set(value) {
            field = value.coerceIn(0, MAX_DELAY_MS)
        }

    private var bytesPerFrame: Int = 0
    private var sampleRate: Int = 0
    private var configuredDelayMs: Int = 0
    private var ringBuffer: ByteArray = ByteArray(0)
    private var ringIndex: Int = 0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val bpf = when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> inputAudioFormat.channelCount * 2
            C.ENCODING_PCM_FLOAT -> inputAudioFormat.channelCount * 4
            else -> return AudioProcessor.AudioFormat.NOT_SET
        }
        if (inputAudioFormat.sampleRate <= 0 || bpf <= 0) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRate = inputAudioFormat.sampleRate
        bytesPerFrame = bpf
        rebuildBuffer(delayMs)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val desired = delayMs
        if (desired != configuredDelayMs) {
            rebuildBuffer(desired)
        }

        val out = replaceOutputBuffer(remaining)
        val ring = ringBuffer
        if (ring.isEmpty()) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        val ringLen = ring.size
        var idx = ringIndex
        var left = remaining
        val tmp = ByteArray(min(remaining, 16 * 1024))
        while (left > 0) {
            val chunk = min(left, tmp.size)
            inputBuffer.get(tmp, 0, chunk)
            for (i in 0 until chunk) {
                val delayed = ring[idx]
                ring[idx] = tmp[i]
                tmp[i] = delayed
                idx++
                if (idx == ringLen) idx = 0
            }
            out.put(tmp, 0, chunk)
            left -= chunk
        }
        ringIndex = idx
        out.flip()
    }

    @Suppress("DEPRECATION")
    override fun onFlush() {
        ringBuffer.fill(0)
        ringIndex = 0
    }

    override fun onReset() {
        ringBuffer = ByteArray(0)
        ringIndex = 0
        configuredDelayMs = 0
        sampleRate = 0
        bytesPerFrame = 0
    }

    private fun rebuildBuffer(targetDelayMs: Int) {
        configuredDelayMs = targetDelayMs
        ringIndex = 0
        if (targetDelayMs <= 0 || sampleRate <= 0 || bytesPerFrame <= 0) {
            ringBuffer = ByteArray(0)
            return
        }
        val frames = (sampleRate.toLong() * targetDelayMs / 1000L).toInt().coerceAtLeast(1)
        val totalBytes = (frames.toLong() * bytesPerFrame).coerceAtMost(MAX_BUFFER_BYTES.toLong()).toInt()
        val alignedBytes = totalBytes - (totalBytes % bytesPerFrame)
        ringBuffer = if (alignedBytes > 0) ByteArray(alignedBytes) else ByteArray(0)
    }

    companion object {
        const val MAX_DELAY_MS = 2000
        private const val MAX_BUFFER_BYTES = 4 * 1024 * 1024
    }
}
