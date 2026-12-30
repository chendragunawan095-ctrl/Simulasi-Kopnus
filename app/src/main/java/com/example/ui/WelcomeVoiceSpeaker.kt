package com.example.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

/**
 * On-device Indonesian Text-to-Speech helper that greets the AO by first name
 * after a successful local login (e.g. "cendra070" -> "Selamat datang, Cendra").
 * Prefers an installed Indonesian female voice when available.
 */
class WelcomeVoiceSpeaker(context: Context) {

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    private var pendingMessage: String? = null

    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureIndonesianFemaleVoice()
                isReady = true
                val queued = pendingMessage
                pendingMessage = null
                if (!queued.isNullOrBlank()) {
                    speakNow(queued)
                }
            }
        }
    }

    private fun configureIndonesianFemaleVoice() {
        val engine = tts ?: return
        val idLocale = Locale.forLanguageTag("id-ID")
        val langResult = engine.setLanguage(idLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.language = Locale.forLanguageTag("id")
        }

        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val indonesianVoices = voices.filter { voice ->
            voice.locale?.language.equals("id", ignoreCase = true) ||
                voice.name.startsWith("id-", ignoreCase = true) ||
                voice.name.contains("indonesian", ignoreCase = true)
        }

        val bestFemaleVoice = pickBestFemaleVoice(indonesianVoices)
        if (bestFemaleVoice != null) {
            engine.voice = bestFemaleVoice
            engine.setPitch(1.03f)
            engine.setSpeechRate(0.96f)
        } else {
            // Gentle warmer pitch fallback when OEM doesn't label voice gender explicitly
            engine.setPitch(1.12f)
            engine.setSpeechRate(0.95f)
        }
    }

    private fun pickBestFemaleVoice(voices: List<Voice>): Voice? {
        if (voices.isEmpty()) return null
        val femaleTokens = listOf("idc", "female", "woman", "wanita", "dfz", "sari", "gadis", "f0", "w0")
        val maleTokens = listOf("idd", "male", "man", "pria", "m0")

        return voices
            .filterNot { it.isNetworkConnectionRequired && it.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true }
            .sortedByDescending { voice ->
                val name = voice.name.lowercase(Locale.US)
                var score = 0
                if (!voice.isNetworkConnectionRequired) score += 20
                if (femaleTokens.any { name.contains(it) }) score += 50
                if (maleTokens.any { name.contains(it) }) score -= 40
                score += (voice.quality / 100)
                score
            }
            .firstOrNull { voice ->
                val name = voice.name.lowercase(Locale.US)
                maleTokens.none { name.contains(it) }
            }
    }

    fun speakWelcome(username: String) {
        val spokenName = extractSpokenName(username)
        val message = "Selamat datang, $spokenName"
        if (isReady) {
            speakNow(message)
        } else {
            pendingMessage = message
        }
    }

    private fun speakNow(message: String) {
        runCatching {
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "ao_welcome_greeting")
        }
    }

    fun shutdown() {
        pendingMessage = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
    }

    companion object {
        /**
         * Turns usernames like "cendra070", "siti.rahma99", or "ANDI_12" into
         * a clean spoken first name ("Cendra", "Siti", "Andi").
         */
        fun extractSpokenName(username: String): String {
            val cleaned = username.trim()
            if (cleaned.isEmpty()) return "rekan"
            val firstToken = cleaned
                .split(Regex("[\\s._-]+"))
                .firstOrNull { token -> token.any { it.isLetter() } }
                ?: cleaned
            val lettersOnly = firstToken.takeWhile { it.isLetter() }
                .ifEmpty { firstToken.filter { it.isLetter() } }
            if (lettersOnly.isEmpty()) return "rekan"
            val lower = lettersOnly.lowercase(Locale.forLanguageTag("id-ID"))
            return lower.replaceFirstChar { it.titlecase(Locale.forLanguageTag("id-ID")) }
        }
    }
}
