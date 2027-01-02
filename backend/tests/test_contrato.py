"""El contrato publicado y la API implementada deben describir las mismas rutas."""

from pathlib import Path

import yaml
from fastapi.testclient import TestClient

from app import services
from app.main import create_app

CONTRATO = Path(__file__).resolve().parents[2] / "docs" / "openapi.yaml"
METODOS = {"get", "post", "put", "patch", "delete"}


def _rutas(documento: dict) -> set[tuple[str, str]]:
    return {(r, m) for r, ops in documento["paths"].items() for m in ops if m in METODOS}


def test_openapi_yaml_coincide_con_la_api() -> None:
    """Evita que la documentación se quede atrás cuando se agrega un endpoint."""
    publicado = yaml.safe_load(CONTRATO.read_text(encoding="utf-8"))
    assert _rutas(publicado) == _rutas(create_app(use_lifespan=False).openapi())


def test_error_inesperado_no_expone_detalles(client: TestClient, monkeypatch) -> None:
    """Un fallo interno responde con el formato común y sin información técnica."""

    def fallar(*_args: object, **_kwargs: object) -> None:
        raise RuntimeError("clave secreta de la base de datos")

    monkeypatch.setattr(services, "listar_productos", fallar)
    sin_propagar = TestClient(client.app, raise_server_exceptions=False)
    resp = sin_propagar.get("/api/v1/productos")
    assert (resp.status_code, resp.json()["code"]) == (500, "ERROR_INTERNO")
    assert "secreta" not in resp.text
