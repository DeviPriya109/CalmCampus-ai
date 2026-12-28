from fastapi import FastAPI

from . import analysis
from .models import Analysis, Days

app = FastAPI(title="CalmCampus analysis")


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


@app.post("/analyse")
def analyse(body: Days) -> Analysis:
    return analysis.analyse(body.days)
