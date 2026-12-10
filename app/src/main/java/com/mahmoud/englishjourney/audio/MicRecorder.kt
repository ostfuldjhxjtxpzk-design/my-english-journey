package com.mahmoud.englishjourney.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/**
 * Raw microphone capture for the pronunciation check: 16 kHz mono PCM16, which is what the
 * offline recognizer expects. Nothing is sent anywhere; the samples never leave the phone.
 *
 * Silence handling is a plain energy gate, not a speech detector pretending to be one: it counts
 * how many milliseconds were actually voiced so the scorer can say "I did not hear you" instead
 * of scoring noise as a wrong answer.
 */
data class Recording(
    val pcm: ShortArray,
    val voicedMs: Int,
    val peak: Int,
    val error: String?
)

class MicRecorder {

    companion object {
        const val SAMPLE_RATE = 16000
        private const val FRAME_MS = 20
    }

    @SuppressLint("MissingPermission")
    suspend fun record(maxMs: Int = 5000, trailingSilenceMs: Int = 900): Recording =
        withContext(Dispatchers.IO) {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                return@withContext Recording(
                    ShortArray(0), 0, 0,
                    "الجهاز مش بيسمح بتسجيل الصوت (getMinBufferSize رجع $minBuf)"
                )
            }
            val recorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBuf, SAMPLE_RATE / 2)
                )
            } catch (t: Throwable) {
                return@withContext Recording(ShortArray(0), 0, 0, "مش قادر أفتح الميكروفون: ${t.message}")
            }
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return@withContext Recording(ShortArray(0), 0, 0, "الميكروفون مش راضي يشتغل على الجهاز ده")
            }

            val frameSamples = SAMPLE_RATE * FRAME_MS / 1000
            val frame = ShortArray(frameSamples)
            val collected = ArrayList<Short>(SAMPLE_RATE * maxMs / 1000)
            var voicedMs = 0
            var silentRunMs = 0
            var elapsedMs = 0
            var peak = 0
            val noiseSamples = ArrayList<Double>()
            var noiseFloor = 0.0

            try {
                recorder.startRecording()
                while (elapsedMs < maxMs) {
                    val n = recorder.read(frame, 0, frame.size)
                    if (n <= 0) break
                    var sum = 0.0
                    for (i in 0 until n) {
                        val v = frame[i].toInt()
                        sum += (v * v).toDouble()
                        val a = if (v < 0) -v else v
                        if (a > peak) peak = a
                        collected.add(frame[i])
                    }
                    val rms = sqrt(sum / n)
                    elapsedMs += FRAME_MS
                    if (elapsedMs <= 300) {
                        noiseSamples.add(rms)
                        noiseFloor = noiseSamples.average()
                        continue
                    }
                    val threshold = maxOf(320.0, noiseFloor * 2.4)
                    if (rms > threshold) {
                        voicedMs += FRAME_MS
                        silentRunMs = 0
                    } else {
                        silentRunMs += FRAME_MS
                    }
                    if (voicedMs >= 240 && silentRunMs >= trailingSilenceMs) break
                }
            } catch (t: Throwable) {
                return@withContext Recording(ShortArray(0), 0, 0, "التسجيل وقف: ${t.message}")
            } finally {
                try { recorder.stop() } catch (t: Throwable) { }
                recorder.release()
            }

            Recording(collected.toShortArray(), voicedMs, peak, null)
        }
}
