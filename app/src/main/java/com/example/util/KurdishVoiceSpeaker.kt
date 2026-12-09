@file:OptIn(PublicPreviewAPI::class)

package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.MapGuideLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.SpeechMetadata
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class KurdishVoiceUiState(
    val isGenerating: Boolean = false,
    val isSpeaking: Boolean = false,
    val currentText: String? = null,
    val sourceLabel: String = "",
    val errorMessage: String? = null
)

class KurdishVoiceSpeaker(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(KurdishVoiceUiState())
    val state: StateFlow<KurdishVoiceUiState> = _state.asStateFlow()

    private val primaryTtsModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash-tts",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice("Kore"))
            }
        )
    }

    private val fallbackTtsModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash-lite-tts",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice("Kore"))
            }
        )
    }

    private val audioCache = object : LinkedHashMap<String, ByteArray>(14, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?): Boolean = size > 12
    }

    private var mediaPlayer: MediaPlayer? = null
    private var activeSpeakJob: Job? = null
    private var localTts: TextToSpeech? = null
    private var localTtsReady = false

    init {
        initLocalTts()
    }

    private fun initLocalTts() {
        try {
            localTts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    localTtsReady = true
                    applyLocaleForLanguage(MapGuideLanguage.KURDISH)
                    localTts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.value = _state.value.copy(isGenerating = false, isSpeaking = true)
                        }

                        override fun onDone(utteranceId: String?) {
                            _state.value = _state.value.copy(isGenerating = false, isSpeaking = false)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _state.value = _state.value.copy(isGenerating = false, isSpeaking = false)
                        }
                    })
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Local TextToSpeech unavailable", e)
        }
    }

    private fun applyLocaleForLanguage(language: MapGuideLanguage) {
        val tts = localTts ?: return
        val candidates = when (language) {
            MapGuideLanguage.ENGLISH -> listOf(Locale.US, Locale.UK)
            MapGuideLanguage.ARABIC -> listOf(
                Locale.forLanguageTag("ar-IQ"),
                Locale.forLanguageTag("ar-SA"),
                Locale.forLanguageTag("ar")
            )
            MapGuideLanguage.KURDISH -> listOf(
                Locale.forLanguageTag("ckb-IQ"),
                Locale.forLanguageTag("ku"),
                Locale.forLanguageTag("ar-IQ"),
                Locale.forLanguageTag("fa-IR")
            )
        }
        for (loc in candidates) {
            val res = tts.setLanguage(loc)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return
            }
        }
        tts.setLanguage(Locale.US)
    }

    private fun cleanSpeechText(raw: String): String =
        raw.replace(Regex("[*_`#>]+"), " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()

    fun speak(
        text: String,
        language: MapGuideLanguage = MapGuideLanguage.KURDISH,
        style: String? = null
    ) {
        val clean = cleanSpeechText(text)
        if (clean.isEmpty()) return

        val speechStyle = style ?: when (language) {
            MapGuideLanguage.KURDISH -> "warm, clear Central Kurdish Sorani navigation and travel guide"
            MapGuideLanguage.ENGLISH -> "warm, clear English travel and GPS navigation guide"
            MapGuideLanguage.ARABIC -> "warm, clear Modern Standard Arabic travel and navigation guide"
        }
        val aiLabel = when (language) {
            MapGuideLanguage.KURDISH -> "دەنگی AI کوردی"
            MapGuideLanguage.ENGLISH -> "AI Voice Guide"
            MapGuideLanguage.ARABIC -> "الدليل الصوتي الذكي"
        }

        stopPlaybackOnly()
        activeSpeakJob?.cancel()
        activeSpeakJob = scope.launch {
            _state.value = KurdishVoiceUiState(
                isGenerating = true,
                isSpeaking = false,
                currentText = clean,
                sourceLabel = aiLabel,
                errorMessage = null
            )

            try {
                val cacheKey = "${language.code}::$clean"
                val cached = synchronized(audioCache) { audioCache[cacheKey] }
                val wavBytes = cached ?: synthesizeWavWithFailover(clean, speechStyle).also { bytes ->
                    synchronized(audioCache) { audioCache[cacheKey] = bytes }
                }
                playWavBytes(wavBytes, clean, aiLabel, language)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gemini TTS failed (${language.code}), using local fallback: ${e.message}", e)
                val spokeLocally = speakWithLocalTtsFallback(clean, language)
                if (!spokeLocally) {
                    _state.value = _state.value.copy(
                        isGenerating = false,
                        isSpeaking = false,
                        errorMessage = e.localizedMessage ?: when (language) {
                            MapGuideLanguage.ENGLISH -> "Could not play voice guidance."
                            MapGuideLanguage.ARABIC -> "تعذر تشغيل التوجيه الصوتي."
                            MapGuideLanguage.KURDISH -> "نەتوانرا دەنگەکە بخوێنرێتەوە"
                        }
                    )
                }
            }
        }
    }

    private suspend fun synthesizeWavWithFailover(text: String, style: String): ByteArray {
        val prompt = content {
            text(
                text = text,
                speechMetadata = SpeechMetadata(style = style)
            )
        }
        val response = try {
            withTimeout(22_000L) {
                primaryTtsModel.generateContent(prompt)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary TTS timed out, falling back to gemini-3.8-flash-lite-tts", e)
            withTimeout(28_000L) { fallbackTtsModel.generateContent(prompt) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientTtsFailure(e)) throw e
            Log.w(TAG, "Primary TTS transient error, falling back", e)
            withTimeout(28_000L) { fallbackTtsModel.generateContent(prompt) }
        }

        val part = response.candidates.firstOrNull()?.content?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.firstOrNull()
            ?: throw IllegalStateException("دەنگ لە مۆدێلی AI نەگەڕایەوە.")
        return ensureWavHeader(part.inlineData)
    }

    private fun isTransientTtsFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return true
        }
        return false
    }

    private fun ensureWavHeader(rawBytes: ByteArray): ByteArray {
        if (rawBytes.size >= 4 &&
            rawBytes[0] == 'R'.code.toByte() &&
            rawBytes[1] == 'I'.code.toByte() &&
            rawBytes[2] == 'F'.code.toByte() &&
            rawBytes[3] == 'F'.code.toByte()
        ) {
            return rawBytes
        }
        val sampleRate = 24000
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val dataSize = rawBytes.size
        val totalDataLen = dataSize + 36
        val header = ByteArray(44)
        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte(); header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        header[4] = (totalDataLen and 0xff).toByte()
        header[5] = ((totalDataLen shr 8) and 0xff).toByte()
        header[6] = ((totalDataLen shr 16) and 0xff).toByte()
        header[7] = ((totalDataLen shr 24) and 0xff).toByte()
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte(); header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte(); header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        header[16] = 16; header[17] = 0; header[18] = 0; header[19] = 0
        header[20] = 1; header[21] = 0
        header[22] = channels.toByte(); header[23] = 0
        header[24] = (sampleRate and 0xff).toByte()
        header[25] = ((sampleRate shr 8) and 0xff).toByte()
        header[26] = ((sampleRate shr 16) and 0xff).toByte()
        header[27] = ((sampleRate shr 24) and 0xff).toByte()
        header[28] = (byteRate and 0xff).toByte()
        header[29] = ((byteRate shr 8) and 0xff).toByte()
        header[30] = ((byteRate shr 16) and 0xff).toByte()
        header[31] = ((byteRate shr 24) and 0xff).toByte()
        header[32] = (channels * bitsPerSample / 8).toByte(); header[33] = 0
        header[34] = bitsPerSample.toByte(); header[35] = 0
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte(); header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        header[40] = (dataSize and 0xff).toByte()
        header[41] = ((dataSize shr 8) and 0xff).toByte()
        header[42] = ((dataSize shr 16) and 0xff).toByte()
        header[43] = ((dataSize shr 24) and 0xff).toByte()
        return header + rawBytes
    }

    private suspend fun playWavBytes(
        wavBytes: ByteArray,
        spokenText: String,
        sourceLabel: String,
        language: MapGuideLanguage
    ) {
        val tempFile = withContext(Dispatchers.IO) {
            File(context.cacheDir, "kurdish_guide_voice.wav").also { file ->
                FileOutputStream(file).use { it.write(wavBytes) }
            }
        }
        withContext(Dispatchers.Main) {
            stopPlaybackOnly()
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(tempFile.absolutePath)
                setOnPreparedListener { mp ->
                    _state.value = _state.value.copy(
                        isGenerating = false,
                        isSpeaking = true,
                        currentText = spokenText,
                        sourceLabel = sourceLabel
                    )
                    mp.start()
                }
                setOnCompletionListener { mp ->
                    mp.release()
                    if (mediaPlayer === mp) mediaPlayer = null
                    _state.value = _state.value.copy(isGenerating = false, isSpeaking = false)
                }
                setOnErrorListener { mp, _, _ ->
                    mp.release()
                    if (mediaPlayer === mp) mediaPlayer = null
                    speakWithLocalTtsFallback(spokenText, language)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        }
    }

    private fun speakWithLocalTtsFallback(text: String, language: MapGuideLanguage): Boolean {
        val tts = localTts ?: return false
        if (!localTtsReady) return false
        applyLocaleForLanguage(language)
        val localLabel = when (language) {
            MapGuideLanguage.KURDISH -> "دەنگی ئامێر"
            MapGuideLanguage.ENGLISH -> "Device Voice"
            MapGuideLanguage.ARABIC -> "صوت الجهاز"
        }
        _state.value = _state.value.copy(
            isGenerating = false,
            isSpeaking = true,
            currentText = text,
            sourceLabel = localLabel
        )
        val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "halabja_${System.currentTimeMillis()}")
        if (result == TextToSpeech.ERROR) {
            _state.value = _state.value.copy(isSpeaking = false)
            return false
        }
        return true
    }

    private fun stopPlaybackOnly() {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null
        try {
            localTts?.stop()
        } catch (_: Exception) {
        }
    }

    fun stop() {
        activeSpeakJob?.cancel()
        activeSpeakJob = null
        stopPlaybackOnly()
        _state.value = _state.value.copy(isGenerating = false, isSpeaking = false)
    }

    fun release() {
        stop()
        try {
            localTts?.shutdown()
        } catch (_: Exception) {
        }
        localTts = null
    }

    private companion object {
        const val TAG = "KurdishVoiceSpeaker"
    }
}
