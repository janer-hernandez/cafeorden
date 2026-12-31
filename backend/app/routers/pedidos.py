"""Endpoints REST de creación, consulta y máquina de estados de pedidos (RF-03 a RF-05)."""

from fastapi import APIRouter, Depends, Path, Query, status
from sqlalchemy.orm import Session

from app import services
from app.database import get_db
from app.models import EstadoPedido
from app.schemas import PedidoCreate, PedidoEstadoUpdate, PedidoOut
from app.seguridad import solo_operativo

router = APIRouter(prefix="/api/v1/pedidos", tags=["Pedidos"])


@router.post(
    "",
    response_model=PedidoOut,
    status_code=status.HTTP_201_CREATED,
    summary="Crear un nuevo pedido",
)
def crear_pedido(
    payload: PedidoCreate,
    db: Session = Depends(get_db),
) -> PedidoOut:
    """Registra un nuevo pedido validando disponibilidad y calculando totales."""
    pedido = services.crear_pedido(db, payload)
    return PedidoOut.model_validate(pedido)


@router.get("", response_model=list[PedidoOut], summary="Consultar pedidos")
def listar_pedidos(
    estado: EstadoPedido | None = Query(default=None),
    codigo: str | None = Query(default=None, min_length=1, max_length=32),
    id: int | None = Query(default=None, ge=1),
    db: Session = Depends(get_db),
) -> list[PedidoOut]:
    """Consulta pedidos de forma síncrona filtrando por estado, código o id."""
    pedidos = services.listar_pedidos(db, estado=estado, codigo=codigo, pedido_id=id)
    return [PedidoOut.model_validate(ped) for ped in pedidos]


@router.patch(
    "/{id}/estado",
    response_model=PedidoOut,
    summary="Avanzar estado del pedido",
    dependencies=[Depends(solo_operativo)],
)
def actualizar_estado_pedido(
    payload: PedidoEstadoUpdate,
    id: int = Path(..., ge=1),
    db: Session = Depends(get_db),
) -> PedidoOut:
    """Valida y aplica la transición estrictamente secuencial de estado (RF-04)."""
    pedido = services.actualizar_estado_pedido(db, pedido_id=id, nuevo_estado=payload.estado)
    return PedidoOut.model_validate(pedido)
