"""Cuentas de usuario: registro, aprobación y administración por consola.

La clave se pide oculta y nunca queda en el código. Uso, desde la carpeta backend:
    python -m app.usuarios crear lina --rol ADMINISTRADOR
    python -m app.usuarios clave lina
"""

import argparse
import re
from getpass import getpass

from sqlalchemy import delete, func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.database import SessionLocal, init_db
from app.exceptions import CafeOrdenError, DomainError, NotFoundError
from app.models import Rol, Sesion, Usuario
from app.schemas import ErrorDetail, UsuarioUpdate
from app.seguridad import cifrar_clave

CLAVE_MINIMA = 10
CLAVE_MAXIMA = 128
CARACTERES_DISTINTOS = 5
MAXIMO_INACTIVOS = 50
_NOMBRE_VALIDO = re.compile(r"[a-z0-9][a-z0-9._-]{2,49}")


def _dato_invalido(campo: str, mensaje: str) -> DomainError:
    return DomainError(
        code="DATO_INVALIDO",
        message=mensaje,
        details=[ErrorDetail(field=campo, reason="No cumple las reglas de la cuenta.")],
    )


def _validar_nombre(nombre: str) -> str:
    nombre = nombre.strip().lower()
    if not _NOMBRE_VALIDO.fullmatch(nombre):
        raise _dato_invalido(
            "usuario",
            "El usuario debe tener de 3 a 50 letras sin tilde, números, puntos o guiones.",
        )
    return nombre


def _validar_clave(clave: str, nombre: str) -> None:
    if not CLAVE_MINIMA <= len(clave) <= CLAVE_MAXIMA:
        raise _dato_invalido(
            "clave", f"La clave debe tener entre {CLAVE_MINIMA} y {CLAVE_MAXIMA} caracteres."
        )
    if nombre in clave.lower():
        raise _dato_invalido("clave", "La clave no puede contener el nombre de usuario.")
    if len(set(clave)) < CARACTERES_DISTINTOS:
        raise _dato_invalido(
            "clave", f"La clave debe usar al menos {CARACTERES_DISTINTOS} caracteres distintos."
        )


def _usuario_duplicado(nombre: str) -> DomainError:
    return DomainError(code="USUARIO_DUPLICADO", message=f"El usuario '{nombre}' ya existe.")


def _buscar(db: Session, nombre: str) -> Usuario | None:
    return db.scalar(select(Usuario).where(Usuario.nombre == nombre))


def crear_usuario(
    db: Session, nombre: str, clave: str, rol: Rol, *, activo: bool = True
) -> Usuario:
    """Crea una cuenta con nombre único, guardado en minúsculas, y clave cifrada."""
    nombre = _validar_nombre(nombre)
    _validar_clave(clave, nombre)
    if _buscar(db, nombre) is not None:
        raise _usuario_duplicado(nombre)
    usuario = Usuario(nombre=nombre, clave_hash=cifrar_clave(clave), rol=rol.value, activo=activo)
    db.add(usuario)
    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        raise _usuario_duplicado(nombre) from exc
    return usuario


def registrar_usuario(db: Session, nombre: str, clave: str) -> Usuario:
    """Registro público: nace OPERATIVO e inactiva hasta que un administrador la apruebe."""
    inactivos = db.scalar(select(func.count(Usuario.id)).where(Usuario.activo.is_(False))) or 0
    if inactivos >= MAXIMO_INACTIVOS:
        raise DomainError(
            code="REGISTRO_LLENO",
            message="Hay demasiadas cuentas sin aprobar. Avisa a un administrador.",
        )
    return crear_usuario(db, nombre, clave, Rol.OPERATIVO, activo=False)


def listar_usuarios(db: Session) -> list[Usuario]:
    """Lista las cuentas; primero las que esperan aprobación."""
    return list(db.scalars(select(Usuario).order_by(Usuario.activo, Usuario.nombre)))


def _obtener_ajeno(db: Session, usuario_id: int, administrador: Usuario) -> Usuario:
    """Impide que un administrador se bloquee solo y deje el sistema sin quien lo administre."""
    if usuario_id == administrador.id:
        raise DomainError(
            code="CUENTA_PROPIA", message="No puedes cambiar ni eliminar tu propia cuenta."
        )
    usuario = db.get(Usuario, usuario_id)
    if usuario is None:
        raise NotFoundError(
            code="USUARIO_NO_ENCONTRADO", message=f"No existe un usuario con id {usuario_id}."
        )
    return usuario


def _cerrar_sesiones(db: Session, usuario: Usuario) -> None:
    db.execute(delete(Sesion).where(Sesion.usuario_id == usuario.id))


def actualizar_usuario(
    db: Session, usuario_id: int, cambios: UsuarioUpdate, administrador: Usuario
) -> Usuario:
    """Cambia rol y estado, y cierra las sesiones abiertas para que el cambio rija de inmediato."""
    usuario = _obtener_ajeno(db, usuario_id, administrador)
    usuario.rol = cambios.rol.value
    usuario.activo = cambios.activo
    _cerrar_sesiones(db, usuario)
    db.commit()
    return usuario


def eliminar_usuario(db: Session, usuario_id: int, administrador: Usuario) -> None:
    """Elimina una cuenta y sus sesiones."""
    usuario = _obtener_ajeno(db, usuario_id, administrador)
    _cerrar_sesiones(db, usuario)
    db.delete(usuario)
    db.commit()


def cambiar_clave(db: Session, nombre: str, clave: str) -> None:
    """Cambia la clave y cierra todas las sesiones abiertas del usuario."""
    usuario = _buscar(db, nombre.strip().lower())
    if usuario is None:
        raise NotFoundError(
            code="USUARIO_NO_ENCONTRADO", message=f"No existe el usuario '{nombre}'."
        )
    _validar_clave(clave, usuario.nombre)
    usuario.clave_hash = cifrar_clave(clave)
    _cerrar_sesiones(db, usuario)
    db.commit()


def main() -> None:
    """Interpreta los argumentos de consola."""
    parser = argparse.ArgumentParser(description="Usuarios de CaféOrden")
    acciones = parser.add_subparsers(dest="accion", required=True)
    crear = acciones.add_parser("crear", help="crear un usuario")
    crear.add_argument("nombre")
    crear.add_argument("--rol", required=True, choices=[rol.value for rol in Rol])
    acciones.add_parser("clave", help="cambiar la clave").add_argument("nombre")
    args = parser.parse_args()

    clave = getpass("Clave: ")
    if clave != getpass("Repite la clave: "):
        parser.error("Las claves no coinciden.")
    init_db()
    try:
        with SessionLocal() as db:
            if args.accion == "crear":
                crear_usuario(db, args.nombre, clave, Rol(args.rol))
            else:
                cambiar_clave(db, args.nombre, clave)
    except CafeOrdenError as exc:
        parser.error(exc.message)
    print("Listo.")


if __name__ == "__main__":
    main()
