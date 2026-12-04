"""Esquemas Pydantic v2 alineados con el contrato OpenAPI 3.1."""

from datetime import datetime

from pydantic import BaseModel, ConfigDict, Field, field_validator

from app.models import EstadoPedido


class ErrorDetail(BaseModel):
    """Detalle granular de un error de validación o regla de negocio."""

    field: str
    reason: str


class ErrorResponse(BaseModel):
    """Contrato uniforme de respuestas de error (RNF-02)."""

    code: str
    message: str
    details: list[ErrorDetail] = Field(default_factory=list)


class ProductoOut(BaseModel):
    """Representación de salida de un producto del catálogo (RF-01)."""

    model_config = ConfigDict(from_attributes=True)

    id: int
    nombre: str
    descripcion: str
    categoria: str
    precio_unitario: float
    disponible: bool
    imagen_url: str | None = None
    actualizado_en: datetime


class ProductoDisponibilidadUpdate(BaseModel):
    """Payload para alternar disponibilidad de un producto (RF-02)."""

    model_config = ConfigDict(extra="forbid")

    disponible: bool


class PedidoItemCreate(BaseModel):
    """Ítem solicitado al crear un pedido (RF-03)."""

    model_config = ConfigDict(extra="forbid")

    producto_id: int = Field(..., ge=1, description="Identificador del producto del catálogo.")
    cantidad: int = Field(..., ge=1, description="Cantidad solicitada (estrictamente mayor a 0).")


class PedidoCreate(BaseModel):
    """Payload de entrada para crear un nuevo pedido (RF-03)."""

    model_config = ConfigDict(extra="forbid")

    cliente_nombre: str = Field(..., min_length=1, max_length=100)
    notas: str | None = Field(default=None, max_length=300)
    items: list[PedidoItemCreate] = Field(..., min_length=1)

    @field_validator("cliente_nombre")
    @classmethod
    def validar_cliente_no_vacio(cls, value: str) -> str:
        """Rechaza nombres compuestos únicamente por espacios en blanco."""
        cleaned = value.strip()
        if not cleaned:
            raise ValueError("El nombre del cliente no puede estar vacío.")
        return cleaned


class PedidoItemOut(BaseModel):
    """Representación de salida de un ítem del pedido."""

    model_config = ConfigDict(from_attributes=True)

    producto_id: int
    producto_nombre: str
    precio_unitario: float
    cantidad: int
    subtotal: float


class PedidoOut(BaseModel):
    """Representación de salida de un pedido completo (RF-03, RF-04, RF-05)."""

    model_config = ConfigDict(from_attributes=True)

    id: int
    codigo: str
    cliente_nombre: str
    notas: str | None = None
    estado: EstadoPedido
    items: list[PedidoItemOut]
    total: float
    creado_en: datetime
    actualizado_en: datetime


class PedidoEstadoUpdate(BaseModel):
    """Payload para solicitar transición de estado de un pedido (RF-04)."""

    model_config = ConfigDict(extra="forbid")

    estado: EstadoPedido
