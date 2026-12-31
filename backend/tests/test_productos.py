"""Pruebas de catálogo y disponibilidad de productos (RF-01 y RF-02)."""

import pytest
from fastapi.testclient import TestClient
from sqlalchemy import delete
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from app.models import Producto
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


PRODUCTO_NUEVO = {
    "nombre": "Té Chai",
    "descripcion": "Té negro especiado con leche.",
    "categoria": "Bebidas Calientes",
    "precio_unitario": 8000,
}


def test_ers_rf05_registrar_producto_aparece_en_catalogo(client: TestClient) -> None:
    """RF-05 (ERS): el producto registrado queda visible en el catálogo público."""
    response = client.post("/api/v1/productos", json=PRODUCTO_NUEVO)
    assert response.status_code == 201
    creado = response.json()
    assert creado["disponible"] is True
    assert creado in client.get("/api/v1/productos").json()


def test_ers_rf05_nombre_duplicado_retorna_400(client: TestClient) -> None:
    """RF-05 (ERS): no se permiten nombres repetidos, sin importar mayúsculas ni espacios."""
    duplicado = {**PRODUCTO_NUEVO, "nombre": "  latte vainilla "}
    response = client.post("/api/v1/productos", json=duplicado)
    assert response.status_code == 400
    assert response.json()["code"] == "PRODUCTO_DUPLICADO"


@pytest.mark.parametrize(
    "cambio",
    [{"nombre": "   "}, {"categoria": ""}, {"precio_unitario": 0}, {"precio_unitario": -1}],
)
def test_ers_rf05_datos_invalidos_retornan_422(
    client: TestClient, cambio: dict[str, object]
) -> None:
    """RF-05 (ERS): nombre y categoría obligatorios, precio mayor que cero."""
    response = client.post("/api/v1/productos", json={**PRODUCTO_NUEVO, **cambio})
    assert response.status_code == 422
    assert response.json()["code"] == "VALIDACION_ENTRADA"


EDICION = {
    "nombre": "Latte de Vainilla",
    "descripcion": "Receta nueva.",
    "categoria": "Bebidas Calientes",
    "precio_unitario": 9800,
}


def test_ers_rf06_editar_producto_sin_tocar_disponibilidad(client: TestClient) -> None:
    """RF-06 (ERS): editar guarda los datos y no cambia si está agotado."""
    client.patch("/api/v1/productos/3/disponibilidad", json={"disponible": False})
    assert client.put("/api/v1/productos/3", json=EDICION).status_code == 200

    guardado = next(p for p in client.get("/api/v1/productos").json() if p["id"] == 3)
    assert EDICION.items() <= guardado.items()
    assert guardado["disponible"] is False


def test_ers_rf06_editar_conserva_su_nombre_pero_no_toma_el_de_otro(client: TestClient) -> None:
    """RF-06 (ERS): el duplicado se compara con los demás, no consigo mismo, y con tildes."""
    propio = {**EDICION, "nombre": "LATTE VAINILLA"}
    assert client.put("/api/v1/productos/3", json=propio).status_code == 200
    ajeno = client.put("/api/v1/productos/3", json={**EDICION, "nombre": "CAFÉ AMERICANO"})
    assert ajeno.json()["code"] == "PRODUCTO_DUPLICADO"


@pytest.mark.parametrize(
    "cambio", [{"nombre": " "}, {"precio_unitario": 0}, {"precio_unitario": 1e12}]
)
def test_ers_rf06_editar_rechaza_datos_invalidos(
    client: TestClient, cambio: dict[str, object]
) -> None:
    """RF-06 (ERS): mismas reglas que al registrar."""
    assert client.put("/api/v1/productos/3", json={**EDICION, **cambio}).status_code == 422


def test_editar_no_altera_pedidos_anteriores(client: TestClient) -> None:
    """El pedido conserva el nombre y el precio con los que se vendió."""
    pedido = {"cliente_nombre": "Ana", "items": [{"producto_id": 3, "cantidad": 2}]}
    antes = client.post("/api/v1/pedidos", json=pedido).json()
    client.put("/api/v1/productos/3", json=EDICION)
    despues = client.get("/api/v1/pedidos", params={"id": antes["id"]}).json()[0]
    assert (despues["items"], despues["total"]) == (antes["items"], 18000)


def test_eliminar_producto_sin_pedidos(client: TestClient) -> None:
    """El producto desaparece del catálogo y un segundo intento responde 404."""
    assert client.delete("/api/v1/productos/3").status_code == 204
    assert 3 not in [p["id"] for p in client.get("/api/v1/productos").json()]
    assert client.delete("/api/v1/productos/3").status_code == 404
    assert client.put("/api/v1/productos/3", json=EDICION).status_code == 404


def test_no_elimina_producto_con_pedidos(client: TestClient) -> None:
    """La integridad del historial tiene prioridad sobre el borrado."""
    pedido = {"cliente_nombre": "Ana", "items": [{"producto_id": 3, "cantidad": 1}]}
    client.post("/api/v1/pedidos", json=pedido)
    resp = client.delete("/api/v1/productos/3")
    assert (resp.status_code, resp.json()["code"]) == (400, "PRODUCTO_CON_PEDIDOS")
    assert 3 in [p["id"] for p in client.get("/api/v1/productos").json()]


def test_base_de_datos_impide_dejar_items_huerfanos(
    client: TestClient, db_session: Session
) -> None:
    """Aunque se salte la regla de negocio, la clave foránea rechaza el borrado."""
    pedido = {"cliente_nombre": "Ana", "items": [{"producto_id": 3, "cantidad": 1}]}
    client.post("/api/v1/pedidos", json=pedido)
    with pytest.raises(IntegrityError):
        db_session.execute(delete(Producto).where(Producto.id == 3))
    db_session.rollback()


def test_texto_con_sql_se_guarda_como_texto(client: TestClient) -> None:
    """Las consultas van parametrizadas: un intento de inyección es solo un nombre raro."""
    nombre = "x'); DROP TABLE productos;--"
    client.post("/api/v1/productos", json={**PRODUCTO_NUEVO, "nombre": nombre})
    client.get("/api/v1/productos", params={"categoria": "' OR '1'='1"})
    assert nombre in [p["nombre"] for p in client.get("/api/v1/productos").json()]


def test_ers_rf07_desactivar_retira_del_catalogo_y_conserva_historial(client: TestClient) -> None:
    """RF-07 y RN-01 (ERS): no se ve ni se puede pedir, pero el pedido anterior sigue completo."""
    pedido = {"cliente_nombre": "Ana", "items": [{"producto_id": 3, "cantidad": 1}]}
    anterior = client.post("/api/v1/pedidos", json=pedido).json()

    resp = client.patch("/api/v1/productos/3/activo", json={"activo": False})
    assert (resp.json()["activo"], resp.json()["disponible"]) == (False, True)

    assert 3 not in [p["id"] for p in client.get("/api/v1/productos").json()]
    assert client.post("/api/v1/pedidos", json=pedido).json()["code"] == "PRODUCTO_NO_DISPONIBLE"
    assert client.get("/api/v1/pedidos", params={"id": anterior["id"]}).json() == [anterior]


def test_ers_rf07_reactivar_devuelve_el_producto_como_estaba(client: TestClient) -> None:
    """Desactivar y agotar son independientes: al reactivar conserva su disponibilidad."""
    client.patch("/api/v1/productos/3/disponibilidad", json={"disponible": False})
    client.patch("/api/v1/productos/3/activo", json={"activo": False})
    client.patch("/api/v1/productos/3/activo", json={"activo": True})
    producto = next(p for p in client.get("/api/v1/productos").json() if p["id"] == 3)
    assert (producto["activo"], producto["disponible"]) == (True, False)
    assert client.patch("/api/v1/productos/999/activo", json={"activo": True}).status_code == 404
