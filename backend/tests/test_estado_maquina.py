"""Pruebas exhaustivas de la máquina de estados secuencial de pedidos (RF-04)."""

import pytest
from fastapi.testclient import TestClient

from app.exceptions import DomainError
from app.models import EstadoPedido
from app.services import validar_transicion_estado

TRANSICIONES_PERMITIDAS = [
    (EstadoPedido.PENDIENTE, EstadoPedido.EN_PREPARACION),
    (EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO),
    (EstadoPedido.LISTO, EstadoPedido.ENTREGADO),
]

TODAS_LAS_COMBINACIONES = [
    (origen, destino) for origen in EstadoPedido for destino in EstadoPedido
]
TRANSICIONES_INVALIDAS = [
    par for par in TODAS_LAS_COMBINACIONES if par not in TRANSICIONES_PERMITIDAS
]


@pytest.mark.parametrize(("origen", "destino"), TRANSICIONES_PERMITIDAS)
def test_rf04_unit_transiciones_validas(origen: EstadoPedido, destino: EstadoPedido) -> None:
    """Prueba unitaria: las 3 transiciones secuenciales válidas no lanzan excepción."""
    validar_transicion_estado(origen, destino)


@pytest.mark.parametrize(("origen", "destino"), TRANSICIONES_INVALIDAS)
def test_rf04_unit_matriz_completa_transiciones_invalidas(
    origen: EstadoPedido,
    destino: EstadoPedido,
) -> None:
    """Prueba unitaria: las 13 transiciones inválidas de la matriz 4x4 lanzan DomainError."""
    with pytest.raises(DomainError) as exc_info:
        validar_transicion_estado(origen, destino)

    if origen == EstadoPedido.ENTREGADO:
        assert exc_info.value.code == "PEDIDO_FINALIZADO"
    else:
        assert exc_info.value.code == "TRANSICION_ESTADO_INVALIDA"


def _crear_pedido_base(client: TestClient) -> int:
    """Helper para crear un pedido inicial en estado PENDIENTE."""
    resp = client.post(
        "/api/v1/pedidos",
        json={"cliente_nombre": "Cliente Estados", "items": [{"producto_id": 1, "cantidad": 1}]},
    )
    assert resp.status_code == 201
    return int(resp.json()["id"])


def test_rf04_flujo_completo_valido_y_bloqueo_en_entregado(client: TestClient) -> None:
    """RF-04: Flujo PENDIENTE -> EN_PREPARACION -> LISTO -> ENTREGADO y bloqueo terminal."""
    pedido_id = _crear_pedido_base(client)

    for siguiente in ("EN_PREPARACION", "LISTO", "ENTREGADO"):
        resp = client.patch(f"/api/v1/pedidos/{pedido_id}/estado", json={"estado": siguiente})
        assert resp.status_code == 200
        assert resp.json()["estado"] == siguiente

    # Cualquier intento de modificar un pedido ENTREGADO debe retornar HTTP 400
    for intento in ("PENDIENTE", "EN_PREPARACION", "LISTO", "ENTREGADO"):
        resp = client.patch(f"/api/v1/pedidos/{pedido_id}/estado", json={"estado": intento})
        assert resp.status_code == 400
        assert resp.json()["code"] == "PEDIDO_FINALIZADO"


def test_rf04_rechazar_saltos_y_retrocesos_via_api(client: TestClient) -> None:
    """RF-04: Saltar estados o retroceder vía API retorna HTTP 400 descriptivo."""
    pedido_id = _crear_pedido_base(client)

    # Salto directo PENDIENTE -> LISTO
    resp_salto = client.patch(f"/api/v1/pedidos/{pedido_id}/estado", json={"estado": "LISTO"})
    assert resp_salto.status_code == 400
    assert resp_salto.json()["code"] == "TRANSICION_ESTADO_INVALIDA"

    # Salto directo PENDIENTE -> ENTREGADO
    resp_salto2 = client.patch(
        f"/api/v1/pedidos/{pedido_id}/estado",
        json={"estado": "ENTREGADO"},
    )
    assert resp_salto2.status_code == 400
    assert resp_salto2.json()["code"] == "TRANSICION_ESTADO_INVALIDA"

    # Avanzar válidamente a EN_PREPARACION e intentar retroceder a PENDIENTE
    assert (
        client.patch(
            f"/api/v1/pedidos/{pedido_id}/estado",
            json={"estado": "EN_PREPARACION"},
        ).status_code
        == 200
    )
    resp_retroceso = client.patch(
        f"/api/v1/pedidos/{pedido_id}/estado",
        json={"estado": "PENDIENTE"},
    )
    assert resp_retroceso.status_code == 400
    assert resp_retroceso.json()["code"] == "TRANSICION_ESTADO_INVALIDA"


def test_rf04_pedido_inexistente_retorna_404(client: TestClient) -> None:
    """RF-04: Intentar cambiar estado de un pedido inexistente retorna HTTP 404."""
    resp = client.patch("/api/v1/pedidos/9999/estado", json={"estado": "EN_PREPARACION"})
    assert resp.status_code == 404
    assert resp.json()["code"] == "PEDIDO_NO_ENCONTRADO"
