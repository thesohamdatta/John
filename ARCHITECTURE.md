# John - System Architecture Diagram

```
╔═══════════════════════════════════════════════════════════════════════════╗
║                          JOHN VOICE AI COMPANION                          ║
║                     End-to-End Integration Architecture                   ║
╚═══════════════════════════════════════════════════════════════════════════╝

┌─────────────────────────────────────────────────────────────────────────────┐
│                            ANDROID CLIENT (Kotlin)                          │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐  │
│  │                        UI Layer (Compose)                           │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐             │  │
│  │  │ VoiceScreen  │  │ Audio Visual │  │  Connection  │             │  │
│  │  │              │  │   izer       │  │    Status    │             │  │
│  │  │ - Push-to-   │  │              │  │              │             │  │
│  │  │   talk       │  │ - Waveform   │  │ - Green dot  │             │  │
│  │  │ - Status     │  │ - Animated   │  │ - Messages   │             │  │
│  │  └──────────────┘  └──────────────┘  └──────────────┘             │  │
│  └─────────────────────────────────────────────────────────────────────┘  │
│                                   │                                         │
│                                   ▼                                         │
│  ┌─────────────────────────────────────────────────────────────────────┐  │
│  │                      ViewModel Layer                                │  │
│  │  ┌──────────────────────────────────────────────────────────────┐  │  │
│  │  │ VoiceViewModel (AndroidViewModel)                            │  │  │
│  │  │  - Connection state management                               │  │  │
│  │  │  - Audio level tracking                                      │  │  │
│  │  │  - Agent speaking detection                                  │  │  │
│  │  │  - Status message handling                                   │  │  │
│  │  └──────────────────────────────────────────────────────────────┘  │  │
│  └─────────────────────────────────────────────────────────────────────┘  │
│                                   │                                         │
│                                   ▼                                         │
│  ┌─────────────────────────────────────────────────────────────────────┐  │
│  │                    LiveKit Manager Layer                            │  │
│  │  ┌──────────────────────────────────────────────────────────────┐  │  │
│  │  │ LiveKitManager                                               │  │  │
│  │  │  ┌────────────────────────────────────────────────────────┐  │  │  │
│  │  │  │ Room Connection                                        │  │  │  │
│  │  │  │  - Token fetch from server                             │  │  │  │
│  │  │  │  - WebRTC connection to LiveKit                        │  │  │  │
│  │  │  │  - Audio track publishing                              │  │  │  │
│  │  │  └────────────────────────────────────────────────────────┘  │  │  │
│  │  │  ┌────────────────────────────────────────────────────────┐  │  │  │
│  │  │  │ RPC Method Handlers (Android → Agent)                  │  │  │  │
│  │  │  │  ✅ create_task(title, due_date, notes)               │  │  │  │
│  │  │  │  ✅ get_schedule(date_range) → events[]               │  │  │  │
│  │  │  │  ✅ send_message(recipient, message, platform)        │  │  │  │
│  │  │  │  ✅ make_call(contact)                                │  │  │  │
│  │  │  └────────────────────────────────────────────────────────┘  │  │  │
│  │  └──────────────────────────────────────────────────────────────┘  │  │
│  └─────────────────────────────────────────────────────────────────────┘  │
│                                   │                                         │
│                                   ▼                                         │
│  ┌─────────────────────────────────────────────────────────────────────┐  │
│  │                      Token Service Layer                            │  │
│  │  ┌──────────────────────────────────────────────────────────────┐  │  │
│  │  │ TokenService (Retrofit)                                      │  │  │
│  │  │  - POST /token → {token, url, roomName}                      │  │  │
│  │  │  - POST /token/refresh → {token}                             │  │  │
│  │  └──────────────────────────────────────────────────────────────┘  │  │
│  └─────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘
                                   │
                                   │ HTTPS
                                   ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                       TOKEN SERVER (Node.js/Express)                        │
├─────────────────────────────────────────────────────────────────────────────┤
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │ Endpoints                                                            │  │
│  │  POST /token        → Generate JWT with 5-min TTL                    │  │
│  │  POST /token/refresh → Refresh existing token                        │  │
│  │  GET  /health       → Health check                                   │  │
│  │  GET  /rooms        → List active rooms                              │  │
│  └──────────────────────────────────────────────────────────────────────┘  │
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │ Security                                                             │  │
│  │  - Short-lived tokens (300s)                                         │  │
│  │  - Minimal grants (roomJoin, publish audio, subscribe)               │  │
│  │  - Room creation with auto-cleanup                                   │  │
│  └──────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘
                                   │
                                   │ WebSocket (WSS)
                                   ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                    LIVEKIT CLOUD / SELF-HOSTED SERVER                       │
├─────────────────────────────────────────────────────────────────────────────┤
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │ Room Management                                                      │  │
│  │  - WebRTC signaling                                                  │  │
│  │  - Audio track routing                                               │  │
│  │  - Participant management                                            │  │
│  │  - RPC message routing                                               │  │
│  └──────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘
                                   │
                                   │ Agent Connection
                                   ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                         JOHN AGENT (Python)                                 │
├─────────────────────────────────────────────────────────────────────────────┤
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │                    Voice Pipeline (VoicePipelineAgent)               │  │
│  │  ┌────────────┐  ┌────────────┐  ┌────────────┐  ┌────────────┐    │  │
│  │  │    VAD     │→ │    STT     │→ │    LLM     │→ │    TTS     │    │  │
│  │  │  (Silero)  │  │ (Deepgram) │  │  (GPT-4o)  │  │  (OpenAI)  │    │  │
│  │  │            │  │  Nova-2    │  │  Temp=0.8  │  │  Nova      │    │  │
│  │  └────────────┘  └────────────┘  └────────────┘  └────────────┘    │  │
│  │       │               │               │               │              │  │
│  │       └───────────────┴───────────────┴───────────────┘              │  │
│  │                           │                                          │  │
│  │                           ▼                                          │  │
│  │              ┌─────────────────────────────┐                         │  │
│  │              │  Audio Stream to User       │                         │  │
│  │              └─────────────────────────────┘                         │  │
│  └──────────────────────────────────────────────────────────────────────┘  │
│                                                                             │
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │                    Personality System                                │  │
│  │  ┌────────────────────────────────────────────────────────────────┐  │  │
│  │  │ Mia/Samantha System Prompt                                     │  │  │
│  │  │  - Curious, Empathetic, Playful, Vulnerable                    │  │  │
│  │  │  - 2-4 sentence responses                                      │  │  │
│  │  │  - Natural language patterns (contractions, pauses)            │  │  │
│  │  │  - Emotional intelligence rules                                │  │  │
│  │  │  - Boundary setting (no therapeutic claims)                    │  │  │
│  │  └────────────────────────────────────────────────────────────────┘  │  │
│  └──────────────────────────────────────────────────────────────────────┘  │
│                                                                             │
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │                    Tool Execution Framework                          │  │
│  │  ┌────────────────────────────────────────────────────────────────┐  │  │
│  │  │ RPC Tool Calls (Agent → Android)                               │  │  │
│  │  │                                                                 │  │  │
│  │  │  @llm.ai_callable                                              │  │  │
│  │  │  async def create_task(title, due_date, notes):                │  │  │
│  │  │      result = await execute_android_tool(                      │  │  │
│  │  │          "create_task",                                        │  │  │
│  │  │          {"title": title, "due_date": due_date}                │  │  │
│  │  │      )                                                          │  │  │
│  │  │      return f"Task created: '{title}'"                         │  │  │
│  │  │                                                                 │  │  │
│  │  │  Tools:                                                         │  │  │
│  │  │  ✅ create_task      → RPC → Android                          │  │  │
│  │  │  ✅ check_schedule   → RPC → Android                          │  │  │
│  │  │  ✅ send_message     → RPC → Android                          │  │  │
│  │  │  ✅ make_call        → RPC → Android                          │  │  │
│  │  │  ✅ web_search       → Mock (needs Tavily API)                │  │  │
│  │  └────────────────────────────────────────────────────────────────┘  │  │
│  └──────────────────────────────────────────────────────────────────────┘  │
│                                                                             │
│  ┌──────────────────────────────────────────────────────────────────────┐  │
│  │                    Confirmation Logic                                │  │
│  │  - Tasks: "Create task 'X' for DATE — confirm?"                     │  │
│  │  - Messages: "Draft to NAME: 'BODY' — send, edit, or cancel?"       │  │
│  │  - Calls: "Call NAME — ready to dial?"                              │  │
│  │  - Calendar: No confirmation (read-only)                             │  │
│  │  - Web: No confirmation (read-only)                                  │  │
│  └──────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘

╔═══════════════════════════════════════════════════════════════════════════╗
║                           DATA FLOW EXAMPLE                               ║
╚═══════════════════════════════════════════════════════════════════════════╝

User: "Remind me to call Mom tomorrow at 3pm"

1. 🎤 Android: User holds push-to-talk, speaks
   └─→ LiveKitManager.startPublishingAudio()
   └─→ Microphone audio published to room

2. 🔊 LiveKit: Routes audio to agent

3. 🎙️ Agent: Receives audio stream
   └─→ VAD detects speech
   └─→ STT (Deepgram): "Remind me to call Mom tomorrow at 3pm"
   └─→ LLM (GPT-4o): Analyzes intent → create_task tool
   └─→ Tool params: {title: "Call Mom", due_date: "2026-02-11 15:00"}

4. 🤖 Agent: Generates confirmation
   └─→ TTS: "I'll create a task: 'Call Mom' for tomorrow at 3pm. Should I go ahead?"
   └─→ Audio sent back to user

5. 🔊 Android: Plays agent audio, shows blue waveform

User: "Yes"

6. 🎤 Android: Captures confirmation

7. 🎙️ Agent: Receives "Yes"
   └─→ STT: "Yes"
   └─→ LLM: Confirms user approval
   └─→ Executes create_task tool

8. 📡 Agent: RPC call to Android
   └─→ room.local_participant.perform_rpc(
         destination="android-user-xxx",
         method="create_task",
         payload={"title": "Call Mom", "due_date": "2026-02-11 15:00"}
       )

9. 📱 Android: RPC handler receives call
   └─→ LiveKitManager.registerRpcMethod("create_task")
   └─→ Logs: "📝 Creating task: Call Mom"
   └─→ Returns: {"status": "ok", "message": "Task created"}

10. 🤖 Agent: Receives RPC response
    └─→ TTS: "Task created: 'Call Mom' for 2026-02-11"
    └─→ Audio sent to user

11. 🔊 Android: Plays confirmation audio

╔═══════════════════════════════════════════════════════════════════════════╗
║                         SECURITY ARCHITECTURE                             ║
╚═══════════════════════════════════════════════════════════════════════════╝

┌─────────────────────────────────────────────────────────────────────────────┐
│                          Security Layers                                    │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  1. Token Security                                                          │
│     ✅ Short-lived JWTs (5-minute TTL)                                     │
│     ✅ Minimal grants (roomJoin, publish audio, subscribe)                 │
│     ✅ Server-side signing (never in client)                               │
│     ✅ Token refresh mechanism                                             │
│                                                                             │
│  2. API Key Protection                                                      │
│     ✅ OpenAI key: Server-side only (agent)                                │
│     ✅ Deepgram key: Server-side only (agent)                              │
│     ✅ LiveKit keys: Server-side only (token server + agent)               │
│     ❌ No keys in Android client                                           │
│                                                                             │
│  3. Permission Model                                                        │
│     ✅ Explicit mic permission request                                     │
│     ✅ Push-to-talk only (no background listening)                         │
│     ✅ Confirmation required for:                                          │
│         - Task creation                                                    │
│         - Message sending                                                  │
│         - Phone calls                                                      │
│     ✅ No confirmation for read-only:                                      │
│         - Calendar queries                                                 │
│         - Web searches                                                     │
│                                                                             │
│  4. Network Security                                                        │
│     ✅ WSS (WebSocket Secure) for LiveKit                                  │
│     ✅ HTTPS for token server                                              │
│     ✅ WebRTC encryption for audio                                         │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘

╔═══════════════════════════════════════════════════════════════════════════╗
║                            KEY METRICS                                    ║
╚═══════════════════════════════════════════════════════════════════════════╝

Performance Targets:
  Speech → Response:     < 2s  (target) | < 4s  (acceptable)
  Token Fetch:           < 200ms        | < 500ms
  Room Connection:       < 1s           | < 2s
  Tool Execution:        < 1s           | < 3s

Quality Targets:
  STT Accuracy:          > 95%
  TTS Naturalness:       No robotic artifacts
  Connection Stability:  < 0.1% disconnect rate
  Tool Success Rate:     > 90%

User Experience:
  Response Length:       2-4 sentences (default)
  Interruption:          Always allowed
  Confirmation:          Clear, natural language
  UI Complexity:         Minimal (voice-first)

╔═══════════════════════════════════════════════════════════════════════════╗
║                         DEPLOYMENT TOPOLOGY                               ║
╚═══════════════════════════════════════════════════════════════════════════╝

Development (Local):
  Token Server:    localhost:3000
  Agent:           Local Python process
  LiveKit:         LiveKit Cloud (sandbox)
  Android:         Emulator (10.0.2.2:3000) or Device (192.168.x.x:3000)

Production (Recommended):
  Token Server:    Vercel/Railway/Render (HTTPS)
  Agent:           LiveKit Cloud (managed) or Kubernetes
  LiveKit:         LiveKit Cloud (production tier)
  Android:         Google Play Store

╔═══════════════════════════════════════════════════════════════════════════╗
║                              LEGEND                                       ║
╚═══════════════════════════════════════════════════════════════════════════╝

✅ = Implemented and working
⏳ = In progress
❌ = Not implemented / Not allowed
→  = Data flow direction
│  = Component boundary
┌─┐= Container/module
