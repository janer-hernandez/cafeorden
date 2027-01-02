# CaféOrden — Sistema Multiplataforma de Catálogo y Gestión Operativa de Pedidos

Sistema académico multiplataforma diseñado bajo estándares internacionales de ingeniería de software y SQA (**ISO/IEC 25010**, **ISO/IEC/IEEE 29119**, **IEEE 730** e **ISO/IEC/IEEE 29148**).

---

## Arquitectura del Monorepo

```text
.
├── backend/                  # API REST (Python 3.11+ · FastAPI · SQLAlchemy · SQLite/PostgreSQL)
├── web/                      # Cliente Web (HTML5 · CSS3 · JS Vanilla)
├── desktop/                  # Consola Operativa (Java 17 · Swing · Maven · Checkstyle · JUnit 5)
├── mobile/                   # App Móvil (Kotlin · Jetpack Compose · MVVM · Retrofit · ktlint)
├── docs/
│   ├── openapi.yaml          # Contrato REST congelado (OpenAPI 3.1.0)
│   └── qa/                   # Plan ISO 29119, Casos de Prueba, Trazabilidad, Defectos, Métricas ISO 25010
├── .github/workflows/ci.yml  # Pipeline CI/CD (IEEE 730)
└── CONTEXTO_CALIDAD.md       # Requisitos RF-01..RF-05 y RNF-01..RNF-04
```

### Alcance MVP y Reglas Estrictas
- **Sin** pagos electrónicos, **sin** facturación DIAN, **sin** control de recetas/insumos y **sin** notificaciones push (polling síncrono).
- **Máquina de estados secuencial (`RF-04`)**: `PENDIENTE` → `EN_PREPARACION` → `LISTO` → `ENTREGADO` (inmutable).

---

## Guía de Inicio Rápido (< 10 minutos)

### Prerrequisitos
- **Python 3.11+** (para Backend y servidor estático Web)
- **JDK 17+** y **Maven 3.9+** (para Desktop)
- **Android Studio** con Android SDK 35 / **Gradle 8.10+** (para Mobile)

---

### 1. Backend Core (`/backend`) — ~2 minutos

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\Activate.ps1        # En Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --reload --host 127.0.0.1 --port 8000
```

- Al arrancar se crea automáticamente `cafeorden.db` y se carga el **seed idempotente de 10 productos**.
- Documentación interactiva disponible en `http://127.0.0.1:8000/docs`.
- Crea al menos el primer administrador desde `backend/`, con la misma base de datos que usa la API. Las demás las crea un administrador en la pestaña **Usuarios**, con el rol que elija y listas para entrar. También se pueden solicitar con **Crear usuario** en el inicio de sesión y un administrador las aprueba. La clave se pide en pantalla (mínimo 10 caracteres):
  ```powershell
  python -m app.usuarios crear lina --rol ADMINISTRADOR
  python -m app.usuarios crear barra --rol OPERATIVO
  ```
  Para cambiar una clave: `python -m app.usuarios clave lina`.
- Para usar **PostgreSQL** en lugar de SQLite, define la variable de entorno:
  ```powershell
  $env:CAFEORDEN_DATABASE_URL = "postgresql+psycopg2://usuario:clave@localhost:5432/cafeorden"
  ```

**Calidad y pruebas del Backend:**
```powershell
ruff check .
pytest --cov=app --cov-report=term-missing --cov-fail-under=75
```

---

### 2. Cliente Web (`/web`) — ~1 minuto

Con el backend activo en `http://127.0.0.1:8000`, levanta el servidor estático desde la raíz del proyecto:

```powershell
python -m http.server 8080 --bind 127.0.0.1 --directory web
```

Abre `http://localhost:8080` en tu navegador para explorar el catálogo (`RF-01`), crear pedidos en ≤ 3 interacciones (`RF-03`) y ver el seguimiento con polling cada 6 segundos (`RF-05`).

---

### 3. Cliente de Escritorio Operativo (`/desktop`) — ~2 minutos

Con el backend activo en `http://localhost:8000`:

```powershell
cd desktop
mvn verify        # Compila Java 17, ejecuta 71 pruebas JUnit 5 y audita Checkstyle (0 violaciones)
mvn exec:java     # Abre la consola operativa Swing (pedidos, registro y disponibilidad de productos)
```

También puedes abrir el ejecutable incluido, que solo necesita Java 17 o superior:

```powershell
java -jar dist/cafeorden-desktop-1.0.0.jar
```

En Windows, haz doble clic una vez en `desktop/crear-acceso-directo.bat`: crea el icono **CafeOrden** en el Escritorio, que enciende la API local y abre el programa.

*(Opcional)* Para apuntar a otra URL de API: `mvn exec:java -Dexec.args="http://192.168.1.10:8000"`.

---

### 4. Cliente Móvil Android (`/mobile`) — ~3 minutos

1. Abre la carpeta `/mobile` en **Android Studio** (requiere JDK 17 y Android SDK 35).
2. Por defecto apunta a `http://10.0.2.2:8000/` (host local desde el emulador Android). Puedes cambiar la URL en ejecución desde el botón **Servidor** en la barra superior.
3. Ejecuta el emulador o dispositivo físico y presiona **Run**.

**Calidad y pruebas del Cliente Móvil:**
```powershell
cd mobile
gradle ktlintCheck --no-daemon
gradle testDebugUnitTest --no-daemon
```

---

## Documentación Formal de Calidad (SQA)

- [CONTEXTO_CALIDAD.md](CONTEXTO_CALIDAD.md) — Especificación de requisitos `RF-01..RF-05` y `RNF-01..RNF-04`.
- [docs/openapi.yaml](docs/openapi.yaml) — Contrato REST OpenAPI 3.1.0 (16 operaciones en 11 rutas).
- [docs/qa/01_plan_de_pruebas_iso29119.md](docs/qa/01_plan_de_pruebas_iso29119.md) — Plan maestro de pruebas.
- [docs/qa/02_casos_de_prueba.md](docs/qa/02_casos_de_prueba.md) — Casos de prueba ejecutados (`CP-01` a `CP-13`).
- [docs/qa/03_matriz_trazabilidad.md](docs/qa/03_matriz_trazabilidad.md) — Matriz bidireccional requisitos ↔ pruebas ↔ defectos.
- [docs/qa/04_gestion_defectos_template.md](docs/qa/04_gestion_defectos_template.md) — Plantilla GitHub Issues y severidades.
- [docs/qa/05_informe_metricas_iso25010.md](docs/qa/05_informe_metricas_iso25010.md) — Informe real de las 6 métricas ISO/IEC 25010.
- [docs/qa/06_aporte_lina_escritorio.md](docs/qa/06_aporte_lina_escritorio.md) — Evidencias de la aplicación de escritorio.
- [docs/CONTROL_DE_CAMBIOS.md](docs/CONTROL_DE_CAMBIOS.md) — Qué cambió en las versiones 1.1, 1.2 y 1.3, por archivo y línea.
- [.github/workflows/ci.yml](.github/workflows/ci.yml) — Pipeline automatizado de CI/CD en GitHub Actions.
