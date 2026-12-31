package com.vm.utilities.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import java.util.Locale

object AlarmRingingController {
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var tts: TextToSpeech? = null

    @Volatile
    var isRinging: Boolean = false
        private set

    fun start(
        context: Context,
        soundUriString: String?,
        vibrate: Boolean,
        voiceAlertText: String? = null,
        voiceLangTag: String = "hi",
        playTone: Boolean = voiceAlertText.isNullOrBlank()
    ) {
        stop()
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager = am

        // Acquire short partial wake lock so audio continues even when screen is off
        runCatching {
            val pm = appCtx.getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "vm_utilities:alarm_ring").apply {
                setReferenceCounted(false)
                acquire(10 * 60_000L)
            }
        }

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val fr = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attrs)
            .build()
        focusRequest = fr
        runCatching { am.requestAudioFocus(fr) }

        val shouldPlayVoice = !voiceAlertText.isNullOrBlank()
        val shouldPlayTone = playTone && !shouldPlayVoice
        var started = false
        if (shouldPlayTone) {
            // Build ordered fallback URI list so sound plays even if custom URI fails
            val candidates = buildList<Uri> {
                soundUriString?.takeIf { it.isNotBlank() }?.let { raw ->
                    runCatching { Uri.parse(raw) }.getOrNull()?.let { add(it) }
                }
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { add(it) }
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { add(it) }
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let { add(it) }
            }.distinct()

            for (uri in candidates) {
                val ok = runCatching {
                    val mp = MediaPlayer()
                    mp.setAudioAttributes(attrs)
                    mp.setDataSource(appCtx, uri)
                    mp.isLooping = true
                    mp.setVolume(1.0f, 1.0f)
                    mp.prepare()
                    mp.start()
                    mediaPlayer = mp
                    true
                }.getOrDefault(false)
                if (ok) {
                    started = true
                    break
                }
            }
        }

        isRinging = started || vibrate || !voiceAlertText.isNullOrBlank()

        if (vibrate) {
            runCatching {
                val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vm.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appCtx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                vibrator = vib
                val pattern = longArrayOf(0, 600, 400)
                vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
            }
        }

        if (!voiceAlertText.isNullOrBlank()) {
            speakAlert(appCtx, voiceAlertText, voiceLangTag, attrs)
        }
    }

    private fun speakAlert(appCtx: Context, message: String, langTag: String, attrs: AudioAttributes) {
        runCatching {
            val targetLocale = if (langTag == "hi") Locale("hi", "IN") else Locale.ENGLISH
            var engine: TextToSpeech? = null
            engine = TextToSpeech(appCtx) { status ->
                if (status != TextToSpeech.SUCCESS) return@TextToSpeech
                runCatching {
                    val e = engine ?: return@runCatching
                    e.setAudioAttributes(attrs)
                    val langRes = e.setLanguage(targetLocale)
                    if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                        e.setLanguage(Locale.getDefault())
                    }
                    e.setSpeechRate(0.95f)
                    e.speak(message, TextToSpeech.QUEUE_FLUSH, null, "vm_battery_voice_alert")
                }
            }
            tts = engine
        }
    }

    fun stop() {
        isRinging = false
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
        vibrator = null
        focusRequest?.let { req -> runCatching { audioManager?.abandonAudioFocusRequest(req) } }
        focusRequest = null
        runCatching {
            wakeLock?.let { wl -> if (wl.isHeld) wl.release() }
        }
        wakeLock = null
    }

    private var previewTts: TextToSpeech? = null

    fun testVoice(context: Context, message: String, langTag: String, onStatus: (Boolean) -> Unit = {}) {
        runCatching {
            previewTts?.stop()
            previewTts?.shutdown()
        }
        val appCtx = context.applicationContext
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val targetLocale = if (langTag == "hi") Locale("hi", "IN") else Locale.ENGLISH
        runCatching {
            var engine: TextToSpeech? = null
            engine = TextToSpeech(appCtx) { status ->
                if (status != TextToSpeech.SUCCESS) {
                    onStatus(false)
                    return@TextToSpeech
                }
                val ok = runCatching {
                    val e = engine ?: return@runCatching false
                    e.setAudioAttributes(attrs)
                    val res = e.setLanguage(targetLocale)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        e.setLanguage(Locale.getDefault())
                    }
                    e.setSpeechRate(0.95f)
                    e.speak(message, TextToSpeech.QUEUE_FLUSH, null, "vm_voice_preview")
                    true
                }.getOrDefault(false)
                onStatus(ok)
            }
            previewTts = engine
        }.onFailure { onStatus(false) }
    }
}
