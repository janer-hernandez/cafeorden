"""Pruebas de inicio de sesión y permisos por rol (RF-18 de la ERS)."""

from collections.abc import Generator

import pytest
from fastapi.testclient import TestClient
from sqlalchemy import select, update
from sqlalchemy.orm import Session

from app import seguridad
from app.models import Rol, Sesion, Usuario
from app.usuarios import cambiar_clave, crear_usuario

CLAVE = "clave-solo-para-pruebas"
LOGIN = "/api/v1/auth/login"
PRODUCTO = {"nombre": "Té Chai", "categoria": "Bebidas Calientes", "precio_unitario": 8000}
PEDIDO = {"cliente_nombre": "Ana", "items": [{"producto_id": 1, "cantidad": 1}]}
AVANCE = {"estado": "EN_PREPARACION"}
RUTAS = [
    ("POST", "/api/v1/productos", PRODUCTO, "ADMINISTRADOR", 201),
    ("PATCH", "/api/v1/productos/1/disponibilidad", {"disponible": False}, "ADMINISTRADOR", 200),
    ("PATCH", "/api/v1/productos/1/activo", {"activo": False}, "ADMINISTRADOR", 200),
    ("GET", "/api/v1/productos?incluir_inactivos=true", None, "ADMINISTRADOR", 200),
    ("PUT", "/api/v1/productos/1", PRODUCTO, "ADMINISTRADOR", 200),
    ("DELETE", "/api/v1/productos/2", None, "ADMINISTRADOR", 204),
    ("GET", "/api/v1/usuarios", None, "ADMINISTRADOR", 200),
    (
        "POST",
        "/api/v1/usuarios",
        {"usuario": "nueva", "clave": "clave-solo-para-pruebas", "rol": "OPERATIVO"},
        "ADMINISTRADOR",
        201,
    ),
    ("PATCH", "/api/v1/usuarios/2", {"rol": "OPERATIVO", "activo": True}, "ADMINISTRADOR", 200),
    ("DELETE", "/api/v1/usuarios/2", None, "ADMINISTRADOR", 204),
    ("PATCH", "/api/v1/pedidos/1/estado", AVANCE, "OPERATIVO", 200),
]


@pytest.fixture(autouse=True)
def usuarios(db_session: Session, monkeypatch: pytest.MonkeyPatch) -> Generator[None, None, None]:
    """Crea un usuario por rol y reinicia el límite de intentos."""
    monkeypatch.setattr(seguridad, "limite_intentos", seguridad.LimiteIntentos())
    crear_usuario(db_session, "admin", CLAVE, Rol.ADMINISTRADOR)
    crear_usuario(db_session, "barra", CLAVE, Rol.OPERATIVO)
    yield


def _cabecera(api: TestClient, usuario: str) -> dict[str, str]:
    token = api.post(LOGIN, json={"usuario": usuario, "clave": CLAVE}).json()["token"]
    return {"Authorization": f"Bearer {token}"}


def test_login_entrega_token_y_rol(client_con_seguridad: TestClient) -> None:
    """El nombre no distingue mayúsculas y la respuesta incluye el rol."""
    resp = client_con_seguridad.post(LOGIN, json={"usuario": " ADMIN ", "clave": CLAVE})
    assert resp.status_code == 200
    assert resp.json()["rol"] == "ADMINISTRADOR"


def test_error_no_revela_que_campo_fallo(client_con_seguridad: TestClient) -> None:
    """Usuario inexistente y clave errónea producen la misma respuesta."""
    malos = [{"usuario": "admin", "clave": "otra"}, {"usuario": "nadie", "clave": CLAVE}]
    respuestas = [client_con_seguridad.post(LOGIN, json=datos) for datos in malos]
    assert [r.status_code for r in respuestas] == [401, 401]
    assert respuestas[0].json() == respuestas[1].json()


def test_bloquea_tras_cinco_fallos(client_con_seguridad: TestClient) -> None:
    """Al sexto intento se bloquea incluso con la clave correcta, solo para ese usuario."""
    for _ in range(5):
        client_con_seguridad.post(LOGIN, json={"usuario": "admin", "clave": "otra"})
    resp = client_con_seguridad.post(LOGIN, json={"usuario": "admin", "clave": CLAVE})
    assert resp.status_code == 429
    assert _cabecera(client_con_seguridad, "barra")


@pytest.mark.parametrize(("metodo", "ruta", "cuerpo", "rol", "esperado"), RUTAS)
def test_cada_ruta_exige_su_rol(
    client_con_seguridad: TestClient,
    metodo: str,
    ruta: str,
    cuerpo: dict[str, object] | None,
    rol: str,
    esperado: int,
) -> None:
    """Sin token 401, con el otro rol 403 y con el rol correcto se ejecuta."""
    api = client_con_seguridad
    api.post("/api/v1/pedidos", json=PEDIDO)
    permitido, ajeno = ("admin", "barra") if rol == "ADMINISTRADOR" else ("barra", "admin")

    assert api.request(metodo, ruta, json=cuerpo).status_code == 401
    falso = {"Authorization": "Bearer inventado"}
    assert api.request(metodo, ruta, json=cuerpo, headers=falso).status_code == 401
    ajena = _cabecera(api, ajeno)
    assert api.request(metodo, ruta, json=cuerpo, headers=ajena).status_code == 403
    propia = _cabecera(api, permitido)
    assert api.request(metodo, ruta, json=cuerpo, headers=propia).status_code == esperado


def test_catalogo_y_seguimiento_siguen_publicos(client_con_seguridad: TestClient) -> None:
    """Web y móvil consultan el catálogo y el pedido por código sin iniciar sesión."""
    codigo = client_con_seguridad.post("/api/v1/pedidos", json=PEDIDO).json()["codigo"]
    assert client_con_seguridad.get("/api/v1/productos").status_code == 200
    seguimiento = client_con_seguridad.get("/api/v1/pedidos", params={"codigo": codigo})
    assert len(seguimiento.json()) == 1


def test_logout_expiracion_y_cambio_de_clave_invalidan_el_token(
    client_con_seguridad: TestClient, db_session: Session
) -> None:
    """Un token deja de servir al cerrar sesión, al vencer o al cambiar la clave."""
    api = client_con_seguridad

    def codigo(cabecera: dict[str, str]) -> int:
        return api.patch(RUTAS[1][1], json=RUTAS[1][2], headers=cabecera).status_code

    cerrada = _cabecera(api, "admin")
    assert api.post("/api/v1/auth/logout", headers=cerrada).status_code == 204
    assert codigo(cerrada) == 401

    vencida = _cabecera(api, "admin")
    db_session.execute(update(Sesion).values(expira_en=1))
    assert codigo(vencida) == 401

    anterior = _cabecera(api, "admin")
    cambiar_clave(db_session, "admin", "otra-clave-de-prueba")
    assert codigo(anterior) == 401


def test_no_se_guardan_claves_ni_tokens_legibles(
    client_con_seguridad: TestClient, db_session: Session
) -> None:
    """La base de datos solo contiene hashes."""
    token = _cabecera(client_con_seguridad, "admin")["Authorization"].split()[1]
    assert CLAVE not in db_session.scalars(select(Usuario.clave_hash)).first()
    assert db_session.scalars(select(Sesion.token_hash)).first() != token
