# John - End-to-End Integration & Testing Guide

Complete guide for testing the full John voice agent system from token server → agent → Android client.

---

## Quick Start (5 Minutes to First Conversation)

### Prerequisites Check

```bash
# Check Node.js
node --version  # Should be 18+

# Check Python
python --version  # Should be 3.10+

# Check Android Studio
# Open Android Studio and verify Kotlin plugin is installed
```

---

## Step 1: Start Token Server (Terminal 1)

```bash
cd d:\PROJECTS\Livekit

# Install dependencies (first time only)
npm install

# Configure environment
cp .env.example .env
```

**Edit `.env`:**
```env
PORT=3000
LIVEKIT_URL=wss://your-project.livekit.cloud
LIVEKIT_API_KEY=APIxxxxxxxxxxxxx
LIVEKIT_API_SECRET=xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
```

**Start server:**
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

**Test it:**
```bash
curl -X POST http://localhost:3000/token -H "Content-Type: application/json" -d "{\"userId\": \"test\"}"
```

---

## Step 2: Start Agent (Terminal 2)

```bash
cd d:\PROJECTS\Livekit\backend\agent

# Create virtual environment (first time only)
python -m venv venv

# Activate
venv\Scripts\activate  # Windows
# source venv/bin/activate  # macOS/Linux

# Install dependencies (first time only)
pip install -r requirements.txt

# Configure environment
cp .env.example .env
```

**Edit `backend/agent/.env`:**
```env
LIVEKIT_URL=wss://your-project.livekit.cloud
LIVEKIT_API_KEY=APIxxxxxxxxxxxxx
LIVEKIT_API_SECRET=xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx

OPENAI_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
DEEPGRAM_API_KEY=xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
```

**Start agent:**
```bash
python agent.py dev
```

**Expected output:**
```
INFO:john-agent:🎙️  John agent starting...
INFO:livekit.agents:Worker started
INFO:livekit.agents:Waiting for job requests...
```

---

## Step 3: Run Android App

### Option A: Android Emulator

1. **Open Android Studio**
2. **Open Project**: `d:\PROJECTS\Livekit\android\John`
3. **Wait for Gradle Sync** (first time takes 5-10 minutes)
4. **Create Emulator** (if needed):
   - Tools → Device Manager → Create Device
   - Choose Pixel 6 or similar
   - System Image: API 34 (Android 14)
5. **Update Token Server URL**:
   - Open `app/src/main/kotlin/com/john/voiceagent/api/TokenService.kt`
   - Verify `BASE_URL = "http://10.0.2.2:3000/"` (emulator localhost)
6. **Run**: Click green play button, select emulator

### Option B: Physical Device

1. **Enable Developer Options** on phone:
   - Settings → About Phone → Tap "Build Number" 7 times
2. **Enable USB Debugging**:
   - Settings → Developer Options → USB Debugging
3. **Connect via USB**
4. **Update Token Server URL**:
   - Find your computer's IP: `ipconfig` (Windows) or `ifconfig` (macOS/Linux)
   - Update `BASE_URL = "http://YOUR_IP:3000/"` in `TokenService.kt`
5. **Run**: Click play button, select your device

---

## Step 4: Test End-to-End

### First Connection Test

1. **Launch app** on Android
2. **Grant microphone permission** when prompted
3. **Tap "Connect"** button
4. **Watch logs**:
   - **Token Server**: Should show token issued
   - **Agent**: Should show "John agent starting in room..."
   - **Android**: Should show "Connected"

**Expected Android UI:**
- Connection status: Green dot + "Connected"
- Audio visualizer: Visible
- Status: "I'm here"

### First Conversation Test

1. **Hold "Hold to Talk"** button
2. **Speak**: "Hey, how are you?"
3. **Release** button
4. **Listen** for John's response

**Expected behavior:**
- While holding: "Listening..." status, audio visualizer animates
- After release: Brief pause, then agent speaks
- Agent audio: Blue waveform animation
- Response: "Hey... it's nice to hear from you. How are you doing?"

### Tool Execution Test

**Test 1: Task Creation**
```
You: "Remind me to call Mom tomorrow at 3pm"
John: "I'll create a task: 'Call Mom' for tomorrow at 3pm. Should I go ahead?"
You: "Yes"
John: "Task created: 'Call Mom' for 2026-02-11"
```

**Check logs:**
- Agent log: `📝 Creating task: Call Mom`
- Android log: `📝 Creating task: Call Mom`

**Test 2: Calendar Query**
```
You: "What's on my calendar today?"
John: "For today: 10:00 AM — Team Meeting; 2:00 PM — Client Call"
```

**Check logs:**
- Agent log: `📅 Checking schedule: today`
- Android log: `📅 Querying schedule: today`

---

## Troubleshooting

### Token Server Issues

**Problem**: `EADDRINUSE: address already in use`
```bash
# Windows
netstat -ano | findstr :3000
taskkill /PID <PID> /F

# macOS/Linux
lsof -ti:3000 | xargs kill
```

**Problem**: `Missing required environment variable`
- Check `.env` file exists in `d:\PROJECTS\Livekit`
- Verify all variables are set (no empty values)

### Agent Issues

**Problem**: `ModuleNotFoundError: No module named 'livekit'`
```bash
# Ensure venv is activated
venv\Scripts\activate

# Reinstall
pip install -r requirements.txt
```

**Problem**: Agent doesn't join room
- Check LiveKit credentials match token server
- Verify `LIVEKIT_URL` is the same in both `.env` files
- Check agent logs for connection errors

**Problem**: `Invalid API key` (OpenAI/Deepgram)
- Verify API keys are correct
- Check API key has credits/quota
- Test key directly: `curl https://api.openai.com/v1/models -H "Authorization: Bearer YOUR_KEY"`

### Android Issues

**Problem**: `Unable to resolve dependency`
```bash
# In Android Studio:
File → Invalidate Caches → Invalidate and Restart
```

**Problem**: `Connection failed: Failed to connect to /10.0.2.2:3000`
- **Emulator**: Use `10.0.2.2` (correct for emulator)
- **Physical device**: Use your computer's IP (e.g., `192.168.1.100`)
- Check token server is running: `curl http://localhost:3000/health`
- Check firewall allows connections on port 3000

**Problem**: No audio from agent
- Check device volume is up
- Check agent logs for TTS errors
- Verify OpenAI API key is valid
- Check agent actually joined room (look for "User joined" log)

**Problem**: Microphone not working
- Check permission was granted
- Check Android logs for audio errors: `adb logcat | grep LiveKit`
- Try restarting app

---

## Monitoring & Debugging

### View Android Logs

```bash
# All logs
adb logcat

# Filter for John app
adb logcat | grep -E "LiveKitManager|VoiceViewModel"

# Filter for errors only
adb logcat *:E
```

### View Agent Logs

Agent logs are printed to console. Look for:
- `🎙️` Room connection
- `👤` User joined
- `📝📅📤📞🔍` Tool executions
- `❌` Errors

### View Token Server Logs

Token server logs show:
- `🎫` Token issued
- `🔄` Token refreshed
- `❌` Errors

### LiveKit Dashboard

1. Go to https://cloud.livekit.io/
2. Navigate to your project
3. Click "Rooms" to see active rooms
4. Click room name to see participants and tracks

---

## Performance Benchmarks

### Expected Latency

| Metric | Target | Acceptable |
|--------|--------|------------|
| Token fetch | < 200ms | < 500ms |
| Room connection | < 1s | < 2s |
| Speech → Response | < 2s | < 4s |
| Tool execution | < 1s | < 3s |

### Audio Quality

- **STT Accuracy**: > 95% for clear speech
- **TTS Quality**: Natural, no robotic artifacts
- **Audio Clarity**: No echo, distortion, or dropouts

---

## Next Steps

### Phase 1: Verify Core Functionality ✅
- [x] Token server running
- [x] Agent connecting
- [x] Android app connecting
- [x] Voice conversation working
- [x] Tools executing (mock)

### Phase 2: Implement Real Tools
- [ ] Integrate Android Calendar API
- [ ] Implement SMS sending
- [ ] Add phone call functionality
- [ ] Integrate web search (Tavily/Perplexity)
- [ ] Add task persistence (Room DB)

### Phase 3: Enhance Personality
- [ ] Add conversation memory (vector DB)
- [ ] Implement emotional context detection
- [ ] Refine response patterns
- [ ] Add user preferences

### Phase 4: Production Deployment
- [ ] Deploy agent to LiveKit Cloud
- [ ] Set up production token server
- [ ] Implement analytics
- [ ] Beta testing
- [ ] App store submission

---

## Production Deployment

### Deploy Agent to LiveKit Cloud

```bash
# Install LiveKit CLI
npm install -g @livekit/cli

# Deploy agent
lk deploy create \
  --name john-agent \
  --file backend/agent/agent.py \
  --env-file backend/agent/.env
```

### Deploy Token Server

**Option A: Vercel/Netlify**
```bash
# Install Vercel CLI
npm install -g vercel

# Deploy
cd d:\PROJECTS\Livekit
vercel
```

**Option B: Railway/Render**
- Connect GitHub repo
- Set environment variables
- Deploy

### Android App Release

1. **Generate signing key**:
   ```bash
   keytool -genkey -v -keystore john-release-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias john
   ```

2. **Configure signing** in `app/build.gradle.kts`

3. **Build release APK**:
   ```bash
   ./gradlew assembleRelease
   ```

4. **Test release build** before submitting to Play Store

---

## Support & Resources

- **LiveKit Docs**: https://docs.livekit.io/
- **LiveKit Discord**: https://livekit.io/discord
- **OpenAI Docs**: https://platform.openai.com/docs
- **Deepgram Docs**: https://developers.deepgram.com/

---

**You're ready to test John end-to-end! 🎉**

Start with the 5-minute quick start above, then work through each test case to verify everything works.
