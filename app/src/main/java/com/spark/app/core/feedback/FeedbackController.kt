package com.spark.app.core.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import com.spark.app.data.local.SparkPreferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Unified haptic and lightweight sound feedback controller bound to user DataStore preferences.
 */
interface FeedbackController {
    fun performLightClick(view: View? = null)
    fun performWheelTick(view: View? = null)
    fun performSuccess(view: View? = null)
}

/**
 * No-op implementation for Compose Previews and unit tests.
 */
object NoOpFeedbackController : FeedbackController {
    override fun performLightClick(view: View?) = Unit
    override fun performWheelTick(view: View?) = Unit
    override fun performSuccess(view: View?) = Unit
}

@Singleton
class AndroidFeedbackController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesDataStore: SparkPreferencesDataStore,
) : FeedbackController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val hapticsEnabled = AtomicBoolean(true)
    private val soundEnabled = AtomicBoolean(true)

    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    init {
        scope.launch {
            preferencesDataStore.hapticsEnabled.collect { enabled ->
                hapticsEnabled.set(enabled)
            }
        }
        scope.launch {
            preferencesDataStore.soundEnabled.collect { enabled ->
                soundEnabled.set(enabled)
            }
        }
    }

    override fun performLightClick(view: View?) {
        if (hapticsEnabled.get()) {
            triggerLightClickHaptic(view)
        }
        if (canPlaySound()) {
            runCatching {
                audioManager?.playSoundEffect(SoundEffectConstants.CLICK)
            }
        }
    }

    override fun performWheelTick(view: View?) {
        if (hapticsEnabled.get()) {
            triggerWheelTickHaptic(view)
        }
        if (canPlaySound()) {
            runCatching {
                audioManager?.playSoundEffect(SoundEffectConstants.NAVIGATION_UP)
            }
        }
    }

    override fun performSuccess(view: View?) {
        if (hapticsEnabled.get()) {
            triggerSuccessHaptic(view)
        }
        if (canPlaySound()) {
            scope.launch(Dispatchers.Default) {
                playSuccessChime()
            }
        }
    }

    private fun triggerLightClickHaptic(view: View?) {
        runCatching {
            val handled = view?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) == true
            if (!handled) {
                vibrateEffect(
                    predefinedEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        VibrationEffect.EFFECT_CLICK
                    } else {
                        null
                    },
                    fallbackDurationMs = 12L,
                    fallbackAmplitude = 90,
                )
            }
        }
    }

    private fun triggerWheelTickHaptic(view: View?) {
        runCatching {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                HapticFeedbackConstants.TEXT_HANDLE_MOVE
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            val handled = view?.performHapticFeedback(constant) == true
            if (!handled) {
                vibrateEffect(
                    predefinedEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        VibrationEffect.EFFECT_TICK
                    } else {
                        null
                    },
                    fallbackDurationMs = 8L,
                    fallbackAmplitude = 65,
                )
            }
        }
    }

    private fun triggerSuccessHaptic(view: View?) {
        runCatching {
            val handled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view?.performHapticFeedback(HapticFeedbackConstants.CONFIRM) == true
            } else {
                false
            }
            if (!handled) {
                val v = vibrator?.takeIf { it.hasVibrator() } ?: return
                val waveform = VibrationEffect.createWaveform(
                    longArrayOf(0L, 18L, 45L, 28L),
                    intArrayOf(0, 140, 0, 220),
                    -1,
                )
                v.vibrate(waveform)
            }
        }
    }

    private fun vibrateEffect(
        predefinedEffect: Int?,
        fallbackDurationMs: Long,
        fallbackAmplitude: Int,
    ) {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        val effect = if (predefinedEffect != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            VibrationEffect.createPredefined(predefinedEffect)
        } else {
            VibrationEffect.createOneShot(fallbackDurationMs, fallbackAmplitude)
        }
        v.vibrate(effect)
    }

    private fun canPlaySound(): Boolean {
        if (!soundEnabled.get()) return false
        val manager = audioManager ?: return false
        return manager.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    /**
     * Synthesizes a subtle two-note ascending chime (C6 -> G6) using AudioTrack.
     * Wrapped in runCatching so devices without audio output or in restricted states never crash.
     */
    private fun playSuccessChime() {
        runCatching {
            val sampleRate = 22050
            val noteDurationSec = 0.085
            val noteSamples = (sampleRate * noteDurationSec).toInt()
            val totalSamples = noteSamples * 2
            val pcm = ShortArray(totalSamples)

            val firstFreq = 1046.50 // C6
            val secondFreq = 1567.98 // G6

            for (i in 0 until noteSamples) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 28.0)
                val sample = sin(2.0 * PI * firstFreq * t) * env * 0.25
                pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            for (i in 0 until noteSamples) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 22.0)
                val sample = sin(2.0 * PI * secondFreq * t) * env * 0.28
                pcm[noteSamples + i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }

            val bufferBytes = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(210L)
                track.stop()
            } finally {
                track.release()
            }
        }
    }
}
