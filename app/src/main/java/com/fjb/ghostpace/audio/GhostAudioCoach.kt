package com.fjb.ghostpace.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlin.math.abs

class GhostAudioCoach(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isInitialized = false
    var isEnabled: Boolean = true

    private var lastAnnouncedKm = 0
    private var hasAnnouncedOvertake = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.forLanguageTag("es-ES"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                // Fallback to default locale
                tts?.setLanguage(Locale.getDefault())
            }
            tts?.setSpeechRate(1.05f) // Slightly faster pace for workout cues
            tts?.setPitch(1.0f)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                tts?.setAudioAttributes(attributes)
            }
            isInitialized = true
        }
    }

    fun reset() {
        lastAnnouncedKm = 0
        hasAnnouncedOvertake = false
    }

    fun speak(text: String) {
        if (!isEnabled || !isInitialized || tts == null) return
        val utteranceId = "GHOST_COACH_${System.currentTimeMillis()}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            tts?.speak(text, TextToSpeech.QUEUE_ADD, null, utteranceId)
        } else {
            tts?.speak(text, TextToSpeech.QUEUE_ADD, null)
        }
    }

    fun announceStart(hasGhost: Boolean, ghostTitle: String?) {
        if (hasGhost && !ghostTitle.isNullOrEmpty()) {
            speak("Duelo iniciado en $ghostTitle. A la caza de tu fantasma.")
        } else {
            speak("Entrenamiento iniciado. ¡Que tengas una excelente carrera!")
        }
    }

    fun checkAndAnnounceKm(distanceMeters: Float, avgPaceSec: Long, ghostDeltaMeters: Float, hasGhost: Boolean) {
        val currentKm = (distanceMeters / 1000f).toInt()
        if (currentKm > lastAnnouncedKm && currentKm > 0) {
            lastAnnouncedKm = currentKm

            val min = avgPaceSec / 60
            val sec = avgPaceSec % 60
            val paceText = if (avgPaceSec in 1..3600) "$min minutos $sec segundos" else "ritmo no disponible"

            val message = StringBuilder("Kilómetro $currentKm completado. Ritmo medio: $paceText por kilómetro. ")

            if (hasGhost) {
                val deltaInt = abs(ghostDeltaMeters.toInt())
                if (ghostDeltaMeters >= 0) {
                    message.append("¡Excelente! Vas $deltaInt metros por delante de tu fantasma.")
                } else {
                    message.append("Tu fantasma va $deltaInt metros adelante. ¡Aumenta la cadencia!")
                }
            }

            speak(message.toString())
        }
    }

    fun checkOvertake(ghostDeltaMeters: Float, hasGhost: Boolean) {
        if (hasGhost && !hasAnnouncedOvertake && ghostDeltaMeters > 5f) {
            hasAnnouncedOvertake = true
            speak("¡Has rebasado a tu fantasma! Mantén el ritmo.")
        } else if (hasGhost && hasAnnouncedOvertake && ghostDeltaMeters < -10f) {
            // Can trigger again if runner falls behind and overtakes again later
            hasAnnouncedOvertake = false
        }
    }

    fun announceFinish(ghostBeat: Boolean, totalKm: Float) {
        val kmText = String.format(Locale.getDefault(), "%.1f", totalKm)
        if (ghostBeat) {
            speak("¡Carrera finalizada! ¡Derrotaste a tu fantasma en $kmText kilómetros! Récord superado.")
        } else {
            speak("Carrera finalizada. $kmText kilómetros completados. ¡Gran esfuerzo!")
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        tts = null
        isInitialized = false
    }
}
