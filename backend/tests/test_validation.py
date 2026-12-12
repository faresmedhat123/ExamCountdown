import base64
import io

import fitz
import pytest
from PIL import Image

from app.config import Settings
from app.services.document_service import DocumentError, decode_request_file, prepare_document


def png_bytes() -> bytes:
    output = io.BytesIO()
    Image.new("RGB", (120, 60), "white").save(output, format="PNG")
    return output.getvalue()


def test_base64_rejects_invalid_and_empty_data():
    with pytest.raises(DocumentError) as error:
        decode_request_file("***", 100)
    assert error.value.status_code == 400
    with pytest.raises(DocumentError) as error:
        decode_request_file("", 100)
    assert error.value.status_code == 400


def test_base64_enforces_decoded_size():
    encoded = base64.b64encode(b"12345").decode()
    with pytest.raises(DocumentError) as error:
        decode_request_file(encoded, 4)
    assert error.value.status_code == 413


def test_image_content_is_detected_and_mime_checked():
    image = png_bytes()
    result = prepare_document(image, "image/png", Settings("", "gemini-3.8-flash"))
    assert result.mime_type == "image/png"
    with pytest.raises(DocumentError) as error:
        prepare_document(image, "image/jpeg", Settings("", "gemini-3.8-flash"))
    assert error.value.status_code == 415


def test_non_image_bytes_are_rejected_even_when_mime_claims_png():
    with pytest.raises(DocumentError) as error:
        prepare_document(b"not an image", "image/png", Settings("", "gemini-3.8-flash"))
    assert error.value.status_code == 415


def make_pdf(pages: int = 1, with_text: bool = True) -> bytes:
    document = fitz.open()
    for index in range(pages):
        page = document.new_page()
        if with_text:
            page.insert_text((72, 72), f"Sunday Mathematics {index + 1}")
    data = document.tobytes()
    document.close()
    return data


def test_pdf_extracts_selectable_text_and_renders_each_page():
    prepared = prepare_document(make_pdf(2), "application/pdf", Settings("", "gemini-3.8-flash"))
    assert prepared.mime_type == "application/pdf"
    text_parts = [text for text, data in prepared.parts if data is None]
    image_parts = [data for _, data in prepared.parts if data is not None]
    assert any("Sunday Mathematics 1" in part for part in text_parts)
    assert len(image_parts) == 2


def test_scanned_pdf_pages_are_rendered_even_without_text():
    prepared = prepare_document(make_pdf(2, with_text=False), "application/pdf", Settings("", "gemini-3.8-flash"))
    assert sum(data is not None for _, data in prepared.parts) == 2


def test_pdf_page_limit_is_enforced():
    settings = Settings("", "gemini-3.8-flash", max_pdf_pages=1)
    with pytest.raises(DocumentError) as error:
        prepare_document(make_pdf(2), "application/pdf", settings)
    assert error.value.status_code == 413
