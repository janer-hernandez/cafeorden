# Aporte de Lina Niño: aplicación de escritorio

Resultados de la versión 1.3, obtenidos el 30 de diciembre de 2026 en un entorno Linux de prueba con Java 21 (código compilado para Java 17), Uvicorn 0.58 y PostgreSQL. **Lina debe repetir el recorrido en su equipo** antes de citarlo en el informe como evidencia propia.

## 1. Código frente a la ERS 0.3 (paso 01)

La ERS es del 9 de diciembre de 2026 y sigue en revisión: faltan los nombres, los responsables y la aprobación de los cuatro integrantes.

### Requisitos de Lina

| Requisito | Estado en la ERS | En el código | Prueba |
| :--- | :--- | :--- | :--- |
| RF-05 Registrar productos | Confirmado | **Cumple** | Recorrido 11; `test_ers_rf05_*` |
| RF-06 Editar productos | Confirmado | **Cumple** | Recorrido 5 y 6; `test_ers_rf06_*` |
| RF-07 Desactivar productos | Confirmado | **Cumple.** El producto sale del catálogo y conserva su historial | Recorrido 17; `test_ers_rf07_*` |
| RF-14 Consultar pedidos | Confirmado | **Cumple** | Recorrido 13 |
| RF-15 Detalle del pedido | Propuesto | **Cumple** | Recorrido 18 |
| RF-16 Actualizar estado | Confirmado | **Cumple** | Recorrido 14 |
| RF-18 Autenticación de escritorio | Confirmado | **Cumple** | Recorrido 1 a 4; `test_auth.py` |

### Requisitos y reglas compartidos que toca el escritorio

| Requisito | En el código |
| :--- | :--- |
| RF-19, RNF-03, RN-07 Permisos por rol | **Cumple.** La API responde 401 sin sesión y 403 con otro rol |
| RNF-02 Credenciales protegidas | **Cumple.** Hash scrypt con sal |
| RNF-07 API REST y JSON | **Cumple.** El escritorio no se conecta a la base de datos |
| RNF-09 Avisar si el servicio no responde | **Cumple** en el escritorio |
| RN-01 No pedir productos desactivados o no disponibles | **Cumple** |
| RN-06 Flujo de estados | **Cumple.** Sin cancelación, porque DP-02 sigue pendiente |

### Diferencias que el equipo debe resolver

| Tema | Diferencia | Quién decide |
| :--- | :--- | :--- |
| Lenguaje | La ERS prevé Python (por ejemplo, PySide6); el código es Java/Swing y la entrega pide un `.jar`. | Lina y equipo |
| Funciones que no están en la ERS | Eliminar productos y registrar usuarios. | Lina y equipo |
| Lista de pedidos pública | RF-14 la asigna al personal, pero `GET /pedidos` muestra todos los pedidos y nombres sin iniciar sesión. El tablero de la web lo usa, así que protegerlo requiere cambiar la web. | Adrián y Janer |
| Carrito y pedidos | RF-08, RF-09 y RF-12 dependen de DP-01, que sigue pendiente, pero web, móvil y API ya los incluyen sin registro del cliente. | Equipo |
| Base de datos | La ERS exige PostgreSQL; la API usa SQLite si no se configura otra. Para la entrega hay que definir `CAFEORDEN_DATABASE_URL`. | Adrián |
| Numeración | `CONTEXTO_CALIDAD.md` usa otros números: allí RF-05 es "consultar pedidos". Conviene seguir la ERS. | Equipo |
| Error de transición y código del pedido | `CONTEXTO_CALIDAD.md` pide 409 y `CO-YYYYMMDD-NNNN`; la API usa 400 y `ORD-0001`. La ERS solo exige que el código sea único. | Adrián |

### Texto propuesto para actualizar la ERS

La sección 11 pide registrar requisito afectado, motivo, responsable y versión de cada cambio. El equipo debe aprobarlos.

| Requisito afectado | Cambio propuesto | Motivo | Responsable |
| :--- | :--- | :--- | :--- |
| Sección 2.1 | Escritorio en Java 17 con Swing | La entrega exige un archivo `.jar` | Lina |
| RF-07 | Precisar: "Un producto desactivado no aparece en el catálogo ni se puede pedir; se puede reactivar" | Diferenciarlo de "no disponible" | Lina |
| RF-21 (nuevo) | "El administrador podrá eliminar productos que no aparezcan en ningún pedido, con confirmación previa" | Corregir registros hechos por error sin perder historial | Lina |
| RF-22 (nuevo) | "El personal podrá solicitar una cuenta desde el escritorio, que un administrador deberá aprobar; el administrador también podrá crear cuentas activas y asignar su rol" | Permitir varios usuarios sin abrir el acceso | Lina |

Para las secciones 8 y 9 de la ERS:

| ID | Componente | Criterio de aceptación | Caso de prueba | Resultado |
| :--- | :--- | :--- | :--- | :--- |
| RF-05 | Escritorio / API | Un administrador registra un producto válido y queda disponible para consulta | Recorrido 11 y 12 | Aprobado |
| RF-06 | Escritorio / API | Un administrador cambia los datos y se rechazan nombres repetidos | Recorrido 5 y 6 | Aprobado |
| RF-07 | Escritorio / API | El producto desactivado sale del catálogo y los pedidos anteriores no cambian | Recorrido 17 | Aprobado |
| RF-16 | Escritorio / API | El personal operativo avanza el estado según el flujo | Recorrido 14 | Aprobado |
| RF-18 | Escritorio / API | Sin iniciar sesión no se accede al escritorio ni a sus operaciones | Recorrido 1 a 4, 15 y 16 | Aprobado |

UML para compartir: los ocho diagramas de [`docs/uml`](../uml/README.md) y el detalle completo de clases en [`03_clases_escritorio_java.png`](../03_clases_escritorio_java.png). Las capturas en Windows están en [`evidencias_windows`](evidencias_windows/README.md).

## 2. Recorrido de prueba

Se partió de una base PostgreSQL creada con la versión anterior, con dos usuarios y un pedido. Al abrirla con la versión 1.1, conservó todo. Los pasos 10, 17 y 18 se hicieron con la versión 1.2 sobre esa misma base; los pasos 19 a 21, con la versión 1.3 sobre una base SQLite nueva. Después de cada acción se consultó la tabla para confirmar el resultado.

| # | Acción | Resultado en pantalla | En la base de datos | Evidencia |
| :-- | :--- | :--- | :--- | :--- |
| 1 | Crear usuario con clave corta | Pide entre 10 y 128 caracteres | Sin cambios | [01](evidencias_lina/01_registro_clave_corta.png) |
| 2 | Crear `ana.gomez` | "Un administrador debe aprobarla" | OPERATIVO, inactivo | [02](evidencias_lina/02_cuenta_creada.png) |
| 3 | Entrar con `ana.gomez` sin aprobar | Rechazado | Sin sesión | [03](evidencias_lina/03_cuenta_sin_aprobar.png) |
| 4 | Aprobar la cuenta como `lina` | Pasa a Activo | `activo = true` | [04](evidencias_lina/04_usuario_por_aprobar.png), [05](evidencias_lina/05_usuario_aprobado.png) |
| 5 | Editar un producto con nombre repetido | Avisa y conserva lo escrito | Sin cambios | [06](evidencias_lina/06_editar_duplicado.png) |
| 6 | Cambiar nombre y precio del producto 3 | "Latte de Vainilla", $ 9.800 | Igual | [07](evidencias_lina/07_editar.png), [08](evidencias_lina/08_editado.png) |
| 7 | Marcarlo como agotado | Agotado | Cambia solo `disponible` | [09](evidencias_lina/09_agotado.png) |
| 8 | Eliminar y luego Cancelar | No pasa nada | Siguen 10 productos | [10](evidencias_lina/10_confirmar_eliminar.png) |
| 9 | Eliminar el producto 5, sin pedidos | Desaparece | Quedan 9 productos | [11](evidencias_lina/11_eliminado.png) |
| 10 | Eliminar el producto 7, con pedidos | No lo borra y sugiere desactivarlo | Sigue existiendo | [12](evidencias_lina/12_no_eliminar_con_pedidos.png) |
| 11 | Registrar "Pandebono" | Aparece seleccionado | Id 11, 4.500 | [13](evidencias_lina/13_registrado.png) |
| 12 | Abrir la web sin iniciar sesión | "Pandebono" visible | No aplica | [14](evidencias_lina/14_web_catalogo.png) |
| 13 | Entrar como `ana.gomez` | Solo ve Cola de Pedidos; el HTML de un cliente sale como texto | No aplica | [15](evidencias_lina/15_operativo.png) |
| 14 | Avanzar `ORD-0001` | Escritorio y web muestran lo mismo | EN_PREPARACION | [16](evidencias_lina/16_en_preparacion.png), [17](evidencias_lina/17_web_seguimiento.png) |
| 15 | Editar y eliminar por la API sin token | 401 | Sin cambios | Respuesta de la API |
| 16 | Eliminar producto y listar usuarios como operativo | 403 | Sin cambios | Respuesta de la API |
| 17 | Desactivar el producto 7, con pedidos | "Desactivado"; no aparece en la web ni se puede pedir | Cambia solo `activo`; el pedido lo conserva | [18](evidencias_lina/18_desactivado.png), [19](evidencias_lina/19_web_sin_desactivado.png) |
| 18 | Ver el detalle de `ORD-0003` | Cliente, notas, 3 productos y total $ 38.000 | No aplica | [20](evidencias_lina/20_detalle_pedido.png) |
| 19 | Crear desde **Usuarios** una cuenta con el nombre `lina` | "El usuario 'lina' ya existe" y conserva lo escrito | Sin cambios | Mensaje en la ventana |
| 20 | Crear `caja1` como OPERATIVO desde **Usuarios** | Aparece seleccionada y Activa, sin aprobarla | No se consultó la tabla | [21](evidencias_lina/21_crear_usuario.png), [22](evidencias_lina/22_usuario_creado.png) |
| 21 | Entrar como `caja1` y avanzar `ORD-0001` hasta el final | EN_PREPARACION, LISTO y ENTREGADO | La consulta pública por código devolvió el mismo estado en cada paso | Respuesta de la API |

**No se probó:** la app móvil, `mvn verify` ni, en Linux, los archivos `.bat`. En el equipo de Lina, `crear-acceso-directo.bat` creó el icono.

### Seguridad: qué se hizo y qué falta

- La clave se guarda como hash scrypt con sal. El primer administrador se crea por consola; los demás se registran y esperan aprobación. No hay claves en el código.
- El token dura 8 horas y vive solo en la memoria del escritorio. La base de datos guarda únicamente su hash.
- La ventana muestra la hora de vencimiento del token, nunca su valor.
- La API comprueba el rol en cada acción protegida. Tras 5 fallos seguidos, el usuario se bloquea 5 minutos.
- **Falta:** HTTPS si la API sale del equipo local; el escritorio avisa cuando la conexión no está cifrada. El conteo de fallos vive en la memoria de un solo proceso, así que no sirve completo en Vercel.

## 3. Ejemplos de calidad del código (sección 2.2)

| Aspecto | Ejemplo en escritorio |
| :--- | :--- |
| Consistencia visual | `Estilo` reúne colores, letra y tablas, con la misma paleta de `web/styles.css`; las ventanas no definen colores propios. |
| Legibilidad | `ProductoValidator.validar` se lee como una lista de campos; cada regla está en un método corto. |
| Nombres | `textoObligatorio` e `interpretarPrecio` dicen qué hacen sin necesidad de comentario. |
| Modularidad | El formulario (`ProductoDialog`), las reglas (`ProductoValidator`) y la red (`CafeOrdenApiClient`) están separados; las reglas se prueban sin abrir ventanas. |
| Manejo de errores | `ApiException` convierte fallos de red y respuestas de la API en mensajes claros, como el de nombre repetido. |
| Duplicación | `FormularioDialog` reúne lo común de los formularios de producto y de usuario. Además, `extraerMensaje` estaba copiado en los dos paneles; ahora vive una sola vez en `MensajesError`. |

Otro caso de duplicación resuelto: cinco métodos de `CafeOrdenApiClient` repetían la construcción de la solicitud HTTP; ahora usan `nuevaSolicitud`.

## 4. Aplicación de la norma (sección 2.3)

El material no indica qué norma le tocó a Lina. Esta tabla **propone ISO/IEC/IEEE 29119 (pruebas)**; si es otra, hay que cambiar los criterios.

| Criterio | Prueba realizada | Resultado | Evidencia |
| :--- | :--- | :--- | :--- |
| Partición de equivalencia y valores límite | `ProductoValidatorTest`: precios válidos, vacíos, cero, negativos y ambiguos | Aprobada | `desktop/src/test/.../ProductoValidatorTest.java` |
| Transición de estados | `EstadoPedidoServiceTest`: 3 transiciones válidas y 13 inválidas | Aprobada | `desktop/src/test/.../EstadoPedidoServiceTest.java` |
| Regresión de defectos | Una prueba para DEF-04 y dos para DEF-05 | Aprobada | `CafeOrdenApiClientTest.java`, `PedidosPanelTest.java` |
| Control de acceso | `test_auth.py` y `SessionServiceTest`: sin token, token falso, rol equivocado, vencimiento y bloqueo | Aprobada | `backend/tests/test_auth.py`, `desktop/src/test/.../SessionServiceTest.java` |
| Prueba de sistema | Recorrido de la sección 2 | Aprobada en web y escritorio | `docs/qa/evidencias_lina/` |

Falta reemplazar las rutas por enlaces de GitHub cuando se suba la rama.

## 5. Datos para las métricas (sección 2.4, para Adrián)

**Pruebas:** escritorio 71/71 (antes 23) y backend 92/92 (antes 35), con 93 % de cobertura en backend. Checkstyle 10.20.1 y Ruff: 0 violaciones.

**Defectos del escritorio**

| ID | Severidad | Fase en que se detectó | Defecto | Estado |
| :--- | :--- | :--- | :--- | :--- |
| DEF-04 | Crítica | Integración | El escritorio no podía cambiar estados ni disponibilidad con el servidor real: Java pedía HTTP/2 y Uvicorn respondía 400. Las pruebas anteriores usaban un servidor simulado y no lo detectaron. | Corregido |
| DEF-05 | Alta | Revisión de código | Al entrar un pedido nuevo, la selección saltaba a otra fila y se podía avanzar el pedido equivocado. | Corregido |
| DEF-07 | Alta | Revisión de código | SQLite no exigía las claves foráneas; un borrado directo dejaba pedidos sin producto. | Corregido |
| DEF-08 | Media | Revisión de seguridad | El nombre de un cliente que empezara por `<html>` se dibujaba como HTML en el escritorio. | Corregido |
| DEF-09 | Baja | Revisión de código | En SQLite se aceptaban nombres repetidos si solo cambiaban las mayúsculas con tilde. | Corregido |
| DEF-06 | Media | Preparación de la entrega | El `pom.xml` no definía clase principal ni incluía Gson, así que su `.jar` no podía abrirse solo. | Corregido; falta confirmar con `mvn verify` |

**Complejidad ciclomática (Lizard)**

| Módulo | Métodos | Promedio | Máxima |
| :--- | ---: | ---: | :--- |
| `model` | 63 | 1,10 | 5, `EstadoPedido.siguiente` |
| `service` | 48 | 1,83 | 9, `CafeOrdenApiClient.parseError` |
| `ui` | 138 | 1,73 | 7, `UsuariosPanel.mostrar` |
| Arranque | 2 | 3,50 | 6, `CafeOrdenDesktopApp.main` |

**Requisitos de Lina:** 7 previstos y 7 terminados.

## 6. Reflexiones profesionales (sección 3.3)

Cada reflexión debe escribirla su autor. Mensaje para pedirlas al grupo:

> Hola, estoy reuniendo las cuatro reflexiones para la sección 3.3. ¿Me mandan la suya en un párrafo de 100 a 150 palabras? Sirve contar qué problema de calidad encontraron en su parte, cómo lo resolvieron y qué harían distinto en un proyecto real.

| Integrante | Reflexión |
| :--- | :--- |
| Lina Niño | Pendiente. Un punto de partida es DEF-04: 23 pruebas aprobadas y, aun así, la función principal fallaba con el servidor real. |
| Janer Hernández | Pendiente |
| Jorge Montes | Pendiente |
| Adrián Polanco | Pendiente |

## 7. Lo que falta que haga Lina

1. Crear una rama, subir estos cambios con su cuenta y pedir revisión a Adrián, porque se agregaron a su API el registro de productos, el inicio de sesión y los permisos.
2. Ejecutar `mvn verify` y repetir la prueba de la sección 2 en su equipo.
3. Revisar en GitHub el trabajo de un compañero.
4. Confirmar su norma y completar los enlaces de la sección 4.
5. En el video: crear y aprobar un usuario, registrar, editar, desactivar y eliminar un producto, avanzar un pedido, explicar DEF-04 y mostrar cómo aplicó la norma.
