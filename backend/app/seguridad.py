"""Claves, sesiones y permisos por rol (RF-18 de la ERS)."""

import hashlib
import hmac
import secrets
import time
from collections.abc import Callable
from threading import Lock

from fastapi import Depends, Query, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy import delete, select
from sqlalchemy.orm import Session

from app.config import settings
from app.database import get_db
from app.exceptions import CafeOrdenError
from app.models import Rol, Sesion, Usuario

_SCRYPT = {"n": 2**14, "r": 8, "p": 5, "maxmem": 64 * 1024 * 1024}
_bearer = HTTPBearer(auto_error=False, description="Token obtenido en /api/v1/auth/login")


def cifrar_clave(clave: str) -> str:
    """Genera un hash scrypt con sal aleatoria, en formato `sal$hash`."""
    sal = secrets.token_bytes(16)
    return f"{sal.hex()}${hashlib.scrypt(clave.encode(), salt=sal, **_SCRYPT).hex()}"


def verificar_clave(clave: str, almacenada: str) -> bool:
    """Compara la clave con su hash en tiempo constante."""
    sal, esperado = almacenada.split("$")
    calculado = hashlib.scrypt(clave.encode(), salt=bytes.fromhex(sal), **_SCRYPT)
    return hmac.compare_digest(calculado, bytes.fromhex(esperado))


# Se verifica cuando el usuario no existe, para que el tiempo de respuesta no lo revele.
_HASH_SENUELO = cifrar_clave(secrets.token_hex(16))


class LimiteIntentos:
    """Bloquea temporalmente un usuario tras varios fallos seguidos (memoria del proceso)."""

    def __init__(self, maximo: int = 5, bloqueo_segundos: int = 300) -> None:
        self._maximo = maximo
        self._bloqueo = bloqueo_segundos
        self._fallos: dict[str, tuple[int, float]] = {}
        self._lock = Lock()

    def bloqueado(self, usuario: str) -> bool:
        """Indica si el usuario agotó sus intentos y el bloqueo sigue vigente."""
        with self._lock:
            cantidad, vence = self._fallos.get(usuario, (0, 0.0))
            return cantidad >= self._maximo and time.monotonic() < vence

    def registrar_fallo(self, usuario: str) -> None:
        """Suma un fallo y descarta los que ya vencieron."""
        with self._lock:
            ahora = time.monotonic()
            self._fallos = {u: f for u, f in self._fallos.items() if f[1] > ahora}
            cantidad = self._fallos.get(usuario, (0, 0.0))[0] + 1
            self._fallos[usuario] = (cantidad, ahora + self._bloqueo)

    def limpiar(self, usuario: str) -> None:
        """Olvida los fallos del usuario tras un ingreso correcto."""
        with self._lock:
            self._fallos.pop(usuario, None)


limite_intentos = LimiteIntentos()


def _hash_token(token: str) -> str:
    return hashlib.sha256(token.encode()).hexdigest()


def iniciar_sesion(db: Session, nombre: str, clave: str) -> tuple[str, Usuario]:
    """Valida las credenciales y crea una sesión. Solo se guarda el hash del token."""
    nombre = nombre.lower()
    if limite_intentos.bloqueado(nombre):
        raise CafeOrdenError(
            code="DEMASIADOS_INTENTOS",
            message="Demasiados intentos fallidos. Espera 5 minutos e inténtalo de nuevo.",
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
        )

    usuario = db.scalar(select(Usuario).where(Usuario.nombre == nombre))
    clave_valida = verificar_clave(clave, usuario.clave_hash if usuario else _HASH_SENUELO)
    if usuario is None or not clave_valida:
        limite_intentos.registrar_fallo(nombre)
        raise CafeOrdenError(
            code="CREDENCIALES_INVALIDAS",
            message="Usuario o clave incorrectos.",
            status_code=status.HTTP_401_UNAUTHORIZED,
        )

    limite_intentos.limpiar(nombre)
    if not usuario.activo:
        raise CafeOrdenError(
            code="CUENTA_INACTIVA",
            message="Tu cuenta espera la aprobación de un administrador.",
            status_code=status.HTTP_403_FORBIDDEN,
        )
    ahora = int(time.time())
    db.execute(delete(Sesion).where(Sesion.expira_en <= ahora))
    token = secrets.token_urlsafe(32)
    db.add(
        Sesion(
            token_hash=_hash_token(token),
            usuario_id=usuario.id,
            expira_en=ahora + settings.sesion_horas * 3600,
        )
    )
    db.commit()
    return token, usuario


def cerrar_sesion(db: Session, token: str) -> None:
    """Invalida el token en el servidor."""
    db.execute(delete(Sesion).where(Sesion.token_hash == _hash_token(token)))
    db.commit()


def token_actual(
    credenciales: HTTPAuthorizationCredentials | None = Depends(_bearer),
) -> str:
    """Extrae el token de la cabecera Authorization."""
    if credenciales is None:
        raise _no_autenticado()
    return credenciales.credentials


def usuario_actual(
    token: str = Depends(token_actual),
    db: Session = Depends(get_db),
) -> Usuario:
    """Resuelve el usuario dueño de un token vigente."""
    usuario = db.scalar(
        select(Usuario)
        .join(Sesion, Sesion.usuario_id == Usuario.id)
        .where(
            Sesion.token_hash == _hash_token(token),
            Sesion.expira_en > int(time.time()),
            Usuario.activo.is_(True),
        )
    )
    if usuario is None:
        raise _no_autenticado()
    return usuario


def _no_autenticado() -> CafeOrdenError:
    return CafeOrdenError(
        code="NO_AUTENTICADO",
        message="Inicia sesión para continuar.",
        status_code=status.HTTP_401_UNAUTHORIZED,
    )


def _requiere_rol(rol: Rol) -> Callable[[Usuario], None]:
    def verificar(usuario: Usuario = Depends(usuario_actual)) -> None:
        if usuario.rol != rol.value:
            raise CafeOrdenError(
                code="SIN_PERMISO",
                message="Tu rol no permite realizar esta acción.",
                status_code=status.HTTP_403_FORBIDDEN,
            )

    return verificar


solo_administrador = _requiere_rol(Rol.ADMINISTRADOR)
solo_operativo = _requiere_rol(Rol.OPERATIVO)


def permiso_ver_inactivos(
    incluir_inactivos: bool = Query(
        default=False, description="Incluye productos desactivados; exige rol administrador."
    ),
    credenciales: HTTPAuthorizationCredentials | None = Depends(_bearer),
    db: Session = Depends(get_db),
) -> bool:
    """El catálogo es público, pero los productos desactivados solo los ve un administrador."""
    if incluir_inactivos:
        solo_administrador(usuario_actual(token_actual(credenciales), db))
    return incluir_inactivos
