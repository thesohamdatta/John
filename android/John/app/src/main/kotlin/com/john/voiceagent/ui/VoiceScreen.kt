package com.john.voiceagent.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.john.voiceagent.viewmodel.ConnectionState
import com.john.voiceagent.viewmodel.VoiceViewModel
import kotlin.math.sin

/**
 * Main voice interface screen
 * Minimal, voice-first design inspired by Her
 */
@Composable
fun VoiceScreen(viewModel: VoiceViewModel) {
    val connectionState by viewModel.connectionState.collectAsState()
    val isListening by viewModel.isListening.collectAsState()
    val agentSpeaking by viewModel.agentSpeaking.collectAsState()
    val audioLevel by viewModel.audioLevel.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0E27),
                        Color(0xFF1A1F3A)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top: Connection status
            ConnectionStatusIndicator(connectionState)

            // Center: Voice visualization & push-to-talk
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                // Agent name
                Text(
                    text = "John",
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Light
                )

                // Audio visualization
                AudioVisualizer(
                    isActive = isListening || agentSpeaking,
                    audioLevel = audioLevel,
                    isAgentSpeaking = agentSpeaking
                )

                // Push-to-talk button
                PushToTalkButton(
                    isListening = isListening,
                    isEnabled = connectionState == ConnectionState.Connected,
                    onPressStart = { viewModel.startListening() },
                    onPressEnd = { viewModel.stopListening() }
                )

                // Status message
                if (statusMessage.isNotEmpty()) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Bottom: Disconnect button
            if (connectionState == ConnectionState.Connected) {
                OutlinedButton(
                    onClick = { viewModel.disconnect() },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White.copy(alpha = 0.5f)
                    )
                ) {
                    Text("Disconnect")
                }
            } else {
                Button(
                    onClick = { viewModel.connect() },
                    enabled = connectionState != ConnectionState.Connecting
                ) {
                    Text(
                        when (connectionState) {
                            ConnectionState.Disconnected -> "Connect"
                            ConnectionState.Connecting -> "Connecting..."
                            else -> "Connected"
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ConnectionStatusIndicator(state: ConnectionState) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val color = when (state) {
            ConnectionState.Connected -> Color(0xFF4CAF50)
            ConnectionState.Connecting -> Color(0xFFFFC107)
            ConnectionState.Disconnected -> Color(0xFFF44336)
        }

        // Pulsing dot
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        val alpha by infiniteTransition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "alpha"
        )

        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = if (state == ConnectionState.Connected) alpha else 1f))
        )

        Text(
            text = when (state) {
                ConnectionState.Connected -> "Connected"
                ConnectionState.Connecting -> "Connecting..."
                ConnectionState.Disconnected -> "Disconnected"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.7f)
        )
    }
}

@Composable
fun AudioVisualizer(
    isActive: Boolean,
    audioLevel: Float,
    isAgentSpeaking: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(
        modifier = Modifier
            .size(200.dp)
            .padding(16.dp)
    ) {
        val centerX = size.width / 2
        val centerY = size.height / 2
        val radius = size.minDimension / 2

        if (isActive) {
            // Draw waveform
            val points = 60
            val amplitude = radius * 0.3f * audioLevel

            for (i in 0 until points) {
                val angle = (i.toFloat() / points) * 360f + phase
                val rad = Math.toRadians(angle.toDouble())
                val wave = sin(rad * 3) * amplitude
                val r = radius + wave.toFloat()

                val x = centerX + r * kotlin.math.cos(rad).toFloat()
                val y = centerY + r * kotlin.math.sin(rad).toFloat()

                drawCircle(
                    color = if (isAgentSpeaking) Color(0xFF64B5F6) else Color(0xFF81C784),
                    radius = 2f,
                    center = Offset(x, y),
                    alpha = 0.8f
                )
            }
        }

        // Center circle
        drawCircle(
            color = if (isActive) {
                if (isAgentSpeaking) Color(0xFF2196F3) else Color(0xFF4CAF50)
            } else {
                Color.White.copy(alpha = 0.2f)
            },
            radius = radius * 0.6f,
            center = Offset(centerX, centerY)
        )
    }
}

@Composable
fun PushToTalkButton(
    isListening: Boolean,
    isEnabled: Boolean,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isListening) 1.1f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .size(120.dp)
            .clip(CircleShape)
            .background(
                if (isListening) Color(0xFF4CAF50) else Color.White.copy(alpha = 0.1f)
            )
            .pointerInput(isEnabled) {
                if (isEnabled) {
                    detectTapGestures(
                        onPress = {
                            onPressStart()
                            tryAwaitRelease()
                            onPressEnd()
                        }
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isListening) "Listening..." else "Hold to Talk",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
            fontWeight = if (isListening) FontWeight.Bold else FontWeight.Normal
        )
    }
}
