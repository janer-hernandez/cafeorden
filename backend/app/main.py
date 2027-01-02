"""Punto de entrada principal de la aplicación FastAPI de CaféOrden."""

from collections.abc import AsyncIterator
from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.config import settings
from app.database import SessionLocal, init_db
from app.exceptions import register_exception_handlers
from app.routers import auth, pedidos, productos, usuarios
from app.seed import seed_productos


@asynccontextmanager
async def lifespan(_app: FastAPI) -> AsyncIterator[None]:
    """Inicializa el esquema de base de datos y el seed inicial de catálogo."""
    init_db()
    if settings.seed_on_startup:
        with SessionLocal() as db:
            seed_productos(db)
    yield


def create_app(use_lifespan: bool = True) -> FastAPI:
    """Fábrica de la instancia FastAPI configurada con CORS, rutas y manejo de errores."""
    application = FastAPI(
        title=settings.app_name,
        version=settings.app_version,
        description="API RESTful MVP del sistema multiplataforma CaféOrden.",
        lifespan=lifespan if use_lifespan else None,
    )

    application.add_middleware(
        CORSMiddleware,
        allow_origins=settings.cors_origins,
        allow_credentials=True,
        allow_methods=["*"],
        allow_headers=["*"],
    )

    register_exception_handlers(application)
    application.include_router(auth.router)
    application.include_router(usuarios.router)
    application.include_router(productos.router)
    application.include_router(pedidos.router)
    return application


app = create_app()
