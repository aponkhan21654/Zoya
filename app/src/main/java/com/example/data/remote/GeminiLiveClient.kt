package com.example.data.remote

import android.util.Base64
import com.example.BuildConfig
import com.example.data.model.PersonaStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiLiveClient(
    private var customApiKey: String? = null,
    private val onAudioChunkReceived: (ByteArray) -> Unit,
    private val onTranscriptReceived: (String) -> Unit,
    private val onToolCallReceived: (String, Map<String, Any?>, String) -> Unit,
    private val onInterrupted: () -> Unit,
    private val onConnectionStateChanged: (Boolean) -> Unit
) {
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    fun setApiKey(key: String) {
        customApiKey = key
    }

    fun getApiKey(): String {
        return customApiKey?.takeIf { it.isNotBlank() }
            ?: runCatching { BuildConfig::class.java.getField("GEMINI_API_KEY").get(null) as? String }.getOrNull()
            ?: ""
    }

    fun connect(scope: CoroutineScope, persona: PersonaStyle) {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            onConnectionStateChanged(false)
            return
        }

        disconnect()

        val url = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1alpha.GenerativeService.BidiGenerateContent?key=$apiKey"
        val request = Request.Builder().url(url).build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _isConnected.value = true
                onConnectionStateChanged(true)
                sendSetupMessage(persona)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                scope.launch(Dispatchers.Default) {
                    handleServerMessage(text)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                _isConnected.value = false
                onConnectionStateChanged(false)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _isConnected.value = false
                onConnectionStateChanged(false)
            }
        })
    }

    private fun sendSetupMessage(persona: PersonaStyle) {
        try {
            val setupJson = JSONObject().apply {
                val setupObj = JSONObject().apply {
                    put("model", "models/gemini-2.0-flash-exp")

                    val genConfig = JSONObject().apply {
                        val modalities = JSONArray().apply {
                            put("AUDIO")
                        }
                        put("responseModalities", modalities)
                        val speechConfig = JSONObject().apply {
                            val voiceConfig = JSONObject().apply {
                                val prebuilt = JSONObject().apply {
                                    put("voiceName", "Aoede")
                                }
                                put("prebuiltVoiceConfig", prebuilt)
                            }
                            put("voiceConfig", voiceConfig)
                        }
                        put("speechConfig", speechConfig)
                    }
                    put("generationConfig", genConfig)

                    val systemInstruction = JSONObject().apply {
                        val parts = JSONArray().apply {
                            val textPart = JSONObject().apply {
                                put("text", "${persona.systemPromptFragment}\nCRITICAL: Keep spoken answers ultra-concise (1-2 sentences), snappy, bold, and playful. When user requests actions on phone, execute tool calls immediately.")
                            }
                            put(textPart)
                        }
                        put("parts", parts)
                    }
                    put("systemInstruction", systemInstruction)

                    // Tools declaration
                    val toolsArray = JSONArray().apply {
                        val toolItem = JSONObject().apply {
                            val fnDecls = JSONArray().apply {
                                put(createToolDecl("openApp", "Opens an app on device", listOf("appName")))
                                put(createToolDecl("searchApp", "Searches inside an app or web", listOf("app", "query")))
                                put(createToolDecl("makeWhatsAppCall", "Calls or messages a contact", listOf("contactName")))
                                put(createToolDecl("systemControl", "Controls system volume, flashlight, media, wifi", listOf("action")))
                                put(createToolDecl("setTimer", "Sets a timer", listOf("seconds")))
                            }
                            put("functionDeclarations", fnDecls)
                        }
                        put(toolItem)
                    }
                    put("tools", toolsArray)
                }
                put("setup", setupObj)
            }

            webSocket?.send(setupJson.toString())
        } catch (_: Exception) {}
    }

    private fun createToolDecl(name: String, desc: String, required: List<String>): JSONObject {
        return JSONObject().apply {
            put("name", name)
            put("description", desc)
            val params = JSONObject().apply {
                put("type", "OBJECT")
                val props = JSONObject().apply {
                    for (req in required) {
                        val propObj = JSONObject().apply {
                            put("type", "STRING")
                            put("description", req)
                        }
                        put(req, propObj)
                    }
                }
                put("properties", props)
                val reqArray = JSONArray()
                for (r in required) reqArray.put(r)
                put("required", reqArray)
            }
            put("parameters", params)
        }
    }

    fun sendAudioChunk(pcmData: ByteArray) {
        if (!_isConnected.value || webSocket == null) return

        try {
            val base64Audio = Base64.encodeToString(pcmData, Base64.NO_WRAP)
            val realtimeInput = JSONObject().apply {
                val inputObj = JSONObject().apply {
                    val mediaChunks = JSONArray().apply {
                        val chunk = JSONObject().apply {
                            put("mimeType", "audio/pcm;rate=16000")
                            put("data", base64Audio)
                        }
                        put(chunk)
                    }
                    put("mediaChunks", mediaChunks)
                }
                put("realtimeInput", inputObj)
            }
            webSocket?.send(realtimeInput.toString())
        } catch (_: Exception) {}
    }

    fun sendToolResponse(callId: String, name: String, resultString: String) {
        try {
            val toolResp = JSONObject().apply {
                val respObj = JSONObject().apply {
                    val fnResps = JSONArray().apply {
                        val singleResp = JSONObject().apply {
                            put("id", callId)
                            put("name", name)
                            val innerResp = JSONObject().apply {
                                val output = JSONObject().apply {
                                    put("result", resultString)
                                }
                                put("output", output)
                            }
                            put("response", innerResp)
                        }
                        put(singleResp)
                    }
                    put("functionResponses", fnResps)
                }
                put("toolResponse", respObj)
            }
            webSocket?.send(toolResp.toString())
        } catch (_: Exception) {}
    }

    private fun handleServerMessage(jsonText: String) {
        try {
            val root = JSONObject(jsonText)

            if (root.has("serverContent")) {
                val serverContent = root.getJSONObject("serverContent")

                if (serverContent.optBoolean("interrupted", false)) {
                    onInterrupted()
                    return
                }

                if (serverContent.has("modelTurn")) {
                    val modelTurn = serverContent.getJSONObject("modelTurn")
                    val parts = modelTurn.optJSONArray("parts") ?: return
                    for (i in 0 until parts.length()) {
                        val part = parts.getJSONObject(i)

                        // Audio stream
                        if (part.has("inlineData")) {
                            val inlineData = part.getJSONObject("inlineData")
                            val base64Data = inlineData.getString("data")
                            val audioBytes = Base64.decode(base64Data, Base64.NO_WRAP)
                            onAudioChunkReceived(audioBytes)
                        }

                        // Text transcript
                        if (part.has("text")) {
                            val text = part.getString("text")
                            onTranscriptReceived(text)
                        }
                    }
                }
            }

            if (root.has("toolCall")) {
                val toolCall = root.getJSONObject("toolCall")
                val fnCalls = toolCall.optJSONArray("functionCalls") ?: return
                for (i in 0 until fnCalls.length()) {
                    val fn = fnCalls.getJSONObject(i)
                    val id = fn.optString("id", "call_${System.currentTimeMillis()}")
                    val name = fn.getString("name")
                    val argsObj = fn.optJSONObject("args")
                    val argsMap = mutableMapOf<String, Any?>()
                    if (argsObj != null) {
                        val keys = argsObj.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            argsMap[key] = argsObj.get(key)
                        }
                    }
                    onToolCallReceived(name, argsMap, id)
                }
            }
        } catch (_: Exception) {}
    }

    fun disconnect() {
        _isConnected.value = false
        try {
            webSocket?.close(1000, "User disconnect")
        } catch (_: Exception) {}
        webSocket = null
    }
}
