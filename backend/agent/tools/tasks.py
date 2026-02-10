"""
Tasks Tool - Create and manage tasks
"""

import logging
from typing import Annotated
from datetime import datetime
from livekit.agents import llm

logger = logging.getLogger("john-agent.tools.tasks")


class TasksTool:
    """
    Tool for creating tasks with title, due date, and notes.
    Requires confirmation before execution.
    """

    @llm.ai_callable(
        description="Create a new task with a title, optional due date, and optional notes. Always confirm with the user before creating."
    )
    async def execute(
        self,
        title: Annotated[str, llm.TypeInfo(description="The task title or description")],
        due: Annotated[
            str | None,
            llm.TypeInfo(description="Due date in ISO8601 format (YYYY-MM-DD) or null if no due date"),
        ] = None,
        notes: Annotated[
            str | None,
            llm.TypeInfo(description="Additional notes or details about the task"),
        ] = None,
    ) -> str:
        """
        Create a task. This is a placeholder implementation.
        In production, this would integrate with a task management system.
        """
        try:
            # Validate due date if provided
            if due:
                try:
                    datetime.fromisoformat(due)
                except ValueError:
                    return f"Invalid due date format: {due}. Please use YYYY-MM-DD."

            # Log task creation (in production, save to database)
            task_data = {
                "title": title,
                "due": due,
                "notes": notes,
                "created_at": datetime.now().isoformat(),
            }
            
            logger.info(f"✅ Task created: {task_data}")

            # Return confirmation message
            due_text = f" for {due}" if due else ""
            notes_text = f" (Notes: {notes})" if notes else ""
            return f"Task created: '{title}'{due_text}{notes_text}"

        except Exception as e:
            logger.error(f"❌ Task creation failed: {e}")
            return f"I couldn't create that task... {str(e)}"
