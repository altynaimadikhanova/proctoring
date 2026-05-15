from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
import random

app = FastAPI(title="ProctorGuard AI Mock Service")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


class AnalyzeRequest(BaseModel):
    frameBase64: str | None = None


@app.get("/health")
def health():
    return {"status": "ok"}


@app.post("/analyze-frame")
def analyze_frame(_: AnalyzeRequest):
    # Mock detection for MVP. Replace this block with real YOLOv8 inference.
    candidates = [
        {"type": "PHONE_DETECTED", "confidence": 0.91, "description": "Phone detected near student"},
        {"type": "BOOK_DETECTED", "confidence": 0.87, "description": "Book-like object detected"},
        {"type": "MULTIPLE_PERSONS", "confidence": 0.83, "description": "More than one person detected"},
        {"type": "LOOKING_AWAY", "confidence": 0.79, "description": "Student appears to be looking away"},
    ]

    if random.random() < 0.7:
        return {"violations": []}

    sample = random.choice(candidates)
    return {"violations": [sample]}
