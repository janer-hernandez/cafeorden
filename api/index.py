"""Entrypoint ASGI de FastAPI + archivos estáticos /web para Vercel."""

import sys
from pathlib import Path

from fastapi.staticfiles import StaticFiles

ROOT_DIR = Path(__file__).resolve().parent.parent
BACKEND_DIR = str(ROOT_DIR / "backend")
WEB_DIR = ROOT_DIR / "web"

if BACKEND_DIR not in sys.path:
    sys.path.insert(0, BACKEND_DIR)

from app.main import app

if WEB_DIR.is_dir():
    app.mount("/", StaticFiles(directory=str(WEB_DIR), html=True), name="web")
