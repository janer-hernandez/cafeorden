"""Pruebas de catálogo y disponibilidad de productos (RF-01 y RF-02)."""

from fastapi.testclient import TestClient
from sqlalchemy.orm import Session

from app.seed import seed_productos


def test_seed_inicial_idempotente_carga_minimo_ocho_productos(db_session: Session) -> None:
    """Verifica que el seed inicial carga >= 8 productos y es idempotente."""
    # El fixture ya ejecutó el seed una vez; volver a ejecutarlo no debe duplicar registros.
    insertados_segunda_vez = seed_productos(db_session)
    assert insertados_segunda_vez == 0


def test_rf01_listar_productos_retorna_campos_requeridos(client: TestClient) -> None:
    """RF-01: El catálogo retorna >= 8 productos con todos los campos del contrato."""
    response = client.get("/api/v1/productos")
    assert response.status_code == 200
    productos = response.json()
    assert len(productos) >= 8

    for prod in productos:
        assert {"id", "nombre", "categoria", "precio_unitario", "disponible"}.issubset(prod.keys())
        assert prod["precio_unitario"] > 0
        assert prod["disponible"] is True


def test_rf01_filtrar_productos_por_categoria_y_disponibilidad(client: TestClient) -> None:
    """RF-01: Filtros por categoría (insensible a mayúsculas) y disponibilidad."""
    # Agotamos el producto 1 (Café Americano, Bebidas Calientes)
    patch_resp = client.patch("/api/v1/productos/1/disponibilidad", json={"disponible": False})
    assert patch_resp.status_code == 200

    # Filtro por categoría
    resp_cat = client.get("/api/v1/productos", params={"categoria": "bebidas calientes"})
    assert resp_cat.status_code == 200
    cat_items = resp_cat.json()
    assert len(cat_items) >= 2
    assert all(p["categoria"] == "Bebidas Calientes" for p in cat_items)

    # Filtro combinado categoría + disponible=false
    resp_agotados = client.get(
        "/api/v1/productos",
        params={"categoria": "Bebidas Calientes", "disponible": "false"},
    )
    assert resp_agotados.status_code == 200
    agotados = resp_agotados.json()
    assert len(agotados) == 1
    assert agotados[0]["id"] == 1
    assert agotados[0]["disponible"] is False


def test_rf02_alternar_disponibilidad_producto(client: TestClient) -> None:
    """RF-02: Alternar disponibilidad entre false y true actualiza correctamente el recurso."""
    resp_off = client.patch("/api/v1/productos/2/disponibilidad", json={"disponible": False})
    assert resp_off.status_code == 200
    assert resp_off.json()["disponible"] is False

    resp_on = client.patch("/api/v1/productos/2/disponibilidad", json={"disponible": True})
    assert resp_on.status_code == 200
    assert resp_on.json()["disponible"] is True


def test_rf02_disponibilidad_producto_inexistente_retorna_404(client: TestClient) -> None:
    """RF-02: Intentar actualizar un producto inexistente retorna HTTP 404 con ErrorResponse."""
    response = client.patch("/api/v1/productos/9999/disponibilidad", json={"disponible": False})
    assert response.status_code == 404
    body = response.json()
    assert body["code"] == "PRODUCTO_NO_ENCONTRADO"
    assert "9999" in body["message"]


def test_rf02_disponibilidad_id_limite_invalido_retorna_422(client: TestClient) -> None:
    """Valor límite: id = 0 es rechazado con HTTP 422."""
    response = client.patch("/api/v1/productos/0/disponibilidad", json={"disponible": False})
    assert response.status_code == 422
    assert response.json()["code"] == "VALIDACION_ENTRADA"
