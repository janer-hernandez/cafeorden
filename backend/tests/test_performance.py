"""Pruebas ligeras de rendimiento concurrente para CaféOrden (RNF-01: < 300 ms)."""

from collections.abc import Generator
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from statistics import mean
from time import perf_counter

import pytest
from fastapi.testclient import TestClient
from sqlalchemy import create_engine, event
from sqlalchemy.orm import Session, sessionmaker

from app.database import Base, get_db
from app.main import create_app
from app.seed import seed_productos

CONCURRENT_REQUESTS = 20
MAX_AVG_LATENCY_MS = 300.0


@pytest.fixture()
def perf_client(tmp_path: Path) -> Generator[TestClient, None, None]:
    """Cliente aislado con SQLite en modo WAL para soportar concurrencia real."""
    db_file = tmp_path / "perf_test.db"
    engine = create_engine(
        f"sqlite:///{db_file}",
        connect_args={"check_same_thread": False, "timeout": 30},
        future=True,
    )

    @event.listens_for(engine, "connect")
    def set_sqlite_pragma(dbapi_connection, _connection_record) -> None:
        cursor = dbapi_connection.cursor()
        cursor.execute("PRAGMA journal_mode=WAL;")
        cursor.execute("PRAGMA synchronous=NORMAL;")
        cursor.close()

    Base.metadata.create_all(bind=engine)
    session_factory = sessionmaker(
        bind=engine,
        autoflush=False,
        autocommit=False,
        expire_on_commit=False,
    )

    with session_factory() as init_session:
        seed_productos(init_session)

    app = create_app(use_lifespan=False)

    def override_get_db() -> Generator[Session, None, None]:
        db = session_factory()
        try:
            yield db
        finally:
            db.close()

    app.dependency_overrides[get_db] = override_get_db
    with TestClient(app) as client:
        yield client
    app.dependency_overrides.clear()
    engine.dispose()


def _percentile(values: list[float], pct: float) -> float:
    ordered = sorted(values)
    idx = min(len(ordered) - 1, max(0, int(round((pct / 100.0) * (len(ordered) - 1)))))
    return ordered[idx]


def test_rnf01_rendimiento_20_peticiones_simultaneas_get_productos(
    perf_client: TestClient,
) -> None:
    """RNF-01: 20 GET /api/v1/productos simultáneos con latencia promedio < 300 ms."""

    def invoke(_index: int) -> tuple[int, float]:
        start = perf_counter()
        resp = perf_client.get("/api/v1/productos")
        elapsed_ms = (perf_counter() - start) * 1000.0
        return resp.status_code, elapsed_ms

    with ThreadPoolExecutor(max_workers=CONCURRENT_REQUESTS) as pool:
        results = list(pool.map(invoke, range(CONCURRENT_REQUESTS)))

    statuses = [status for status, _ in results]
    latencies = [ms for _, ms in results]
    avg_ms = mean(latencies)
    p95_ms = _percentile(latencies, 95)

    print(
        f"\n[RNF-01 GET /api/v1/productos x{CONCURRENT_REQUESTS}] "
        f"min={min(latencies):.2f}ms avg={avg_ms:.2f}ms "
        f"p95={p95_ms:.2f}ms max={max(latencies):.2f}ms"
    )

    assert all(code == 200 for code in statuses)
    assert avg_ms < MAX_AVG_LATENCY_MS


def test_rnf01_rendimiento_20_peticiones_simultaneas_post_pedidos(
    perf_client: TestClient,
) -> None:
    """RNF-01: 20 POST /api/v1/pedidos simultáneos con latencia promedio < 300 ms."""

    def invoke(index: int) -> tuple[int, str, float]:
        payload = {
            "cliente_nombre": f"Cliente Carga {index + 1}",
            "items": [{"producto_id": 1, "cantidad": 1}],
        }
        start = perf_counter()
        resp = perf_client.post("/api/v1/pedidos", json=payload)
        elapsed_ms = (perf_counter() - start) * 1000.0
        codigo = resp.json().get("codigo", "") if resp.status_code == 201 else ""
        return resp.status_code, codigo, elapsed_ms

    with ThreadPoolExecutor(max_workers=CONCURRENT_REQUESTS) as pool:
        results = list(pool.map(invoke, range(CONCURRENT_REQUESTS)))

    statuses = [status for status, _, _ in results]
    codigos = [codigo for _, codigo, _ in results]
    latencies = [ms for _, _, ms in results]
    avg_ms = mean(latencies)
    p95_ms = _percentile(latencies, 95)

    print(
        f"\n[RNF-01 POST /api/v1/pedidos x{CONCURRENT_REQUESTS}] "
        f"min={min(latencies):.2f}ms avg={avg_ms:.2f}ms "
        f"p95={p95_ms:.2f}ms max={max(latencies):.2f}ms"
    )

    assert all(code == 201 for code in statuses)
    assert len(set(codigos)) == CONCURRENT_REQUESTS
    assert avg_ms < MAX_AVG_LATENCY_MS
