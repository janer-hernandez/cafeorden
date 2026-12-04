# Matriz de Trazabilidad Bidireccional — CaféOrden (ISO/IEC/IEEE 29148 & 29119)

Esta matriz vincula cada requisito funcional (`RF-01` a `RF-05`) y no funcional (`RNF-01` a `RNF-04`) con su endpoint/artefacto de implementación, sus casos de prueba automatizados y el registro de defectos detectados y resueltos durante el desarrollo.

## 1. Trazabilidad Requisitos ↔ Implementación ↔ Casos de Prueba ↔ Defectos

| ID Requisito | Descripción | Endpoint / Módulo | Casos de Prueba | Pruebas Automatizadas Asociadas | Defectos Asociados | Estado |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **RF-01** | Consulta y filtrado del catálogo | `GET /api/v1/productos` · `web/app.js` · `mobile/.../CatalogoScreen` | CP-01, CP-02, CP-13 | `backend/tests/test_productos.py`, `CafeOrdenApiClientTest`, `CafeOrdenViewModelTest` | Ninguno | **CUMPLIDO** |
| **RF-02** | Control de disponibilidad (`Disponible` / `Agotado`) | `PATCH /api/v1/productos/{id}/disponibilidad` · `desktop/.../ProductosPanel` | CP-03, CP-04 | `backend/tests/test_productos.py`, `CafeOrdenApiClientTest` | Ninguno | **CUMPLIDO** |
| **RF-03** | Creación, validación y cálculo de pedidos + código único | `POST /api/v1/pedidos` · `web/app.js` · `mobile/.../CafeOrdenViewModel` | CP-05, CP-06, CP-07, CP-13 | `backend/tests/test_pedidos.py`, `CafeOrdenViewModelTest`, `CafeOrdenRepositoryTest` | Ninguno | **CUMPLIDO** |
| **RF-04** | Máquina de estados estrictamente secuencial | `PATCH /api/v1/pedidos/{id}/estado` · `desktop/.../PedidosPanel` · `EstadoPedidoService` | CP-08, CP-09 | `backend/tests/test_estado_maquina.py`, `EstadoPedidoServiceTest`, `CafeOrdenApiClientTest` | Ninguno | **CUMPLIDO** |
| **RF-05** | Consulta síncrona y polling de seguimiento | `GET /api/v1/pedidos` · `web/app.js` · `mobile/.../SeguimientoScreen` | CP-10, CP-13 | `backend/tests/test_pedidos.py`, `CafeOrdenViewModelTest` | Ninguno | **CUMPLIDO** |
| **RNF-01** | Latencia promedio < 300 ms bajo 20 peticiones simultáneas | `backend/app/services.py` · `backend/tests/test_performance.py` | CP-11 | `test_rnf01_rendimiento_20_peticiones_simultaneas_*` | Ninguno | **CUMPLIDO** |
| **RNF-02** | Tolerancia a fallos y `ErrorResponse` uniforme (0 crashes) | `backend/app/exceptions.py` · `web/api.js` · `CafeOrdenApiClient` · `CafeOrdenRepository` | CP-04, CP-06, CP-07, CP-12 | `test_pedidos.py`, `CafeOrdenApiClientTest`, `CafeOrdenRepositoryTest` | DEF-01 (Resuelto) | **CUMPLIDO** |
| **RNF-03** | Análisis estático sin errores críticos + cobertura ≥ 75% | `ruff`, `Checkstyle`, `ktlint`, `.github/workflows/ci.yml` | Todos | `ruff check`, `mvn verify`, `ktlint`, `pytest --cov-fail-under=75` | DEF-02, DEF-03 (Resueltos) | **CUMPLIDO** |
| **RNF-04** | Interoperabilidad multiplataforma, usabilidad ≤ 3 pasos y reproducibilidad < 10 min | `docs/openapi.yaml`, `README.md`, `/web`, `/desktop`, `/mobile` | CP-13 | Validación YAML OpenAPI 3.1 + Verificación E2E navegador | DEF-01 (Resuelto) | **CUMPLIDO** |

---

## 2. Registro de Defectos Detectados y Cerrados durante SQA

| ID Defecto | Severidad | Componente | Descripción | Causa Raíz y Resolución | Estado |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **DEF-01** | Media | `docs/openapi.yaml` | Error de sintaxis YAML en línea 201 (`mapping values are not allowed here`). | Dos puntos (`:`) sin comillas dentro del texto de `description`. Corregido entrecomillando la cadena y validado con `yaml.safe_load`. | **CERRADO** |
| **DEF-02** | Baja | `backend/app/exceptions.py` | Advertencia de deprecación de Starlette 1.10 (`HTTP_422_UNPROCESSABLE_ENTITY`). | Migrado a `status.HTTP_422_UNPROCESSABLE_CONTENT`; verificación con `pytest` y `ruff` limpia. | **CERRADO** |
| **DEF-03** | Media | `mobile/` | 74 hallazgos de formato detectados en primera corrida de `ktlint 1.3.1` (`multiline-expression-wrapping`, `function-signature`). | Formateado automático con `ktlint --format` y revalidado con **0 errores** (`exit code 0`). | **CERRADO** |
