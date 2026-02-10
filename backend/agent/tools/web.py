"""
Web Q&A Tool - Answer questions using web search
"""

import logging
from typing import Annotated
from livekit.agents import llm

logger = logging.getLogger("john-agent.tools.web")


class WebQATool:
    """
    Tool for answering questions using web search.
    Read-only, no confirmation required.
    """

    @llm.ai_callable(
        description="Search the web to answer a question. Returns a brief 1-2 sentence summary."
    )
    async def execute(
        self,
        query: Annotated[
            str,
            llm.TypeInfo(description="The question or search query"),
        ],
    ) -> str:
        """
        Search the web and return a summary. This is a placeholder implementation.
        In production, this would integrate with Google Search API, Bing, or Perplexity.
        """
        try:
            # Validate query
            if not query or len(query.strip()) < 3:
                return "Could you be more specific with your question?"

            # Mock search result (in production, call search API)
            # For now, return a humble response
            logger.info(f"🔍 Web search: {query}")

            # Placeholder response
            return f"I might be wrong, but based on what I know: [mock answer for '{query}']. Want me to look that up to be sure?"

        except Exception as e:
            logger.error(f"❌ Web search failed: {e}")
            return f"I couldn't search for that right now... {str(e)}"
