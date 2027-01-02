"""Pruebas de registro, aprobación y administración de cuentas (RF-18 de la ERS)."""

import sqlite3
from pathlib import Path

import pytest
from fastapi.testclient import TestClient
from sqlalchemy import select
from sqlalchemy.orm import Session

from app import usuarios
from app.database import build_engine, init_db
from app.exceptions import DomainError
from app.models import Producto, Rol, Usuario

CLAVE = "clave-solo-para-pruebas"
REGISTRO = "/api/v1/auth/registro"
LOGIN = "/api/v1/auth/login"


@pytest.fixture()
def admin(client_con_seguridad: TestClient, db_session: Session) -> dict[str, str]:
    """Cabecera de un administrador con sesión abierta."""
    usuarios.crear_usuario(db_session, "jefa", CLAVE, Rol.ADMINISTRADOR)
    return _entrar(client_con_seguridad, "jefa")


def _entrar(api: TestClient, nombre: str) -> dict[str, str]:
    token = api.post(LOGIN, json={"usuario": nombre, "clave": CLAVE}).json()["token"]
    return {"Authorization": f"Bearer {token}"}


def _registrar(api: TestClient, nombre: str) -> dict:
    return api.post(REGISTRO, json={"usuario": nombre, "clave": CLAVE}).json()


def test_cuenta_nueva_no_entra_hasta_ser_aprobada(
    client_con_seguridad: TestClient, admin: dict[str, str]
) -> None:
    """El registro público no da acceso: hace falta la aprobación del administrador."""
    api = client_con_seguridad
    cuenta = _registrar(api, " Ana ")
    assert (cuenta["nombre"], cuenta["rol"], cuenta["activo"]) == ("ana", "OPERATIVO", False)
    credenciales = {"usuario": "ana", "clave": CLAVE}

    rechazo = api.post(LOGIN, json=credenciales)
    assert (rechazo.status_code, rechazo.json()["code"]) == (403, "CUENTA_INACTIVA")

    cambio = {"rol": "OPERATIVO", "activo": True}
    api.patch(f"/api/v1/usuarios/{cuenta['id']}", json=cambio, headers=admin)
    assert api.post(LOGIN, json=credenciales).status_code == 200


def test_registro_no_permite_elegir_rol(client_con_seguridad: TestClient) -> None:
    """Enviar rol o estado en el registro se rechaza; nadie se nombra administrador."""
    datos = {"usuario": "ana", "clave": CLAVE, "rol": "ADMINISTRADOR", "activo": True}
    assert client_con_seguridad.post(REGISTRO, json=datos).status_code == 422


def test_registro_rechaza_duplicados(client_con_seguridad: TestClient) -> None:
    """El nombre es único sin distinguir mayúsculas."""
    _registrar(client_con_seguridad, "ana")
    assert _registrar(client_con_seguridad, "ANA")["code"] == "USUARIO_DUPLICADO"


@pytest.mark.parametrize(
    ("nombre", "clave"),
    [
        ("an", CLAVE),
        ("ana maria", CLAVE),
        ("ana' OR '1'='1", CLAVE),
        ("ana", "corta"),
        ("ana", "aaaaaaaaaaaa"),
        ("mariana", "Mariana-2026"),
    ],
)
def test_registro_rechaza_datos_invalidos(
    client_con_seguridad: TestClient, nombre: str, clave: str
) -> None:
    """Nombre con formato inválido o clave débil."""
    resp = client_con_seguridad.post(REGISTRO, json={"usuario": nombre, "clave": clave})
    assert (resp.status_code, resp.json()["code"]) == (400, "DATO_INVALIDO")


def test_registro_limita_cuentas_sin_aprobar(
    client_con_seguridad: TestClient, monkeypatch: pytest.MonkeyPatch
) -> None:
    """Evita que alguien llene la base de datos con solicitudes."""
    monkeypatch.setattr(usuarios, "MAXIMO_INACTIVOS", 1)
    _registrar(client_con_seguridad, "ana")
    assert _registrar(client_con_seguridad, "beto")["code"] == "REGISTRO_LLENO"


@pytest.mark.parametrize("rol", ["ADMINISTRADOR", "OPERATIVO"])
def test_administrador_crea_cuenta_lista_para_entrar(
    client_con_seguridad: TestClient, admin: dict[str, str], rol: str
) -> None:
    """La cuenta queda activa con el rol elegido y entra sin aprobación."""
    datos = {"usuario": " Ana ", "clave": CLAVE, "rol": rol}
    resp = client_con_seguridad.post("/api/v1/usuarios", json=datos, headers=admin)
    assert resp.status_code == 201
    cuenta = resp.json()
    assert (cuenta["nombre"], cuenta["rol"], cuenta["activo"]) == ("ana", rol, True)
    assert "clave" not in resp.text

    sesion = client_con_seguridad.post(LOGIN, json={"usuario": "ana", "clave": CLAVE})
    assert (sesion.status_code, sesion.json()["rol"]) == (200, rol)


@pytest.mark.parametrize(
    ("cambio", "estado", "codigo"),
    [
        ({"usuario": "JEFA"}, 400, "USUARIO_DUPLICADO"),
        ({"clave": "corta"}, 400, "DATO_INVALIDO"),
        ({"rol": "DUEÑO"}, 422, None),
    ],
)
def test_administrador_no_crea_cuentas_invalidas(
    client_con_seguridad: TestClient,
    admin: dict[str, str],
    cambio: dict[str, str],
    estado: int,
    codigo: str | None,
) -> None:
    """Rigen las mismas reglas que en el registro público."""
    datos = {"usuario": "ana", "clave": CLAVE, "rol": "OPERATIVO"} | cambio
    resp = client_con_seguridad.post("/api/v1/usuarios", json=datos, headers=admin)
    assert resp.status_code == estado
    assert codigo is None or resp.json()["code"] == codigo
    assert len(client_con_seguridad.get("/api/v1/usuarios", headers=admin).json()) == 1


def test_desactivar_o_cambiar_rol_corta_la_sesion(
    client_con_seguridad: TestClient, db_session: Session, admin: dict[str, str]
) -> None:
    """El cambio rige de inmediato, sin esperar a que venza el token."""
    api = client_con_seguridad
    otra = usuarios.crear_usuario(db_session, "beto", CLAVE, Rol.ADMINISTRADOR)
    sesion = _entrar(api, "beto")
    assert api.get("/api/v1/usuarios", headers=sesion).status_code == 200

    cambio = {"rol": "ADMINISTRADOR", "activo": False}
    api.patch(f"/api/v1/usuarios/{otra.id}", json=cambio, headers=admin)
    assert api.get("/api/v1/usuarios", headers=sesion).status_code == 401


def test_administrador_no_puede_bloquearse_solo(
    client_con_seguridad: TestClient, admin: dict[str, str], db_session: Session
) -> None:
    """Siempre queda al menos la cuenta que está administrando."""
    propia = db_session.scalar(select(Usuario.id).where(Usuario.nombre == "jefa"))
    ruta = f"/api/v1/usuarios/{propia}"
    cambio = {"rol": "OPERATIVO", "activo": False}
    respuestas = [
        client_con_seguridad.patch(ruta, json=cambio, headers=admin),
        client_con_seguridad.delete(ruta, headers=admin),
    ]
    assert [r.json()["code"] for r in respuestas] == ["CUENTA_PROPIA"] * 2


def test_eliminar_usuario_y_respuesta_sin_hash(
    client_con_seguridad: TestClient, admin: dict[str, str]
) -> None:
    """Una cuenta con sesiones se puede eliminar; la lista nunca expone la clave."""
    api = client_con_seguridad
    cuenta = _registrar(api, "ana")
    lista = api.get("/api/v1/usuarios", headers=admin).json()
    assert [set(u) for u in lista] == [{"id", "nombre", "rol", "activo"}] * 2

    ruta = f"/api/v1/usuarios/{cuenta['id']}"
    assert api.delete(ruta, headers=admin).status_code == 204
    assert api.delete(ruta, headers=admin).status_code == 404


def test_cambiar_clave_valida_la_nueva(db_session: Session) -> None:
    """La consola aplica las mismas reglas que el registro."""
    usuarios.crear_usuario(db_session, "ana", CLAVE, Rol.OPERATIVO)
    with pytest.raises(DomainError, match="caracteres"):
        usuarios.cambiar_clave(db_session, "ana", "corta")


def test_migracion_conserva_datos_anteriores(tmp_path: Path) -> None:
    """Una base sin las columnas `activo` se actualiza sin perder usuarios ni productos."""
    archivo = tmp_path / "anterior.db"
    with sqlite3.connect(archivo) as conexion:
        conexion.execute(
            "CREATE TABLE usuarios (id INTEGER PRIMARY KEY, nombre VARCHAR(50) NOT NULL UNIQUE,"
            " clave_hash VARCHAR(200) NOT NULL, rol VARCHAR(20) NOT NULL)"
        )
        conexion.execute("INSERT INTO usuarios VALUES (1, 'lina', 'x$y', 'ADMINISTRADOR')")
        conexion.execute(
            "CREATE TABLE productos (id INTEGER PRIMARY KEY, nombre VARCHAR(100) NOT NULL UNIQUE,"
            " descripcion VARCHAR(300) NOT NULL, categoria VARCHAR(60) NOT NULL,"
            " precio_unitario FLOAT NOT NULL, disponible BOOLEAN NOT NULL,"
            " imagen_url VARCHAR(500), actualizado_en DATETIME NOT NULL)"
        )
        conexion.execute(
            "INSERT INTO productos VALUES (1, 'Tinto', '', 'Calientes', 2000, 0, NULL,"
            " '2026-12-01 10:00:00')"
        )

    motor = build_engine(f"sqlite:///{archivo}")
    init_db(motor)
    init_db(motor)

    with Session(motor) as db:
        lina = db.scalars(select(Usuario)).one()
        assert (lina.nombre, lina.activo) == ("lina", True)
        tinto = db.scalars(select(Producto)).one()
        assert (tinto.nombre, tinto.activo, tinto.disponible) == ("Tinto", True, False)
    motor.dispose()
