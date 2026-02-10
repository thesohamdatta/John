# John - Setup Guide

Complete setup instructions for the John voice agent project.

## Prerequisites

### Required Software

1. **Node.js 18+** - For token server
   - Download: https://nodejs.org/
   - Verify: `node --version`

2. **Python 3.10+** - For LiveKit agent
   - Download: https://www.python.org/downloads/
   - Verify: `python --version`

3. **Android Studio Hedgehog (2023.1.1) or later** - For Android client
   - Download: https://developer.android.com/studio
   - Install Kotlin plugin

4. **LiveKit Account** (choose one):
   - **Option A**: LiveKit Cloud (recommended for beginners)
     - Sign up: https://cloud.livekit.io/
     - Free tier available
   - **Option B**: Self-hosted LiveKit Server
     - Docs: https://docs.livekit.io/deploy/

### Required API Keys

1. **LiveKit**:
   - API Key
   - API Secret
   - WebSocket URL

2. **OpenAI**:
   - API Key (for GPT-4 and TTS)
   - Get it: https://platform.openai.com/api-keys

3. **Deepgram** (for STT):
   - API Key
   - Get it: https://console.deepgram.com/
   - Free tier: 45,000 minutes/year

---

## Part 1: Token Server Setup

### 1.1 Install Dependencies

```bash
cd backend/server
npm install
```

### 1.2 Configure Environment

```bash
cp .env.example .env
```

Edit `.env`:

```env
PORT=3000
LIVEKIT_URL=wss://your-project.livekit.cloud
LIVEKIT_API_KEY=APIxxxxxxxxxxxxx
LIVEKIT_API_SECRET=xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
```

**Where to find LiveKit credentials:**
- LiveKit Cloud: Dashboard → Settings → API Keys
- Self-hosted: Your server configuration

### 1.3 Start Server

```bash
npm run dev
```

**Expected output:**
```
╔═══════════════════════════════════════════╗
║   John - LiveKit Token Server             ║
║   Running on http://localhost:3000        ║
╚═══════════════════════════════════════════╝
```

### 1.4 Test Token Endpoint

```bash
curl -X POST http://localhost:3000/token \
  -H "Content-Type: application/json" \
  -d '{"userId": "test-user"}'
```

**Expected response:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIs...",
  "url": "wss://your-project.livekit.cloud",
  "roomName": "john-test-user",
  "expiresIn": 300
}
```

---

## Part 2: Agent Setup

### 2.1 Create Virtual Environment

```bash
cd backend/agent
python -m venv venv
```

**Activate:**
- **Windows**: `venv\Scripts\activate`
- **macOS/Linux**: `source venv/bin/activate`

### 2.2 Install Dependencies

```bash
pip install -r requirements.txt
```

### 2.3 Configure Environment

```bash
cp .env.example .env
```

Edit `.env`:

```env
LIVEKIT_URL=wss://your-project.livekit.cloud
LIVEKIT_API_KEY=APIxxxxxxxxxxxxx
LIVEKIT_API_SECRET=xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx

OPENAI_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
DEEPGRAM_API_KEY=xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx

AGENT_LOG_LEVEL=INFO
```

### 2.4 Start Agent

```bash
python agent.py
```

**Expected output:**
```
INFO:john-agent:🎙️  Agent worker started
INFO:john-agent:Waiting for job requests...
```

**Note**: The agent will wait for a room to join. It starts automatically when a user connects.

---

## Part 3: Android Client Setup

### 3.1 Open Project in Android Studio

1. Launch Android Studio
2. **File → Open**
3. Navigate to `android/John`
4. Click **OK**

### 3.2 Sync Gradle

Android Studio will automatically sync Gradle. If not:
- **File → Sync Project with Gradle Files**

### 3.3 Configure Token Server URL

Edit `app/src/main/kotlin/com/john/voiceagent/api/TokenService.kt`:

```kotlin
companion object {
    // For Android Emulator (localhost on host machine)
    private const val BASE_URL = "http://10.0.2.2:3000/"
    
    // For Physical Device (replace with your computer's IP)
    // private const val BASE_URL = "http://192.168.1.100:3000/"
}
```

**Finding your computer's IP:**
- **Windows**: `ipconfig` → Look for "IPv4 Address"
- **macOS**: `ifconfig | grep inet` → Look for local IP
- **Linux**: `ip addr show` → Look for local IP

### 3.4 Run on Emulator

1. **Create Emulator** (if needed):
   - **Tools → Device Manager**
   - **Create Device**
   - Choose **Pixel 6** or similar
   - System Image: **API 34** (Android 14)

2. **Run App**:
   - Click **Run** (green play button)
   - Select emulator
   - Wait for build and installation

### 3.5 Run on Physical Device

1. **Enable Developer Options**:
   - **Settings → About Phone**
   - Tap **Build Number** 7 times

2. **Enable USB Debugging**:
   - **Settings → Developer Options**
   - Enable **USB Debugging**

3. **Connect Device**:
   - Connect via USB
   - Accept debugging prompt on device

4. **Run App**:
   - Click **Run**
   - Select your device

---

## Part 4: Testing End-to-End

### 4.1 Start All Services

**Terminal 1 - Token Server:**
```bash
cd backend/server
npm run dev
```

**Terminal 2 - Agent:**
```bash
cd backend/agent
source venv/bin/activate  # or venv\Scripts\activate on Windows
python agent.py
```

**Android Studio:**
- Run app on emulator or device

### 4.2 Test Flow

1. **Launch App** on Android
2. **Grant Microphone Permission** when prompted
3. **Tap "Connect"** button
4. Wait for "Connected" status
5. **Hold "Hold to Talk"** button
6. **Speak**: "Hey, how are you?"
7. **Release** button
8. **Listen** for John's response

**Expected behavior:**
- Audio visualizer animates while you speak
- Agent responds with voice (e.g., "Hey... it's nice to hear from you. How are you doing?")
- Blue waveform appears when agent speaks

### 4.3 Test Tools

**Create Task:**
- Say: "Remind me to call Mom tomorrow at 3pm"
- Agent should ask: "I'll create a task: 'Call Mom' for tomorrow at 3pm. Should I go ahead?"
- Say: "Yes"
- Agent confirms: "Done. I've added that to your tasks."

**Check Calendar:**
- Say: "What's on my calendar today?"
- Agent responds with mock events (or empty if none)

---

## Troubleshooting

### Token Server Issues

**Problem**: `Missing required environment variable`
- **Solution**: Check `.env` file exists and has all required variables

**Problem**: `EADDRINUSE: address already in use`
- **Solution**: Port 3000 is taken. Change `PORT` in `.env` or kill process:
  - **Windows**: `netstat -ano | findstr :3000` then `taskkill /PID <PID> /F`
  - **macOS/Linux**: `lsof -ti:3000 | xargs kill`

### Agent Issues

**Problem**: `ModuleNotFoundError: No module named 'livekit'`
- **Solution**: Activate venv and reinstall: `pip install -r requirements.txt`

**Problem**: Agent doesn't join room
- **Solution**: Check LiveKit credentials match token server. Check agent logs for errors.

### Android Issues

**Problem**: `Unable to resolve dependency`
- **Solution**: 
  1. **File → Invalidate Caches → Invalidate and Restart**
  2. Delete `.gradle` folder in project root
  3. Sync Gradle again

**Problem**: `Connection failed: Failed to connect to /10.0.2.2:3000`
- **Solution**: 
  - Emulator: Use `10.0.2.2` (correct)
  - Physical device: Use your computer's IP (e.g., `192.168.1.100`)
  - Check token server is running
  - Check firewall allows connections

**Problem**: No audio from agent
- **Solution**:
  - Check agent is running and joined room
  - Check device volume is up
  - Check agent logs for TTS errors

---

## Next Steps

1. **Customize Personality**: Edit `backend/agent/personality/system_prompt.py`
2. **Implement Real Tools**: Replace mock implementations in `backend/agent/tools/`
3. **Add Token Refresh**: Implement token refresh logic in Android client
4. **Production Deployment**: See `docs/DEPLOYMENT.md` (to be created)

---

## Support

- **LiveKit Docs**: https://docs.livekit.io/
- **LiveKit Discord**: https://livekit.io/discord
- **OpenAI Docs**: https://platform.openai.com/docs
- **Deepgram Docs**: https://developers.deepgram.com/

---

**You're all set! 🎉 Enjoy building with John.**
