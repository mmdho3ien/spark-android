package com.spark.app.core.feedback

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.spark.app.data.local.SparkPreferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Unified haptic and custom SoundPool SFX feedback controller bound to user DataStore preferences.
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

    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    private val soundPool: SoundPool? = runCatching {
        SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
            .apply {
                setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) {
                        loadedSoundIds.add(sampleId)
                    }
                }
            }
    }.getOrNull()

    private val clickSoundId: Int = loadOptionalRawSound(RAW_SFX_CLICK)
    private val tickSoundId: Int = loadOptionalRawSound(RAW_SFX_TICK)
    private val successSoundId: Int = loadOptionalRawSound(RAW_SFX_SUCCESS)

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
        playLoadedSound(clickSoundId)
    }

    override fun performWheelTick(view: View?) {
        if (hapticsEnabled.get()) {
            triggerWheelTickHaptic(view)
        }
        playLoadedSound(tickSoundId)
    }

    override fun performSuccess(view: View?) {
        if (hapticsEnabled.get()) {
            triggerSuccessHaptic(view)
        }
        playLoadedSound(successSoundId)
    }

    /**
     * Resolves optional `res/raw/<name>` files at runtime so custom user SFX can be dropped in
     * without compile-time failures, gracefully no-oping when absent.
     */
    @SuppressLint("DiscouragedApi")
    private fun loadOptionalRawSound(rawResourceName: String): Int {
        val pool = soundPool ?: return SOUND_UNAVAILABLE
        return runCatching {
            val resId = context.resources.getIdentifier(rawResourceName, "raw", context.packageName)
            if (resId != 0) {
                pool.load(context, resId, 1)
            } else {
                SOUND_UNAVAILABLE
            }
        }.getOrDefault(SOUND_UNAVAILABLE)
    }

    private fun playLoadedSound(soundId: Int) {
        if (soundId == SOUND_UNAVAILABLE) return
        if (!canPlaySound()) return
        if (!loadedSoundIds.contains(soundId)) return
        runCatching {
            soundPool?.play(soundId, 1f, 1f, 1, 0, 1f)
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

    private companion object {
        const val SOUND_UNAVAILABLE = 0
        const val RAW_SFX_CLICK = "sfx_click"
        const val RAW_SFX_TICK = "sfx_tick"
        const val RAW_SFX_SUCCESS = "sfx_success"
    }
}
