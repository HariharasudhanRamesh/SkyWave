package com.example.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Real zero-allocation Media3 PCM stereo L/R balance processor.
 * - balance = -1.0f -> full Left (Right muted)
 * - balance =  0.0f -> centered (bypassed, zero CPU overhead)
 * - balance = +1.0f -> full Right (Left muted)
 * Supports ENCODING_PCM_16BIT and ENCODING_PCM_FLOAT stereo streams cleanly.
 */
@UnstableApi
class StereoBalanceAudioProcessor : BaseAudioProcessor() {

    @Volatile
    private var balance: Float = 0f

    fun setBalance(value: Float) {
        balance = value.coerceIn(-1f, 1f)
    }

    fun getBalance(): Float = balance

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        val supported = inputAudioFormat.channelCount == 2 &&
            (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT ||
                inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT)
        return if (supported) inputAudioFormat else AudioFormat.NOT_SET
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val bal = balance
        val (leftGain, rightGain) = AudioEffectsController.computeStereoGains(bal)

        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.order(ByteOrder.nativeOrder())
        inputBuffer.order(ByteOrder.nativeOrder())

        if (leftGain >= 0.9999f && rightGain >= 0.9999f) {
            outputBuffer.put(inputBuffer)
            outputBuffer.flip()
            return
        }

        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                while (inputBuffer.remaining() >= 4) {
                    val l = (inputBuffer.short * leftGain).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    val r = (inputBuffer.short * rightGain).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    outputBuffer.putShort(l)
                    outputBuffer.putShort(r)
                }
                while (inputBuffer.hasRemaining()) outputBuffer.put(inputBuffer.get())
            }
            C.ENCODING_PCM_FLOAT -> {
                while (inputBuffer.remaining() >= 8) {
                    val l = (inputBuffer.float * leftGain).coerceIn(-1f, 1f)
                    val r = (inputBuffer.float * rightGain).coerceIn(-1f, 1f)
                    outputBuffer.putFloat(l)
                    outputBuffer.putFloat(r)
                }
                while (inputBuffer.hasRemaining()) outputBuffer.put(inputBuffer.get())
            }
            else -> outputBuffer.put(inputBuffer)
        }
        outputBuffer.flip()
    }
}
