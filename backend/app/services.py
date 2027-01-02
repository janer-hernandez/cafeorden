"""Lógica de negocio del dominio CaféOrden (RF-01 a RF-05)."""

from uuid import uuid4

from sqlalchemy import func, select
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.exceptions import DomainError, NotFoundError
from app.models import EstadoPedido, Pedido, PedidoItem, Producto, utc_now
from app.schemas import ErrorDetail, PedidoCreate, ProductoCreate, ProductoUpdate

# Máquina de estados estrictamente secuencial (RF-04)
TRANSICIONES_VALIDAS: dict[EstadoPedido, EstadoPedido | None] = {
    EstadoPedido.PENDIENTE: EstadoPedido.EN_PREPARACION,
    EstadoPedido.EN_PREPARACION: EstadoPedido.LISTO,
    EstadoPedido.LISTO: EstadoPedido.ENTREGADO,
    EstadoPedido.ENTREGADO: None,
}


def validar_transicion_estado(actual: EstadoPedido, destino: EstadoPedido) -> None:
    """Valida que la transición de estado siga estrictamente RF-04.

    Flujo único permitido:
    PENDIENTE -> EN_PREPARACION -> LISTO -> ENTREGADO.
    """
    if actual == EstadoPedido.ENTREGADO:
        raise DomainError(
            code="PEDIDO_FINALIZADO",
            message="No es posible modificar un pedido que ya se encuentra en estado 'ENTREGADO'.",
            details=[
                ErrorDetail(
                    field="estado",
                    reason="El estado 'ENTREGADO' es terminal e inmutable.",
                )
            ],
        )

    esperado = TRANSICIONES_VALIDAS[actual]
    if destino != esperado:
        raise DomainError(
            code="TRANSICION_ESTADO_INVALIDA",
            message=(
                f"Transición no permitida: de '{actual.value}' solo se puede avanzar "
                f"a '{esperado.value}'."
            ),
            details=[
                ErrorDetail(
                    field="estado",
                    reason=(
                        f"Estado actual '{actual.value}', estado solicitado '{destino.value}'."
                    ),
                )
            ],
        )


def listar_productos(
    db: Session,
    categoria: str | None = None,
    disponible: bool | None = None,
    incluir_inactivos: bool = False,
) -> list[Producto]:
    """Lista productos del catálogo con filtros opcionales (RF-01)."""
    stmt = select(Producto).order_by(Producto.id.asc())
    if not incluir_inactivos:
        stmt = stmt.where(Producto.activo.is_(True))
    if categoria is not None:
        categoria_limpia = categoria.strip()
        if categoria_limpia:
            stmt = stmt.where(func.lower(Producto.categoria) == categoria_limpia.lower())
    if disponible is not None:
        stmt = stmt.where(Producto.disponible.is_(disponible))
    return list(db.scalars(stmt).all())


def _error_producto_duplicado(nombre: str) -> DomainError:
    return DomainError(
        code="PRODUCTO_DUPLICADO",
        message=f"Ya existe un producto llamado '{nombre}'.",
        details=[ErrorDetail(field="nombre", reason="El nombre debe ser único en el catálogo.")],
    )


def _exigir_nombre_libre(db: Session, nombre: str, excepto_id: int | None = None) -> None:
    """Compara en Python porque lower() de SQLite no reconoce tildes ni eñes."""
    for producto_id, existente in db.execute(select(Producto.id, Producto.nombre)):
        if producto_id != excepto_id and existente.casefold() == nombre.casefold():
            raise _error_producto_duplicado(nombre)


def _obtener_producto(db: Session, producto_id: int) -> Producto:
    producto = db.get(Producto, producto_id)
    if producto is None:
        raise NotFoundError(
            code="PRODUCTO_NO_ENCONTRADO",
            message=f"No existe un producto con id {producto_id}.",
            details=[ErrorDetail(field="id", reason=f"Producto id={producto_id} no encontrado.")],
        )
    return producto


def _guardar_producto(db: Session, producto: Producto) -> Producto:
    nombre = producto.nombre
    try:
        db.commit()
    except IntegrityError as exc:
        # Otra solicitud guardó el mismo nombre después de la comprobación previa.
        db.rollback()
        raise _error_producto_duplicado(nombre) from exc
    db.refresh(producto)
    return producto


def crear_producto(db: Session, payload: ProductoCreate) -> Producto:
    """Registra un producto con nombre único en el catálogo (RF-05 de la ERS)."""
    _exigir_nombre_libre(db, payload.nombre)
    producto = Producto(**payload.model_dump())
    db.add(producto)
    return _guardar_producto(db, producto)


def editar_producto(db: Session, producto_id: int, payload: ProductoUpdate) -> Producto:
    """Cambia los datos de un producto (RF-06 de la ERS).

    Los pedidos anteriores no cambian: guardan su propia copia del nombre y del precio.
    """
    producto = _obtener_producto(db, producto_id)
    _exigir_nombre_libre(db, payload.nombre, excepto_id=producto_id)
    for campo, valor in payload.model_dump().items():
        setattr(producto, campo, valor)
    return _guardar_producto(db, producto)


def _error_producto_con_pedidos(nombre: str) -> DomainError:
    return DomainError(
        code="PRODUCTO_CON_PEDIDOS",
        message=(
            f"'{nombre}' aparece en pedidos registrados y no se puede eliminar. "
            "Desactívalo para retirarlo del catálogo sin perder el historial."
        ),
    )


def eliminar_producto(db: Session, producto_id: int) -> None:
    """Borra un producto solo si ningún pedido lo usa, para conservar el historial."""
    producto = _obtener_producto(db, producto_id)
    nombre = producto.nombre
    if db.scalar(select(PedidoItem.id).where(PedidoItem.producto_id == producto_id).limit(1)):
        raise _error_producto_con_pedidos(nombre)
    db.delete(producto)
    try:
        db.commit()
    except IntegrityError as exc:
        # Un pedido con este producto entró después de la comprobación: la clave foránea lo protege.
        db.rollback()
        raise _error_producto_con_pedidos(nombre) from exc


def actualizar_disponibilidad_producto(
    db: Session,
    producto_id: int,
    disponible: bool,
) -> Producto:
    """Actualiza el estado de disponibilidad de un producto (RF-02)."""
    producto = _obtener_producto(db, producto_id)
    producto.disponible = disponible
    producto.actualizado_en = utc_now()
    db.commit()
    db.refresh(producto)
    return producto


def cambiar_activo_producto(db: Session, producto_id: int, activo: bool) -> Producto:
    """Retira un producto del catálogo o lo devuelve, sin borrar su historial (RF-07 de la ERS)."""
    producto = _obtener_producto(db, producto_id)
    producto.activo = activo
    db.commit()
    db.refresh(producto)
    return producto


def crear_pedido(db: Session, payload: PedidoCreate) -> Pedido:
    """Crea un nuevo pedido validando catálogo, disponibilidad y cálculos (RF-03)."""
    if not payload.items:
        raise DomainError(
            code="PEDIDO_SIN_ITEMS",
            message="El pedido debe incluir al menos un ítem.",
            details=[ErrorDetail(field="items", reason="La lista de ítems no puede estar vacía.")],
        )

    product_ids = {item.producto_id for item in payload.items}
    productos_db = db.scalars(select(Producto).where(Producto.id.in_(product_ids))).all()
    productos_por_id = {prod.id: prod for prod in productos_db}

    errores_no_encontrados: list[ErrorDetail] = []
    errores_agotados: list[ErrorDetail] = []
    items_modelo: list[PedidoItem] = []
    total = 0.0

    for idx, item in enumerate(payload.items):
        if item.cantidad <= 0:
            raise DomainError(
                code="CANTIDAD_INVALIDA",
                message="La cantidad de cada ítem debe ser estrictamente mayor a 0.",
                details=[
                    ErrorDetail(
                        field=f"items[{idx}].cantidad",
                        reason=f"Cantidad inválida: {item.cantidad}.",
                    )
                ],
            )

        producto = productos_por_id.get(item.producto_id)
        if producto is None:
            errores_no_encontrados.append(
                ErrorDetail(
                    field=f"items[{idx}].producto_id",
                    reason=f"No existe producto con id {item.producto_id}.",
                )
            )
            continue

        if not (producto.activo and producto.disponible):
            errores_agotados.append(
                ErrorDetail(
                    field=f"items[{idx}].producto_id",
                    reason=(
                        f"El producto '{producto.nombre}' (id={producto.id}) no está disponible."
                    ),
                )
            )
            continue

        subtotal = round(producto.precio_unitario * item.cantidad, 2)
        total = round(total + subtotal, 2)
        items_modelo.append(
            PedidoItem(
                producto_id=producto.id,
                producto_nombre=producto.nombre,
                precio_unitario=producto.precio_unitario,
                cantidad=item.cantidad,
                subtotal=subtotal,
            )
        )

    if errores_no_encontrados:
        raise DomainError(
            code="PRODUCTO_NO_ENCONTRADO",
            message="Uno o más productos solicitados no existen en el catálogo.",
            details=errores_no_encontrados,
        )

    if errores_agotados:
        raise DomainError(
            code="PRODUCTO_NO_DISPONIBLE",
            message="No se puede crear el pedido porque uno o más productos están agotados.",
            details=errores_agotados,
        )

    ahora = utc_now()
    pedido = Pedido(
        codigo=f"TMP-{uuid4().hex[:12]}",
        cliente_nombre=payload.cliente_nombre,
        notas=payload.notas,
        estado=EstadoPedido.PENDIENTE.value,
        total=total,
        creado_en=ahora,
        actualizado_en=ahora,
        items=items_modelo,
    )
    db.add(pedido)
    db.flush()
    pedido.codigo = f"ORD-{pedido.id:04d}"
    db.commit()
    db.refresh(pedido)
    return pedido


def listar_pedidos(
    db: Session,
    estado: EstadoPedido | None = None,
    codigo: str | None = None,
    pedido_id: int | None = None,
) -> list[Pedido]:
    """Consulta pedidos con filtros opcionales de estado, código o id (RF-05)."""
    stmt = select(Pedido).order_by(Pedido.id.desc())
    if estado is not None:
        stmt = stmt.where(Pedido.estado == estado.value)
    if codigo is not None:
        codigo_limpio = codigo.strip()
        if codigo_limpio:
            stmt = stmt.where(func.upper(Pedido.codigo) == codigo_limpio.upper())
    if pedido_id is not None:
        stmt = stmt.where(Pedido.id == pedido_id)
    return list(db.scalars(stmt).all())


def actualizar_estado_pedido(
    db: Session,
    pedido_id: int,
    nuevo_estado: EstadoPedido,
) -> Pedido:
    """Avanza el estado de un pedido validando la máquina de estados RF-04."""
    pedido = db.get(Pedido, pedido_id)
    if pedido is None:
        raise NotFoundError(
            code="PEDIDO_NO_ENCONTRADO",
            message=f"No existe un pedido con id {pedido_id}.",
            details=[ErrorDetail(field="id", reason=f"Pedido id={pedido_id} no encontrado.")],
        )

    estado_actual = EstadoPedido(pedido.estado)
    validar_transicion_estado(estado_actual, nuevo_estado)

    pedido.estado = nuevo_estado.value
    pedido.actualizado_en = utc_now()
    db.commit()
    db.refresh(pedido)
    return pedido
