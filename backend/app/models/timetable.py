from datetime import date
from typing import Optional

from pydantic import BaseModel, ConfigDict, Field, field_validator


class Topic(BaseModel):
    title: str = Field(min_length=1, max_length=200)
    hours: float = Field(gt=0, le=1000)


class LectureSlot(BaseModel):
    dayOfWeek: int = Field(ge=1, le=7)
    startMinute: int = Field(ge=0, lt=1440)
    endMinute: int = Field(gt=0, le=1440)
    title: str = Field(default="Class", max_length=200)

    @field_validator("endMinute")
    @classmethod
    def end_after_start(cls, value: int, info):
        start = info.data.get("startMinute")
        if start is not None and value <= start:
            raise ValueError("endMinute must be after startMinute")
        return value


class Subject(BaseModel):
    name: str = Field(min_length=1, max_length=200)
    examDate: date
    topics: list[Topic] = Field(min_length=1, max_length=100)
    examTime: Optional[str] = Field(default=None, max_length=80)
    classSchedule: Optional[str] = Field(default=None, max_length=2000)
    additionalInfo: Optional[str] = Field(default=None, max_length=4000)
    lectureSlots: list[LectureSlot] = Field(default_factory=list, max_length=200)


class AnalyzeResponse(BaseModel):
    subjects: list[Subject] = Field(max_length=100)


class AnalyzeRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    fileName: str = Field(min_length=1, max_length=255)
    mimeType: str = Field(min_length=1, max_length=100)
    contentBase64: str = Field(min_length=1, max_length=14 * 1024 * 1024)
