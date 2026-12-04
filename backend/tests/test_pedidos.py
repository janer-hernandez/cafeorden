"""Pruebas de creación, validación y consulta de pedidos (RF-03 y RF-05)."""

from fastapi.testclient import TestClient


def test_rf03_crear_pedido_valido_calcula_subtotales_total_y_codigo_unico(
    client: TestClient,
) -> None:
    """RF-03: Crea un pedido válido, verifica cálculos exactos y códigos únicos secuenciales."""
    payload_1 = {
        "cliente_nombre": "Laura Gómez",
        "notas": "Sin azúcar",
        "items": [
            {"producto_id": 1, "cantidad": 2},  # Café Americano: 5500 * 2 = 11000
            {"producto_id": 7, "cantidad": 3},  # Croissant: 6000 * 3 = 18000
        ],
    }
    resp_1 = client.post("/api/v1/pedidos", json=payload_1)
    assert resp_1.status_code == 201
    pedido_1 = resp_1.json()
    assert pedido_1["codigo"] == "ORD-0001"
    assert pedido_1["estado"] == "PENDIENTE"
    assert pedido_1["cliente_nombre"] == "Laura Gómez"
    assert len(pedido_1["items"]) == 2
    assert pedido_1["items"][0]["subtotal"] == 11000.0
    assert pedido_1["items"][1]["subtotal"] == 18000.0
    assert pedido_1["total"] == 29000.0

    # Segundo pedido debe recibir un código único consecutivo
    payload_2 = {
        "cliente_nombre": "Carlos Ruiz",
        "items": [{"producto_id": 2, "cantidad": 1}],
    }
    resp_2 = client.post("/api/v1/pedidos", json=payload_2)
    assert resp_2.status_code == 201
    assert resp_2.json()["codigo"] == "ORD-0002"
    assert resp_2.json()["codigo"] != pedido_1["codigo"]


def test_rf03_rechazar_pedido_sin_items_valor_limite(client: TestClient) -> None:
    """RF-03 (Valor límite): Lista de ítems vacía debe retornar HTTP 422."""
    response = client.post(
        "/api/v1/pedidos",
        json={"cliente_nombre": "Ana Pérez", "items": []},
    )
    assert response.status_code == 422
    body = response.json()
    assert body["code"] == "VALIDACION_ENTRADA"


def test_rf03_rechazar_cantidad_cero_o_negativa_valores_limite(client: TestClient) -> None:
    """RF-03 (Valores límite): cantidad = 0 y cantidad = -2 retornan HTTP 422."""
    for cantidad_invalida in (0, -2):
        response = client.post(
            "/api/v1/pedidos",
            json={
                "cliente_nombre": "Ana Pérez",
                "items": [{"producto_id": 1, "cantidad": cantidad_invalida}],
            },
        )
        assert response.status_code == 422
        assert response.json()["code"] == "VALIDACION_ENTRADA"


def test_rf03_rechazar_cliente_nombre_en_blanco(client: TestClient) -> None:
    """RF-03: Nombre de cliente con solo espacios retorna HTTP 422."""
    response = client.post(
        "/api/v1/pedidos",
        json={
            "cliente_nombre": "   ",
            "items": [{"producto_id": 1, "cantidad": 1}],
        },
    )
    assert response.status_code == 422
    assert response.json()["code"] == "VALIDACION_ENTRADA"


def test_rf03_rechazar_producto_inexistente_retorna_400(client: TestClient) -> None:
    """RF-03 (Partición inválida): Producto inexistente retorna HTTP 400 descriptivo."""
    response = client.post(
        "/api/v1/pedidos",
        json={
            "cliente_nombre": "Pedro Mora",
            "items": [{"producto_id": 9999, "cantidad": 1}],
        },
    )
    assert response.status_code == 400
    body = response.json()
    assert body["code"] == "PRODUCTO_NO_ENCONTRADO"
    assert len(body["details"]) == 1


def test_rf03_rechazar_producto_agotado_retorna_400(client: TestClient) -> None:
    """RF-03 (Partición inválida): Producto con disponible=False retorna HTTP 400."""
    patch_resp = client.patch("/api/v1/productos/3/disponibilidad", json={"disponible": False})
    assert patch_resp.status_code == 200

    response = client.post(
        "/api/v1/pedidos",
        json={
            "cliente_nombre": "Sofía León",
            "items": [{"producto_id": 3, "cantidad": 1}],
        },
    )
    assert response.status_code == 400
    body = response.json()
    assert body["code"] == "PRODUCTO_NO_DISPONIBLE"
    assert "agotados" in body["message"].lower()


def test_rf05_consultar_pedidos_por_id_codigo_y_estado(client: TestClient) -> None:
    """RF-05: Consulta síncrona filtrable por id, código único y estado."""
    p1 = client.post(
        "/api/v1/pedidos",
        json={"cliente_nombre": "Cliente Uno", "items": [{"producto_id": 1, "cantidad": 1}]},
    ).json()
    p2 = client.post(
        "/api/v1/pedidos",
        json={"cliente_nombre": "Cliente Dos", "items": [{"producto_id": 2, "cantidad": 2}]},
    ).json()

    # Avanzamos p2 a EN_PREPARACION
    client.patch(f"/api/v1/pedidos/{p2['id']}/estado", json={"estado": "EN_PREPARACION"})

    # Filtro por código único (insensible a minúsculas)
    by_code = client.get("/api/v1/pedidos", params={"codigo": p1["codigo"].lower()})
    assert by_code.status_code == 200
    assert len(by_code.json()) == 1
    assert by_code.json()[0]["id"] == p1["id"]

    # Filtro por id
    by_id = client.get("/api/v1/pedidos", params={"id": p2["id"]})
    assert by_id.status_code == 200
    assert len(by_id.json()) == 1
    assert by_id.json()[0]["codigo"] == p2["codigo"]

    # Filtro por estado
    by_state = client.get("/api/v1/pedidos", params={"estado": "EN_PREPARACION"})
    assert by_state.status_code == 200
    assert [item["id"] for item in by_state.json()] == [p2["id"]]

    # Código inexistente retorna lista vacía
    empty = client.get("/api/v1/pedidos", params={"codigo": "ORD-9999"})
    assert empty.status_code == 200
    assert empty.json() == []


def test_rf05_filtro_estado_invalido_retorna_422(client: TestClient) -> None:
    """RF-05: Un estado fuera del enumerado EstadoPedido retorna HTTP 422."""
    response = client.get("/api/v1/pedidos", params={"estado": "CANCELADO"})
    assert response.status_code == 422
    assert response.json()["code"] == "VALIDACION_ENTRADA"
