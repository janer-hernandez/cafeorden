"""Modelos ORM SQLAlchemy y enumeraciones de dominio de CaféOrden."""

from datetime import UTC, datetime
from enum import StrEnum

from sqlalchemy import BigInteger, Boolean, DateTime, Float, ForeignKey, Integer, String
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.database import Base


def utc_now() -> datetime:
    """Retorna la fecha y hora actual en UTC."""
    return datetime.now(UTC)


class EstadoPedido(StrEnum):
    """Estados válidos del pedido en orden estrictamente secuencial (RF-04)."""

    PENDIENTE = "PENDIENTE"
    EN_PREPARACION = "EN_PREPARACION"
    LISTO = "LISTO"
    ENTREGADO = "ENTREGADO"


class Rol(StrEnum):
    """Roles del personal que usa el escritorio (RF-18 de la ERS)."""

    ADMINISTRADOR = "ADMINISTRADOR"
    OPERATIVO = "OPERATIVO"


class Usuario(Base):
    """Persona autorizada a operar el escritorio (RF-18 de la ERS)."""

    __tablename__ = "usuarios"

    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    nombre: Mapped[str] = mapped_column(String(50), nullable=False, unique=True)
    clave_hash: Mapped[str] = mapped_column(String(200), nullable=False)
    rol: Mapped[str] = mapped_column(String(20), nullable=False)
    activo: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)


class Sesion(Base):
    """Sesión abierta; guarda el hash del token y su vencimiento en segundos Unix."""

    __tablename__ = "sesiones"

    token_hash: Mapped[str] = mapped_column(String(64), primary_key=True)
    usuario_id: Mapped[int] = mapped_column(
        Integer,
        ForeignKey("usuarios.id", ondelete="CASCADE"),
        nullable=False,
        index=True,
    )
    expira_en: Mapped[int] = mapped_column(BigInteger, nullable=False)


class Producto(Base):
    """Entidad de catálogo de productos de cafetería (RF-01, RF-02)."""

    __tablename__ = "productos"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, index=True)
    nombre: Mapped[str] = mapped_column(String(100), nullable=False, unique=True)
    descripcion: Mapped[str] = mapped_column(String(300), nullable=False, default="")
    categoria: Mapped[str] = mapped_column(String(60), nullable=False, index=True)
    precio_unitario: Mapped[float] = mapped_column(Float, nullable=False)
    disponible: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True, index=True)
    activo: Mapped[bool] = mapped_column(Boolean, nullable=False, default=True)
    imagen_url: Mapped[str | None] = mapped_column(String(500), nullable=True)
    actualizado_en: Mapped[datetime] = mapped_column(
        DateTime(timezone=True),
        nullable=False,
        default=utc_now,
        onupdate=utc_now,
    )


class Pedido(Base):
    """Entidad de pedido operativo (RF-03, RF-04, RF-05)."""

    __tablename__ = "pedidos"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, index=True)
    codigo: Mapped[str] = mapped_column(String(32), nullable=False, unique=True, index=True)
    cliente_nombre: Mapped[str] = mapped_column(String(100), nullable=False)
    notas: Mapped[str | None] = mapped_column(String(300), nullable=True)
    estado: Mapped[str] = mapped_column(
        String(20),
        nullable=False,
        default=EstadoPedido.PENDIENTE.value,
        index=True,
    )
    total: Mapped[float] = mapped_column(Float, nullable=False)
    creado_en: Mapped[datetime] = mapped_column(
        DateTime(timezone=True),
        nullable=False,
        default=utc_now,
    )
    actualizado_en: Mapped[datetime] = mapped_column(
        DateTime(timezone=True),
        nullable=False,
        default=utc_now,
        onupdate=utc_now,
    )

    items: Mapped[list["PedidoItem"]] = relationship(
        back_populates="pedido",
        cascade="all, delete-orphan",
        lazy="selectin",
    )


class PedidoItem(Base):
    """Detalle inmutable de cada ítem incluido en un pedido."""

    __tablename__ = "pedido_items"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, index=True)
    pedido_id: Mapped[int] = mapped_column(
        Integer,
        ForeignKey("pedidos.id", ondelete="CASCADE"),
        nullable=False,
        index=True,
    )
    producto_id: Mapped[int] = mapped_column(
        Integer,
        ForeignKey("productos.id"),
        nullable=False,
    )
    producto_nombre: Mapped[str] = mapped_column(String(100), nullable=False)
    precio_unitario: Mapped[float] = mapped_column(Float, nullable=False)
    cantidad: Mapped[int] = mapped_column(Integer, nullable=False)
    subtotal: Mapped[float] = mapped_column(Float, nullable=False)

    pedido: Mapped[Pedido] = relationship(back_populates="items")
