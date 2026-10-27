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

    private var lastAnnouncedStep = 0 // cada 500 m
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
        lastAnnouncedStep = 0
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

    fun speak(text: String, force: Boolean = false) {
        if (!isEnabled || !isInitialized || tts == null) return
        if (!force && tts?.isSpeaking == true) return
        val utteranceId = "GHOST_COACH_${System.currentTimeMillis()}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            tts?.speak(text, TextToSpeech.QUEUE_ADD, null, utteranceId)
        } else {
            tts?.speak(text, TextToSpeech.QUEUE_ADD, null)
        }
    }


    fun announceGhostFinished(ghostBeat: Boolean) {
        speak(
            if (ghostBeat) "¡Le ganaste al fantasma! Ya terminó la ruta."
            else "El fantasma terminó la ruta. Sigue, tú puedes.",
            force = true
        )
    }

    fun announcePaceTrend(deltaSecPerKm: Float) {
        when {
            deltaSecPerKm > 10f -> speak("Bajaste el ritmo. Vamos, recupera el paso.")
            deltaSecPerKm < -10f -> speak("¡Muy bien, vas más rápido! Sigue así.")
        }
    }


    fun checkAndAnnounceKm(distanceMeters: Float, avgPaceSec: Long, ghostDeltaMeters: Float, hasGhost: Boolean) {
        val step = (distanceMeters / 500f).toInt()
        if (step == 0 || step <= lastAnnouncedStep) return
        lastAnnouncedStep = step

        val km = step / 2
        val distText = when {
            step % 2 == 0 -> "$km kilómetros"
            km == 0 -> "medio kilómetro"
            else -> "$km kilómetros y medio"
        }

        val message = StringBuilder("$distText. ")
        if (avgPaceSec in 1..3600) {
            message.append("Ritmo medio ${avgPaceSec / 60} minutos ${avgPaceSec % 60} segundos. ")
        }
        if (hasGhost) {
            val deltaInt = abs(ghostDeltaMeters.toInt())
            if (ghostDeltaMeters >= 0) {
                message.append("Vas $deltaInt metros por delante.")
            } else {
                message.append("Tu fantasma va $deltaInt metros adelante.")
            }
        }
        speak(message.toString())
    }

    fun announceStart(hasGhost: Boolean, ghostTitle: String?) {
        if (hasGhost && !ghostTitle.isNullOrEmpty()) {
            speak("Duelo iniciado en $ghostTitle. A la caza de tu fantasma.")
        } else {
            speak("Entrenamiento iniciado. ¡Que tengas una excelente carrera!")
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
            speak("¡Carrera finalizada! ¡Derrotaste a tu fantasma en $kmText kilómetros! Récord superado.",
                force = true)
        } else {
            speak("Carrera finalizada. $kmText kilómetros completados. ¡Gran esfuerzo!",
                force = true)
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
