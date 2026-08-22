package com.example.ui

import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioRecordManager
import com.example.audio.AudioTrackPlayer
import com.example.audio.SassyTtsEngine
import com.example.audio.SpeechRecognitionManager
import com.example.automation.ZoyaSystemController
import com.example.data.local.ActionHistoryEntity
import com.example.data.local.ZoyaDatabase
import com.example.data.model.ExecutedAction
import com.example.data.model.PersonaStyle
import com.example.data.model.VoiceSessionState
import com.example.data.remote.GeminiContent
import com.example.data.remote.GeminiFunctionCall
import com.example.data.remote.GeminiLiveClient
import com.example.data.remote.GeminiPart
import com.example.data.remote.GeminiRestClient
import com.example.service.ZoyaVoiceService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class ZoyaViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val database = ZoyaDatabase.getInstance(context)
    private val historyDao = database.actionHistoryDao()
    val systemController = ZoyaSystemController(context)

    // Current session state
    private val _sessionState = MutableStateFlow(VoiceSessionState.IDLE)
    val sessionState: StateFlow<VoiceSessionState> = _sessionState.asStateFlow()

    // Persona selection
    private val _currentPersona = MutableStateFlow(PersonaStyle.SASSY_GIRLFRIEND)
    val currentPersona: StateFlow<PersonaStyle> = _currentPersona.asStateFlow()

    // Voice Pitch & Speed
    private val _voicePitch = MutableStateFlow(1.15f)
    val voicePitch: StateFlow<Float> = _voicePitch.asStateFlow()

    private val _voiceSpeed = MutableStateFlow(1.05f)
    val voiceSpeed: StateFlow<Float> = _voiceSpeed.asStateFlow()

    // Live Audio Amplitudes
    private val _inputAmplitude = MutableStateFlow(0f)
    val inputAmplitude: StateFlow<Float> = _inputAmplitude.asStateFlow()

    private val _outputAmplitude = MutableStateFlow(0f)
    val outputAmplitude: StateFlow<Float> = _outputAmplitude.asStateFlow()

    // Subtitles & executed action
    private val _latestTranscript = MutableStateFlow("")
    val latestTranscript: StateFlow<String> = _latestTranscript.asStateFlow()

    private val _lastExecutedAction = MutableStateFlow<ExecutedAction?>(null)
    val lastExecutedAction: StateFlow<ExecutedAction?> = _lastExecutedAction.asStateFlow()

    // Background service status
    private val _isBackgroundServiceActive = MutableStateFlow(ZoyaVoiceService.isServiceRunning)
    val isBackgroundServiceActive: StateFlow<Boolean> = _isBackgroundServiceActive.asStateFlow()

    // Telemetry
    private val _batteryLevel = MutableStateFlow(systemController.getBatteryLevel())
    val batteryLevel: StateFlow<Int> = _batteryLevel.asStateFlow()

    private val _volumeLevel = MutableStateFlow(systemController.getVolumeLevel())
    val volumeLevel: StateFlow<Int> = _volumeLevel.asStateFlow()

    // History Log from Room
    val historyList: StateFlow<List<ExecutedAction>> = historyDao.getRecentActions()
        .map { entities -> entities.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Clients & Audio components
    private val geminiRestClient = GeminiRestClient()
    private val geminiHistory = mutableListOf<GeminiContent>()

    private val audioTrackPlayer = AudioTrackPlayer()
    private lateinit var audioRecordManager: AudioRecordManager
    private lateinit var sassyTtsEngine: SassyTtsEngine
    private lateinit var speechRecognitionManager: SpeechRecognitionManager
    private lateinit var geminiLiveClient: GeminiLiveClient

    private var useLiveWebSocket = false
    private var dismissTranscriptJob: Job? = null

    init {
        initAudioEngine()
    }

    private fun initAudioEngine() {
        sassyTtsEngine = SassyTtsEngine(
            context = context,
            onSpeechStart = {
                _sessionState.value = VoiceSessionState.SPEAKING
            },
            onSpeechDone = {
                if (_sessionState.value == VoiceSessionState.SPEAKING) {
                    _sessionState.value = VoiceSessionState.IDLE
                }
            }
        ).apply {
            setScope(viewModelScope)
        }

        audioRecordManager = AudioRecordManager(
            onAudioChunkCaptured = { chunk ->
                if (useLiveWebSocket && geminiLiveClient.isConnected.value) {
                    geminiLiveClient.sendAudioChunk(chunk)
                }
            },
            onVoiceDetected = {
                // Barge-in: if user starts speaking while Zoya is talking, halt speech immediately!
                if (_sessionState.value == VoiceSessionState.SPEAKING) {
                    audioTrackPlayer.stopAndFlush()
                    sassyTtsEngine.stop()
                    _sessionState.value = VoiceSessionState.LISTENING
                }
            }
        )

        speechRecognitionManager = SpeechRecognitionManager(
            context = context,
            onSpeechResult = { recognizedText ->
                processUserSpeech(recognizedText)
            },
            onSpeechPartial = { partial ->
                _latestTranscript.value = partial
            },
            onRmsChanged = { rms ->
                if (_sessionState.value == VoiceSessionState.LISTENING) {
                    _inputAmplitude.value = rms
                }
            }
        )

        geminiLiveClient = GeminiLiveClient(
            onAudioChunkReceived = { audioBytes ->
                _sessionState.value = VoiceSessionState.SPEAKING
                audioTrackPlayer.enqueueAudio(audioBytes)
            },
            onTranscriptReceived = { text ->
                _latestTranscript.value = text
                scheduleTranscriptDismissal()
            },
            onToolCallReceived = { toolName, args, callId ->
                executeToolCall(toolName, args, callId)
            },
            onInterrupted = {
                audioTrackPlayer.stopAndFlush()
                _sessionState.value = VoiceSessionState.LISTENING
            },
            onConnectionStateChanged = { connected ->
                if (!connected && _sessionState.value == VoiceSessionState.CONNECTING) {
                    // Fallback to local speech + REST mode smoothly
                    useLiveWebSocket = false
                    startListeningLocal()
                }
            }
        )

        audioTrackPlayer.startPlaybackLoop(viewModelScope)

        // Observe amplitude streams
        viewModelScope.launch {
            audioRecordManager.amplitude.collect { amp ->
                if (_sessionState.value == VoiceSessionState.LISTENING) {
                    _inputAmplitude.value = amp
                }
            }
        }

        viewModelScope.launch {
            combine(audioTrackPlayer.outputAmplitude, sassyTtsEngine.ttsAmplitude) { trackAmp, ttsAmp ->
                maxOf(trackAmp, ttsAmp)
            }.collect { outAmp ->
                if (_sessionState.value == VoiceSessionState.SPEAKING) {
                    _outputAmplitude.value = outAmp
                } else {
                    _outputAmplitude.value = 0f
                }
            }
        }
    }

    fun toggleSession() {
        systemController.vibrateShort()
        when (_sessionState.value) {
            VoiceSessionState.IDLE, VoiceSessionState.ERROR -> {
                startVoiceInteraction()
            }
            else -> {
                stopVoiceInteraction()
            }
        }
    }

    private fun startVoiceInteraction() {
        val apiKey = geminiRestClient.getApiKey()
        if (apiKey.isNotBlank()) {
            _sessionState.value = VoiceSessionState.CONNECTING
            // Attempt Gemini Live WebSocket
            geminiLiveClient.setApiKey(apiKey)
            useLiveWebSocket = true
            geminiLiveClient.connect(viewModelScope, _currentPersona.value)
            audioRecordManager.startRecording(viewModelScope)
            _sessionState.value = VoiceSessionState.LISTENING
        } else {
            // No API key yet, start local speech recognizer
            useLiveWebSocket = false
            startListeningLocal()
        }
    }

    private fun startListeningLocal() {
        _sessionState.value = VoiceSessionState.LISTENING
        speechRecognitionManager.startListening()
    }

    private fun stopVoiceInteraction() {
        audioRecordManager.stopRecording()
        speechRecognitionManager.stopListening()
        audioTrackPlayer.stopAndFlush()
        sassyTtsEngine.stop()
        geminiLiveClient.disconnect()
        _sessionState.value = VoiceSessionState.IDLE
        _inputAmplitude.value = 0f
        _outputAmplitude.value = 0f
    }

    fun processUserSpeech(userSpeech: String) {
        _latestTranscript.value = userSpeech
        _sessionState.value = VoiceSessionState.THINKING
        systemController.vibrateShort()

        viewModelScope.launch {
            val (responseText, functionCall) = geminiRestClient.sendPrompt(
                history = geminiHistory,
                persona = _currentPersona.value,
                userMessage = userSpeech
            )

            if (functionCall != null) {
                val action = executeDirectTool(functionCall.name, functionCall.args ?: emptyMap())
                val reply = if (action.sassyComment.isNotBlank()) action.sassyComment else responseText
                speakZoyaReply(reply)
            } else {
                speakZoyaReply(responseText)
            }
        }
    }

    private fun executeToolCall(toolName: String, args: Map<String, Any?>, callId: String) {
        viewModelScope.launch(Dispatchers.Main) {
            val action = executeDirectTool(toolName, args)
            geminiLiveClient.sendToolResponse(callId, toolName, action.result)
        }
    }

    fun executeDirectTool(toolName: String, args: Map<String, Any?>): ExecutedAction {
        val action = when (toolName) {
            "openApp" -> {
                val app = args["appName"]?.toString() ?: "YouTube"
                systemController.openApp(app)
            }
            "searchApp" -> {
                val app = args["app"]?.toString() ?: "web"
                val query = args["query"]?.toString() ?: ""
                systemController.searchApp(app, query)
            }
            "makeWhatsAppCall" -> {
                val contact = args["contactName"]?.toString() ?: "Friend"
                systemController.makeWhatsAppCall(contact)
            }
            "systemControl" -> {
                val act = args["action"]?.toString() ?: "volume_up"
                systemController.systemControl(act)
            }
            "setTimer" -> {
                val seconds = (args["seconds"] as? Number)?.toInt() ?: 60
                val label = args["label"]?.toString() ?: "Zoya Timer"
                systemController.setTimer(seconds, label)
            }
            else -> {
                systemController.systemControl(toolName)
            }
        }

        _lastExecutedAction.value = action
        _batteryLevel.value = systemController.getBatteryLevel()
        _volumeLevel.value = systemController.getVolumeLevel()

        // Persist to Room
        viewModelScope.launch(Dispatchers.IO) {
            historyDao.insertAction(ActionHistoryEntity.fromDomain(action))
        }

        return action
    }

    private fun speakZoyaReply(text: String) {
        _latestTranscript.value = text
        _sessionState.value = VoiceSessionState.SPEAKING
        sassyTtsEngine.speak(
            text = text,
            pitch = _voicePitch.value,
            rate = _voiceSpeed.value
        )
        scheduleTranscriptDismissal()
    }

    fun testVoiceSample() {
        val sampleLines = listOf(
            "Hey handsome! I'm Zoya. What kind of trouble are we getting into today?",
            "System locked and loaded, babe. Just tell me what you need done.",
            "I'm ready when you are. Don't make me wait too long!"
        )
        val line = sampleLines.random()
        _latestTranscript.value = line
        _sessionState.value = VoiceSessionState.SPEAKING
        sassyTtsEngine.speak(
            text = line,
            pitch = _voicePitch.value,
            rate = _voiceSpeed.value
        )
        scheduleTranscriptDismissal()
    }

    private fun scheduleTranscriptDismissal() {
        dismissTranscriptJob?.cancel()
        dismissTranscriptJob = viewModelScope.launch {
            delay(7000)
            _latestTranscript.value = ""
        }
    }

    fun setPersona(persona: PersonaStyle) {
        _currentPersona.value = persona
        _voicePitch.value = persona.defaultPitch
        _voiceSpeed.value = persona.defaultSpeed
        systemController.vibrateShort()
    }

    fun setVoicePitch(pitch: Float) {
        _voicePitch.value = pitch
    }

    fun setVoiceSpeed(speed: Float) {
        _voiceSpeed.value = speed
    }

    fun setCustomApiKey(key: String) {
        geminiRestClient.setApiKey(key)
        geminiLiveClient.setApiKey(key)
        systemController.vibrateShort()
    }

    fun getApiKey(): String = geminiRestClient.getApiKey()

    fun toggleBackgroundService(enable: Boolean) {
        _isBackgroundServiceActive.value = enable
        val serviceIntent = Intent(context, ZoyaVoiceService::class.java).apply {
            action = if (enable) ZoyaVoiceService.ACTION_START else ZoyaVoiceService.ACTION_STOP
        }
        try {
            if (enable) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } else {
                context.startService(serviceIntent)
            }
        } catch (_: Exception) {}
    }

    fun clearActionHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            historyDao.clearHistory()
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioRecordManager.stopRecording()
        audioTrackPlayer.release()
        sassyTtsEngine.release()
        speechRecognitionManager.stopListening()
        geminiLiveClient.disconnect()
    }
}
