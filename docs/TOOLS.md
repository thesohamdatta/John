# Tool Schemas & Testing

Complete documentation of John's agentic tools, including schemas, confirmation flows, and test cases.

---

## Tool Architecture

All tools follow this pattern:

```python
from livekit.agents import llm
from typing import Annotated

class MyTool:
    @llm.ai_callable(description="Tool description for LLM")
    async def execute(
        self,
        param: Annotated[str, llm.TypeInfo(description="Parameter description")]
    ) -> str:
        # Implementation
        return "Result message"
```

**Key Principles:**
1. **Confirmation Required**: Tools that mutate state or send messages require spoken confirmation
2. **Read-Only**: Tools that only query data (calendar, web) don't require confirmation
3. **User-Friendly Errors**: Always return helpful error messages, not stack traces
4. **Logging**: All tool executions are logged for debugging and audit

---

## Tool 1: Tasks (`tasks.create`)

### Purpose
Create tasks with title, optional due date, and notes.

### Schema

```json
{
  "name": "tasks.create",
  "description": "Create a new task with a title, optional due date, and optional notes. Always confirm with the user before creating.",
  "parameters": {
    "title": {
      "type": "string",
      "description": "The task title or description",
      "required": true
    },
    "due": {
      "type": "string",
      "description": "Due date in ISO8601 format (YYYY-MM-DD) or null if no due date",
      "required": false
    },
    "notes": {
      "type": "string",
      "description": "Additional notes or details about the task",
      "required": false
    }
  }
}
```

### Confirmation Flow

**User**: "Remind me to call Mom tomorrow at 3pm"

**Agent**: "I'll create a task: 'Call Mom' for tomorrow at 3pm. Should I go ahead?"

**User**: "Yes" / "Yeah" / "Sure" / "Go ahead"

**Agent**: [executes tool] "Done. I've added that to your tasks."

### Test Cases

#### Test 1: Simple Task
```
Input: "Add a task to buy groceries"
Expected LLM Call: tasks.create(title="Buy groceries", due=null, notes=null)
Expected Confirmation: "I'll create a task: 'Buy groceries'. Should I go ahead?"
Expected Result: "Task created: 'Buy groceries'"
```

#### Test 2: Task with Due Date
```
Input: "Remind me to submit report by Friday"
Expected LLM Call: tasks.create(title="Submit report", due="2026-02-14", notes=null)
Expected Confirmation: "I'll create a task: 'Submit report' for Friday. Should I go ahead?"
Expected Result: "Task created: 'Submit report' for 2026-02-14"
```

#### Test 3: Task with Notes
```
Input: "Create a task to review contract, note that it's urgent"
Expected LLM Call: tasks.create(title="Review contract", due=null, notes="Urgent")
Expected Confirmation: "I'll create a task: 'Review contract' (Notes: Urgent). Should I go ahead?"
Expected Result: "Task created: 'Review contract' (Notes: Urgent)"
```

#### Test 4: User Declines
```
Input: "Remind me to call Sarah tomorrow"
Agent: "I'll create a task: 'Call Sarah' for tomorrow. Should I go ahead?"
User: "No" / "Cancel" / "Never mind"
Expected: Tool NOT executed, agent says "Okay, I won't create that."
```

### Error Handling

**Invalid Date Format:**
```
Input: tasks.create(title="Task", due="tomorrow")
Output: "Invalid due date format: tomorrow. Please use YYYY-MM-DD."
```

---

## Tool 2: Calendar (`calendar.next`)

### Purpose
Query upcoming calendar events for today, tomorrow, or next 7 days.

### Schema

```json
{
  "name": "calendar.next",
  "description": "Query upcoming calendar events for today, tomorrow, or the next 7 days. Returns a condensed summary of events.",
  "parameters": {
    "range": {
      "type": "string",
      "enum": ["today", "tomorrow", "next7d"],
      "description": "Time range to query",
      "required": true,
      "default": "today"
    }
  }
}
```

### Confirmation Flow

**No confirmation required** (read-only operation).

**User**: "What's on my calendar today?"

**Agent**: [executes tool] "For today: 10:00 AM — Team standup; 2:00 PM — Client meeting"

### Test Cases

#### Test 1: Today's Events
```
Input: "What do I have today?"
Expected LLM Call: calendar.next(range="today")
Expected Result: "For today: 10:00 AM — Team standup; 2:00 PM — Client meeting"
```

#### Test 2: Tomorrow's Events
```
Input: "What's tomorrow looking like?"
Expected LLM Call: calendar.next(range="tomorrow")
Expected Result: "For tomorrow: 9:00 AM — Dentist appointment"
```

#### Test 3: Next 7 Days
```
Input: "What's coming up this week?"
Expected LLM Call: calendar.next(range="next7d")
Expected Result: "For the next 7 days: [list of events]"
```

#### Test 4: No Events
```
Input: "Do I have anything today?"
Expected LLM Call: calendar.next(range="today")
Expected Result: "You don't have any events today."
```

### Error Handling

**Invalid Range:**
```
Input: calendar.next(range="next_month")
Output: "Invalid range: next_month. Use 'today', 'tomorrow', or 'next7d'."
```

---

## Tool 3: Communications (`comms.draft_message`)

### Purpose
Draft and send messages via SMS, email, or chat.

### Schema

```json
{
  "name": "comms.draft_message",
  "description": "Draft a message to send via SMS, email, or chat. Always read the draft to the user and confirm before sending.",
  "parameters": {
    "recipient_id": {
      "type": "string",
      "description": "Recipient identifier (name, phone number, or email)",
      "required": true
    },
    "platform": {
      "type": "string",
      "enum": ["sms", "email", "chat"],
      "description": "Platform to use",
      "required": true
    },
    "body": {
      "type": "string",
      "description": "Message body/content",
      "required": true
    }
  }
}
```

### Confirmation Flow

**User**: "Send a text to Sarah saying I'll be late"

**Agent**: "I'll draft this to Sarah: 'I'll be late' — would you like to send, edit, or cancel?"

**User**: "Send" / "Yes" / "Go ahead"

**Agent**: [executes tool] "Sent. She should get it now."

### Test Cases

#### Test 1: SMS
```
Input: "Text Mom that I'm on my way"
Expected LLM Call: comms.draft_message(recipient_id="Mom", platform="sms", body="I'm on my way")
Expected Confirmation: "I'll draft this to Mom: 'I'm on my way' — would you like to send, edit, or cancel?"
Expected Result: "Message sent to Mom via sms: 'I'm on my way'"
```

#### Test 2: Email
```
Input: "Email John at john@example.com saying the report is ready"
Expected LLM Call: comms.draft_message(recipient_id="john@example.com", platform="email", body="The report is ready")
Expected Confirmation: "I'll draft this to john@example.com: 'The report is ready' — would you like to send, edit, or cancel?"
Expected Result: "Message sent to john@example.com via email: 'The report is ready'"
```

#### Test 3: User Edits
```
User: "Send a message to Sarah"
Agent: "What would you like to say?"
User: "Tell her I'll be there at 5"
Agent: "I'll draft this to Sarah: 'I'll be there at 5' — would you like to send, edit, or cancel?"
User: "Edit it to say 5:30"
Agent: [updates draft] "Updated: 'I'll be there at 5:30' — send, edit, or cancel?"
User: "Send"
Agent: [executes] "Sent."
```

### Error Handling

**Invalid Platform:**
```
Input: comms.draft_message(recipient_id="John", platform="telegram", body="Hi")
Output: "Invalid platform: telegram. Use 'sms', 'email', or 'chat'."
```

---

## Tool 4: Phone (`phone.call`)

### Purpose
Initiate phone calls to contacts.

### Schema

```json
{
  "name": "phone.call",
  "description": "Initiate a phone call to a contact. Always confirm with the user before dialing.",
  "parameters": {
    "number": {
      "type": "string",
      "description": "Phone number in international format (+1234567890)",
      "required": true
    },
    "display_name": {
      "type": "string",
      "description": "Contact name for display purposes",
      "required": false
    }
  }
}
```

### Confirmation Flow

**User**: "Call Mom"

**Agent**: "I'll call Mom. Ready for me to dial?"

**User**: "Yes"

**Agent**: [executes tool] "Calling Mom now..."

### Test Cases

#### Test 1: Call by Name
```
Input: "Call Sarah"
Expected LLM Call: phone.call(number="+11234567890", display_name="Sarah")
Expected Confirmation: "I'll call Sarah. Ready for me to dial?"
Expected Result: "Calling Sarah now..."
```

#### Test 2: Call by Number
```
Input: "Dial +1 555 123 4567"
Expected LLM Call: phone.call(number="+15551234567", display_name=null)
Expected Confirmation: "I'll call +15551234567. Ready for me to dial?"
Expected Result: "Calling +15551234567 now..."
```

### Error Handling

**Invalid Number Format:**
```
Input: phone.call(number="123-456-7890", display_name="John")
Output: "Please provide the phone number in international format (e.g., +1234567890)."
```

---

## Tool 5: Web Q&A (`web.qa`)

### Purpose
Answer questions using web search.

### Schema

```json
{
  "name": "web.qa",
  "description": "Search the web to answer a question. Returns a brief 1-2 sentence summary.",
  "parameters": {
    "query": {
      "type": "string",
      "description": "The question or search query",
      "required": true
    }
  }
}
```

### Confirmation Flow

**No confirmation required** (read-only operation).

**User**: "What's the weather like in San Francisco?"

**Agent**: [executes tool] "I might be wrong, but it looks like it's around 60°F and partly cloudy. Want me to look that up to be sure?"

### Test Cases

#### Test 1: Factual Query
```
Input: "Who won the Super Bowl in 2024?"
Expected LLM Call: web.qa(query="Who won the Super Bowl in 2024?")
Expected Result: "I might be wrong, but based on what I know: [answer]. Want me to look that up to be sure?"
```

#### Test 2: Current Events
```
Input: "What's happening in the news today?"
Expected LLM Call: web.qa(query="What's happening in the news today?")
Expected Result: [Brief summary of top news]
```

### Error Handling

**Query Too Short:**
```
Input: web.qa(query="hi")
Output: "Could you be more specific with your question?"
```

---

## Integration Testing

### Test Suite Structure

```
tests/
├── interaction_tests/
│   ├── test_tasks.py          # Task creation flows
│   ├── test_calendar.py       # Calendar queries
│   ├── test_comms.py          # Message drafting
│   ├── test_phone.py          # Phone calls
│   ├── test_web.py            # Web searches
│   └── test_confirmations.py  # Confirmation logic
```

### Sample Test (pytest)

```python
import pytest
from backend.agent.tools.tasks import TasksTool

@pytest.mark.asyncio
async def test_create_task_with_due_date():
    tool = TasksTool()
    result = await tool.execute(
        title="Submit report",
        due="2026-02-14",
        notes=None
    )
    assert "Task created: 'Submit report' for 2026-02-14" in result

@pytest.mark.asyncio
async def test_create_task_invalid_date():
    tool = TasksTool()
    result = await tool.execute(
        title="Task",
        due="invalid-date",
        notes=None
    )
    assert "Invalid due date format" in result
```

---

## Production Considerations

### Rate Limiting
- **Web searches**: Max 10/minute per user
- **Messages**: Max 5/minute per user
- **Phone calls**: Max 3/minute per user

### Audit Logging
All tool executions should log:
- User ID
- Tool name
- Parameters
- Confirmation status
- Result
- Timestamp

### Security
- **Phone calls**: Require additional PIN for international calls
- **Messages**: Scan for spam/phishing patterns
- **Web searches**: Filter NSFW content

---

**Next**: See `TESTING.md` for end-to-end interaction tests.
