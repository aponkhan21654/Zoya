package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.StateConnectingGold
import com.example.ui.theme.StateErrorRed
import com.example.ui.theme.StateIdleViolet
import com.example.ui.theme.StateListeningCyan
import com.example.ui.theme.StateSpeakingMagenta
import com.example.ui.theme.StateThinkingPurple

enum class VoiceSessionState(
    val label: String,
    val description: String,
    val primaryColor: Color
) {
    IDLE("IDLE", "Tap orb to wake Zoya", StateIdleViolet),
    CONNECTING("CONNECTING", "Linking neural voice stream...", StateConnectingGold),
    LISTENING("LISTENING", "Listening to you...", StateListeningCyan),
    THINKING("PROCESSING", "Analyzing request...", StateThinkingPurple),
    SPEAKING("SPEAKING", "Zoya is talking...", StateSpeakingMagenta),
    ERROR("OFFLINE", "Connection interrupted", StateErrorRed)
}
