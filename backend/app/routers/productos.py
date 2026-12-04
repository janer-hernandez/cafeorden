"""Endpoints REST de gestión del catálogo de productos (RF-01, RF-02)."""

from fastapi import APIRouter, Depends, Path, Query
from sqlalchemy.orm import Session

from app import services
from app.database import get_db
from app.schemas import ProductoDisponibilidadUpdate, ProductoOut

router = APIRouter(prefix="/api/v1/productos", tags=["Productos"])


@router.get("", response_model=list[ProductoOut], summary="Listar productos del catálogo")
def listar_productos(
    categoria: str | None = Query(default=None, min_length=1, max_length=60),
    disponible: bool | None = Query(default=None),
    db: Session = Depends(get_db),
) -> list[ProductoOut]:
    """Retorna los productos del catálogo aplicando filtros opcionales."""
    productos = services.listar_productos(db, categoria=categoria, disponible=disponible)
    return [ProductoOut.model_validate(prod) for prod in productos]


@router.patch(
    "/{id}/disponibilidad",
    response_model=ProductoOut,
    summary="Actualizar disponibilidad de un producto",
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
