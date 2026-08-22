package com.example.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.sin
import kotlin.random.Random

class SassyTtsEngine(
    private val context: Context,
    private val onSpeechStart: () -> Unit = {},
    private val onSpeechDone: () -> Unit = {}
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _ttsAmplitude = MutableStateFlow(0f)
    val ttsAmplitude: StateFlow<Float> = _ttsAmplitude.asStateFlow()

    private var ampAnimationJob: Job? = null
    private var scope: CoroutineScope? = null

    init {
        tts = TextToSpeech(context, this)
    }

    fun setScope(coroutineScope: CoroutineScope) {
        this.scope = coroutineScope
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            // Try setting female voice if available
            try {
                val voices = tts?.voices
                val femaleVoice = voices?.firstOrNull { voice ->
                    val name = voice.name.lowercase()
                    (name.contains("female") || name.contains("en-us-x-sfg") || name.contains("en-us-x-tpf")) && !voice.isNetworkConnectionRequired
                } ?: voices?.firstOrNull { it.locale == Locale.US }
                if (femaleVoice != null) {
                    tts?.voice = femaleVoice
                }
            } catch (_: Exception) {}

            tts?.setPitch(1.15f)
            tts?.setSpeechRate(1.05f)

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                    onSpeechStart()
                    startAmplitudeSimulation()
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    _ttsAmplitude.value = 0f
                    ampAnimationJob?.cancel()
                    onSpeechDone()
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    _ttsAmplitude.value = 0f
                    ampAnimationJob?.cancel()
                    onSpeechDone()
                }
            })

            isInitialized = true
        }
    }

    fun speak(text: String, pitch: Float = 1.15f, rate: Float = 1.05f) {
        if (!isInitialized) return
        stop()
        tts?.setPitch(pitch)
        tts?.setSpeechRate(rate)

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "zoya_speech_${System.currentTimeMillis()}")
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "zoya_speech_${System.currentTimeMillis()}")
    }

    private fun startAmplitudeSimulation() {
        ampAnimationJob?.cancel()
        val s = scope ?: return
        ampAnimationJob = s.launch(Dispatchers.Default) {
            var step = 0f
            while (isActive && _isSpeaking.value) {
                val wave = (sin(step.toDouble()).toFloat() + 1f) * 0.4f
                val noise = Random.nextFloat() * 0.3f
                _ttsAmplitude.value = (wave + noise).coerceIn(0.15f, 0.95f)
                step += 0.35f
                delay(40)
            }
            _ttsAmplitude.value = 0f
        }
    }

    fun stop() {
        ampAnimationJob?.cancel()
        _isSpeaking.value = false
        _ttsAmplitude.value = 0f
        try {
            tts?.stop()
        } catch (_: Exception) {}
    }

    fun release() {
        stop()
        tts?.shutdown()
        tts = null
    }
}
