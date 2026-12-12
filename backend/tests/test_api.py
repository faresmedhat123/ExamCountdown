import base64
import asyncio
import io
from types import SimpleNamespace

from fastapi.testclient import TestClient
from PIL import Image

from app.main import app

client = TestClient(app)


def request_body(data: bytes, mime: str = "image/png"):
    return {"fileName": "timetable.png", "mimeType": mime, "contentBase64": base64.b64encode(data).decode()}


def tiny_png() -> bytes:
    output = io.BytesIO()
    Image.new("RGB", (16, 16), "white").save(output, format="PNG")
    return output.getvalue()


def test_health_does_not_expose_provider_configuration(monkeypatch):
    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json() == {"ok": True, "service": "examcountdown-ai-vision"}


def test_analysis_returns_clear_error_when_key_missing(monkeypatch):
    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    response = client.post("/api/v1/study-materials/analyze", json=request_body(tiny_png()))
    assert response.status_code == 503
    assert "GEMINI_API_KEY" in response.json()["detail"]


def test_analysis_rejects_unsupported_content(monkeypatch):
    monkeypatch.setenv("GEMINI_API_KEY", "test-only")
    response = client.post("/api/v1/study-materials/analyze", json=request_body(b"bad", "image/png"))
    assert response.status_code == 415


def test_analysis_returns_valid_android_contract(monkeypatch):
    from app.routes import study_materials
    from app.models.timetable import AnalyzeResponse

    async def fake_analysis(document, settings):
        return AnalyzeResponse(subjects=[])

    monkeypatch.setenv("GEMINI_API_KEY", "test-only")
    monkeypatch.setattr(study_materials, "analyze_document", fake_analysis)
    response = client.post("/api/v1/study-materials/analyze", json=request_body(tiny_png()))
    assert response.status_code == 200
    assert response.json() == {"subjects": []}


def test_gemini_sdk_is_called_with_image_and_structured_schema(monkeypatch):
    from app.services import gemini_service as service
    from app.config import Settings
    from app.services.document_service import PreparedDocument

    observed = {}

    class FakeModels:
        async def generate_content(self, **kwargs):
            observed.update(kwargs)
            return SimpleNamespace(text='{"subjects":[]}')

    class FakeAsyncClient:
        models = FakeModels()

        async def __aenter__(self):
            return self

        async def __aexit__(self, *args):
            return None

    class FakeClient:
        def __init__(self, **kwargs):
            observed["client"] = kwargs
            self.aio = FakeAsyncClient()

    monkeypatch.setattr(service.genai, "Client", FakeClient)
    result = asyncio.run(service.analyze_document(
        PreparedDocument("image/png", [("page image", tiny_png())]),
        Settings("unit-test-key", "gemini-3.8-flash", request_timeout_seconds=1),
    ))

    assert result.subjects == []
    assert observed["model"] == "gemini-3.8-flash"
    assert observed["config"].response_mime_type == "application/json"
    assert observed["config"].response_schema.__name__ == "AnalyzeResponse"
    image_parts = [part.inline_data for part in observed["contents"] if getattr(part, "inline_data", None)]
    assert image_parts
    assert image_parts[0].mime_type == "image/png"
