package com.john.voiceagent.livekit

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.util.Log
import com.google.gson.Gson
import com.john.voiceagent.api.TokenService
import com.john.voiceagent.viewmodel.ConnectionState
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.Room
import io.livekit.android.room.participant.LocalParticipant
import io.livekit.android.room.track.LocalAudioTrack
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.TrackPublication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

/**
 * LiveKit Manager with RPC Tool Execution
 * Handles room connection, audio publishing, and Android tool execution
 */
class LiveKitManager(private val context: Context) {
    private var room: Room? = null
    private var localAudioTrack: LocalAudioTrack? = null
    private val tokenService = TokenService()
    private val gson = Gson()
    private val scope = CoroutineScope(Dispatchers.Main)

    private val _connectionState = MutableStateFlow(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _agentSpeaking = MutableStateFlow(false)
    val agentSpeaking: StateFlow<Boolean> = _agentSpeaking.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _statusMessage = MutableStateFlow("")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    companion object {
        private const val TAG = "LiveKitManager"
    }

    /**
     * Connect to LiveKit room
     */
    suspend fun connect() {
        try {
            _connectionState.value = ConnectionState.Connecting
            _statusMessage.value = "Connecting..."

            // Generate user ID (in production, use authenticated user ID)
            val userId = "android-user-${UUID.randomUUID().toString().substring(0, 8)}"

            // Get token from server
            val tokenResponse = tokenService.getToken(userId)

            // Initialize LiveKit room
            val newRoom = LiveKit.create(
                appContext = context.applicationContext
            )

            // Setup RPC handlers BEFORE connecting
            setupRpcHandlers(newRoom.localParticipant)

            // Setup event listeners
            setupRoomListeners(newRoom)

            // Connect to room
            newRoom.connect(
                url = tokenResponse.url,
                token = tokenResponse.token
            )

            this.room = newRoom
            _connectionState.value = ConnectionState.Connected
            _statusMessage.value = "Connected"

            Log.i(TAG, "✅ Connected to room: ${tokenResponse.roomName}")

        } catch (e: Exception) {
            Log.e(TAG, "❌ Connection failed", e)
            _connectionState.value = ConnectionState.Disconnected
            _statusMessage.value = "Connection failed: ${e.message}"
            throw e
        }
    }

    /**
     * Setup RPC method handlers for agent tool execution
     */
    private fun setupRpcHandlers(localParticipant: LocalParticipant) {
        // Task creation
        localParticipant.registerRpcMethod("create_task") { data ->
            try {
                val payload = JSONObject(data.payload)
                val title = payload.getString("title")
                val dueDate = payload.optString("due_date", null)
                val notes = payload.optString("notes", null)

                Log.i(TAG, "📝 Creating task: $title")

                // TODO: Integrate with actual task management system
                // For now, just log and return success
                
                JSONObject().apply {
                    put("status", "ok")
                    put("message", "Task created: $title")
                }.toString()
            } catch (e: Exception) {
                Log.e(TAG, "❌ Task creation failed", e)
                JSONObject().apply {
                    put("status", "error")
                    put("message", e.message)
                }.toString()
            }
        }

        // Calendar/Schedule query
        localParticipant.registerRpcMethod("get_schedule") { data ->
            try {
                val payload = JSONObject(data.payload)
                val dateRange = payload.optString("date_range", "today")

                Log.i(TAG, "📅 Querying schedule: $dateRange")

                // TODO: Query actual Android Calendar
                // For now, return mock events
                val mockEvents = listOf(
                    mapOf("time" to "10:00 AM", "title" to "Team Meeting"),
                    mapOf("time" to "2:00 PM", "title" to "Client Call")
                )

                JSONObject().apply {
                    put("status", "ok")
                    put("events", gson.toJson(mockEvents))
                }.toString()
            } catch (e: Exception) {
                Log.e(TAG, "❌ Schedule query failed", e)
                JSONObject().apply {
                    put("status", "error")
                    put("message", e.message)
                }.toString()
            }
        }

        // Send message
        localParticipant.registerRpcMethod("send_message") { data ->
            try {
                val payload = JSONObject(data.payload)
                val recipient = payload.getString("recipient")
                val message = payload.getString("message")
                val platform = payload.optString("platform", "sms")

                Log.i(TAG, "📤 Sending message to $recipient via $platform")

                // TODO: Implement actual SMS/email sending
                // For now, just log
                
                JSONObject().apply {
                    put("status", "ok")
                    put("message", "Message sent to $recipient")
                }.toString()
            } catch (e: Exception) {
                Log.e(TAG, "❌ Message send failed", e)
                JSONObject().apply {
                    put("status", "error")
                    put("message", e.message)
                }.toString()
            }
        }

        // Make call
        localParticipant.registerRpcMethod("make_call") { data ->
            try {
                val payload = JSONObject(data.payload)
                val contact = payload.getString("contact")

                Log.i(TAG, "📞 Initiating call to $contact")

                // TODO: Implement actual phone call
                // For now, just log
                
                JSONObject().apply {
                    put("status", "ok")
                    put("message", "Calling $contact")
                }.toString()
            } catch (e: Exception) {
                Log.e(TAG, "❌ Call initiation failed", e)
                JSONObject().apply {
                    put("status", "error")
                    put("message", e.message)
                }.toString()
            }
        }

        Log.i(TAG, "✅ RPC handlers registered")
    }

    /**
     * Setup room event listeners
     */
    private fun setupRoomListeners(room: Room) {
        scope.launch {
            room.events.collect { event ->
                when (event) {
                    is RoomEvent.TrackSubscribed -> {
                        if (event.track.kind == Track.Kind.AUDIO) {
                            _agentSpeaking.value = true
                            Log.d(TAG, "🎤 Agent started speaking")
                        }
                    }
                    is RoomEvent.TrackUnsubscribed -> {
                        if (event.track.kind == Track.Kind.AUDIO) {
                            _agentSpeaking.value = false
                            Log.d(TAG, "🔇 Agent stopped speaking")
                        }
                    }
                    is RoomEvent.Disconnected -> {
                        _connectionState.value = ConnectionState.Disconnected
                        _statusMessage.value = "Disconnected"
                        Log.i(TAG, "🔌 Disconnected from room")
                    }
                    is RoomEvent.Reconnecting -> {
                        _statusMessage.value = "Reconnecting..."
                        Log.i(TAG, "🔄 Reconnecting...")
                    }
                    is RoomEvent.Reconnected -> {
                        _statusMessage.value = "Reconnected"
                        Log.i(TAG, "✅ Reconnected")
                    }
                    is RoomEvent.ParticipantConnected -> {
                        Log.i(TAG, "👤 Participant joined: ${event.participant.identity}")
                    }
                    else -> {
                        // Log other events for debugging
                        Log.d(TAG, "Room event: ${event::class.simpleName}")
                    }
                }
            }
        }
    }

    /**
     * Start publishing microphone audio
     */
    suspend fun startPublishingAudio() {
        val room = this.room ?: run {
            Log.w(TAG, "⚠️  Cannot publish audio: not connected")
            return
        }

        try {
            if (localAudioTrack == null) {
                localAudioTrack = room.localParticipant.createAudioTrack("microphone")
            }

            localAudioTrack?.let { track ->
                room.localParticipant.publishAudioTrack(track)
                _audioLevel.value = 0.5f
                Log.d(TAG, "🎙️  Publishing audio")
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to publish audio", e)
        }
    }

    /**
     * Stop publishing microphone audio
     */
    suspend fun stopPublishingAudio() {
        val room = this.room ?: return

        try {
            localAudioTrack?.let { track ->
                room.localParticipant.unpublishTrack(track)
                _audioLevel.value = 0f
                Log.d(TAG, "🔇 Stopped publishing audio")
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to stop publishing audio", e)
        }
    }

    /**
     * Disconnect from room
     */
    suspend fun disconnect() {
        try {
            room?.disconnect()
            room = null
            localAudioTrack = null
            _connectionState.value = ConnectionState.Disconnected
            _agentSpeaking.value = false
            _audioLevel.value = 0f
            _statusMessage.value = ""
            Log.i(TAG, "👋 Disconnected")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error during disconnect", e)
        }
    }
}
