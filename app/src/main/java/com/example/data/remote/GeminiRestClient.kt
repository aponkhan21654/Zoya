package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.PersonaStyle
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class GeminiRestClient(
    private var customApiKey: String? = null
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val requestAdapter = moshi.adapter(GeminiChatRequest::class.java)
    private val responseAdapter = moshi.adapter(GeminiChatResponse::class.java)

    fun setApiKey(key: String) {
        customApiKey = key
    }

    fun getApiKey(): String {
        return customApiKey?.takeIf { it.isNotBlank() }
            ?: runCatching { BuildConfig::class.java.getField("GEMINI_API_KEY").get(null) as? String }.getOrNull()
            ?: ""
    }

    private fun getZoyaTools(): List<GeminiToolDeclaration> {
        val openApp = GeminiFunctionDeclaration(
            name = "openApp",
            description = "Resolves package name and launches target app on Android device (e.g. YouTube, WhatsApp, Spotify, Instagram, Chrome, Maps, Camera, Settings).",
            parameters = GeminiSchema(
                type = "OBJECT",
                properties = mapOf(
                    "appName" to GeminiProperty(type = "STRING", description = "The name of the app to launch (e.g., 'YouTube', 'WhatsApp', 'Spotify', 'Instagram', 'Chrome')")
                ),
                required = listOf("appName")
            )
        )

        val searchApp = GeminiFunctionDeclaration(
            name = "searchApp",
            description = "Searches inside a specific app (YouTube, Spotify, Maps) or the web for a query.",
            parameters = GeminiSchema(
                type = "OBJECT",
                properties = mapOf(
                    "app" to GeminiProperty(type = "STRING", description = "Target app to search in, such as 'youtube', 'spotify', 'maps', or 'web'"),
                    "query" to GeminiProperty(type = "STRING", description = "The search query keywords")
                ),
                required = listOf("app", "query")
            )
        )

        val makeWhatsAppCall = GeminiFunctionDeclaration(
            name = "makeWhatsAppCall",
            description = "Initiates contact or phone communication with a named contact.",
            parameters = GeminiSchema(
                type = "OBJECT",
                properties = mapOf(
                    "contactName" to GeminiProperty(type = "STRING", description = "The name of the contact or phone number")
                ),
                required = listOf("contactName")
            )
        )

        val systemControl = GeminiFunctionDeclaration(
            name = "systemControl",
            description = "Controls Android device system settings: volume_up, volume_down, mute, flashlight_toggle, media_play, media_pause, media_next, wifi_settings, bluetooth_settings, battery_status, camera, navigate_home.",
            parameters = GeminiSchema(
                type = "OBJECT",
                properties = mapOf(
                    "action" to GeminiProperty(
                        type = "STRING",
                        description = "Action keyword: 'volume_up', 'volume_down', 'mute', 'flashlight', 'play', 'pause', 'next', 'wifi', 'bluetooth', 'battery', 'camera', 'home'"
                    )
                ),
                required = listOf("action")
            )
        )

        val setTimer = GeminiFunctionDeclaration(
            name = "setTimer",
            description = "Sets a countdown timer on the device.",
            parameters = GeminiSchema(
                type = "OBJECT",
                properties = mapOf(
                    "seconds" to GeminiProperty(type = "INTEGER", description = "Number of seconds for the timer"),
                    "label" to GeminiProperty(type = "STRING", description = "Label or reason for the timer")
                ),
                required = listOf("seconds")
            )
        )

        return listOf(
            GeminiToolDeclaration(
                functionDeclarations = listOf(openApp, searchApp, makeWhatsAppCall, systemControl, setTimer)
            )
        )
    }

    suspend fun sendPrompt(
        history: List<GeminiContent>,
        persona: PersonaStyle,
        userMessage: String
    ): Pair<String, GeminiFunctionCall?> = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            return@withContext Pair("Hey darling, please configure your Gemini API Key in the settings so I can talk with you!", null)
        }

        val allContents = history.toMutableList().apply {
            add(GeminiContent(role = "user", parts = listOf(GeminiPart(text = userMessage))))
        }

        val systemInstruction = GeminiSystemInstruction(
            parts = listOf(
                GeminiPart(
                    text = """
                        ${persona.systemPromptFragment}
                        
                        CRITICAL INSTRUCTIONS:
                        - You are talking via high-speed voice. Speak in short, snappy, natural sentences (1-2 sentences maximum).
                        - NEVER use markdown asterisks (*), markdown formatting, bullet points, or emoji in your spoken text.
                        - You have direct tools to automate Android. When the user asks to open an app, search something, call someone, toggle flashlight, change volume, or control system functions, immediately trigger the appropriate tool call!
                    """.trimIndent()
                )
            )
        )

        val requestPayload = GeminiChatRequest(
            contents = allContents,
            systemInstruction = systemInstruction,
            tools = getZoyaTools(),
            generationConfig = GeminiGenerationConfig(temperature = 0.85f, maxOutputTokens = 150)
        )

        val jsonBody = requestAdapter.toJson(requestPayload)
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"

        val request = Request.Builder()
            .url(url)
            .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        try {
            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext Pair("Oops, neural link hiccup! Status ${response.code}", null)
            }

            val chatResponse = responseAdapter.fromJson(responseBody)
            val candidate = chatResponse?.candidates?.firstOrNull()
            val part = candidate?.content?.parts?.firstOrNull()

            val text = part?.text ?: ""
            val functionCall = part?.functionCall

            Pair(text, functionCall)
        } catch (e: Exception) {
            Pair("Network glitch, handsome! Let's try again in a sec.", null)
        }
    }
}
