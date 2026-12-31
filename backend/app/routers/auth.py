"""Endpoints REST de registro, inicio y cierre de sesión (RF-18 de la ERS)."""

from fastapi import APIRouter, Depends, status
from sqlalchemy.orm import Session

from app import seguridad, usuarios
from app.config import settings
from app.database import get_db
from app.schemas import LoginIn, RegistroIn, SesionOut, UsuarioOut

router = APIRouter(prefix="/api/v1/auth", tags=["Autenticación"])


@router.post(
    "/registro",
    response_model=UsuarioOut,
    status_code=status.HTTP_201_CREATED,
    summary="Solicitar una cuenta",
)
def registrar(payload: RegistroIn, db: Session = Depends(get_db)) -> UsuarioOut:
    """Crea una cuenta operativa inactiva, a la espera de un administrador."""
    return UsuarioOut.model_validate(
        usuarios.registrar_usuario(db, payload.usuario, payload.clave)
    )


@router.post("/login", response_model=SesionOut, summary="Iniciar sesión")
def login(payload: LoginIn, db: Session = Depends(get_db)) -> SesionOut:
    """Entrega un token temporal si el usuario y la clave son correctos."""
    token, usuario = seguridad.iniciar_sesion(db, payload.usuario, payload.clave)
    return SesionOut(
        token=token,
        usuario=usuario.nombre,
        rol=usuario.rol,
        expira_en_segundos=settings.sesion_horas * 3600,
    )


@router.post("/logout", status_code=status.HTTP_204_NO_CONTENT, summary="Cerrar sesión")
def logout(
    token: str = Depends(seguridad.token_actual),
    db: Session = Depends(get_db),
) -> None:
    """Invalida el token recibido."""
    seguridad.cerrar_sesion(db, token)
