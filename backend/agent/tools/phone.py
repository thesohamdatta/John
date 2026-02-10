"""
Phone Tool - Initiate phone calls
"""

import logging
from typing import Annotated
from livekit.agents import llm

logger = logging.getLogger("john-agent.tools.phone")


class PhoneTool:
    """
    Tool for initiating phone calls.
    Requires confirmation before dialing.
    """

    @llm.ai_callable(
        description="Initiate a phone call to a contact. Always confirm with the user before dialing."
    )
    async def execute(
        self,
        number: Annotated[
            str,
            llm.TypeInfo(description="Phone number in international format (+1234567890)"),
        ],
        display_name: Annotated[
            str | None,
            llm.TypeInfo(description="Contact name for display purposes"),
        ] = None,
    ) -> str:
        """
        Initiate a phone call. This is a placeholder implementation.
        In production, this would integrate with Android's ACTION_CALL intent
        or a SIP/VoIP service.
        """
        try:
            # Validate phone number format (basic check)
            if not number.startswith("+"):
                return "Please provide the phone number in international format (e.g., +1234567890)."

            # Log call initiation (in production, trigger Android intent or SIP call)
            call_data = {
                "number": number,
                "display_name": display_name or number,
                "initiated_at": "now",
            }

            logger.info(f"📞 Call initiated: {call_data}")

            # Return confirmation
            name_text = display_name or number
            return f"Calling {name_text} now..."

        except Exception as e:
            logger.error(f"❌ Call initiation failed: {e}")
            return f"I couldn't place that call... {str(e)}"
