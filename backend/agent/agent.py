"""
John - LiveKit Voice Agent
Production-ready agent following LiveKit Agents framework best practices
Based on context.md implementation patterns
"""

import asyncio
import json
import logging
import os

from dotenv import load_dotenv
from livekit import agents, rtc
from livekit.agents import JobContext, WorkerOptions, cli, llm
from livekit.plugins import deepgram, openai, silero

from personality.system_prompt import get_mia_system_prompt

load_dotenv()

# Configure logging
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s'
)
logger = logging.getLogger("john-agent")

# Environment validation
REQUIRED_ENV_VARS = [
    "LIVEKIT_URL",
    "LIVEKIT_API_KEY",
    "LIVEKIT_API_SECRET",
    "OPENAI_API_KEY",
]

for var in REQUIRED_ENV_VARS:
    if not os.getenv(var):
        raise ValueError(f"Missing required environment variable: {var}")


async def entrypoint(ctx: JobContext):
    """
    Main agent entry point - called when agent is dispatched to a room
    """
    logger.info(f"🎙️  John agent starting in room: {ctx.room.name}")
    
    # Connect to room
    await ctx.connect()
    
    logger.info("⏳ Waiting for user to join...")
    
    # Get personality system prompt
    system_prompt = get_mia_system_prompt()
    
    # Initialize STT, LLM, TTS
    stt = deepgram.STT(
        model="nova-2",
        language="en-US"
    )
    
    llm_client = openai.LLM(
        model="gpt-4o",
        temperature=0.8
    )
    
    tts = openai.TTS(
        voice="nova"
    )
    
    # Define tools as closures to access ctx
    def create_tools():
        """Create tool functions with access to context"""
        
        @llm.function_tool(description="Search the web for current information")
        async def web_search(query: str) -> str:
            """Search the web for information"""
            logger.info(f"🔍 Web search: {query}")
            # TODO: Integrate Tavily or Perplexity API
            return f"I might be wrong, but based on what I know about '{query}'... [Mock response - integrate real web search API]"
        
        @llm.function_tool(description="Create a task or reminder for the user. Always confirm before creating.")
        async def create_task(
            title: str,
            due_date: str = None,
            notes: str = None
        ) -> str:
            """Create a task via RPC to Android app"""
            logger.info(f"📝 Creating task: {title}")
            
            try:
                # Find Android participant
                android_participant = None
                for participant in ctx.room.remote_participants.values():
                    if "android" in participant.identity.lower() or "user" in participant.identity.lower():
                        android_participant = participant
                        break
                
                if not android_participant:
                    logger.warning("⚠️  No Android participant found")
                    return "I couldn't create that task - the app isn't connected."
                
                # Perform RPC call to Android
                response = await ctx.room.local_participant.perform_rpc(
                    destination_identity=android_participant.identity,
                    method="create_task",
                    payload=json.dumps({
                        "title": title,
                        "due_date": due_date,
                        "notes": notes
                    }),
                    response_timeout=10.0
                )
                
                result = json.loads(response)
                
                if result.get("success") or result.get("status") == "ok":
                    return f"Task created: '{title}'" + (f" for {due_date}" if due_date else "")
                else:
                    return f"I couldn't create that task... {result.get('message', 'unknown error')}"
                    
            except Exception as e:
                logger.error(f"❌ RPC call failed: {e}")
                return f"I had trouble creating that task... {str(e)}"
        
        @llm.function_tool(description="Check the user's calendar or schedule for a specific date range")
        async def check_schedule(date_range: str = "today") -> str:
            """Query calendar via RPC to Android app"""
            logger.info(f"📅 Checking schedule: {date_range}")
            
            try:
                # Find Android participant
                android_participant = None
                for participant in ctx.room.remote_participants.values():
                    if "android" in participant.identity.lower() or "user" in participant.identity.lower():
                        android_participant = participant
                        break
                
                if not android_participant:
                    return "I can't check your calendar right now - the app isn't connected."
                
                # Perform RPC call
                response = await ctx.room.local_participant.perform_rpc(
                    destination_identity=android_participant.identity,
                    method="get_schedule",
                    payload=json.dumps({"date_range": date_range}),
                    response_timeout=10.0
                )
                
                result = json.loads(response)
                
                if result.get("success") or result.get("status") == "ok":
                    events = result.get("events", [])
                    if not events:
                        return f"You don't have any events {date_range}."
                    
                    # Format events
                    if isinstance(events, str):
                        return f"For {date_range}: {events}"
                    else:
                        event_list = "; ".join([f"{e['time']} — {e['title']}" for e in events])
                        return f"For {date_range}: {event_list}"
                else:
                    return f"I'm having trouble checking your calendar... {result.get('message', '')}"
                    
            except Exception as e:
                logger.error(f"❌ RPC call failed: {e}")
                return f"I couldn't check your calendar... {str(e)}"
        
        @llm.function_tool(description="Send a message to someone. Always confirm before sending.")
        async def send_message(
            recipient: str,
            message: str,
            platform: str = "sms"
        ) -> str:
            """Send message via RPC to Android app"""
            logger.info(f"📤 Sending message to {recipient}")
            
            try:
                # Find Android participant
                android_participant = None
                for participant in ctx.room.remote_participants.values():
                    if "android" in participant.identity.lower() or "user" in participant.identity.lower():
                        android_participant = participant
                        break
                
                if not android_participant:
                    return "I can't send that message - the app isn't connected."
                
                # Perform RPC call
                response = await ctx.room.local_participant.perform_rpc(
                    destination_identity=android_participant.identity,
                    method="send_message",
                    payload=json.dumps({
                        "recipient": recipient,
                        "message": message,
                        "platform": platform
                    }),
                    response_timeout=10.0
                )
                
                result = json.loads(response)
                
                if result.get("success") or result.get("status") == "ok":
                    return f"Message sent to {recipient}"
                else:
                    return f"I couldn't send that message... {result.get('message', '')}"
                    
            except Exception as e:
                logger.error(f"❌ RPC call failed: {e}")
                return f"I had trouble sending that message... {str(e)}"
        
        @llm.function_tool(description="Make a phone call to a contact. Always confirm before calling.")
        async def make_call(contact: str) -> str:
            """Initiate call via RPC to Android app"""
            logger.info(f"📞 Calling {contact}")
            
            try:
                # Find Android participant
                android_participant = None
                for participant in ctx.room.remote_participants.values():
                    if "android" in participant.identity.lower() or "user" in participant.identity.lower():
                        android_participant = participant
                        break
                
                if not android_participant:
                    return "I can't place that call - the app isn't connected."
                
                # Perform RPC call
                response = await ctx.room.local_participant.perform_rpc(
                    destination_identity=android_participant.identity,
                    method="make_call",
                    payload=json.dumps({"contact": contact}),
                    response_timeout=10.0
                )
                
                result = json.loads(response)
                
                if result.get("success") or result.get("status") == "ok":
                    return f"Calling {contact} now..."
                else:
                    return f"I couldn't place that call... {result.get('message', '')}"
                    
            except Exception as e:
                logger.error(f"❌ RPC call failed: {e}")
                return f"I had trouble calling {contact}... {str(e)}"
        
        return {
            "web_search": web_search,
            "create_task": create_task,
            "check_schedule": check_schedule,
            "send_message": send_message,
            "make_call": make_call,
        }
    
    # Create voice assistant with tools
    assistant = agents.voice.VoiceAgent(
        instructions=system_prompt,
        stt=stt,
        llm=llm_client,
        tts=tts,
        tools=create_tools()
    )
    
    # Start assistant session
    logger.info("✅ Starting voice assistant session...")
    await assistant.start(ctx.room)
    
    # Generate warm greeting
    await assistant.session.generate_reply(
        instructions="Greet the user warmly and naturally with 'Hey... it's nice to hear from you. How are you doing?'"
    )
    
    logger.info("✅ John is ready and listening")
    
    # Keep agent running
    await assistant.wait_until_done()


if __name__ == "__main__":
    cli.run_app(
        WorkerOptions(
            entrypoint_fnc=entrypoint,
        )
    )
