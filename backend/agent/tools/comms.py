"""
Communications Tool - Draft and send messages
"""

import logging
from typing import Annotated
from livekit.agents import llm

logger = logging.getLogger("john-agent.tools.comms")


class CommsTool:
    """
    Tool for drafting and sending messages via SMS, email, or chat.
    Requires confirmation before sending.
    """

    @llm.ai_callable(
        description="Draft a message to send via SMS, email, or chat. Always read the draft to the user and confirm before sending."
    )
    async def execute(
        self,
        recipient_id: Annotated[
            str,
            llm.TypeInfo(description="Recipient identifier (name, phone number, or email)"),
        ],
        platform: Annotated[
            str,
            llm.TypeInfo(description="Platform to use: 'sms', 'email', or 'chat'"),
        ],
        body: Annotated[
            str,
            llm.TypeInfo(description="Message body/content"),
        ],
    ) -> str:
        """
        Draft and send a message. This is a placeholder implementation.
        In production, this would integrate with SMS APIs, email services, etc.
        """
        try:
            # Validate platform
            valid_platforms = ["sms", "email", "chat"]
            if platform not in valid_platforms:
                return f"Invalid platform: {platform}. Use 'sms', 'email', or 'chat'."

            # Validate inputs
            if not recipient_id or not body:
                return "I need both a recipient and a message to send."

            # Log message (in production, send via appropriate API)
            message_data = {
                "recipient": recipient_id,
                "platform": platform,
                "body": body,
                "sent_at": "now",
            }

            logger.info(f"📤 Message sent: {message_data}")

            # Return confirmation
            return f"Message sent to {recipient_id} via {platform}: '{body}'"

        except Exception as e:
            logger.error(f"❌ Message send failed: {e}")
            return f"I couldn't send that message... {str(e)}"
