# Plantilla de Gestión de Defectos — CaféOrden (GitHub Issues / IEEE 730)

Utiliza esta plantilla al reportar cualquier defecto en GitHub Issues para garantizar trazabilidad con los requisitos (`RF-01`..`RF-05`, `RNF-01`..`RNF-04`) y los casos de prueba (`CP-XX`).

---

## Escala de Severidades

| Severidad | Definición | Criterio de Bloqueo (Release Gate) |
| :--- | :--- | :--- |
| **Crítica** | Bloquea el flujo principal, permite saltar la máquina de estados (`RF-04`), corrompe totales (`RF-03`) o provoca caída total del servicio/cliente. | **Bloquea merge y despliegue inmediatamente.** |
| **Alta** | Funcionalidad principal degradada o incumplimiento de un requisito funcional/no funcional sin alternativa operativa sencilla. | **Bloquea liberación de fase.** |
| **Media** | Fallo parcial con alternativa temporal, inconsistencia visual relevante o advertencia de análisis estático en CI. | Debe corregirse antes de cierre de sprint/fase. |
| **Baja** | Detalle cosmético menor, texto tipográfico o mejora menor de usabilidad sin impacto funcional. | Planificable en backlog de mantenimiento. |

---

## Plantilla para GitHub Issue

```markdown
### Resumen del Defecto
<!-- Descripción breve y clara del comportamiento anómalo -->

### Metadatos SQA
- **ID Interno**: DEF-XXX
- **Componente afectado**: [ ] Backend (`/backend`) | [ ] Web (`/web`) | [ ] Desktop (`/desktop`) | [ ] Mobile (`/mobile`) | [ ] Contrato/CI
- **Requisito relacionado**: `RF-XX` / `RNF-XX`
- **Caso de prueba asociado**: `CP-XX`
- **Severidad**: [ ] Crítica | [ ] Alta | [ ] Media | [ ] Baja
- **Entorno**: OS, versión de Python/Java/Kotlin/Navegador, commit SHA

### Pasos para Reproducir
1. ...
2. ...
3. ...

### Resultado Esperado
<!-- Según CONTEXTO_CALIDAD.md y docs/openapi.yaml -->

### Resultado Obtenido
<!-- Incluir código HTTP, payload ErrorResponse, stacktrace o captura de pantalla -->

### Análisis de Causa Raíz y Verificación de Cierre
- **Causa raíz**:
- **PR / Commit de corrección**:
- **Prueba de regresión añadida**:
- **Estado**: Abierto / En Progreso / Verificado / Cerrado
```
