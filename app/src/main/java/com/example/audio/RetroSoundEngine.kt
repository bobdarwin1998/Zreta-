package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure offline 32-bit retro PCM sound synthesizer.
 * Pre-computes crisp short 16-bit mono sound effect buffers in memory with zero external assets.
 */
class RetroSoundEngine {

    enum class Sfx {
        PULSE_SHOT,
        SCATTER_SHOT,
        RAIL_SHOT,
        ENEMY_SHOT,
        ENEMY_HIT,
        EXPLOSION,
        JET_THRUST,
        DASH,
        PICKUP,
        RESCUE,
        RALLY_WHISTLE,
        PLAYER_HURT,
        VICTORY,
        DEFEAT,
        UI_CLICK
    }

    @Volatile
    var enabled: Boolean = true

    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val buffers: Map<Sfx, ShortArray> by lazy { buildAllBuffers() }
    private val lastPlayTime = HashMap<Sfx, Long>()

    fun play(sfx: Sfx) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        val minInterval = when (sfx) {
            Sfx.JET_THRUST -> 115L
            Sfx.ENEMY_HIT -> 45L
            Sfx.ENEMY_SHOT -> 90L
            Sfx.PULSE_SHOT -> 55L
            else -> 35L
        }
        synchronized(lastPlayTime) {
            val prev = lastPlayTime[sfx] ?: 0L
            if (now - prev < minInterval) return
            lastPlayTime[sfx] = now
        }
        val pcm = buffers[sfx] ?: return
        scope.launch {
            playPcm(pcm)
        }
    }

    private fun playPcm(pcm: ShortArray) {
        var track: AudioTrack? = null
        try {
            val byteLen = pcm.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(byteLen)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return
            }
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = (pcm.size * 1000L / sampleRate) + 45L
            Thread.sleep(durationMs)
        } catch (_: Throwable) {
            // Gracefully ignore audio errors on restricted/headless environments
        } finally {
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }

    private fun buildAllBuffers(): Map<Sfx, ShortArray> = mapOf(
        Sfx.PULSE_SHOT to synthSweep(0.09f, 920f, 260f, 0.26f, square = true),
        Sfx.SCATTER_SHOT to synthNoiseBurst(0.16f, 0.34f, lowFreq = 190f),
        Sfx.RAIL_SHOT to synthSweep(0.24f, 1650f, 180f, 0.32f, square = true),
        Sfx.ENEMY_SHOT to synthSweep(0.08f, 520f, 170f, 0.16f, square = true),
        Sfx.ENEMY_HIT to synthSweep(0.055f, 340f, 110f, 0.22f, square = false),
        Sfx.EXPLOSION to synthNoiseBurst(0.36f, 0.42f, lowFreq = 75f),
        Sfx.JET_THRUST to synthFilteredThrust(0.13f, 0.10f),
        Sfx.DASH to synthSweep(0.16f, 280f, 820f, 0.24f, square = false),
        Sfx.PICKUP to synthArpeggio(floatArrayOf(523f, 659f, 784f), 0.06f, 0.24f),
        Sfx.RESCUE to synthArpeggio(floatArrayOf(523f, 659f, 784f, 1046f), 0.085f, 0.28f),
        Sfx.RALLY_WHISTLE to synthArpeggio(floatArrayOf(880f, 1174f), 0.08f, 0.22f),
        Sfx.PLAYER_HURT to synthSweep(0.18f, 210f, 70f, 0.36f, square = true),
        Sfx.VICTORY to synthArpeggio(floatArrayOf(392f, 523f, 659f, 784f, 1046f), 0.11f, 0.30f),
        Sfx.DEFEAT to synthArpeggio(floatArrayOf(392f, 349f, 311f, 233f), 0.15f, 0.28f),
        Sfx.UI_CLICK to synthSweep(0.045f, 740f, 980f, 0.16f, square = false)
    )

    private fun synthSweep(
        durationSec: Float,
        startHz: Float,
        endHz: Float,
        gain: Float,
        square: Boolean
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val wave = if (square) {
                if (sin(phase) >= 0) 0.85f else -0.85f
            } else {
                sin(phase).toFloat()
            }
            val env = exp(-3.8 * t).toFloat()
            out[i] = (wave * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthNoiseBurst(durationSec: Float, gain: Float, lowFreq: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val rng = Random(42)
        var phase = 0.0
        var smooth = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val rawNoise = rng.nextFloat() * 2f - 1f
            smooth = smooth * 0.62f + rawNoise * 0.38f
            phase += 2.0 * PI * (lowFreq * (1f - t * 0.55f)) / sampleRate
            val boom = sin(phase).toFloat() * 0.55f
            val env = exp(-4.2 * t).toFloat()
            val sample = (smooth * 0.7f + boom) * env * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthFilteredThrust(durationSec: Float, gain: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val rng = Random(7)
        var lp = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = sin(PI * t).toFloat()
            val n = rng.nextFloat() * 2f - 1f
            lp = lp * 0.78f + n * 0.22f
            out[i] = (lp * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthArpeggio(notes: FloatArray, noteSec: Float, gain: Float): ShortArray {
        val perNote = (sampleRate * noteSec).toInt().coerceAtLeast(1)
        val out = ShortArray(perNote * notes.size)
        for (n in notes.indices) {
            val freq = notes[n]
            var phase = 0.0
            for (i in 0 until perNote) {
                val t = i.toFloat() / perNote
                phase += 2.0 * PI * freq / sampleRate
                val s = sin(phase).toFloat()
                val sq = if (s >= 0) 0.55f else -0.55f
                val env = (1f - t * 0.72f)
                val valSample = ((s * 0.5f + sq * 0.5f) * env * gain * Short.MAX_VALUE).toInt()
                out[n * perNote + i] = valSample.coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }
}
