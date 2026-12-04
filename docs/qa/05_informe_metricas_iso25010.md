# Informe de Métricas de Calidad del Producto — CaféOrden (ISO/IEC 25010)

**Fecha de Medición**: 2026-12-04  
**Alcance**: Monorepo CaféOrden (`/backend`, `/web`, `/desktop`, `/mobile`, `/.github/workflows/ci.yml`)

---

## 1. Resumen Ejecutivo de las 6 Métricas Clave

| # | Característica ISO/IEC 25010 | Métrica Evaluada | Meta Obligatoria | Resultado Real Obtenido | Evidencia Verificada | Estado |
| :-: | :--- | :--- | :--- | :--- | :--- | :---: |
| **1** | **Adecuación Funcional** | Cumplimiento de requisitos `RF-01` a `RF-05` y contrato OpenAPI 3.1 | 100% de RF verificados (5 endpoints exactos) | **100%** (5/5 RF y 5/5 endpoints implementados y probados; 35 pruebas backend + 23 Desktop + E2E Web) | `docs/openapi.yaml` validado; `pytest` (35/35); `mvn verify` (23/23); E2E navegador | **CUMPLE** |
| **2** | **Fiabilidad** | Tolerancia a fallos de red/HTTP y protección de integridad de estados (`RNF-02`) | 0 crashes; 100% de transiciones inválidas bloqueadas | **0 crashes**; **13/13** transiciones inválidas bloqueadas en Backend y Desktop; errores `400`/`404`/`422`/red manejados en los 3 clientes | `test_estado_maquina.py`, `EstadoPedidoServiceTest`, `CafeOrdenApiClientTest`, `CafeOrdenRepositoryTest`, `web/api.js` | **CUMPLE** |
| **3** | **Eficiencia de Desempeño** | Latencia promedio bajo 20 peticiones simultáneas (`RNF-01`) | **< 300 ms** promedio | `GET /api/v1/productos`: **104.07 ms** avg (`min 58.37`, `p95 122.52`, `max 124.96 ms`)<br>`POST /api/v1/pedidos`: **199.77 ms** avg (`min 109.54`, `p95 327.85`, `max 391.02 ms`) | `backend/tests/test_performance.py` (20/20 HTTP 200 y 20/20 HTTP 201 con 20 códigos únicos) | **CUMPLE** |
| **4** | **Mantenibilidad (Cobertura)** | Cobertura de código en Backend (`RNF-03`) | **≥ 75%** | **93.92%** cobertura global (`98%` en `app/services.py`, `100%` en `models.py`, `schemas.py`, `exceptions.py`, `routers/`) | `pytest --cov=app --cov-fail-under=75` | **CUMPLE** |
| **5** | **Mantenibilidad (Estilo)** | Análisis estático sin errores críticos (`RNF-03` / IEEE 730) | **0 errores** (`ruff`, `Checkstyle`, `ktlint`) | **0 errores** en `ruff check backend`<br>**0 violaciones** en `Checkstyle` (Desktop)<br>**0 errores** en `ktlint 1.3.1` (Mobile) | Ejecuciones locales verificadas + gates en `.github/workflows/ci.yml` | **CUMPLE** |
| **6** | **Usabilidad** | Interacciones necesarias para completar un pedido o avanzar un estado (`RNF-04`) | **≤ 3 interacciones** | **Web**: 2 clics (`+ Agregar` → `Confirmar Pedido`)<br>**Desktop**: 2 clics (Seleccionar pedido → `Avanzar a <ESTADO>`)<br>**Mobile**: 3 toques (`+ Agregar` → `Confirmar Pedido` → `Confirmar Pedido`) | Verificación E2E en navegador (`web`) e inspección funcional de UI (`desktop`, `mobile`) | **CUMPLE** |

---

## 2. Detalle de Evidencia de Rendimiento (`RNF-01`)

Ejecución real de `pytest -s tests/test_performance.py` con 20 hilos concurrentes (`ThreadPoolExecutor(max_workers=20)`) sobre SQLite en modo WAL:

```text
[RNF-01 GET /api/v1/productos x20] min=58.37ms avg=104.07ms p95=122.52ms max=124.96ms -> PASSED (20/20 HTTP 200)
[RNF-01 POST /api/v1/pedidos x20]  min=109.54ms avg=199.77ms p95=327.85ms max=391.02ms -> PASSED (20/20 HTTP 201, 20 códigos únicos)
```

---

## 3. Conclusión de Auditoría SQA

Todos los *quality gates* definidos en `CONTEXTO_CALIDAD.md` y el Plan de Pruebas ISO 29119 fueron superados con holgura (destacando **93.92%** de cobertura frente al 75% mínimo y **0 errores** en las tres herramientas de análisis estático). El producto **CaféOrden MVP** se declara **APTO** para demostración académica e integración continua.
