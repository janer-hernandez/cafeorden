"""Configuración de motor SQLAlchemy y sesiones de base de datos."""

import os
from collections.abc import Generator

from sqlalchemy import Engine, create_engine
from sqlalchemy.orm import DeclarativeBase, Session, sessionmaker
from sqlalchemy.pool import NullPool

from app.config import settings


class Base(DeclarativeBase):
    """Clase base declarativa para los modelos ORM."""


def build_engine(database_url: str) -> Engine:
    """Construye un motor SQLAlchemy compatible con SQLite, PostgreSQL y Supabase Pooler."""
    effective_url = database_url
    if os.getenv("VERCEL") and effective_url == "sqlite:///./cafeorden.db":
        effective_url = "sqlite:////tmp/cafeorden.db"

    if effective_url.startswith("sqlite"):
        return create_engine(
            effective_url,
            connect_args={"check_same_thread": False},
            future=True,
        )
    return create_engine(
        effective_url,
        poolclass=NullPool,
        pool_pre_ping=True,
        future=True,
    )


engine = build_engine(settings.database_url)
SessionLocal = sessionmaker(bind=engine, autoflush=False, autocommit=False, expire_on_commit=False)


def init_db(target_engine: Engine | None = None) -> None:
    """Crea todas las tablas definidas en los modelos ORM."""
    from app import models  # noqa: F401

    Base.metadata.create_all(bind=target_engine or engine)


def get_db() -> Generator[Session, None, None]:
    """Dependencia FastAPI que provee una sesión transaccional de base de datos."""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
