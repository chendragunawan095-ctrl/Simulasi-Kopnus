package com.example.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * On-device Indonesian Text-to-Speech helper paired with a soft offline-synthesized
 * ringtone/chime melody (bell/marimba timbre via AudioTrack).
 *
 * - Login: warm ascending chime + female Indonesian voice "Selamat datang, <Nama>"
 * - Logout: gentle descending chime + female Indonesian voice "Terima kasih telah menggunakan aplikasi ini"
 */
class WelcomeVoiceSpeaker(context: Context) {

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    private var pendingSpeech: Pair<String, String>? = null

    @Volatile
    private var activeTrack: AudioTrack? = null

    private val isSpeaking = AtomicBoolean(false)
    private val playbackGeneration = AtomicInteger(0)
    private val isShutDown = AtomicBoolean(false)

    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (isShutDown.get()) return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                configureIndonesianFemaleVoice()
                attachUtteranceListener()
                isReady = true
                val queued = pendingSpeech
                pendingSpeech = null
                if (queued != null) {
                    speakNow(queued.first, queued.second)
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
            engine.setPitch(1.04f)
            engine.setSpeechRate(0.95f)
        } else {
            // Slightly warmer pitch fallback when OEM omits gender metadata
            engine.setPitch(1.13f)
            engine.setSpeechRate(0.94f)
        }
    }

    private fun attachUtteranceListener() {
        val engine = tts ?: return
        runCatching {
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    isSpeaking.set(true)
                }

                override fun onDone(utteranceId: String?) {
                    isSpeaking.set(false)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    isSpeaking.set(false)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    isSpeaking.set(false)
                }
            })
        }
    }

    private fun pickBestFemaleVoice(voices: List<Voice>): Voice? {
        if (voices.isEmpty()) return null
        val femaleTokens = listOf("idc", "female", "woman", "wanita", "dfz", "sari", "gadis", "f0", "w0")
        val maleTokens = listOf("idd", "male", "man", "pria", "m0")

        return voices
            .filterNot {
                it.isNetworkConnectionRequired &&
                    it.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true
            }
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
        if (isShutDown.get()) return
        val spokenName = extractSpokenName(username)
        val message = "Selamat datang, $spokenName"
        val gen = playbackGeneration.incrementAndGet()
        stopActiveChime()
        startChimeThread(
            gen = gen,
            notes = WELCOME_NOTES,
            totalDurationSec = 3.2,
            speakDelayMs = 340L,
            speechMessage = message,
            utteranceId = "ao_welcome_greeting"
        )
    }

    fun speakFarewell() {
        if (isShutDown.get()) return
        val message = "Terima kasih telah menggunakan aplikasi ini"
        val gen = playbackGeneration.incrementAndGet()
        stopActiveChime()
        startChimeThread(
            gen = gen,
            notes = FAREWELL_NOTES,
            totalDurationSec = 3.8,
            speakDelayMs = 300L,
            speechMessage = message,
            utteranceId = "ao_farewell_greeting"
        )
    }

    private fun enqueueOrSpeak(message: String, utteranceId: String) {
        if (isShutDown.get()) return
        if (isReady) {
            speakNow(message, utteranceId)
        } else {
            pendingSpeech = message to utteranceId
        }
    }

    private fun speakNow(message: String, utteranceId: String) {
        runCatching {
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    private fun stopActiveChime() {
        val track = activeTrack
        activeTrack = null
        if (track != null) {
            runCatching {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
        }
    }

    /**
     * Synthesizes a gentle bell/marimba corporate ringtone bed completely offline
     * and smoothly ducks the melody while the Indonesian voice is speaking so
     * the voice remains clear and pleasant.
     */
    private fun startChimeThread(
        gen: Int,
        notes: List<ChimeNote>,
        totalDurationSec: Double,
        speakDelayMs: Long,
        speechMessage: String,
        utteranceId: String
    ) {
        val thread = Thread {
            val sampleRate = 22050
            val totalSamples = (sampleRate * totalDurationSec).toInt()
            val pcm = synthesizeChimePcm(sampleRate, totalSamples, notes)
            val byteSize = pcm.size * 2

            if (isShutDown.get() || playbackGeneration.get() != gen) return@Thread

            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, byteSize.coerceAtMost(sampleRate * 2)))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull()

            // Trigger TTS after slight musical intro even if AudioTrack cannot open
            var speechTriggered = false
            val triggerTimeMs = System.currentTimeMillis() + speakDelayMs

            if (track == null) {
                if (playbackGeneration.get() == gen && !isShutDown.get()) {
                    try {
                        Thread.sleep(speakDelayMs)
                    } catch (_: InterruptedException) {
                        return@Thread
                    }
                    if (playbackGeneration.get() == gen && !isShutDown.get()) {
                        enqueueOrSpeak(speechMessage, utteranceId)
                    }
                }
                return@Thread
            }

            activeTrack = track
            val chunkSamples = 1024
            var offset = 0
            var currentGain = 0.65f
            try {
                track.play()
                while (offset < pcm.size && playbackGeneration.get() == gen && !isShutDown.get()) {
                    if (!speechTriggered && System.currentTimeMillis() >= triggerTimeMs) {
                        speechTriggered = true
                        enqueueOrSpeak(speechMessage, utteranceId)
                    }

                    // Smoothly duck background chime while TTS speaks so voice stays crisp
                    val targetGain = when {
                        isSpeaking.get() -> 0.24f
                        speechTriggered && offset < pcm.size * 0.72 -> 0.34f
                        else -> 0.62f
                    }
                    currentGain += (targetGain - currentGain) * 0.18f

                    val end = (offset + chunkSamples).coerceAtMost(pcm.size)
                    val chunk = ShortArray(end - offset)
                    for (i in offset until end) {
                        chunk[i - offset] = (pcm[i] * currentGain).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                    val written = track.write(chunk, 0, chunk.size)
                    if (written < 0) break
                    offset = end
                }
                if (!speechTriggered && playbackGeneration.get() == gen && !isShutDown.get()) {
                    enqueueOrSpeak(speechMessage, utteranceId)
                }
            } catch (_: Throwable) {
                // Keep UI responsive even if audio subsystem refuses playback
            } finally {
                if (activeTrack === track) {
                    activeTrack = null
                }
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
        thread.isDaemon = true
        thread.name = "KopnusChimePlayer-$gen"
        thread.start()
    }

    private fun synthesizeChimePcm(
        sampleRate: Int,
        totalSamples: Int,
        notes: List<ChimeNote>
    ): ShortArray {
        val mix = DoubleArray(totalSamples)
        for (note in notes) {
            val startIdx = (note.startSec * sampleRate).toInt().coerceAtLeast(0)
            val noteSamples = (note.durationSec * sampleRate).toInt().coerceAtLeast(1)
            val endIdx = (startIdx + noteSamples).coerceAtMost(totalSamples)
            val attackSamples = (0.014 * sampleRate).coerceAtLeast(1.0)
            val twoPi = 2.0 * PI

            for (i in startIdx until endIdx) {
                val localIdx = i - startIdx
                val t = localIdx.toDouble() / sampleRate.toDouble()
                val attack = if (localIdx < attackSamples) localIdx / attackSamples else 1.0
                val decay = exp(-note.decayRate * t)
                // Soft warm bell/marimba synthesis: fundamental + mellow 2nd & subtle 3rd harmonic
                val wave = 0.72 * sin(twoPi * note.freqHz * t) +
                    0.20 * sin(twoPi * note.freqHz * 2.0 * t) * exp(-2.5 * t) +
                    0.08 * sin(twoPi * note.freqHz * 3.0 * t) * exp(-5.0 * t)
                mix[i] += wave * attack * decay * note.amplitude
            }
        }

        // Smooth master fade-out on last 280ms to avoid clicks
        val fadeOutSamples = (0.28 * sampleRate).toInt().coerceAtMost(totalSamples / 3)
        val fadeStart = totalSamples - fadeOutSamples
        for (i in fadeStart until totalSamples) {
            val frac = (totalSamples - i).toDouble() / fadeOutSamples.toDouble()
            mix[i] *= frac
        }

        val out = ShortArray(totalSamples)
        val peak = mix.maxOfOrNull { kotlin.math.abs(it) }?.takeIf { it > 0.001 } ?: 1.0
        val norm = 0.72 / maxOf(peak, 0.72)
        for (i in 0 until totalSamples) {
            out[i] = (mix[i] * norm * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    fun shutdown() {
        isShutDown.set(true)
        playbackGeneration.incrementAndGet()
        pendingSpeech = null
        stopActiveChime()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
    }

    private data class ChimeNote(
        val freqHz: Double,
        val startSec: Double,
        val durationSec: Double,
        val amplitude: Double,
        val decayRate: Double = 2.6
    )

    companion object {
        // Ascending warm major-9th welcome chime (C5–E5–G5–B5–D6–G5–C6 chord bed)
        private val WELCOME_NOTES = listOf(
            ChimeNote(freqHz = 523.25, startSec = 0.00, durationSec = 1.80, amplitude = 0.42, decayRate = 2.1), // C5
            ChimeNote(freqHz = 659.25, startSec = 0.12, durationSec = 1.70, amplitude = 0.36, decayRate = 2.2), // E5
            ChimeNote(freqHz = 783.99, startSec = 0.24, durationSec = 1.80, amplitude = 0.38, decayRate = 2.1), // G5
            ChimeNote(freqHz = 987.77, startSec = 0.36, durationSec = 1.60, amplitude = 0.28, decayRate = 2.5), // B5
            ChimeNote(freqHz = 1046.50, startSec = 0.50, durationSec = 2.10, amplitude = 0.32, decayRate = 1.9), // C6
            // Gentle lingering soft pad chord under the spoken greeting
            ChimeNote(freqHz = 392.00, startSec = 0.90, durationSec = 2.10, amplitude = 0.16, decayRate = 1.5), // G4
            ChimeNote(freqHz = 523.25, startSec = 0.95, durationSec = 2.10, amplitude = 0.18, decayRate = 1.5), // C5
            ChimeNote(freqHz = 659.25, startSec = 1.45, durationSec = 1.70, amplitude = 0.15, decayRate = 1.8)  // E5
        )

        // Serene descending farewell chime (E6–C6–G5–E5–C5 with warm pad)
        private val FAREWELL_NOTES = listOf(
            ChimeNote(freqHz = 1046.50, startSec = 0.00, durationSec = 1.60, amplitude = 0.36, decayRate = 2.2), // C6
            ChimeNote(freqHz = 987.77, startSec = 0.18, durationSec = 1.40, amplitude = 0.26, decayRate = 2.4),  // B5
            ChimeNote(freqHz = 783.99, startSec = 0.34, durationSec = 1.80, amplitude = 0.38, decayRate = 2.0),  // G5
            ChimeNote(freqHz = 659.25, startSec = 0.54, durationSec = 1.90, amplitude = 0.34, decayRate = 1.9),  // E5
            ChimeNote(freqHz = 523.25, startSec = 0.78, durationSec = 2.40, amplitude = 0.40, decayRate = 1.6),  // C5
            // Soft closing shimmer
            ChimeNote(freqHz = 392.00, startSec = 1.20, durationSec = 2.20, amplitude = 0.18, decayRate = 1.4),  // G4
            ChimeNote(freqHz = 523.25, startSec = 1.35, durationSec = 2.20, amplitude = 0.16, decayRate = 1.4),  // C5
            ChimeNote(freqHz = 659.25, startSec = 1.85, durationSec = 1.80, amplitude = 0.14, decayRate = 1.7)   // E5
        )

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
