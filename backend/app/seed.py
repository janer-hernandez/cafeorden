"""Seed inicial idempotente de productos de cafetería para CaféOrden."""

from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.database import SessionLocal, init_db
from app.models import Producto

INITIAL_PRODUCTS: list[dict[str, object]] = [
    {
        "nombre": "Café Americano",
        "descripcion": "Espresso suave diluido en agua caliente (10 oz).",
        "categoria": "Bebidas Calientes",
        "precio_unitario": 5500.0,
        "disponible": True,
    },
    {
        "nombre": "Capuchino Clásico",
        "descripcion": "Espresso doble con leche vaporizada y espuma cremosa (12 oz).",
        "categoria": "Bebidas Calientes",
        "precio_unitario": 8500.0,
        "disponible": True,
    },
    {
        "nombre": "Latte Vainilla",
        "descripcion": "Café espresso con leche sedosa y toque artesanal de vainilla.",
        "categoria": "Bebidas Calientes",
        "precio_unitario": 9000.0,
        "disponible": True,
    },
    {
        "nombre": "Chocolate Santafereño",
        "descripcion": "Chocolate caliente tradicional batido en leche entera.",
        "categoria": "Bebidas Calientes",
        "precio_unitario": 7500.0,
        "disponible": True,
    },
    {
        "nombre": "Cold Brew Artesanal",
        "descripcion": "Infusión en frío de café de origen durante 16 horas con hielo.",
        "categoria": "Bebidas Frías",
        "precio_unitario": 9500.0,
        "disponible": True,
    },
    {
        "nombre": "Jugo Natural de Maracuyá",
        "descripcion": "Jugo natural recién preparado en agua o leche (12 oz).",
        "categoria": "Bebidas Frías",
        "precio_unitario": 7000.0,
        "disponible": True,
    },
    {
        "nombre": "Croissant de Mantequilla",
        "descripcion": "Hojaldre artesanal horneado diariamente.",
        "categoria": "Panadería",
        "precio_unitario": 6000.0,
        "disponible": True,
    },
    {
        "nombre": "Torta de Zanahoria",
        "descripcion": "Porción de torta especiada con cobertura de queso crema.",
        "categoria": "Panadería",
        "precio_unitario": 9000.0,
        "disponible": True,
    },
    {
        "nombre": "Empanada de Carne",
        "descripcion": "Empanada crujiente rellena de carne desmechada y papa criolla.",
        "categoria": "Comida Salada",
        "precio_unitario": 4500.0,
        "disponible": True,
    },
    {
        "nombre": "Almojábana Horneada",
        "descripcion": "Pan tradicional de queso campesino recién salido del horno.",
        "categoria": "Comida Salada",
        "precio_unitario": 4000.0,
        "disponible": True,
    },
]


def seed_productos(db: Session) -> int:
    """Inserta el catálogo inicial si no existen productos registrados.

    Retorna el número de productos insertados.
    """
    existing_count = db.scalar(select(func.count(Producto.id))) or 0
    if existing_count > 0:
        return 0

    productos = [Producto(**item) for item in INITIAL_PRODUCTS]
    db.add_all(productos)
    db.commit()
    return len(productos)


def run_seed() -> int:
    """Inicializa tablas y ejecuta el seed inicial desde línea de comandos."""
    init_db()
    with SessionLocal() as db:
        return seed_productos(db)


if __name__ == "__main__":
    inserted = run_seed()
    print(f"Seed completado: {inserted} productos insertados.")
