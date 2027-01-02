"""Configuración de motor SQLAlchemy y sesiones de base de datos."""

import os
import sqlite3
from collections.abc import Generator

from sqlalchemy import Engine, create_engine, event, inspect, text
from sqlalchemy.orm import DeclarativeBase, Session, sessionmaker
from sqlalchemy.pool import NullPool

from app.config import settings


class Base(DeclarativeBase):
    """Clase base declarativa para los modelos ORM."""


@event.listens_for(Engine, "connect")
def _exigir_claves_foraneas(conexion: object, _registro: object) -> None:
    """SQLite ignora las claves foráneas si no se activan en cada conexión."""
    if isinstance(conexion, sqlite3.Connection):
        conexion.execute("PRAGMA foreign_keys = ON")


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
    """Crea las tablas que falten y actualiza las de versiones anteriores sin borrar datos."""
    from app import models  # noqa: F401

    destino = target_engine or engine
    Base.metadata.create_all(bind=destino)
    _agregar_columna_activo(destino)


def _agregar_columna_activo(destino: Engine) -> None:
    """Migra bases anteriores: los usuarios y productos que ya existían siguen activos."""
    for tabla in ("usuarios", "productos"):
        columnas = {columna["name"] for columna in inspect(destino).get_columns(tabla)}
        if "activo" not in columnas:
            with destino.begin() as conexion:
                conexion.execute(
                    text(f"ALTER TABLE {tabla} ADD COLUMN activo BOOLEAN NOT NULL DEFAULT TRUE")
                )


def get_db() -> Generator[Session, None, None]:
    """Dependencia FastAPI que provee una sesión transaccional de base de datos."""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
