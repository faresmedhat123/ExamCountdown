import asyncio
import logging

from google import genai
from google.genai import errors, types

from app.config import Settings
from app.models.timetable import AnalyzeResponse
from app.services.document_service import PreparedDocument

logger = logging.getLogger(__name__)

SYSTEM_INSTRUCTION = """You extract university examination and timetable information from documents.
Read English, Arabic, and mixed-language content and use table layout to associate
each course with its correct day and time. Preserve course names and codes exactly
where readable. Extract recurring lecture and lab slots, lecturer, and room details
into classSchedule, additionalInfo, and lectureSlots as appropriate. Never guess a
date, time, course code, topic, or hour estimate. The Android application can save
only exam subjects with a future examDate and at least one explicit study topic with
an explicit positive hour estimate; omit items that do not meet those requirements.
Use ISO dates, Monday=1 through Sunday=7, and minutes from midnight. Return an empty
subjects list if no compatible, reliable exam subject can be extracted."""


class GeminiFailure(Exception):
    def __init__(self, status_code: int, message: str):
        self.status_code = status_code
        self.message = message
        super().__init__(message)


async def analyze_document(document: PreparedDocument, settings: Settings) -> AnalyzeResponse:
    content: list[types.Part | str] = [
        "Analyze all supplied page text and page images together. Return only the requested structured JSON."
    ]
    for text, raw_bytes in document.parts:
        if raw_bytes is None:
            content.append(text)
        else:
            content.append(text)
            image_mime = document.mime_type if document.mime_type in {"image/jpeg", "image/png"} else "image/jpeg"
            content.append(types.Part.from_bytes(data=raw_bytes, mime_type=image_mime))

    try:
        async with genai.Client(
            api_key=settings.gemini_api_key,
            http_options=types.HttpOptions(
                api_version="v1",
                timeout=int((settings.request_timeout_seconds + 5) * 1000),
            ),
        ).aio as client:
            response = await asyncio.wait_for(
                client.models.generate_content(
                    model=settings.gemini_model,
                    contents=content,
                    config=types.GenerateContentConfig(
                        system_instruction=SYSTEM_INSTRUCTION,
                        response_mime_type="application/json",
                        response_schema=AnalyzeResponse,
                    ),
                ),
                timeout=settings.request_timeout_seconds,
            )
        if not response.text:
            raise GeminiFailure(502, "Gemini returned an empty analysis")
        result = AnalyzeResponse.model_validate_json(response.text)
        return result
    except GeminiFailure:
        raise
    except asyncio.TimeoutError:
        raise GeminiFailure(504, "Gemini analysis timed out; please retry") from None
    except errors.APIError as exc:
        code = getattr(exc, "code", None)
        logger.warning("Gemini API request failed (status=%s)", code)
        if code == 429:
            raise GeminiFailure(503, "Gemini is rate-limiting requests; please retry shortly") from None
        if code in {401, 403}:
            raise GeminiFailure(503, "The server Gemini credentials are invalid or lack access") from None
        raise GeminiFailure(502, "Gemini could not analyze this document") from None
    except Exception as exc:
        logger.warning("Gemini analysis failed (%s)", type(exc).__name__)
        raise GeminiFailure(502, "Gemini returned invalid or unavailable analysis data") from None
