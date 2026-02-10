# 🚀 John - Quick Reference Card

## Start Everything (3 Commands)

### Terminal 1: Token Server
```bash
cd d:\PROJECTS\Livekit
npm run dev
```
**Expected**: `Running on http://localhost:3000`

### Terminal 2: Agent
```bash
cd d:\PROJECTS\Livekit\backend\agent
venv\Scripts\activate
python agent.py dev
```
**Expected**: `John agent starting... Waiting for job requests...`

### Android Studio: Run App
- Open `d:\PROJECTS\Livekit\android\John`
- Click ▶️ Run
- Grant mic permission
- Tap "Connect"

---

## Test Conversations

### Basic Test
```
You: "Hey, how are you?"
John: "Hey... it's nice to hear from you. How are you doing?"
```

### Task Creation
```
You: "Remind me to call Mom tomorrow at 3pm"
John: "I'll create a task: 'Call Mom' for tomorrow at 3pm. Should I go ahead?"
You: "Yes"
John: "Task created: 'Call Mom' for 2026-02-11"
```

### Calendar Query
```
You: "What's on my calendar today?"
John: "For today: 10:00 AM — Team Meeting; 2:00 PM — Client Call"
```

### Message Sending
```
You: "Send a message to Sarah saying I'll be late"
John: "Draft to Sarah: 'I'll be late' — send, edit, or cancel?"
You: "Send"
John: "Message sent to Sarah"
```

---

## Troubleshooting

### Token Server Won't Start
```bash
# Kill process on port 3000
netstat -ano | findstr :3000
taskkill /PID <PID> /F
```

### Agent Won't Start
```bash
# Reinstall dependencies
cd backend\agent
venv\Scripts\activate
pip install -r requirements.txt --force-reinstall
```

### Android Won't Connect
- **Emulator**: Use `http://10.0.2.2:3000/`
- **Device**: Use `http://YOUR_IP:3000/` (find with `ipconfig`)
- Check token server is running: `curl http://localhost:3000/health`

### No Audio from Agent
- Check device volume
- Check agent logs for TTS errors
- Verify OpenAI API key is valid

---

## View Logs

### Android
```bash
adb logcat | grep -E "LiveKitManager|VoiceViewModel"
```

### Agent
Look for:
- `🎙️` Room connection
- `👤` User joined
- `📝📅📤📞🔍` Tool executions
- `❌` Errors

### Token Server
Look for:
- `🎫` Token issued
- `❌` Errors

---

## Configuration Files

### Token Server (`.env`)
```env
PORT=3000
LIVEKIT_URL=wss://your-project.livekit.cloud
LIVEKIT_API_KEY=APIxxxxxxxxxxxxx
LIVEKIT_API_SECRET=xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
```

### Agent (`backend/agent/.env`)
```env
LIVEKIT_URL=wss://your-project.livekit.cloud
LIVEKIT_API_KEY=APIxxxxxxxxxxxxx
LIVEKIT_API_SECRET=xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
OPENAI_API_KEY=sk-xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
DEEPGRAM_API_KEY=xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
```

### Android (`TokenService.kt`)
```kotlin
private const val BASE_URL = "http://10.0.2.2:3000/"  // Emulator
// OR
private const val BASE_URL = "http://192.168.1.100:3000/"  // Device
```

---

## Key Files

| File | Purpose |
|------|---------|
| `src/server.js` | Token server |
| `backend/agent/agent.py` | Main agent |
| `backend/agent/personality/system_prompt.py` | Personality |
| `android/John/app/src/main/kotlin/com/john/voiceagent/livekit/LiveKitManager.kt` | RPC handlers |
| `docs/TESTING.md` | Full testing guide |
| `INTEGRATION_CHECKLIST.md` | Status tracker |

---

## RPC Methods (Agent → Android)

| Method | Purpose | Confirmation |
|--------|---------|--------------|
| `create_task` | Create task/reminder | ✅ Required |
| `get_schedule` | Query calendar | ❌ Read-only |
| `send_message` | Send SMS/email | ✅ Required |
| `make_call` | Initiate phone call | ✅ Required |

---

## Performance Targets

| Metric | Target |
|--------|--------|
| Speech → Response | < 2s |
| Token Fetch | < 200ms |
| Room Connection | < 1s |
| Tool Execution | < 1s |

---

## Common Commands

### Check System
```powershell
.\check-system.ps1
```

### Test Token Server
```bash
curl -X POST http://localhost:3000/token -H "Content-Type: application/json" -d "{\"userId\": \"test\"}"
```

### View Android Logs
```bash
adb logcat | grep LiveKit
```

### Restart Everything
```bash
# Terminal 1
Ctrl+C
npm run dev

# Terminal 2
Ctrl+C
python agent.py dev

# Android Studio
Stop → Run
```

---

## Next Steps

1. ✅ Test end-to-end (see `docs/TESTING.md`)
2. ⏳ Implement real Calendar API
3. ⏳ Add SMS sending
4. ⏳ Integrate web search (Tavily)
5. ⏳ Add conversation persistence

---

## Documentation

- **Full Testing Guide**: `docs/TESTING.md`
- **Setup Instructions**: `docs/SETUP.md`
- **Tool Documentation**: `docs/TOOLS.md`
- **Architecture Diagram**: `ARCHITECTURE.md`
- **Project Summary**: `PROJECT_SUMMARY.md`
- **Integration Status**: `INTEGRATION_CHECKLIST.md`

---

## Support

- **LiveKit Docs**: https://docs.livekit.io/
- **LiveKit Discord**: https://livekit.io/discord
- **OpenAI Docs**: https://platform.openai.com/docs
- **Deepgram Docs**: https://developers.deepgram.com/

---

**Ready to test?** Run the 3 commands above and say "Hey, how are you?" 🎙️
