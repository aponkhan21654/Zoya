package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.VoiceSessionState
import com.example.ui.components.ActionHistorySheet
import com.example.ui.components.ActionPillBanner
import com.example.ui.components.ApiConfigDialog
import com.example.ui.components.CyberHudHeader
import com.example.ui.components.PersonalityDrawer
import com.example.ui.components.ReactiveAmbientOrb
import com.example.ui.components.SystemDeckSheet
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberBorderSubtle
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.random.Random

@Composable
fun ZoyaScreen(
    viewModel: ZoyaViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val currentPersona by viewModel.currentPersona.collectAsStateWithLifecycle()
    val voicePitch by viewModel.voicePitch.collectAsStateWithLifecycle()
    val voiceSpeed by viewModel.voiceSpeed.collectAsStateWithLifecycle()
    val inputAmplitude by viewModel.inputAmplitude.collectAsStateWithLifecycle()
    val outputAmplitude by viewModel.outputAmplitude.collectAsStateWithLifecycle()
    val latestTranscript by viewModel.latestTranscript.collectAsStateWithLifecycle()
    val lastAction by viewModel.lastExecutedAction.collectAsStateWithLifecycle()
    val isServiceRunning by viewModel.isBackgroundServiceActive.collectAsStateWithLifecycle()
    val batteryLevel by viewModel.batteryLevel.collectAsStateWithLifecycle()
    val volumeLevel by viewModel.volumeLevel.collectAsStateWithLifecycle()
    val historyList by viewModel.historyList.collectAsStateWithLifecycle()

    var showPersonaDrawer by remember { mutableStateOf(false) }
    var showDeckSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showApiDialog by remember { mutableStateOf(false) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasMicPermission = permissions[Manifest.permission.RECORD_AUDIO] == true
    }

    LaunchedEffect(Unit) {
        val permissionsToRequest = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissionsToRequest.toTypedArray())
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CyberBackground
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Ambient Star Grid Canvas
            CyberStardustBackground()

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Futuristic Top HUD
                CyberHudHeader(
                    sessionState = sessionState,
                    currentPersona = currentPersona,
                    isServiceRunning = isServiceRunning,
                    onPersonaClick = { showPersonaDrawer = true },
                    onHistoryClick = { showHistorySheet = true },
                    onDeckClick = { showDeckSheet = true },
                    onApiKeyClick = { showApiDialog = true }
                )

                // Subtitle & Action Notification
                ActionPillBanner(
                    lastAction = lastAction,
                    latestTranscript = latestTranscript
                )

                // Center Signature Reactive Orb
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        ReactiveAmbientOrb(
                            sessionState = sessionState,
                            inputAmplitude = inputAmplitude,
                            outputAmplitude = outputAmplitude,
                            onOrbClick = {
                                if (!hasMicPermission) {
                                    permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                                } else {
                                    viewModel.toggleSession()
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Hint Label
                        Text(
                            text = sessionState.description.uppercase(),
                            color = sessionState.primaryColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Bottom Interactive Dock
                CyberBottomControls(
                    sessionState = sessionState,
                    onOrbToggle = {
                        if (!hasMicPermission) {
                            permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                        } else {
                            viewModel.toggleSession()
                        }
                    },
                    onQuickPrompt = { prompt ->
                        viewModel.processUserSpeech(prompt)
                    },
                    onOpenDeck = { showDeckSheet = true },
                    onOpenPersona = { showPersonaDrawer = true }
                )
            }
        }
    }

    // Modal Sheets
    if (showPersonaDrawer) {
        PersonalityDrawer(
            currentPersona = currentPersona,
            voicePitch = voicePitch,
            voiceSpeed = voiceSpeed,
            onPersonaSelected = { viewModel.setPersona(it) },
            onPitchChanged = { viewModel.setVoicePitch(it) },
            onSpeedChanged = { viewModel.setVoiceSpeed(it) },
            onTestVoice = { viewModel.testVoiceSample() },
            onDismiss = { showPersonaDrawer = false }
        )
    }

    if (showDeckSheet) {
        SystemDeckSheet(
            batteryLevel = batteryLevel,
            volumeLevel = volumeLevel,
            isBackgroundServiceActive = isServiceRunning,
            onToggleBackgroundService = { viewModel.toggleBackgroundService(it) },
            onTriggerAction = { act ->
                when (act) {
                    "open_youtube" -> viewModel.executeDirectTool("openApp", mapOf("appName" to "YouTube"))
                    "open_whatsapp" -> viewModel.executeDirectTool("makeWhatsAppCall", mapOf("contactName" to "WhatsApp"))
                    "open_spotify" -> viewModel.executeDirectTool("openApp", mapOf("appName" to "Spotify"))
                    else -> viewModel.executeDirectTool("systemControl", mapOf("action" to act))
                }
            },
            onDismiss = { showDeckSheet = false }
        )
    }

    if (showHistorySheet) {
        ActionHistorySheet(
            historyList = historyList,
            onClearHistory = { viewModel.clearActionHistory() },
            onDismiss = { showHistorySheet = false }
        )
    }

    if (showApiDialog) {
        ApiConfigDialog(
            currentKey = viewModel.getApiKey(),
            onSaveKey = { viewModel.setCustomApiKey(it) },
            onDismiss = { showApiDialog = false }
        )
    }
}

@Composable
fun CyberStardustBackground() {
    val infiniteTransition = rememberInfiniteTransition(label = "BackgroundParticles")
    val starOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "StarOffset"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        // Soft vignette gradient
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(CyberSurface.copy(alpha = 0.5f), CyberBackground),
                center = center,
                radius = size.maxDimension * 0.7f
            )
        )

        // Stardust dots
        val random = java.util.Random(42)
        for (i in 0 until 50) {
            val rx = (random.nextFloat() * size.width)
            val ry = (random.nextFloat() * size.height + starOffset * 2f) % size.height
            val radius = random.nextFloat() * 1.5f + 0.5f
            val alpha = random.nextFloat() * 0.4f + 0.1f
            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = radius.dp.toPx(),
                center = Offset(rx, ry)
            )
        }
    }
}

@Composable
fun CyberBottomControls(
    sessionState: VoiceSessionState,
    onOrbToggle: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onOpenDeck: () -> Unit,
    onOpenPersona: () -> Unit
) {
    val quickSuggestions = listOf(
        "Open YouTube",
        "Play Synthwave",
        "Volume 80%",
        "Flashlight on",
        "Tell me a joke"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick Voice Suggestion Chips (Horizontal Scrollable / Row)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            quickSuggestions.take(3).forEach { suggestion ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyberSurfaceVariant.copy(alpha = 0.7f))
                        .border(1.dp, CyberBorderSubtle, RoundedCornerShape(12.dp))
                        .clickable { onQuickPrompt(suggestion) }
                        .padding(vertical = 8.dp, horizontal = 6.dp)
                        .testTag("quick_suggestion_${suggestion.lowercase().replace(" ", "_")}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = suggestion,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        // Bottom Main Action Deck
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Personality Button
            IconButton(
                onClick = onOpenPersona,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(CyberSurfaceVariant)
                    .border(1.dp, CyberBorderSubtle, CircleShape)
                    .testTag("bottom_persona_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = "Personality",
                    tint = NeonMagenta,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Central Main Voice Toggle Bar
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (sessionState == VoiceSessionState.LISTENING) NeonCyan
                        else if (sessionState == VoiceSessionState.SPEAKING) NeonMagenta
                        else CyberSurfaceElevated
                    )
                    .border(
                        1.5.dp,
                        if (sessionState == VoiceSessionState.LISTENING) NeonCyan else CyberBorder,
                        RoundedCornerShape(24.dp)
                    )
                    .clickable { onOrbToggle() }
                    .padding(vertical = 12.dp)
                    .testTag("main_voice_action_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (sessionState == VoiceSessionState.LISTENING) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Voice Toggle",
                        tint = if (sessionState == VoiceSessionState.LISTENING || sessionState == VoiceSessionState.SPEAKING) Color.Black else NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = when (sessionState) {
                            VoiceSessionState.LISTENING -> "TAP TO STOP"
                            VoiceSessionState.SPEAKING -> "INTERRUPT"
                            VoiceSessionState.CONNECTING -> "LINKING..."
                            VoiceSessionState.THINKING -> "THINKING..."
                            else -> "TALK TO ZOYA"
                        },
                        color = if (sessionState == VoiceSessionState.LISTENING || sessionState == VoiceSessionState.SPEAKING) Color.Black else TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.5.sp
                    )
                }
            }

            // System Deck Hub
            IconButton(
                onClick = onOpenDeck,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(CyberSurfaceVariant)
                    .border(1.dp, CyberBorderSubtle, CircleShape)
                    .testTag("bottom_deck_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = "System Hub",
                    tint = NeonCyan,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
