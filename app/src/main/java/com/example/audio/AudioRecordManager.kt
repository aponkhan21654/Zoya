package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class AudioRecordManager(
    private val onAudioChunkCaptured: (ByteArray) -> Unit,
    private val onVoiceDetected: () -> Unit = {}
) {
    private val sampleRate = 16000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize = maxOf(
        AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat),
        2048
    )

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    @SuppressLint("MissingPermission")
    fun startRecording(coroutineScope: CoroutineScope) {
        if (_isRecording.value) return

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                return
            }

            audioRecord?.startRecording()
            _isRecording.value = true

            recordingJob = coroutineScope.launch(Dispatchers.IO) {
                val buffer = ByteArray(2048)
                val shortBuffer = ShortArray(1024)

                while (isActive && _isRecording.value) {
                    val readBytes = audioRecord?.read(buffer, 0, buffer.size) ?: -1
                    if (readBytes > 0) {
                        // Calculate RMS amplitude for orb reaction
                        var sum = 0.0
                        for (i in 0 until readBytes / 2) {
                            val sample = (buffer[i * 2].toInt() and 0xFF) or (buffer[i * 2 + 1].toInt() shl 8)
                            val shortSample = sample.toShort()
                            sum += shortSample * shortSample
                        }
                        val rms = sqrt(sum / (readBytes / 2))
                        val normalizedAmp = (rms / 32768.0).toFloat().coerceIn(0f, 1f)

                        _amplitude.value = normalizedAmp

                        if (normalizedAmp > 0.08f) {
                            onVoiceDetected()
                        }

                        val chunk = buffer.copyOf(readBytes)
                        onAudioChunkCaptured(chunk)
                    }
                }
            }
        } catch (e: Exception) {
            stopRecording()
        }
    }

    fun stopRecording() {
        _isRecording.value = false
        _amplitude.value = 0f
        recordingJob?.cancel()
        recordingJob = null
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (_: Exception) {}
        audioRecord = null
    }
}
