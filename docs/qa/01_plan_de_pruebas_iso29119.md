# Plan de Pruebas Maestro — CaféOrden (ISO/IEC/IEEE 29119-3)

**Proyecto**: CaféOrden — Sistema Multiplataforma de Catálogo y Gestión Operativa de Pedidos  
**Versión del Contrato**: OpenAPI 3.1.0 (`docs/openapi.yaml`)  
**Estándares Aplicados**: ISO/IEC/IEEE 29119, ISO/IEC 25010, IEEE 730, ISO/IEC/IEEE 29148  
**Fecha de Emisión**: 2026-12-04

---

## 1. Propósito y Alcance

Este plan define la estrategia, niveles de prueba, técnicas de diseño y criterios de entrada/salida para verificar la conformidad funcional (`RF-01` a `RF-05`) y no funcional (`RNF-01` a `RNF-04`) del sistema MVP **CaféOrden** en sus cuatro componentes:

- **Backend REST (`/backend`)**: Python 3.11+ / FastAPI / SQLAlchemy / SQLite-PostgreSQL.
- **Cliente Web (`/web`)**: HTML5 / CSS3 / JavaScript Vanilla (canal cliente + tablero de turnos).
- **Cliente Desktop (`/desktop`)**: Java 17 / Swing / `java.net.http.HttpClient` (canal operador).
- **Cliente Mobile (`/mobile`)**: Kotlin / Android Jetpack Compose / MVVM / Retrofit (canal cliente).

### Exclusiones Explícitas (Alcance MVP)
Quedan fuera de prueba y de implementación:
- Pasarelas de pagos electrónicos.
- Facturación electrónica DIAN.
- Control de recetas o inventario de materias primas/insumos.
- Notificaciones push / WebSockets (el seguimiento se valida únicamente vía polling síncrono).

---

## 2. Niveles y Tipos de Prueba

| Nivel de Prueba | Alcance | Herramientas | Responsable / Ejecución |
| :--- | :--- | :--- | :--- |
| **Pruebas Unitarias** | Máquina de estados (`RF-04`), cálculo de totales/subtotales, validadores Pydantic, `EstadoPedidoService` (Java) y `CafeOrdenViewModel` (Kotlin). | `pytest`, `JUnit 5`, `JUnit 4 + kotlinx-coroutines-test` | Automatizado local y en CI (`.github/workflows/ci.yml`). |
| **Pruebas de Integración** | Endpoints REST `/api/v1/productos` y `/api/v1/pedidos` contra SQLite aislado; clientes HTTP Java (`HttpServer` local) y Kotlin (`MockWebServer`). | `FastAPI TestClient`, `com.sun.net.httpserver`, `MockWebServer` | Automatizado local y en CI. |
| **Pruebas de Sistema (E2E)** | Flujo completo Cliente Web ↔ Backend local (carga de catálogo, filtros, carrito ≤ 3 interacciones, creación `ORD-0001`, seguimiento). | Navegador real contra `uvicorn` + servidor HTTP estático | Ejecutado y verificado en Fase 2. |
| **Pruebas de Rendimiento** | Concurrencia de 20 solicitudes simultáneas a `GET /api/v1/productos` y `POST /api/v1/pedidos` (`RNF-01 < 300 ms`). | `pytest` + `ThreadPoolExecutor` (`backend/tests/test_performance.py`) | Automatizado local y en CI. |
| **Análisis Estático (IEEE 730)** | Cumplimiento estricto de guías de estilo y prevención temprana de defectos. | `ruff` (Python), `Checkstyle` (Java), `ktlint` (Kotlin) | Obligatorio en cada `push`/`PR`. |

---

## 3. Técnicas de Diseño de Casos de Prueba (ISO 29119-4)

1. **Partición de Equivalencia**: pedidos válidos vs. productos inexistentes vs. productos agotados; estados válidos vs. inválidos.
2. **Análisis de Valores Límite**: `items = []` (0 ítems), `cantidad = 0`, `cantidad = -2`, `id = 0`, `cliente_nombre = "   "`.
3. **Pruebas de Transición de Estados**: matriz exhaustiva 4×4 de la máquina de estados (`PENDIENTE`, `EN_PREPARACION`, `LISTO`, `ENTREGADO`): 3 transiciones válidas y 13 inválidas (incluyendo inmutabilidad terminal de `ENTREGADO`).
4. **Inyección de Fallos de Red (`RNF-02`)**: simulación de servidor caído (`NETWORK_ERROR`), timeouts y respuestas HTTP `400`/`404`/`422`/`500` sin cierre inesperado de los clientes.

---

## 4. Criterios de Entrada y Salida

### Criterios de Entrada
- Contrato REST congelado y validado en `docs/openapi.yaml` (OpenAPI 3.1.0).
- Entorno reproducible configurado (Python 3.11+, JDK 17+, Maven 3.9+, Gradle 8.10+).
- Seed inicial idempotente con ≥ 8 productos cargado en base de datos limpia.

### Criterios de Salida (Quality Gates)
- **100%** de los casos de prueba funcionales (`RF-01` a `RF-05`) aprobados sin defectos de severidad **Crítica** o **Alta** abiertos.
- Cobertura de pruebas del backend **≥ 75%** (`--cov-fail-under=75`).
- **0 errores críticos** en análisis estático: `ruff check`, `Checkstyle` y `ktlint`.
- Latencia promedio en prueba concurrente de 20 peticiones **< 300 ms** (`RNF-01`).
- Flujos principales en Web, Desktop y Mobile completables en **≤ 3 interacciones**.
