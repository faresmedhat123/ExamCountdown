from fastapi import APIRouter, HTTPException
from fastapi.concurrency import run_in_threadpool

from app.config import get_settings
from app.models.timetable import AnalyzeRequest, AnalyzeResponse
from app.services.document_service import DocumentError, decode_request_file, prepare_document
from app.services.gemini_service import GeminiFailure, analyze_document

router = APIRouter(prefix="/api/v1/study-materials", tags=["study-materials"])


@router.post("/analyze", response_model=AnalyzeResponse)
async def analyze(request: AnalyzeRequest) -> AnalyzeResponse:
    settings = get_settings()
    if not settings.gemini_api_key:
        raise HTTPException(status_code=503, detail="GEMINI_API_KEY is not configured on this server")
    try:
        file_bytes = decode_request_file(request.contentBase64, settings.max_file_bytes)
        document = await run_in_threadpool(prepare_document, file_bytes, request.mimeType, settings)
    except DocumentError as exc:
        raise HTTPException(status_code=exc.status_code, detail=exc.message) from None
    try:
        return await analyze_document(document, settings)
    except GeminiFailure as exc:
        raise HTTPException(status_code=exc.status_code, detail=exc.message) from None
