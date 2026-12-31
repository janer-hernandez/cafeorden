"""Endpoints REST para que un administrador gestione las cuentas (RF-18 de la ERS)."""

from fastapi import APIRouter, Depends, Path, status
from sqlalchemy.orm import Session

from app import usuarios
from app.database import get_db
from app.models import Usuario
from app.schemas import UsuarioCreate, UsuarioOut, UsuarioUpdate
from app.seguridad import solo_administrador, usuario_actual

router = APIRouter(
    prefix="/api/v1/usuarios",
    tags=["Usuarios"],
    dependencies=[Depends(solo_administrador)],
)


@router.get("", response_model=list[UsuarioOut], summary="Listar cuentas")
def listar_usuarios(db: Session = Depends(get_db)) -> list[UsuarioOut]:
    """Retorna las cuentas, primero las que esperan aprobación."""
    return [UsuarioOut.model_validate(usuario) for usuario in usuarios.listar_usuarios(db)]


@router.post(
    "",
    response_model=UsuarioOut,
    status_code=status.HTTP_201_CREATED,
    summary="Crear una cuenta activa",
)
def crear_usuario(payload: UsuarioCreate, db: Session = Depends(get_db)) -> UsuarioOut:
    """Crea una cuenta lista para entrar; no necesita aprobación posterior."""
    return UsuarioOut.model_validate(
        usuarios.crear_usuario(db, payload.usuario, payload.clave, payload.rol)
    )


@router.patch("/{id}", response_model=UsuarioOut, summary="Cambiar rol y estado")
def actualizar_usuario(
    payload: UsuarioUpdate,
    id: int = Path(..., ge=1),
    administrador: Usuario = Depends(usuario_actual),
    db: Session = Depends(get_db),
) -> UsuarioOut:
    """Aprueba, desactiva o cambia el rol de otra cuenta y cierra sus sesiones."""
    return UsuarioOut.model_validate(usuarios.actualizar_usuario(db, id, payload, administrador))


@router.delete("/{id}", status_code=status.HTTP_204_NO_CONTENT, summary="Eliminar una cuenta")
def eliminar_usuario(
    id: int = Path(..., ge=1),
    administrador: Usuario = Depends(usuario_actual),
    db: Session = Depends(get_db),
) -> None:
    """Elimina otra cuenta y sus sesiones."""
    usuarios.eliminar_usuario(db, id, administrador)
