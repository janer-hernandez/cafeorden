"""Esquemas Pydantic v2 alineados con el contrato OpenAPI 3.1."""

from datetime import datetime

from pydantic import BaseModel, ConfigDict, Field, field_validator

from app.models import EstadoPedido, Rol

PRECIO_MAXIMO = 99_999_999


class ErrorDetail(BaseModel):
    """Detalle granular de un error de validación o regla de negocio."""

    field: str
    reason: str


class ErrorResponse(BaseModel):
    """Contrato uniforme de respuestas de error (RNF-02)."""

    code: str
    message: str
    details: list[ErrorDetail] = Field(default_factory=list)


class LoginIn(BaseModel):
    """Credenciales de inicio de sesión (RF-18 de la ERS)."""

    model_config = ConfigDict(extra="forbid")

    usuario: str = Field(..., min_length=1, max_length=50)
    clave: str = Field(..., min_length=1, max_length=128)

    @field_validator("usuario")
    @classmethod
    def limpiar_usuario(cls, value: str) -> str:
        """Quita espacios alrededor del nombre; la clave se conserva intacta."""
        return value.strip()


class RegistroIn(LoginIn):
    """Datos para solicitar una cuenta; las reglas de negocio están en usuarios.py."""


class UsuarioCreate(LoginIn):
    """Cuenta que crea un administrador: queda activa y con el rol indicado."""

    rol: Rol


class UsuarioOut(BaseModel):
    """Cuenta de usuario; nunca incluye la clave ni su hash."""

    model_config = ConfigDict(from_attributes=True)

    id: int
    nombre: str
    rol: Rol
    activo: bool


class UsuarioUpdate(BaseModel):
    """Rol y estado que un administrador asigna a una cuenta."""

    model_config = ConfigDict(extra="forbid")

    rol: Rol
    activo: bool


class SesionOut(BaseModel):
    """Sesión creada: token temporal y rol del usuario."""

    token: str
    usuario: str
    rol: Rol
    expira_en_segundos: int


class ProductoOut(BaseModel):
    """Representación de salida de un producto del catálogo (RF-01)."""

    model_config = ConfigDict(from_attributes=True)

    id: int
    nombre: str
    descripcion: str
    categoria: str
    precio_unitario: float
    disponible: bool
    activo: bool
    imagen_url: str | None = None
    actualizado_en: datetime


class ProductoUpdate(BaseModel):
    """Datos editables de un producto (RF-06 de la ERS); la disponibilidad se cambia aparte."""

    model_config = ConfigDict(extra="forbid", str_strip_whitespace=True)

    nombre: str = Field(..., min_length=1, max_length=100)
    descripcion: str = Field(default="", max_length=300)
    categoria: str = Field(..., min_length=1, max_length=60)
    precio_unitario: float = Field(..., gt=0, le=PRECIO_MAXIMO, allow_inf_nan=False)


class ProductoCreate(ProductoUpdate):
    """Payload para registrar un producto del catálogo (RF-05 de la ERS)."""

    disponible: bool = True


class ProductoDisponibilidadUpdate(BaseModel):
    """Payload para alternar disponibilidad de un producto (RF-02)."""

    model_config = ConfigDict(extra="forbid")

    disponible: bool


class ProductoActivoUpdate(BaseModel):
    """Payload para desactivar o reactivar un producto (RF-07 de la ERS)."""

    model_config = ConfigDict(extra="forbid")

    activo: bool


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
