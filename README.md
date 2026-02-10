# LiveKit Room App

Minimal web application that:

- serves a browser UI from Express,
- creates LiveKit access tokens on the backend,
- connects users to a LiveKit room with camera + microphone.

## Prerequisites

- Node.js 18+
- A LiveKit server URL (`wss://...`) and API credentials

## Setup

1. Install dependencies:

   ```bash
   npm install
   ```

2. Create environment file:

   ```bash
   copy .env.example .env
   ```

3. Update `.env` with your LiveKit values:

   ```env
   PORT=3000
   LIVEKIT_URL=wss://your-project.livekit.cloud
   LIVEKIT_API_KEY=your_api_key
   LIVEKIT_API_SECRET=your_api_secret
   ```

## Run

```bash
npm run dev
```

Then open `http://localhost:3000`.

- Python 3.10+
- Android Studio Hedgehog+
- LiveKit Cloud account (or self-hosted server)
- API Keys: OpenAI, Deepgram

### 1. Check System

```powershell
.\check-system.ps1
```

### 2. Configure Environment

```bash
# Token server
cp .env.example .env
# Edit .env with your LiveKit credentials

# Agent
cp backend/agent/.env.example backend/agent/.env
# Edit with LiveKit + OpenAI + Deepgram keys
```

### 3. Install Dependencies

```bash
# Token server
npm install

# Agent
cd backend/agent
python -m venv venv
venv\Scripts\activate  # Windows
pip install -r requirements.txt
```

### 4. Run Everything

**Terminal 1 - Token Server:**
```bash
npm run dev
```

**Terminal 2 - Agent:**
```bash
cd backend/agent
venv\Scripts\activate
python agent.py dev
```

**Android Studio:**
- Open `android/John`
- Update `TokenService.kt` with your server URL
- Run on emulator or device

### 5. Test

1. Launch app → Grant mic permission → Tap "Connect"
2. Hold "Hold to Talk" → Say "Hey, how are you?" → Release
3. Listen for John's response!

**See [docs/TESTING.md](docs/TESTING.md) for detailed testing guide.**

---

## 📚 Documentation

| Document | Description |
|----------|-------------|
| [SETUP.md](docs/SETUP.md) | Complete setup instructions |
| [TESTING.md](docs/TESTING.md) | End-to-end testing guide |
| [TOOLS.md](docs/TOOLS.md) | Tool schemas and test cases |
| [INTEGRATION_CHECKLIST.md](INTEGRATION_CHECKLIST.md) | Implementation status |

---

## 🎙️ Features

### Core Capabilities

✅ **Natural Conversation**
- Real-time voice interaction
- Emotionally intelligent responses
- Mia/Samantha-inspired personality
- Interruptible, natural flow

✅ **Agentic Tools** (via RPC to Android)
- Task creation
- Calendar queries
- Message drafting/sending
- Phone calls
- Web search

✅ **Security & Privacy**
- Short-lived JWT tokens (5-minute TTL)
- No API keys in client
- Push-to-talk only (no background listening)
- Explicit confirmation for privileged actions

### UI/UX Philosophy

- **Minimal Design**: Voice-first, UI supports but doesn't dominate
- **Audio Visualization**: Real-time waveform shows John's "presence"
- **Connection Status**: Simple, unobtrusive indicators
- **Dark Theme**: Intimate, focused aesthetic

---

## 🔧 Project Structure

```
john/
├── src/server.js              # Token server
├── backend/agent/
│   ├── agent.py               # Main agent with RPC
│   ├── personality/
│   │   └── system_prompt.py   # Mia/Samantha personality
│   └── requirements.txt
├── android/John/
│   └── app/src/main/kotlin/com/john/voiceagent/
│       ├── MainActivity.kt
│       ├── ui/VoiceScreen.kt
│       ├── viewmodel/VoiceViewModel.kt
│       ├── livekit/LiveKitManager.kt  # RPC handlers
│       └── api/TokenService.kt
├── docs/
│   ├── SETUP.md
│   ├── TESTING.md
│   └── TOOLS.md
└── INTEGRATION_CHECKLIST.md
```

---

## 🚀 Current Status

**✅ READY FOR END-TO-END TESTING**

### What's Working

- ✅ Token server with secure JWT issuance
- ✅ Agent with STT→LLM→TTS pipeline
- ✅ Android client with LiveKit integration
- ✅ RPC communication (Agent ↔ Android)
- ✅ Tool execution framework (mock responses)
- ✅ Voice conversation flow
- ✅ Mia/Samantha personality system

### What's Next (Phase 2)

- [ ] Real Android Calendar API integration
- [ ] SMS sending implementation
- [ ] Web search (Tavily/Perplexity)
- [ ] Conversation persistence (Room DB)
- [ ] Vector memory for context
- [ ] Emotional intelligence enhancements

**See [INTEGRATION_CHECKLIST.md](INTEGRATION_CHECKLIST.md) for complete status.**

---

## 🧪 Testing

### Quick Test

```bash
# Test token server
curl -X POST http://localhost:3000/token \
  -H "Content-Type: application/json" \
  -d '{"userId": "test-user"}'

# Expected: JSON with token, url, roomName
```

### Full E2E Test

1. **Connection Test**: App connects to room
2. **Voice Test**: "Hey, how are you?" → Agent responds
3. **Tool Test**: "Remind me to call Mom tomorrow" → Confirmation → Execution

**See [docs/TESTING.md](docs/TESTING.md) for complete test suite.**

---

## 🛠️ Development

### Run in Development Mode

```bash
# Token server (auto-reload)
npm run dev

# Agent (development mode)
cd backend/agent
python agent.py dev

# Android (hot reload)
# Run from Android Studio
```

### View Logs

```bash
# Android logs
adb logcat | grep -E "LiveKitManager|VoiceViewModel"

# Agent logs
# Printed to console where agent is running

# Token server logs
# Printed to console where server is running
```

---

## 🔐 Security

- **Token TTL**: 5 minutes (configurable)
- **Grants**: Minimal (roomJoin, publish audio, subscribe)
- **API Keys**: Server-side only, never in client
- **Permissions**: Explicit user consent for mic, calendar, contacts, SMS
- **Confirmation**: Required for all privileged actions (tasks, messages, calls)

---

## 📊 Performance Targets

| Metric | Target | Acceptable |
|--------|--------|------------|
| Speech → Response | < 2s | < 4s |
| Token Fetch | < 200ms | < 500ms |
| Room Connection | < 1s | < 2s |
| Tool Execution | < 1s | < 3s |

---

## 🤝 Contributing

This is currently a personal project, but feedback and suggestions are welcome!

### Roadmap

**Phase 1**: ✅ Core Integration (Complete)
**Phase 2**: Real Tool Implementation (In Progress)
**Phase 3**: Memory & Context (Planned)
**Phase 4**: Production Deployment (Planned)

---

## 📄 License

MIT License - See LICENSE file for details

---

## 🙏 Acknowledgments

- **Spike Jonze** - *Her* (2013) for the interaction philosophy
- **LiveKit** - For the incredible real-time infrastructure
- **OpenAI** - For GPT-4 and TTS
- **Deepgram** - For accurate STT

---

## 📞 Support

- **LiveKit Docs**: https://docs.livekit.io/
- **LiveKit Discord**: https://livekit.io/discord
- **Issues**: Open an issue in this repo

---

**Built with ❤️ for meaningful human-AI connection**

*"I'm here whenever you need. Talk soon."*
