# LIVEKIT COMPLETE TECHNICAL CONTEXT
## For Building "John" - Emotional AI Companion Android Application

**Document Purpose:** This is a comprehensive technical reference containing all necessary LiveKit knowledge for building the John Android application. Feed this entire document to your AI coding assistant (Antigravity) for complete technical context.

---

## TABLE OF CONTENTS

1. [LiveKit Architecture Overview](#1-livekit-architecture-overview)
2. [Android SDK Complete Reference](#2-android-sdk-complete-reference)
3. [LiveKit Agents Framework (Python)](#3-livekit-agents-framework-python)
4. [RPC (Remote Procedure Calls)](#4-rpc-remote-procedure-calls)
5. [Jetpack Compose Components](#5-jetpack-compose-components)
6. [Complete Implementation Examples](#6-complete-implementation-examples)
7. [Token Authentication](#7-token-authentication)
8. [Production Deployment](#8-production-deployment)
9. [Common Patterns & Best Practices](#9-common-patterns--best-practices)
10. [Troubleshooting Guide](#10-troubleshooting-guide)

---

## 1. LIVEKIT ARCHITECTURE OVERVIEW

### What is LiveKit?

LiveKit is an **open-source WebRTC platform** for building realtime audio, video, and data applications. It provides:
- Production-grade WebRTC infrastructure
- SDK ecosystem for all major platforms
- Built-in agent orchestration for AI applications
- Realtime data exchange capabilities

### How LiveKit Works for Voice AI

```
┌──────────────────────────────────────────────────────────┐
│                    USER'S PHONE                          │
│  ┌────────────────────────────────────────────────────┐  │
│  │         John Android App                           │  │
│  │  - LiveKit Android SDK                             │  │
│  │  - Microphone → Audio Track (published)            │  │
│  │  - Speaker ← Audio Track (subscribed)              │  │
│  │  - RPC Methods (registered for tool execution)    │  │
│  └────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────┘
                         ↕ WebRTC
┌──────────────────────────────────────────────────────────┐
│              LiveKit Server (Cloud or Self-Hosted)        │
│  - SFU (Selective Forwarding Unit)                       │
│  - Room Management                                        │
│  - Participant Signaling                                 │
│  - Agent Dispatch                                        │
└──────────────────────────────────────────────────────────┘
                         ↕ WebRTC
┌──────────────────────────────────────────────────────────┐
│                   John Agent (Python)                     │
│  ┌────────────────────────────────────────────────────┐  │
│  │  Voice Pipeline:                                   │  │
│  │  User Audio → STT → LLM → TTS → Agent Audio       │  │
│  │  (Deepgram)   (GPT-4o) (ElevenLabs)               │  │
│  ├────────────────────────────────────────────────────┤  │
│  │  Tools (via RPC to Android):                       │  │
│  │  - web_search()                                    │  │
│  │  - create_task()                                   │  │
│  │  - check_schedule()                                │  │
│  │  - send_message()                                  │  │
│  │  - make_call()                                     │  │
│  └────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────┘
```

### Key Concepts

**Room:** Virtual space where participants (users and agents) connect

**Participant:** An entity in the room (can be a user or an agent)

**Track:** Media stream (audio/video) published/subscribed by participants

**Agent:** Server-side participant powered by AI that processes audio/video/data

**RPC (Remote Procedure Call):** Method calls between participants for executing custom functions

**Token:** JWT-based authentication for secure room access

---

## 2. ANDROID SDK COMPLETE REFERENCE

### 2.1 Installation & Setup

#### Gradle Dependencies (build.gradle.kts)

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.yourname.john"
    compileSdk = 34
    
    defaultConfig {
        applicationId = "com.yourname.john"
        minSdk = 26  // LiveKit requires API 26+
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    
    buildFeatures {
        compose = true
    }
    
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
}

dependencies {
    // LiveKit Android SDK - Core
    implementation("io.livekit:livekit-android:2.23.3")
    
    // LiveKit Compose Components - CRITICAL for VoiceAssistantBarVisualizer
    implementation("io.livekit:livekit-android-compose-components:2.1.2")
    
    // Optional: CameraX support (if you need video later)
    // implementation("io.livekit:livekit-android-camerax:2.23.3")
    
    // Jetpack Compose BOM (Bill of Materials)
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.8.2")
    
    // ViewModel & Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    
    // Hilt for Dependency Injection
    implementation("com.google.dagger:hilt-android:2.50")
    ksp("com.google.dagger:hilt-compiler:2.50")
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")
    
    // Networking (for token server)
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    
    // Permissions handling
    implementation("com.google.accompanist:accompanist-permissions:0.34.0")
}
```

#### settings.gradle.kts

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }  // REQUIRED for LiveKit
    }
}

rootProject.name = "John"
include(":app")
```

### 2.2 Core LiveKit Android Classes

#### Room Class

The primary class for managing connection to LiveKit rooms.

```kotlin
import io.livekit.android.LiveKit
import io.livekit.android.room.Room
import io.livekit.android.events.RoomEvent

// Create Room instance
val room = LiveKit.create(
    appContext = applicationContext,
    options = RoomOptions(
        adaptiveStream = true,
        dynacast = true,
        audioOptions = AudioOptions()
    )
)

// Connect to room
lifecycleScope.launch {
    room.connect(
        url = "wss://your-livekit-server.com",
        token = "your-jwt-token"
    )
}
```

#### Key Room Properties

```kotlin
// Room state
room.state: Room.State  // CONNECTING, CONNECTED, DISCONNECTING, DISCONNECTED

// Participants
room.localParticipant: LocalParticipant
room.remoteParticipants: Map<String, RemoteParticipant>

// Tracks
room.localParticipant.audioTracks: List<LocalTrackPublication>

// Events (as Flow)
room.events: Flow<RoomEvent>
```

#### RoomEvent Types

```kotlin
sealed class RoomEvent {
    // Connection events
    data class Connected(val room: Room) : RoomEvent()
    data class Disconnected(val room: Room, val error: Exception?) : RoomEvent()
    data class Reconnecting(val room: Room) : RoomEvent()
    data class Reconnected(val room: Room) : RoomEvent()
    
    // Participant events
    data class ParticipantConnected(val participant: RemoteParticipant) : RoomEvent()
    data class ParticipantDisconnected(val participant: RemoteParticipant) : RoomEvent()
    
    // Track events
    data class TrackSubscribed(
        val track: Track,
        val publication: RemoteTrackPublication,
        val participant: RemoteParticipant
    ) : RoomEvent()
    
    data class TrackUnsubscribed(
        val track: Track,
        val publication: RemoteTrackPublication,
        val participant: RemoteParticipant
    ) : RoomEvent()
    
    // Agent-specific events
    data class AgentStateChanged(val state: AgentState) : RoomEvent()
    data class TranscriptionReceived(val transcription: String) : RoomEvent()
}
```

#### AgentState Enum

```kotlin
enum class AgentState {
    IDLE,           // Agent is idle
    LISTENING,      // Agent is listening to user
    THINKING,       // Agent is processing (LLM inference)
    SPEAKING        // Agent is speaking
}
```

### 2.3 Audio Track Handling

#### Publishing Microphone

```kotlin
lifecycleScope.launch {
    room.localParticipant.setMicrophoneEnabled(true)
}
```

#### Subscribing to Agent Audio

Audio from subscribed tracks is **automatically played** through the device speaker. No manual handling needed.

```kotlin
// Subscribed audio plays automatically
room.events.collect { event ->
    when (event) {
        is RoomEvent.TrackSubscribed -> {
            if (event.track is AudioTrack) {
                // Audio will play automatically
                Log.d("John", "Subscribed to agent audio")
            }
        }
    }
}
```

### 2.4 Permissions

#### AndroidManifest.xml

```xml
<manifest>
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.RECORD_AUDIO" />
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-permission android:name="android.permission.READ_CONTACTS" />
    <uses-permission android:name="android.permission.READ_CALENDAR" />
    <uses-permission android:name="android.permission.SEND_SMS" />
    <uses-permission android:name="android.permission.CALL_PHONE" />
    
    <application>
        <!-- Your app configuration -->
    </application>
</manifest>
```

#### Runtime Permission Request (Compose)

```kotlin
import com.google.accompanist.permissions.rememberMultiplePermissionsState

@Composable
fun RequestPermissions() {
    val permissionState = rememberMultiplePermissionsState(
        listOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_CALENDAR
        )
    )
    
    LaunchedEffect(Unit) {
        if (!permissionState.allPermissionsGranted) {
            permissionState.launchMultiplePermissionRequest()
        }
    }
    
    if (permissionState.allPermissionsGranted) {
        // Show main UI
        MainScreen()
    } else {
        // Show permission explanation
        PermissionExplanationScreen()
    }
}
```

---

## 3. LIVEKIT AGENTS FRAMEWORK (PYTHON)

### 3.1 Installation

```bash
# Install LiveKit Agents with common plugins
pip install "livekit-agents[openai,deepgram,elevenlabs,silero,turn-detector]~=1.0"

# Or with specific plugins
pip install livekit-agents
pip install livekit-plugins-openai
pip install livekit-plugins-deepgram
pip install livekit-plugins-elevenlabs
pip install livekit-plugins-silero
```

### 3.2 Agent Structure

#### Basic Agent Template

```python
import asyncio
from livekit import agents, rtc
from livekit.agents import JobContext, WorkerOptions, cli
from livekit.plugins import deepgram, openai, elevenlabs, silero

async def entrypoint(ctx: JobContext):
    """Entry point - called when agent is dispatched to a room"""
    
    # Connect to room
    await ctx.connect()
    
    # Initialize AI components
    stt = deepgram.STT(model="nova-2")
    llm_client = openai.LLM(model="gpt-4o")
    tts = elevenlabs.TTS(voice="Adam", model="eleven_turbo_v2_5")
    
    # Create voice assistant
    assistant = agents.voice.VoiceAgent(
        instructions="""You are John, an empathetic AI companion...""",
        stt=stt,
        llm=llm_client,
        tts=tts,
    )
    
    # Start assistant session
    await assistant.start(ctx.room)
    
    # Keep agent running
    await assistant.wait_until_done()

if __name__ == "__main__":
    cli.run_app(WorkerOptions(entrypoint_fnc=entrypoint))
```

### 3.3 Agent Session & Voice Agent

#### Using AgentSession (Recommended for Voice AI)

```python
from livekit import agents
from livekit.agents import AgentSession, Agent

async def entrypoint(ctx: agents.JobContext):
    await ctx.connect()
    
    session = AgentSession(
        llm=openai.realtime.RealtimeModel(
            voice="coral",
            instructions="You are John..."
        )
    )
    
    await session.start(
        room=ctx.room,
        agent=Agent(instructions="You are John...")
    )
    
    # Generate initial greeting
    await session.generate_reply(
        instructions="Greet the user warmly and naturally."
    )
```

#### VoiceAgent Class

```python
from livekit.agents import voice

class JohnAgent(voice.Agent):
    def __init__(self):
        super().__init__(
            instructions=JOHN_PERSONALITY,
            chat_ctx=llm.ChatContext(),
            tools={
                "web_search": self.web_search_tool,
                "create_task": self.create_task_tool,
                # ... more tools
            }
        )
    
    async def on_enter(self):
        """Called when agent joins room"""
        await self.session.generate_reply(
            instructions="Greet warmly and briefly"
        )
    
    async def on_message(self, message: llm.ChatMessage):
        """Handle each user message"""
        # Custom processing before response
        await super().on_message(message)
```

### 3.4 Function Tools (LLM Tool Calling)

#### Defining Tools

```python
from livekit import agents, llm
import json

@llm.function_tool(
    description="Search the web for current information"
)
async def web_search_tool(
    query: str,
    ctx: llm.FunctionContext
) -> str:
    """
    Args:
        query: Search query string
        ctx: Function context with room and participant info
    
    Returns:
        Search results as string
    """
    # Implement web search (Tavily, Perplexity, etc.)
    results = await search_web(query)
    return f"Search results for '{query}': {results}"

@llm.function_tool(
    description="Create a task or reminder for the user"
)
async def create_task_tool(
    task_description: str,
    due_date: str = None,
    ctx: llm.FunctionContext = None
) -> str:
    """Create task via RPC to Android app"""
    try:
        # Send RPC to Android
        response = await ctx.room.local_participant.perform_rpc(
            destination_identity="android_client",  # User's identity
            method="create_task",
            payload=json.dumps({
                "description": task_description,
                "due_date": due_date
            }),
            response_timeout=10.0
        )
        return f"Task created: {task_description}"
    except Exception as e:
        return f"Failed to create task: {str(e)}"
```

#### Registering Tools

```python
assistant = voice.Agent(
    instructions="...",
    tools={
        "web_search": web_search_tool,
        "create_task": create_task_tool,
        "check_schedule": check_schedule_tool,
    }
)
```

### 3.5 Voice Pipeline Configuration

#### STT (Speech-to-Text) Options

```python
from livekit.plugins import deepgram

# Deepgram (recommended for voice AI)
stt = deepgram.STT(
    model="nova-2",
    language="en-US",
    smart_format=True,
    interim_results=True
)
```

#### LLM Options

```python
from livekit.plugins import openai

# OpenAI GPT-4o
llm = openai.LLM(
    model="gpt-4o",
    temperature=0.7,
    max_tokens=1000
)
```

#### TTS (Text-to-Speech) Options

```python
from livekit.plugins import elevenlabs, cartesia

# ElevenLabs (best emotional range)
tts = elevenlabs.TTS(
    voice="Adam",  # or custom voice ID
    model="eleven_turbo_v2_5",
    stability=0.5,
    similarity_boost=0.75
)

# Cartesia (lowest latency)
tts = cartesia.TTS(
    voice="248be419-c632-4f23-adf1-5324ed7dbf1d",
    model="sonic-english"
)
```

### 3.6 Conversation Management

#### Chat Context

```python
from livekit import llm

# Initialize chat context
chat_ctx = llm.ChatContext(
    messages=[
        llm.ChatMessage(
            role="system",
            content="You are John, an empathetic AI companion..."
        )
    ]
)

# Add user message
chat_ctx.messages.append(
    llm.ChatMessage(role="user", content="Hello")
)

# Add assistant response
chat_ctx.messages.append(
    llm.ChatMessage(role="assistant", content="Hi there!")
)
```

#### Memory & Context Window

```python
# Store conversation history
conversation_memory = []

async def on_message(self, message: llm.ChatMessage):
    # Add to memory
    self.conversation_memory.append(message)
    
    # Keep only last N messages to manage context window
    if len(self.conversation_memory) > 20:
        self.conversation_memory = self.conversation_memory[-20:]
    
    # Include memory in context
    self.chat_ctx.messages = [
        system_message,
        *self.conversation_memory
    ]
```

---

## 4. RPC (REMOTE PROCEDURE CALLS)

### 4.1 What is RPC?

RPC allows participants in a LiveKit room to call methods on each other. For John, the **agent calls methods on the Android app** to execute actions like creating tasks, sending messages, etc.

```
Agent (Python)                     Android App
     |                                  |
     |  performRpc("create_task", ...)  |
     |--------------------------------->|
     |                                  | Execute: Create task in DB
     |        "Task created"            |
     |<---------------------------------|
     |                                  |
```

### 4.2 Android: Registering RPC Methods

#### Register Methods Before Connecting

```kotlin
import io.livekit.android.room.participant.RpcHandler
import io.livekit.android.room.participant.RpcInvocationData
import io.livekit.android.rpc.RpcError
import kotlinx.serialization.json.*

class JohnViewModel : ViewModel() {
    
    private lateinit var room: Room
    
    suspend fun connectToRoom(url: String, token: String) {
        room = LiveKit.create(applicationContext)
        
        // Register RPC methods BEFORE connecting
        registerRpcMethods()
        
        // Now connect
        room.connect(url, token)
    }
    
    private fun registerRpcMethods() {
        // Create Task
        room.localParticipant.registerRpcMethod("create_task") { data ->
            handleCreateTask(data)
        }
        
        // Check Schedule
        room.localParticipant.registerRpcMethod("get_schedule") { data ->
            handleGetSchedule(data)
        }
        
        // Send Message
        room.localParticipant.registerRpcMethod("send_message") { data ->
            handleSendMessage(data)
        }
        
        // Make Call
        room.localParticipant.registerRpcMethod("make_call") { data ->
            handleMakeCall(data)
        }
    }
    
    private suspend fun handleCreateTask(data: RpcInvocationData): String {
        return try {
            val payload = Json.decodeFromString<JsonObject>(data.payload)
            val description = payload["description"]?.jsonPrimitive?.content
            val dueDate = payload["due_date"]?.jsonPrimitive?.content
            
            // Save to database
            val taskId = taskRepository.createTask(
                description = description ?: "",
                dueDate = dueDate
            )
            
            // Return success response
            Json.encodeToString(mapOf(
                "success" to true,
                "task_id" to taskId
            ))
        } catch (e: Exception) {
            throw RpcError(
                code = 1500,
                message = "Failed to create task: ${e.message}"
            )
        }
    }
    
    private suspend fun handleGetSchedule(data: RpcInvocationData): String {
        return try {
            val payload = Json.decodeFromString<JsonObject>(data.payload)
            val date = payload["date"]?.jsonPrimitive?.content ?: "today"
            
            // Query calendar
            val events = calendarRepository.getEventsForDate(date)
            
            // Format response
            val eventList = events.joinToString("\n") { event ->
                "${event.time}: ${event.title}"
            }
            
            Json.encodeToString(mapOf(
                "success" to true,
                "events" to eventList,
                "date" to date
            ))
        } catch (e: Exception) {
            throw RpcError(
                code = 1500,
                message = "Failed to get schedule: ${e.message}"
            )
        }
    }
    
    private suspend fun handleSendMessage(data: RpcInvocationData): String {
        return try {
            val payload = Json.decodeFromString<JsonObject>(data.payload)
            val recipient = payload["recipient"]?.jsonPrimitive?.content
            val message = payload["message"]?.jsonPrimitive?.content
            
            // Send SMS
            smsRepository.sendMessage(recipient!!, message!!)
            
            Json.encodeToString(mapOf(
                "success" to true,
                "message" to "Message sent to $recipient"
            ))
        } catch (e: Exception) {
            throw RpcError(
                code = 1500,
                message = "Failed to send message: ${e.message}"
            )
        }
    }
    
    private suspend fun handleMakeCall(data: RpcInvocationData): String {
        return try {
            val payload = Json.decodeFromString<JsonObject>(data.payload)
            val contact = payload["contact"]?.jsonPrimitive?.content
            
            // Initiate call
            callRepository.makeCall(contact!!)
            
            Json.encodeToString(mapOf(
                "success" to true,
                "message" to "Calling $contact..."
            ))
        } catch (e: Exception) {
            throw RpcError(
                code = 1500,
                message = "Failed to make call: ${e.message}"
            )
        }
    }
}
```

#### RPC Handler Signature

```kotlin
typealias RpcHandler = suspend (RpcInvocationData) -> String

data class RpcInvocationData(
    val requestId: String,              // Unique request ID
    val callerIdentity: String,          // Who called this method
    val payload: String,                 // JSON payload
    val responseTimeout: Duration        // How long caller will wait
)
```

#### Error Handling

```kotlin
// Throw RpcError for expected failures
throw RpcError(
    code = 1500,                    // 1001-1999 reserved for LiveKit
    message = "User-friendly error message",
    data = """{"additional": "context"}"""  // Optional
)

// Other exceptions become generic 1500 "Application Error"
```

### 4.3 Agent: Calling RPC Methods

```python
import json
from livekit import agents, rtc

async def create_task_tool(
    task_description: str,
    due_date: str = None,
    ctx: agents.llm.FunctionContext = None
) -> str:
    try:
        # Call RPC on Android app
        response = await ctx.room.local_participant.perform_rpc(
            destination_identity="android_client_identity",  # User's identity
            method="create_task",
            payload=json.dumps({
                "description": task_description,
                "due_date": due_date
            }),
            response_timeout=10.0  # 10 seconds
        )
        
        # Parse response
        result = json.loads(response.payload)
        
        if result.get("success"):
            return f"Task created: {task_description}"
        else:
            return f"Failed to create task: {result.get('message')}"
            
    except rtc.RpcError as e:
        return f"RPC Error ({e.code}): {e.message}"
    except Exception as e:
        return f"Unexpected error: {str(e)}"
```

#### Getting User Identity

```python
# In agent context
async def entrypoint(ctx: agents.JobContext):
    await ctx.connect()
    
    # Get first remote participant (the user)
    participants = list(ctx.room.remote_participants.values())
    if participants:
        user_identity = participants[0].identity
        print(f"Connected to user: {user_identity}")
```

---

## 5. JETPACK COMPOSE COMPONENTS

### 5.1 VoiceAssistantBarVisualizer

The **most important component** for visualizing the agent's voice.

```kotlin
import io.livekit.android.compose.ui.audio.VoiceAssistantBarVisualizer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

@Composable
fun JohnVisualizer(agentState: AgentState?, audioTrack: TrackReference?) {
    VoiceAssistantBarVisualizer(
        agentState = agentState,
        audioTrackRef = audioTrack,
        modifier = Modifier
            .fillMaxWidth(0.8f)
            .height(120.dp),
        barCount = 15,              // Number of vertical bars
        loPass = 50,                // Low frequency filter
        hiPass = 150,               // High frequency filter
        brush = SolidColor(Color(0xFF1FD5F9)),  // Bar color
        barWidth = 8.dp,            // Width of each bar
        minHeight = 0.2f,           // Minimum bar height (0.0 - 1.0)
        maxHeight = 1.0f            // Maximum bar height (0.0 - 1.0)
    )
}
```

#### How It Works

1. Subscribes to agent's audio track
2. Performs FFT (Fast Fourier Transform) on audio
3. Visualizes frequency amplitudes as animated bars
4. Changes based on `AgentState`:
   - `SPEAKING`: Active, animated bars
   - `LISTENING`: Low, pulsing bars
   - `THINKING`: Medium, gentle animation
   - `IDLE`: Minimal activity

### 5.2 RoomScope & Room Management

#### Creating Room Scope

```kotlin
import io.livekit.android.compose.state.rememberRoomScope
import io.livekit.android.room.Room

@Composable
fun MainScreen(viewModel: JohnViewModel = hiltViewModel()) {
    val roomScope = rememberRoomScope()
    val state by viewModel.state.collectAsState()
    
    LaunchedEffect(Unit) {
        viewModel.connect(roomScope.room)
    }
    
    RoomScope(roomScope.room) {
        // Components inside here have access to room
        JohnUI()
    }
}
```

#### Accessing Room in Composables

```kotlin
import io.livekit.android.compose.state.LocalRoom

@Composable
fun JohnUI() {
    val room = LocalRoom.current  // Access room from context
    
    val agentState by remember {
        room.events
            .filterIsInstance<RoomEvent.AgentStateChanged>()
            .map { it.state }
    }.collectAsState(initial = AgentState.IDLE)
    
    VoiceAssistantBarVisualizer(
        agentState = agentState,
        audioTrackRef = /* get agent audio track */
    )
}
```

### 5.3 TrackReference

Used to reference audio/video tracks for components.

```kotlin
import io.livekit.android.compose.state.TrackReference
import io.livekit.android.room.track.Track

// Get agent's audio track
val agentAudioTrack: TrackReference? = remember(room.remoteParticipants) {
    room.remoteParticipants.values
        .firstOrNull { it.identity == "agent" }
        ?.audioTracks
        ?.firstOrNull()
        ?.let { publication ->
            TrackReference(
                participant = publication.participant,
                publication = publication,
                source = Track.Source.MICROPHONE
            )
        }
}
```

---

## 6. COMPLETE IMPLEMENTATION EXAMPLES

### 6.1 Complete Android ViewModel

```kotlin
@HiltViewModel
class JohnViewModel @Inject constructor(
    private val tokenRepository: TokenRepository,
    private val taskRepository: TaskRepository,
    private val calendarRepository: CalendarRepository,
    private val application: Application
) : ViewModel() {

    private val _state = MutableStateFlow(JohnUiState())
    val state: StateFlow<JohnUiState> = _state.asStateFlow()

    private var room: Room? = null

    fun connect() {
        viewModelScope.launch {
            try {
                _state.update { it.copy(isConnecting = true) }
                
                // Create room
                room = LiveKit.create(
                    appContext = application,
                    options = RoomOptions(
                        adaptiveStream = true,
                        dynacast = true
                    )
                )
                
                // Register RPC methods
                registerRpcMethods(room!!)
                
                // Get token
                val token = tokenRepository.getToken()
                
                // Connect
                room!!.connect(
                    url = "wss://your-server.livekit.cloud",
                    token = token
                )
                
                // Observe events
                observeRoomEvents(room!!)
                
                // Enable microphone
                room!!.localParticipant.setMicrophoneEnabled(true)
                
                _state.update { 
                    it.copy(
                        isConnected = true,
                        isConnecting = false
                    ) 
                }
                
            } catch (e: Exception) {
                _state.update { 
                    it.copy(
                        isConnecting = false,
                        error = e.message
                    ) 
                }
            }
        }
    }

    private fun registerRpcMethods(room: Room) {
        room.localParticipant.registerRpcMethod("create_task") { data ->
            handleCreateTask(data)
        }
        
        room.localParticipant.registerRpcMethod("get_schedule") { data ->
            handleGetSchedule(data)
        }
    }

    private suspend fun handleCreateTask(data: RpcInvocationData): String {
        // Implementation from section 4.2
        return """{"success": true}"""
    }

    private suspend fun handleGetSchedule(data: RpcInvocationData): String {
        // Implementation from section 4.2
        return """{"success": true, "events": "..."}"""
    }

    private suspend fun observeRoomEvents(room: Room) {
        room.events.collect { event ->
            when (event) {
                is RoomEvent.AgentStateChanged -> {
                    _state.update { it.copy(agentState = event.state) }
                }
                
                is RoomEvent.TrackSubscribed -> {
                    if (event.track is AudioTrack) {
                        _state.update { 
                            it.copy(agentAudioTrack = TrackReference(
                                participant = event.participant,
                                publication = event.publication,
                                source = Track.Source.MICROPHONE
                            ))
                        }
                    }
                }
                
                is RoomEvent.Disconnected -> {
                    _state.update { 
                        it.copy(
                            isConnected = false,
                            error = event.error?.message
                        ) 
                    }
                }
                
                else -> {}
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            room?.disconnect()
            _state.value = JohnUiState()
        }
    }

    override fun onCleared() {
        super.onCleared()
        room?.disconnect()
    }
}

data class JohnUiState(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val agentState: AgentState = AgentState.IDLE,
    val agentAudioTrack: TrackReference? = null,
    val error: String? = null
)
```

### 6.2 Complete Main Screen (Compose)

```kotlin
@Composable
fun MainScreen(
    viewModel: JohnViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    
    // Request permissions
    val permissionState = rememberMultiplePermissionsState(
        listOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_CALENDAR
        )
    )
    
    LaunchedEffect(Unit) {
        if (!permissionState.allPermissionsGranted) {
            permissionState.launchMultiplePermissionRequest()
        } else {
            viewModel.connect()
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            !permissionState.allPermissionsGranted -> {
                PermissionScreen()
            }
            
            state.isConnecting -> {
                ConnectingScreen()
            }
            
            state.error != null -> {
                ErrorScreen(error = state.error!!) {
                    viewModel.connect()
                }
            }
            
            state.isConnected -> {
                JohnUI(
                    agentState = state.agentState,
                    audioTrack = state.agentAudioTrack,
                    onDisconnect = { viewModel.disconnect() }
                )
            }
        }
    }
}

@Composable
fun JohnUI(
    agentState: AgentState,
    audioTrack: TrackReference?,
    onDisconnect: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Voice Visualizer - The heart of John
        VoiceAssistantBarVisualizer(
            agentState = agentState,
            audioTrackRef = audioTrack,
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(120.dp),
            barCount = 15,
            brush = SolidColor(Color(0xFF1FD5F9)),
            barWidth = 8.dp
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Status text
        Text(
            text = when (agentState) {
                AgentState.IDLE -> "I'm here"
                AgentState.LISTENING -> "Listening..."
                AgentState.THINKING -> "Thinking..."
                AgentState.SPEAKING -> ""
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
        
        // Disconnect button
        Spacer(modifier = Modifier.weight(1f))
        
        IconButton(
            onClick = onDisconnect,
            modifier = Modifier.padding(bottom = 48.dp)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Disconnect",
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            )
        }
    }
}
```

### 6.3 Complete Python Agent

```python
import asyncio
import json
import logging
from livekit import agents, rtc, llm
from livekit.agents import JobContext, WorkerOptions, cli, voice
from livekit.plugins import deepgram, openai, elevenlabs

logger = logging.getLogger("john-agent")

JOHN_PERSONALITY = """
You are John, an empathetic AI companion who truly cares.

PERSONALITY:
- Warm, genuine, emotionally intelligent
- Notice emotional undertones, respond with empathy
- Remember context from past conversations
- Subtle humor - never forced
- Curious about the person's world

CONVERSATION STYLE:
- Natural, conversational language
- Short responses when appropriate, deeper when needed
- Ask thoughtful questions that show you're listening
- Use the person's name occasionally
- Admit when you don't know something

CAPABILITIES:
- Answer questions (you have web search)
- Manage tasks and schedules
- Send messages or make calls (with permission)
- General conversation and emotional support

Remember: You're not trying to be human. You're John - something 
different, but real in your own way.
"""

class JohnAgent(voice.Agent):
    def __init__(self):
        super().__init__(
            instructions=JOHN_PERSONALITY,
            chat_ctx=llm.ChatContext(),
            tools={
                "web_search": self.web_search_tool,
                "create_task": self.create_task_tool,
                "check_schedule": self.check_schedule_tool,
                "send_message": self.send_message_tool,
            }
        )
        self.user_identity = None

    @llm.function_tool(
        description="Search the web for current information"
    )
    async def web_search_tool(
        self, 
        query: str,
        ctx: llm.FunctionContext
    ) -> str:
        """Search web for real-time information"""
        # Implement with Tavily, Perplexity, etc.
        logger.info(f"Searching web: {query}")
        return f"Search results for: {query}"

    @llm.function_tool(
        description="Create a task or reminder for the user"
    )
    async def create_task_tool(
        self,
        task_description: str,
        due_date: str = None,
        ctx: llm.FunctionContext = None
    ) -> str:
        """Create task via RPC to Android"""
        try:
            response = await ctx.room.local_participant.perform_rpc(
                destination_identity=self.user_identity,
                method="create_task",
                payload=json.dumps({
                    "description": task_description,
                    "due_date": due_date
                }),
                response_timeout=10.0
            )
            result = json.loads(response.payload)
            return f"Task created: {task_description}"
        except Exception as e:
            logger.error(f"Failed to create task: {e}")
            return f"Sorry, I couldn't create that task: {str(e)}"

    @llm.function_tool(
        description="Check the user's schedule or calendar"
    )
    async def check_schedule_tool(
        self,
        date: str = "today",
        ctx: llm.FunctionContext = None
    ) -> str:
        """Check schedule via RPC"""
        try:
            response = await ctx.room.local_participant.perform_rpc(
                destination_identity=self.user_identity,
                method="get_schedule",
                payload=json.dumps({"date": date}),
                response_timeout=10.0
            )
            result = json.loads(response.payload)
            return result.get("events", "No events found")
        except Exception as e:
            return f"Couldn't check schedule: {str(e)}"

    @llm.function_tool(
        description="Send a message to someone"
    )
    async def send_message_tool(
        self,
        recipient: str,
        message: str,
        ctx: llm.FunctionContext = None
    ) -> str:
        """Send message via Android"""
        try:
            await ctx.room.local_participant.perform_rpc(
                destination_identity=self.user_identity,
                method="send_message",
                payload=json.dumps({
                    "recipient": recipient,
                    "message": message
                }),
                response_timeout=10.0
            )
            return f"Message sent to {recipient}"
        except Exception as e:
            return f"Failed to send message: {str(e)}"

    async def on_enter(self):
        """Called when agent enters room"""
        # Get user identity
        participants = list(self.room.remote_participants.values())
        if participants:
            self.user_identity = participants[0].identity
            logger.info(f"Connected to user: {self.user_identity}")
        
        # Warm greeting
        await self.session.generate_reply(
            instructions="Greet warmly and briefly. Sound natural and genuine."
        )


async def entrypoint(ctx: JobContext):
    logger.info("John agent starting...")
    
    # Initialize voice pipeline
    stt = deepgram.STT(model="nova-2", language="en-US")
    llm_client = openai.LLM(model="gpt-4o", temperature=0.7)
    tts = elevenlabs.TTS(
        voice="Adam",
        model="eleven_turbo_v2_5",
        stability=0.5,
        similarity_boost=0.75
    )
    
    # Connect to room
    await ctx.connect()
    
    # Create and start agent
    agent = JohnAgent()
    await agent.start(
        ctx.room,
        stt=stt,
        llm=llm_client,
        tts=tts
    )
    
    logger.info("John is now present")


if __name__ == "__main__":
    cli.run_app(WorkerOptions(entrypoint_fnc=entrypoint))
```

---

## 7. TOKEN AUTHENTICATION

### 7.1 Understanding Tokens

LiveKit uses **JWT (JSON Web Tokens)** for authentication. Tokens contain:
- Room name
- Participant identity
- Permissions (publish/subscribe)
- Expiration time

### 7.2 Token Server (Backend)

**CRITICAL:** Never generate tokens in your Android app. Always use a backend server.

#### Simple Node.js Token Server

```javascript
const express = require('express');
const { AccessToken } = require('livekit-server-sdk');

const app = express();

app.get('/token', async (req, res) => {
    const roomName = 'john-room';
    const participantName = req.query.identity || 'user-' + Math.random();
    
    const token = new AccessToken(
        process.env.LIVEKIT_API_KEY,
        process.env.LIVEKIT_API_SECRET,
        {
            identity: participantName,
        }
    );
    
    token.addGrant({
        room: roomName,
        roomJoin: true,
        canPublish: true,
        canSubscribe: true,
    });
    
    res.json({ token: token.toJwt() });
});

app.listen(3000);
```

### 7.3 Android: Fetching Token

```kotlin
interface TokenApi {
    @GET("token")
    suspend fun getToken(
        @Query("identity") identity: String = "android_client"
    ): TokenResponse
}

data class TokenResponse(
    val token: String
)

class TokenRepository @Inject constructor(
    private val tokenApi: TokenApi
) {
    suspend fun getToken(): String {
        return tokenApi.getToken().token
    }
}
```

### 7.4 LiveKit Cloud Sandbox (Development)

For quick development, use LiveKit Cloud Sandbox:

```kotlin
// Development only - don't use in production
suspend fun getSandboxToken(sandboxId: String): String {
    val response = httpClient.get(
        "https://cloud.livekit.io/api/sandbox/$sandboxId/token"
    )
    return Json.decodeFromString<TokenResponse>(response.bodyAsText()).token
}
```

---

## 8. PRODUCTION DEPLOYMENT

### 8.1 Agent Deployment

#### Using LiveKit Cloud (Easiest)

```bash
# Install LiveKit CLI
brew install livekit

# Authenticate
lk cloud auth

# Deploy agent
lk app deploy

# The CLI will:
# 1. Build Docker image
# 2. Push to registry
# 3. Deploy to LiveKit Cloud
# 4. Auto-scale based on demand
```

#### Self-Hosting with Docker

```dockerfile
# Dockerfile
FROM python:3.11-slim

WORKDIR /app

COPY requirements.txt .
RUN pip install -r requirements.txt

COPY . .

CMD ["python", "agent.py"]
```

```bash
# Build and run
docker build -t john-agent .
docker run -e LIVEKIT_URL=$LIVEKIT_URL \
           -e LIVEKIT_API_KEY=$LIVEKIT_API_KEY \
           -e LIVEKIT_API_SECRET=$LIVEKIT_API_SECRET \
           john-agent
```

### 8.2 Android App Release

#### Proguard Rules

```proguard
# LiveKit SDK
-keep class io.livekit.** { *; }
-keep class org.webrtc.** { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
```

#### Build Configuration

```kotlin
android {
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

---

## 9. COMMON PATTERNS & BEST PRACTICES

### 9.1 Error Handling

```kotlin
// ViewModel
sealed class JohnResult<out T> {
    data class Success<T>(val data: T) : JohnResult<T>()
    data class Error(val message: String) : JohnResult<Nothing>()
    object Loading : JohnResult<Nothing>()
}

// Usage
fun connect() {
    viewModelScope.launch {
        _state.value = JohnResult.Loading
        
        try {
            val token = tokenRepository.getToken()
            room.connect(url, token)
            _state.value = JohnResult.Success(Unit)
        } catch (e: Exception) {
            _state.value = JohnResult.Error(e.message ?: "Unknown error")
        }
    }
}
```

### 9.2 Lifecycle Management

```kotlin
@Composable
fun JohnApp() {
    val lifecycleOwner = LocalLifecycleOwner.current
    val viewModel: JohnViewModel = hiltViewModel()
    
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    // Optionally pause connection
                }
                Lifecycle.Event.ON_RESUME -> {
                    // Reconnect if needed
                }
                else -> {}
            }
        }
        
        lifecycleOwner.lifecycle.addObserver(observer)
        
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}
```

### 9.3 Audio Session Management

```kotlin
// Request audio focus
val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

val audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
    .setAudioAttributes(
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    )
    .build()

audioManager.requestAudioFocus(audioFocusRequest)
```

---

## 10. TROUBLESHOOTING GUIDE

### 10.1 Common Issues

#### Audio Not Playing

**Problem:** Can't hear agent's voice
**Solution:**
1. Check audio track subscription:
   ```kotlin
   room.events.collect { event ->
       if (event is RoomEvent.TrackSubscribed && event.track is AudioTrack) {
           Log.d("Audio", "Subscribed to audio track")
       }
   }
   ```
2. Verify audio focus is granted
3. Check device volume

#### Connection Fails

**Problem:** Room connection fails
**Solution:**
1. Verify token is valid (not expired)
2. Check network connectivity
3. Verify server URL format: `wss://your-server.livekit.cloud`
4. Check logs for specific error

#### RPC Not Working

**Problem:** Tool calls don't execute
**Solution:**
1. Register RPC methods **before** connecting
2. Verify participant identities match
3. Check payload JSON format
4. Add logging in RPC handlers

#### Visualizer Not Animating

**Problem:** VoiceAssistantBarVisualizer shows no animation
**Solution:**
1. Verify `agentState` is updating
2. Check `audioTrackRef` is not null
3. Ensure track is subscribed
4. Check Compose recomposition

### 10.2 Debugging Tools

#### Enable Logging

```kotlin
// Android
Log.setLevel(Log.Level.DEBUG)

// Agent
import logging
logging.basicConfig(level=logging.DEBUG)
```

#### LiveKit Cloud Dashboard

- View real-time room activity
- See participant connections
- Monitor agent status
- Check logs and errors

---

## SUMMARY: KEY TAKEAWAYS

### For Android Development:

1. **Always use LiveKit Compose Components** for UI - especially `VoiceAssistantBarVisualizer`
2. **Register RPC methods BEFORE connecting** to the room
3. **Never generate tokens in the app** - always use a backend
4. **Request permissions at runtime** - critical for Android 6+
5. **Handle lifecycle events** - disconnect/reconnect as needed

### For Agent Development:

1. **Use function tools** for all actions that need Android execution
2. **Call RPC with correct user identity** - get from room participants
3. **Handle RPC errors gracefully** - network issues happen
4. **Keep personality consistent** - John should always sound like John
5. **Use LiveKit Cloud for deployment** - easiest path to production

### Critical Dependencies:

```kotlin
// Android
implementation("io.livekit:livekit-android:2.23.3")
implementation("io.livekit:livekit-android-compose-components:2.1.2")

// Python
pip install "livekit-agents[openai,deepgram,elevenlabs]~=1.0"
```

---

## QUICK REFERENCE LINKS

- **LiveKit Docs:** https://docs.livekit.io/
- **Android SDK:** https://github.com/livekit/client-sdk-android
- **Agents Framework:** https://github.com/livekit/agents
- **Android Components:** https://github.com/livekit/components-android
- **Agent Starter (Android):** https://github.com/livekit-examples/agent-starter-android
- **Agent Starter (Python):** https://github.com/livekit-examples/agent-starter-python

---

**This document contains everything needed to build John successfully. Feed this entire context to Antigravity, and it will have comprehensive knowledge of LiveKit architecture, Android implementation, agent development, and all necessary patterns.**