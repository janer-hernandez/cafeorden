"""Fixtures compartidas para pruebas unitarias y de integración (ISO 29119)."""

from collections.abc import Generator

import pytest
from fastapi import FastAPI
from fastapi.testclient import TestClient
from sqlalchemy import create_engine
from sqlalchemy.orm import Session, sessionmaker
from sqlalchemy.pool import StaticPool

from app.database import Base, get_db
from app.main import create_app
from app.seed import seed_productos
from app.seguridad import solo_administrador, solo_operativo


@pytest.fixture()
def db_session() -> Generator[Session, None, None]:
    """Provee una base de datos SQLite en memoria aislada con el seed inicial cargado."""
    engine = create_engine(
        "sqlite:///:memory:",
        connect_args={"check_same_thread": False},
        poolclass=StaticPool,
        future=True,
    )
    Base.metadata.create_all(bind=engine)
    testing_session_local = sessionmaker(
        bind=engine,
        autoflush=False,
        autocommit=False,
        expire_on_commit=False,
    )
    db = testing_session_local()
    try:
        seed_productos(db)
        yield db
    finally:
        db.close()
        Base.metadata.drop_all(bind=engine)
        engine.dispose()


def _crear_app(db_session: Session) -> FastAPI:
    app = create_app(use_lifespan=False)

    def override_get_db() -> Generator[Session, None, None]:
        yield db_session

    app.dependency_overrides[get_db] = override_get_db
    return app


@pytest.fixture()
def client_con_seguridad(db_session: Session) -> Generator[TestClient, None, None]:
    """Provee un cliente que exige sesión y rol, igual que en producción."""
    with TestClient(_crear_app(db_session)) as test_client:
        yield test_client


@pytest.fixture()
def client(db_session: Session) -> Generator[TestClient, None, None]:
    """Provee un cliente sin control de roles para probar solo las reglas de negocio.

    Los permisos de cada ruta se prueban en test_auth.py con `client_con_seguridad`.
    """
    app = _crear_app(db_session)
    app.dependency_overrides[solo_administrador] = lambda: None
    app.dependency_overrides[solo_operativo] = lambda: None
    with TestClient(app) as test_client:
        yield test_client
