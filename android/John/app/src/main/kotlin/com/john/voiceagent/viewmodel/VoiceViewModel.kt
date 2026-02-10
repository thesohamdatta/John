package com.john.voiceagent.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.john.voiceagent.livekit.LiveKitManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ConnectionState {
    Disconnected,
    Connecting,
    Connected
}

/**
 * ViewModel for voice interface
 * Manages LiveKit connection and UI state
 */
class VoiceViewModel(application: Application) : AndroidViewModel(application) {
    private val liveKitManager = LiveKitManager(application.applicationContext)

    private val _connectionState = MutableStateFlow(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _agentSpeaking = MutableStateFlow(false)
    val agentSpeaking: StateFlow<Boolean> = _agentSpeaking.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _statusMessage = MutableStateFlow("")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    init {
        // Observe LiveKit manager state
        viewModelScope.launch {
            liveKitManager.connectionState.collect { state ->
                _connectionState.value = state
            }
        }

        viewModelScope.launch {
            liveKitManager.agentSpeaking.collect { speaking ->
                _agentSpeaking.value = speaking
            }
        }

        viewModelScope.launch {
            liveKitManager.audioLevel.collect { level ->
                _audioLevel.value = level
            }
        }

        viewModelScope.launch {
            liveKitManager.statusMessage.collect { message ->
                _statusMessage.value = message
            }
        }
    }

    fun connect() {
        viewModelScope.launch {
            _connectionState.value = ConnectionState.Connecting
            _statusMessage.value = "Connecting to John..."
            
            try {
                liveKitManager.connect()
                _connectionState.value = ConnectionState.Connected
                _statusMessage.value = "Connected. Hold to talk."
            } catch (e: Exception) {
                _connectionState.value = ConnectionState.Disconnected
                _statusMessage.value = "Connection failed: ${e.message}"
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            liveKitManager.disconnect()
            _connectionState.value = ConnectionState.Disconnected
            _statusMessage.value = "Disconnected"
        }
    }

    fun startListening() {
        if (_connectionState.value != ConnectionState.Connected) return
        
        viewModelScope.launch {
            _isListening.value = true
            _statusMessage.value = "Listening..."
            liveKitManager.startPublishingAudio()
        }
    }

    fun stopListening() {
        viewModelScope.launch {
            _isListening.value = false
            _statusMessage.value = ""
            liveKitManager.stopPublishingAudio()
        }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            liveKitManager.disconnect()
        }
    }
}
