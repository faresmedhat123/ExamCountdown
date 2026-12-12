import os
from dataclasses import dataclass


@dataclass(frozen=True)
class Settings:
    gemini_api_key: str
    gemini_model: str
    max_file_bytes: int = 10 * 1024 * 1024
    max_pdf_pages: int = 10
    max_pdf_page_points: float = 20_000.0
    max_image_pixels: int = 60_000_000
    max_rendered_edge: int = 2200
    request_timeout_seconds: float = 110.0


def get_settings() -> Settings:
    return Settings(
        gemini_api_key=os.getenv("GEMINI_API_KEY", "").strip(),
        gemini_model=os.getenv("GEMINI_MODEL", "gemini-3.8-flash").strip() or "gemini-3.8-flash",
    )
