"""Endpoints REST de gestión del catálogo de productos (RF-01, RF-02; RF-05 a RF-07 ERS)."""

from fastapi import APIRouter, Depends, Path, Query, status
from sqlalchemy.orm import Session

from app import services
from app.database import get_db
from app.schemas import (
    ProductoActivoUpdate,
    ProductoCreate,
    ProductoDisponibilidadUpdate,
    ProductoOut,
    ProductoUpdate,
)
from app.seguridad import permiso_ver_inactivos, solo_administrador

router = APIRouter(prefix="/api/v1/productos", tags=["Productos"])


@router.get("", response_model=list[ProductoOut], summary="Listar productos del catálogo")
def listar_productos(
    categoria: str | None = Query(default=None, min_length=1, max_length=60),
    disponible: bool | None = Query(default=None),
    incluir_inactivos: bool = Depends(permiso_ver_inactivos),
    db: Session = Depends(get_db),
) -> list[ProductoOut]:
    """Retorna los productos del catálogo aplicando filtros opcionales."""
    productos = services.listar_productos(
        db, categoria=categoria, disponible=disponible, incluir_inactivos=incluir_inactivos
    )
    return [ProductoOut.model_validate(prod) for prod in productos]


@router.post(
    "",
    response_model=ProductoOut,
    status_code=status.HTTP_201_CREATED,
    summary="Registrar un producto",
    dependencies=[Depends(solo_administrador)],
)
def crear_producto(
    payload: ProductoCreate,
    db: Session = Depends(get_db),
) -> ProductoOut:
    """Registra un producto; el nombre debe ser único y el precio mayor que cero."""
    return ProductoOut.model_validate(services.crear_producto(db, payload))


@router.put(
    "/{id}",
    response_model=ProductoOut,
    summary="Editar un producto",
    dependencies=[Depends(solo_administrador)],
)
def editar_producto(
    payload: ProductoUpdate,
    id: int = Path(..., ge=1),
    db: Session = Depends(get_db),
) -> ProductoOut:
    """Reemplaza nombre, descripción, categoría y precio."""
    return ProductoOut.model_validate(services.editar_producto(db, id, payload))


@router.delete(
    "/{id}",
    status_code=status.HTTP_204_NO_CONTENT,
    summary="Eliminar un producto sin pedidos",
    dependencies=[Depends(solo_administrador)],
)
def eliminar_producto(id: int = Path(..., ge=1), db: Session = Depends(get_db)) -> None:
    """Elimina el producto; si algún pedido lo usa, responde 400 y no borra nada."""
    services.eliminar_producto(db, id)


@router.patch(
    "/{id}/disponibilidad",
    response_model=ProductoOut,
    summary="Actualizar disponibilidad de un producto",
    dependencies=[Depends(solo_administrador)],
)
def actualizar_disponibilidad(
    payload: ProductoDisponibilidadUpdate,
    id: int = Path(..., ge=1),
    db: Session = Depends(get_db),
) -> ProductoOut:
    """Alterna el estado booleano de disponibilidad de un producto."""
    producto = services.actualizar_disponibilidad_producto(
        db,
        producto_id=id,
        disponible=payload.disponible,
    )
    return ProductoOut.model_validate(producto)


@router.patch(
    "/{id}/activo",
    response_model=ProductoOut,
    summary="Desactivar o reactivar un producto",
    dependencies=[Depends(solo_administrador)],
)
def cambiar_activo(
    payload: ProductoActivoUpdate,
    id: int = Path(..., ge=1),
    db: Session = Depends(get_db),
) -> ProductoOut:
    """Un producto desactivado desaparece del catálogo y no se puede pedir."""
    return ProductoOut.model_validate(services.cambiar_activo_producto(db, id, payload.activo))
