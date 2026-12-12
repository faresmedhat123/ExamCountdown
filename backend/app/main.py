from fastapi import FastAPI

from app.routes.study_materials import router as study_materials_router

app = FastAPI(title="ExamCountdown AI Vision Backend", version="2.0.0")
app.include_router(study_materials_router)


@app.get("/health")
async def health():
    return {"ok": True, "service": "examcountdown-ai-vision"}
