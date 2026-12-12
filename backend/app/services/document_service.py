import base64
import binascii
import io
from dataclasses import dataclass

import pymupdf as fitz
from PIL import Image, ImageOps, UnidentifiedImageError

from app.config import Settings

ALLOWED_IMAGE_MIMES = {"image/jpeg", "image/png"}
PDF_MIME = "application/pdf"
Image.MAX_IMAGE_PIXELS = 60_000_000


class DocumentError(Exception):
    def __init__(self, status_code: int, message: str):
        self.status_code = status_code
        self.message = message
        super().__init__(message)


@dataclass(frozen=True)
class PreparedDocument:
    mime_type: str
    parts: list[tuple[str, bytes | None]]


def decode_request_file(encoded: str, max_bytes: int) -> bytes:
    if len(encoded) > ((max_bytes + 2) // 3) * 4:
        raise DocumentError(413, "File exceeds the 10 MB upload limit")
    try:
        data = base64.b64decode(encoded, validate=True)
    except (ValueError, binascii.Error):
        raise DocumentError(400, "contentBase64 is invalid") from None
    if not data:
        raise DocumentError(400, "The uploaded file is empty")
    if len(data) > max_bytes:
        raise DocumentError(413, "File exceeds the 10 MB upload limit")
    return data


def prepare_document(data: bytes, claimed_mime: str, settings: Settings) -> PreparedDocument:
    normalized_mime = claimed_mime.split(";", 1)[0].strip().lower()
    if normalized_mime == "image/jpg":
        normalized_mime = "image/jpeg"
    if b"%PDF-" in data[:1024]:
        if normalized_mime not in {PDF_MIME, "application/octet-stream", ""}:
            raise DocumentError(415, "The file content is PDF but its MIME type is not application/pdf")
        return PreparedDocument(PDF_MIME, _prepare_pdf(data, settings))

    try:
        with Image.open(io.BytesIO(data)) as image:
            actual_format = (image.format or "").upper()
            if actual_format not in {"JPEG", "PNG"}:
                raise DocumentError(415, "Only JPEG, PNG, and PDF files are supported")
            actual_mime = "image/jpeg" if actual_format == "JPEG" else "image/png"
            if normalized_mime not in {actual_mime, "application/octet-stream", ""}:
                raise DocumentError(415, "The file content does not match the declared MIME type")
            if image.width * image.height > settings.max_image_pixels:
                raise DocumentError(413, "Image dimensions exceed the processing limit")
            image.load()
        return PreparedDocument(actual_mime, [("image", data)])
    except DocumentError:
        raise
    except (UnidentifiedImageError, OSError, Image.DecompressionBombError, Image.DecompressionBombWarning):
        raise DocumentError(415, "The upload is not a valid JPEG, PNG, or PDF file") from None


def _prepare_pdf(data: bytes, settings: Settings) -> list[tuple[str, bytes | None]]:
    try:
        document = fitz.open(stream=data, filetype="pdf")
    except Exception:
        raise DocumentError(415, "The uploaded PDF is invalid or encrypted") from None

    with document:
        if document.is_encrypted:
            raise DocumentError(415, "Password-protected PDFs are not supported")
        if document.page_count < 1:
            raise DocumentError(422, "The PDF contains no pages")
        if document.page_count > settings.max_pdf_pages:
            raise DocumentError(413, f"PDFs may contain at most {settings.max_pdf_pages} pages")

        parts: list[tuple[str, bytes | None]] = []
        for index, page in enumerate(document):
            rect = page.rect
            if rect.width <= 0 or rect.height <= 0 or max(rect.width, rect.height) > settings.max_pdf_page_points:
                raise DocumentError(413, "A PDF page exceeds the supported dimensions")
            text = page.get_text("text").strip()
            if text:
                parts.append((f"PDF page {index + 1} selectable text:\n{text[:20000]}", None))
            scale = min(2.0, settings.max_rendered_edge / max(rect.width, rect.height))
            pixmap = page.get_pixmap(matrix=fitz.Matrix(scale, scale), alpha=False, colorspace=fitz.csRGB)
            image = Image.frombytes("RGB", (pixmap.width, pixmap.height), pixmap.samples)
            image = ImageOps.contain(image, (settings.max_rendered_edge, settings.max_rendered_edge), Image.Resampling.LANCZOS)
            output = io.BytesIO()
            image.save(output, format="JPEG", quality=88, optimize=True)
            parts.append((f"PDF page {index + 1} rendered image:", output.getvalue()))
        return parts
