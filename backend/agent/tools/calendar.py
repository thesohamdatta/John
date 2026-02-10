"""
Calendar Tool - Query upcoming events
"""

import logging
from typing import Annotated
from datetime import datetime, timedelta
from livekit.agents import llm

logger = logging.getLogger("john-agent.tools.calendar")


class CalendarTool:
    """
    Tool for querying upcoming calendar events.
    Read-only, no confirmation required.
    """

    @llm.ai_callable(
        description="Query upcoming calendar events for today, tomorrow, or the next 7 days. Returns a condensed summary of events."
    )
    async def execute(
        self,
        range: Annotated[
            str,
            llm.TypeInfo(description="Time range to query: 'today', 'tomorrow', or 'next7d'"),
        ] = "today",
    ) -> str:
        """
        Query calendar events. This is a placeholder implementation.
        In production, this would integrate with Google Calendar, Outlook, etc.
        """
        try:
            # Validate range
            valid_ranges = ["today", "tomorrow", "next7d"]
            if range not in valid_ranges:
                return f"Invalid range: {range}. Use 'today', 'tomorrow', or 'next7d'."

            # Calculate date range
            now = datetime.now()
            if range == "today":
                start = now.replace(hour=0, minute=0, second=0)
                end = now.replace(hour=23, minute=59, second=59)
                range_text = "today"
            elif range == "tomorrow":
                tomorrow = now + timedelta(days=1)
                start = tomorrow.replace(hour=0, minute=0, second=0)
                end = tomorrow.replace(hour=23, minute=59, second=59)
                range_text = "tomorrow"
            else:  # next7d
                start = now
                end = now + timedelta(days=7)
                range_text = "the next 7 days"

            # Mock events (in production, fetch from calendar API)
            mock_events = [
                {"time": "10:00 AM", "title": "Team standup", "date": now.strftime("%Y-%m-%d")},
                {"time": "2:00 PM", "title": "Client meeting", "date": now.strftime("%Y-%m-%d")},
            ]

            if not mock_events:
                return f"You don't have any events {range_text}."

            # Format events as condensed summary
            event_lines = [f"{e['time']} — {e['title']}" for e in mock_events]
            events_text = "; ".join(event_lines)

            logger.info(f"📅 Calendar queried for {range}: {len(mock_events)} events")

            return f"For {range_text}: {events_text}"

        except Exception as e:
            logger.error(f"❌ Calendar query failed: {e}")
            return f"I'm having trouble checking your calendar... {str(e)}"
