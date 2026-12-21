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

object AlarmRingingController {
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null

    @Volatile
    var isRinging: Boolean = false
        private set

    fun start(context: Context, soundUriString: String?, vibrate: Boolean) {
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

        // Build ordered fallback URI list so sound plays even if custom URI fails
        val candidates = buildList<Uri> {
            soundUriString?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { Uri.parse(raw) }.getOrNull()?.let { add(it) }
            }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { add(it) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { add(it) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let { add(it) }
        }.distinct()

        var started = false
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

        isRinging = started || vibrate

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
    }

    fun stop() {
        isRinging = false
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
}
