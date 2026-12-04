# CONTEXTO DE CALIDAD — CaféOrden

Documento maestro de referencia de requisitos, arquitectura y Aseguramiento de la Calidad del Software (SQA) para el proyecto académico **CaféOrden — Sistema Multiplataforma de Catálogo y Gestión Operativa de Pedidos**.

---

## 1. Marco Normativo y Estándares de Referencia

| Estándar | Aplicación en CaféOrden |
| :--- | :--- |
| **ISO/IEC/IEEE 29148** | Especificación formal de requisitos funcionales (`RF-01` a `RF-05`) y no funcionales (`RNF-01` a `RNF-04`), criterios de aceptación y matriz de trazabilidad. |
| **ISO/IEC 25010** | Modelo de calidad del producto software: adecuación funcional, eficiencia de desempeño, fiabilidad, mantenibilidad, portabilidad e interoperabilidad. |
| **ISO/IEC/IEEE 29119** | Estrategia y diseño de pruebas: pruebas unitarias, pruebas de integración de API, validación de contrato OpenAPI y pruebas exhaustivas de máquina de estados. |
| **IEEE 730** | Plan de Aseguramiento de la Calidad del Software (SQAP): puertas de calidad (*quality gates*), análisis estático obligatorio y auditoría continua mediante CI/CD. |

---

## 2. Alcance MVP y Exclusiones Estrictas

El proyecto se rige por un alcance **MVP controlado**. Las siguientes funcionalidades están **explícitamente fuera de alcance** y **NO** deben implementarse en ninguna fase:

1. **Pagos electrónicos** (pasarelas, tarjetas, QR de cobro o conciliación financiera).
2. **Facturación electrónica DIAN** (XML UBL, CUFE, resoluciones o timbrado fiscal).
3. **Control de recetas e inventario de insumos** (descuento de gramos de café, leche o materias primas).
4. **Notificaciones push / WebSockets** (el seguimiento de pedidos se realiza exclusivamente mediante **polling / consulta síncrona** sobre `GET /api/v1/pedidos`).

---

## 3. Arquitectura de Monorepo y Contrato Único

El repositorio centraliza los componentes en una estructura de monorepo con un contrato REST congelado en [`docs/openapi.yaml`](docs/openapi.yaml) (OpenAPI 3.1.0):

- `/backend` — API REST en **Python 3.11+ / FastAPI** (fuente única de verdad de negocio y persistencia).
- `/web` — Cliente web ligero en **HTML5 / CSS3 / JavaScript Vanilla**.
- `/desktop` — Consola operativa de cafetería en **Java 17+ / JavaFX o Swing** (Maven/Gradle).
- `/mobile` — Aplicación móvil en **Kotlin / Android** (Gradle).
- `/docs/qa` — Evidencias y documentación formal ISO 29119, ISO 25010 e IEEE 730.
- `/.github/workflows` — Pipelines de integración continua y validación de calidad.

---

## 4. Requisitos Funcionales (ISO/IEC/IEEE 29148)

### RF-01 — Consulta y Filtrado del Catálogo de Productos
- **Descripción**: El sistema debe permitir listar los productos del catálogo con su precio unitario, categoría, descripción y estado de disponibilidad, soportando filtros opcionales por `categoria` y `disponible`.
- **Endpoint**: `GET /api/v1/productos`
- **Criterios de Aceptación**:
  - Retorna HTTP `200 OK` con un arreglo JSON de productos.
  - Si se envía `categoria`, filtra únicamente los productos pertenecientes a dicha categoría.
  - Si se envía `disponible=true` o `disponible=false`, filtra exactamente según disponibilidad.

### RF-02 — Gestión de Disponibilidad de Productos
- **Descripción**: El personal operativo debe poder marcar un producto como disponible (`true`) o agotado (`false`) de forma inmediata.
- **Endpoint**: `PATCH /api/v1/productos/{id}/disponibilidad`
- **Criterios de Aceptación**:
  - Retorna HTTP `200 OK` con el producto actualizado y timestamp `actualizado_en` renovado.
  - Retorna HTTP `404 Not Found` si el `id` no existe.
  - Un producto con `disponible: false` no puede ser incluido en nuevos pedidos (`RF-03`).

### RF-03 — Creación y Validación Integral de Pedidos
- **Descripción**: El sistema debe permitir crear pedidos validando en el servidor la existencia y disponibilidad de los productos, calculando subtotales y total, y generando un código único de seguimiento.
- **Endpoint**: `POST /api/v1/pedidos`
- **Criterios de Aceptación**:
  - Rechaza con HTTP `422 Unprocessable Entity` si `items` está vacío (`items.length == 0`) o si algún ítem tiene `cantidad <= 0`.
  - Rechaza con HTTP `404 Not Found` si algún `producto_id` no existe.
  - Rechaza con HTTP `409 Conflict` si algún producto solicitado tiene `disponible: false`.
  - Calcula en el servidor `precio_unitario`, `subtotal = precio_unitario * cantidad` y `total = sum(subtotal)`.
  - Asigna un `codigo` único (`CO-YYYYMMDD-NNNN`) y estado inicial obligatorio `PENDIENTE`, retornando HTTP `201 Created`.

### RF-04 — Máquina de Estados Estrictamente Secuencial de Pedidos
- **Descripción**: El ciclo de vida de cada pedido debe obedecer una máquina de estados estrictamente secuencial sin saltos ni retrocesos.
- **Endpoint**: `PATCH /api/v1/pedidos/{id}/estado`
- **Flujo Único Permitido**:
  ```text
  PENDIENTE -> EN_PREPARACION -> LISTO -> ENTREGADO
  ```
- **Criterios de Aceptación**:
  - Solo se permite avanzar al estado inmediatamente siguiente:
    - `PENDIENTE` -> `EN_PREPARACION`
    - `EN_PREPARACION` -> `LISTO`
    - `LISTO` -> `ENTREGADO`
  - Cualquier salto (ej. `PENDIENTE` -> `LISTO`), retroceso (ej. `LISTO` -> `EN_PREPARACION`) o reasignación al mismo estado retorna HTTP `409 Conflict` (`TRANSICION_ESTADO_INVALIDA`).
  - El estado `ENTREGADO` es **terminal e inmutable**: cualquier intento de modificación retorna HTTP `409 Conflict` (`PEDIDO_FINALIZADO`).
  - Retorna HTTP `404 Not Found` si el pedido no existe.

### RF-05 — Consulta y Seguimiento Síncrono de Pedidos
- **Descripción**: El sistema debe permitir a clientes y personal operativo consultar el listado o estado actual de los pedidos mediante consulta síncrona (polling) con filtros opcionales.
- **Endpoint**: `GET /api/v1/pedidos`
- **Criterios de Aceptación**:
  - Soporta filtros opcionales `estado`, `codigo` e `id`.
  - Retorna HTTP `200 OK` con el listado de pedidos coincidentes (arreglo vacío `[]` si no hay coincidencias).
  - Rechaza con HTTP `422 Unprocessable Entity` valores de `estado` fuera del enumerado `EstadoPedido` o `id < 1`.

---

## 5. Requisitos No Funcionales (ISO/IEC 25010)

### RNF-01 — Eficiencia de Desempeño
- **Atributo ISO 25010**: Eficiencia de desempeño (comportamiento temporal y utilización de recursos).
- **Meta**: Tiempo de respuesta de los 5 endpoints REST menor a **300 ms en el percentil 95 (p95)** en entorno local/académico estándar.
- **Diseño**: Consultas indexadas por `id`, `codigo`, `estado` y `categoria`; payloads JSON compactos aptos para polling síncrono periódico.

### RNF-02 — Fiabilidad, Integridad y Manejo Uniforme de Errores
- **Atributo ISO 25010**: Fiabilidad (madurez y tolerancia a fallos) y Seguridad (integridad).
- **Meta**: Operaciones atómicas en creación de pedidos y transiciones de estado; cero inconsistencias de precios o transiciones fuera de secuencia.
- **Diseño**: Toda respuesta de error cumple el esquema `ErrorResponse` (`code`, `message`, `details`) definido en [`docs/openapi.yaml`](docs/openapi.yaml), usando códigos HTTP semánticos (`404`, `409`, `422`, `500`).

### RNF-03 — Mantenibilidad y Análisis Estático Obligatorio (Quality Gates)
- **Atributo ISO 25010**: Mantenibilidad (analizabilidad, modificabilidad y capacidad de prueba).
- **Meta**: **0 errores críticos** de análisis estático y cumplimiento estricto de cobertura en pruebas de dominio y máquina de estados antes de integrar cambios.
- **Herramientas obligatorias por stack**:
  - **Backend (Python 3.11+)**: `ruff` (lint + formato) + `pytest`.
  - **Desktop (Java 17+)**: `Checkstyle` + `JUnit 5`.
  - **Mobile (Kotlin / Android)**: `ktlint` + pruebas unitarias Kotlin.
  - **Contrato API**: Validación sintáctica y estructural de `docs/openapi.yaml` (OpenAPI 3.1.0).

### RNF-04 — Portabilidad, Interoperabilidad y Usabilidad Multiplataforma
- **Atributo ISO 25010**: Compatibilidad (interoperabilidad), Portabilidad y Usabilidad.
- **Meta**: Los tres clientes (`web`, `desktop`, `mobile`) consumen exactamente el mismo contrato REST congelado en `docs/openapi.yaml` sin adaptadores ad hoc ni lógica de negocio duplicada.
- **Diseño**: Separación clara entre cliente de consumo (catálogo + seguimiento por código) y vista operativa (control de disponibilidad + avance de estados), con feedback visual inmediato ante errores `409`/`422`.

---

## 6. Matriz de Trazabilidad Rápida (Requisitos <-> Contrato <-> QA)

| ID | Descripción Corta | Endpoint / Artefacto | Verificación Principal (ISO 29119 / IEEE 730) |
| :--- | :--- | :--- | :--- |
| **RF-01** | Catálogo y filtros | `GET /api/v1/productos` | Pruebas de integración con filtros combinados (`categoria`, `disponible`). |
| **RF-02** | Disponibilidad de producto | `PATCH /api/v1/productos/{id}/disponibilidad` | Pruebas de cambio booleano + verificación de bloqueo en `RF-03`. |
| **RF-03** | Creación y cálculo de pedido | `POST /api/v1/pedidos` | Pruebas de valores límite (`items=[]`, `cantidad=0`, agotado, cálculo exacto). |
| **RF-04** | Máquina de estados secuencial | `PATCH /api/v1/pedidos/{id}/estado` | Matriz completa de transiciones (4x4): 3 válidas (`200`) y 13 inválidas (`409`). |
| **RF-05** | Consulta síncrona de pedidos | `GET /api/v1/pedidos` | Pruebas de filtrado por `estado`, `codigo` e `id` + polling repetible. |
| **RNF-01** | Latencia < 300 ms (p95) | API `/api/v1/*` | Medición de tiempos de respuesta en suite de pruebas / benchmark local. |
| **RNF-02** | Integridad y `ErrorResponse` | Esquema `ErrorResponse` | Validación de contrato en todos los códigos de error (`404`, `409`, `422`). |
| **RNF-03** | Análisis estático sin críticos | `ruff`, `Checkstyle`, `ktlint` | Pipeline CI en `/.github/workflows` como *quality gate* obligatorio. |
| **RNF-04** | Interoperabilidad multiplataforma | `docs/openapi.yaml` | Verificación de consumo uniforme desde `/web`, `/desktop` y `/mobile`. |
