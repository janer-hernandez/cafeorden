# Control de cambios: versión 1.3

El administrador puede crear cuentas desde la pestaña **Usuarios**. Son **14 archivos modificados**, con 235 líneas agregadas y 19 eliminadas. El detalle está en [`cambios/version-1.3.diff`](cambios/version-1.3.diff). Los cambios de las versiones 1.2 y 1.1 siguen más abajo.

## 1. Qué cambió y por qué

| Cambio | Requisito | Antes (1.2) | Ahora (1.3) |
| :--- | :--- | :--- | :--- |
| Crear cuentas como administrador | RF-18, RF-19 | Había que registrarse en el inicio de sesión y luego aprobar | Botón **Crear usuario** en la pestaña Usuarios, con rol; la cuenta queda activa |
| Botón Aprobar / Quitar acceso | RF-18 | Era el botón principal | Botón secundario, para destacar solo **Crear usuario** |

## 2. Cómo funciona

- Ruta nueva: `POST /api/v1/usuarios`, solo para ADMINISTRADOR. Sin sesión responde 401 y con otro rol, 403.
- Reutiliza `crear_usuario` y sus reglas: nombre único, clave de 10 a 128 caracteres y cifrado scrypt.
- El registro público no cambió: sigue sin permitir elegir rol y queda por aprobar.
- La ventana es la misma del inicio de sesión con un campo más, **Rol**, que propone OPERATIVO.
- La base de datos no cambia.

## 3. Compatibilidad

El escritorio 1.3 necesita la API 1.3 para crear cuentas; con una anterior, el resto funciona igual. La web y la app móvil no usan esta ruta.

## 4. Archivos

| Archivo | Tipo | + | − | Para qué |
| :--- | :--- | ---: | ---: | :--- |
| `README.md` | Modificado | 4 | 4 | Cifras y cómo crear cuentas |
| `backend/app/config.py` | Modificado | 1 | 1 | Versión 1.3.0 |
| `backend/app/routers/usuarios.py` | Modificado | 14 | 1 | `POST /usuarios` |
| `backend/app/schemas.py` | Modificado | 6 | 0 | Datos de la cuenta, con rol |
| `backend/pyproject.toml` | Modificado | 1 | 1 | Versión 1.3.0 |
| `desktop/…/service/CafeOrdenApiClient.java` | Modificado | 8 | 0 | Envía la cuenta nueva |
| `desktop/…/service/SessionService.java` | Modificado | 19 | 0 | Valida antes de enviar |
| `desktop/…/ui/MainWindow.java` | Modificado | 2 | 2 | Entrega la sesión a la pestaña Usuarios |
| `desktop/…/ui/RegistroDialog.java` | Modificado | 26 | 1 | Campo Rol para el administrador |
| `desktop/…/ui/UsuariosPanel.java` | Modificado | 33 | 7 | Botón Crear usuario; selecciona la cuenta nueva |
| `docs/openapi.yaml` | Modificado | 52 | 1 | Operación y datos para crear cuentas |

| Archivo | Tipo | + | − | Para qué |
| :--- | :--- | ---: | ---: | :--- |
| `backend/tests/test_auth.py` | Modificado | 7 | 0 | Pruebas de lo anterior |
| `backend/tests/test_usuarios.py` | Modificado | 39 | 0 | Pruebas de lo anterior |
| `desktop/test/…/service/SessionServiceTest.java` | Modificado | 23 | 1 | Pruebas de lo anterior |

## 5. Líneas modificadas

**`backend/app/config.py`**

- Reemplazadas (antes → ahora): 10 → 10

**`backend/app/routers/usuarios.py`**

- Reemplazadas (antes → ahora): 9 → 9
- Agregadas (ahora): 23-35

**`backend/app/schemas.py`**

- Agregadas (ahora): 44-49

**`backend/pyproject.toml`**

- Reemplazadas (antes → ahora): 3 → 3

**`desktop/…/service/CafeOrdenApiClient.java`**

- Agregadas (ahora): 100-107

**`desktop/…/service/SessionService.java`**

- Agregadas (ahora): 3, 5, 54-70

**`desktop/…/ui/MainWindow.java`**

- Reemplazadas (antes → ahora): 115-116 → 115-116

**`desktop/…/ui/RegistroDialog.java`**

- Reemplazadas (antes → ahora): 9 → 11-12
- Agregadas (ahora): 3, 6, 19, 21, 23-26, 29, 36-46, 54-57

**`desktop/…/ui/UsuariosPanel.java`**

- Reemplazadas (antes → ahora): 18 → 20, 26 → 29, 38 → 41-45, 64 → 75-79, 68 → 83-84, 76-77 → 93-94
- Agregadas (ahora): 6, 16, 26, 47, 54-55, 62, 86, 96, 121-128

---

# Versión 1.2

Ajusta la versión 1.1 a la ERS 0.3, que se recibió después. Son **2 archivos nuevos y 20 modificados**, con 375 líneas agregadas y 30 eliminadas. El detalle está en [`cambios/version-1.2.diff`](cambios/version-1.2.diff). Los cambios de la versión 1.1 siguen más abajo.

## 1. Qué cambió y por qué

| Cambio | Requisito | Antes (1.1) | Ahora (1.2) |
| :--- | :--- | :--- | :--- |
| Desactivar producto | RF-07, RN-01 | Se trataba igual que "agotado" | Estado propio: sale del catálogo, no se puede pedir y conserva su historial |
| Detalle del pedido | RF-15 | Ítems resumidos en la tabla | Ventana con cliente, notas, productos, cantidades y total |
| Aviso al eliminar un producto con pedidos | RF-07 | Sugería marcarlo como agotado | Sugiere desactivarlo |

RN-01 habla de productos "desactivados o no disponibles", es decir, dos estados distintos. Por eso se corrigió la interpretación anterior.

## 2. Código reemplazado

**`backend/app/services.py`, al crear un pedido:**

```python
# Antes
if not producto.disponible:

# Ahora
if not (producto.activo and producto.disponible):
```

**`backend/app/services.py`, al listar el catálogo:**

```python
# Ahora (nuevo)
if not incluir_inactivos:
    stmt = stmt.where(Producto.activo.is_(True))
```

El catálogo sigue siendo público. Pedir los desactivados exige sesión de administrador, que comprueba `permiso_ver_inactivos` en `seguridad.py`.

**`CafeOrdenApiClient.java`:** `listarProductos` ahora pide `?incluir_inactivos=true`, porque el administrador necesita verlos para reactivarlos.

## 3. Base de datos

- `productos` tiene una columna nueva, `activo BOOLEAN NOT NULL DEFAULT TRUE`. Se agrega sola al iniciar la API y los productos existentes quedan activos.
- Se probó con la base PostgreSQL de la versión 1.1: conservó sus 10 productos.
- La respuesta de productos incluye el campo `activo`. La web y la app móvil lo ignoran, así que no hay que modificarlas.

## 4. Archivos

| Archivo | Tipo | + | − | Para qué |
| :--- | :--- | ---: | ---: | :--- |
| `.github/workflows/ci.yml` | Modificado | 1 | 1 | El contrato pasa de 10 a 11 rutas |
| `README.md` | Modificado | 3 | 3 | Cifras de pruebas y rutas |
| `backend/app/config.py` | Modificado | 1 | 1 | Versión 1.2.0 |
| `backend/app/database.py` | Modificado | 8 | 7 | Agrega `activo` también a `productos` |
| `backend/app/models.py` | Modificado | 1 | 0 | Columna `activo` en `productos` |
| `backend/app/routers/productos.py` | Modificado | 22 | 3 | `PATCH /productos/{id}/activo` |
| `backend/app/schemas.py` | Modificado | 9 | 0 | Campo `activo` y su cambio |
| `backend/app/seguridad.py` | Modificado | 14 | 1 | Solo un administrador ve los desactivados |
| `backend/app/services.py` | Modificado | 14 | 2 | Desactivar; ocultar y no vender inactivos |
| `backend/pyproject.toml` | Modificado | 1 | 1 | Versión 1.2.0 |
| `desktop/…/model/Producto.java` | Modificado | 9 | 0 | Campo `activo` |
| `desktop/…/service/CafeOrdenApiClient.java` | Modificado | 17 | 2 | `cambiarActivo` y lista con desactivados |
| `desktop/…/ui/DetallePedidoDialog.java` | Nuevo | 121 | 0 | Ventana con el detalle del pedido |
| `desktop/…/ui/MensajesError.java` | Modificado | 2 | 1 | Mensajes largos en varias líneas |
| `desktop/…/ui/PedidosPanel.java` | Modificado | 9 | 0 | Botón Ver detalle |
| `desktop/…/ui/ProductosPanel.java` | Modificado | 27 | 3 | Botón Desactivar y estado Desactivado |
| `docs/openapi.yaml` | Modificado | 53 | 1 | Ruta y campo `activo` |

| Archivo | Tipo | + | − | Para qué |
| :--- | :--- | ---: | ---: | :--- |
| `backend/tests/test_auth.py` | Modificado | 2 | 0 | Pruebas de lo anterior |
| `backend/tests/test_productos.py` | Modificado | 23 | 0 | Pruebas de lo anterior |
| `backend/tests/test_usuarios.py` | Modificado | 15 | 3 | Pruebas de lo anterior |
| `desktop/test/…/CafeOrdenApiClientTest.java` | Modificado | 3 | 1 | Pruebas de lo anterior |
| `desktop/test/…/ui/DetallePedidoDialogTest.java` | Nuevo | 20 | 0 | Pruebas de lo anterior |

## 5. Líneas modificadas

**`.github/workflows/ci.yml`**

- Reemplazadas (antes → ahora): 43 → 43

**`backend/app/config.py`**

- Reemplazadas (antes → ahora): 10 → 10

**`backend/app/database.py`**

- Reemplazadas (antes → ahora): 59-65 → 59-66

**`backend/app/models.py`**

- Agregadas (ahora): 71

**`backend/app/routers/productos.py`**

- Reemplazadas (antes → ahora): 1 → 1, 14 → 15, 26 → 28-30
- Agregadas (ahora): 9, 24, 93-107

**`backend/app/schemas.py`**

- Agregadas (ahora): 86, 114-121

**`backend/app/seguridad.py`**

- Reemplazadas (antes → ahora): 10 → 10
- Agregadas (ahora): 174-186

**`backend/app/services.py`**

- Reemplazadas (antes → ahora): 138 → 141, 213 → 225
- Agregadas (ahora): 63, 67-68, 170-178

**`backend/pyproject.toml`**

- Reemplazadas (antes → ahora): 3 → 3

**`desktop/…/model/Producto.java`**

- Agregadas (ahora): 18, 85-92

**`desktop/…/service/CafeOrdenApiClient.java`**

- Reemplazadas (antes → ahora): 119 → 119, 125 → 125
- Agregadas (ahora): 210-224

**`desktop/…/ui/MensajesError.java`**

- Reemplazadas (antes → ahora): 32 → 32-33

**`desktop/…/ui/PedidosPanel.java`**

- Agregadas (ahora): 23, 43, 77-82, 197

**`desktop/…/ui/ProductosPanel.java`**

- Reemplazadas (antes → ahora): 23-24 → 23, 144 → 148
- Agregadas (ahora): 36, 65-68, 160-166, 181-182, 215-225


---

# Versión 1.1

Compara la versión 1.0, entregada el 30 de diciembre de 2026 con inicio de sesión y roles, con la versión 1.1 del mismo día. Son **11 archivos nuevos y 32 modificados**, con 1665 líneas agregadas y 195 eliminadas. El detalle completo, línea por línea, está en [`cambios/version-1.1.diff`](cambios/version-1.1.diff).

No se tocaron `web/`, `public/` ni `mobile/`. Los números de línea se calcularon comparando ambas versiones; cambian si alguien edita los archivos después.

## 1. Funciones nuevas

| Función | Escritorio | API | Base de datos |
| :--- | :--- | :--- | :--- |
| Crear usuario | `RegistroDialog` | `POST /auth/registro` | Inserta en `usuarios` con `activo = false` |
| Aprobar, quitar acceso o cambiar rol | `UsuariosPanel` | `PATCH /usuarios/{id}` | Actualiza `usuarios` y borra sus `sesiones` |
| Eliminar usuario | `UsuariosPanel` | `DELETE /usuarios/{id}` | Borra de `sesiones` y `usuarios` |
| Editar producto | `ProductoDialog` | `PUT /productos/{id}` | Actualiza `productos` |
| Eliminar producto | `ProductosPanel` | `DELETE /productos/{id}` | Borra de `productos` si no está en `pedido_items` |

## 2. Archivos de la aplicación

| Archivo | Tipo | + | − | Para qué |
| :--- | :--- | ---: | ---: | :--- |
| `.github/workflows/ci.yml` | Modificado | 1 | 1 | El contrato pasa de 6 a 10 rutas |
| `README.md` | Modificado | 4 | 3 | Primer administrador y cifras |
| `backend/app/config.py` | Modificado | 1 | 1 | Versión 1.1.0 |
| `backend/app/database.py` | Modificado | 23 | 3 | Exige claves foráneas en SQLite y agrega la columna `activo` a bases anteriores |
| `backend/app/exceptions.py` | Modificado | 10 | 0 | Respuesta uniforme ante errores inesperados |
| `backend/app/main.py` | Modificado | 2 | 1 | Conecta las rutas de usuarios |
| `backend/app/models.py` | Modificado | 1 | 0 | Columna `activo` en `usuarios` |
| `backend/app/routers/auth.py` | Modificado | 16 | 3 | `POST /auth/registro` |
| `backend/app/routers/productos.py` | Modificado | 33 | 2 | `PUT` y `DELETE /productos/{id}` |
| `backend/app/routers/usuarios.py` | Nuevo | 43 | 0 | `GET`, `PATCH` y `DELETE` de usuarios |
| `backend/app/schemas.py` | Modificado | 34 | 3 | Datos de registro, usuario y edición; precio máximo |
| `backend/app/seguridad.py` | Modificado | 11 | 1 | Una cuenta inactiva no entra ni usa un token |
| `backend/app/services.py` | Modificado | 68 | 20 | Editar y eliminar producto; nombre único con tildes; funciones comunes |
| `backend/app/usuarios.py` | Modificado | 115 | 18 | Registro, aprobación, rol y eliminación de cuentas; reglas de clave |
| `backend/pyproject.toml` | Modificado | 1 | 1 | Versión 1.1.0 |
| `desktop/…/model/ProductoNuevo.java` | Modificado | 5 | 2 | `disponible` opcional para no enviarlo al editar |
| `desktop/…/model/Usuario.java` | Nuevo | 7 | 0 | Datos de una cuenta |
| `desktop/…/service/CafeOrdenApiClient.java` | Modificado | 73 | 0 | Seis llamadas nuevas a la API |
| `desktop/…/service/CredencialesValidator.java` | Nuevo | 44 | 0 | Reglas del formulario de registro |
| `desktop/…/service/PermissionPolicy.java` | Modificado | 4 | 0 | Permiso para ver Usuarios |
| `desktop/…/service/ProductoValidator.java` | Modificado | 6 | 2 | Precio máximo y edición sin disponibilidad |
| `desktop/…/service/SessionService.java` | Modificado | 14 | 0 | Registro de cuentas |
| `desktop/…/ui/Estilo.java` | Modificado | 26 | 2 | Datos siempre como texto, campo con etiqueta, foco visible |
| `desktop/…/ui/FormularioDialog.java` | Nuevo | 115 | 0 | Base común: valida, envía y conserva lo escrito si falla |
| `desktop/…/ui/LoginWindow.java` | Modificado | 13 | 0 | Botón Crear usuario |
| `desktop/…/ui/MainWindow.java` | Modificado | 13 | 2 | Agrega la pestaña Usuarios |
| `desktop/…/ui/MensajesError.java` | Modificado | 9 | 0 | Confirmación con Cancelar por defecto |
| `desktop/…/ui/ProductoDialog.java` | Modificado | 56 | 84 | El mismo formulario registra y edita |
| `desktop/…/ui/ProductosPanel.java` | Modificado | 59 | 35 | Botones Editar y Eliminar |
| `desktop/…/ui/RegistroDialog.java` | Nuevo | 38 | 0 | Ventana Crear usuario |
| `desktop/…/ui/Tarea.java` | Nuevo | 34 | 0 | Operaciones de red en segundo plano |
| `desktop/…/ui/UsuariosPanel.java` | Nuevo | 132 | 0 | Pestaña Usuarios |
| `docs/openapi.yaml` | Modificado | 242 | 1 | Contrato de las operaciones nuevas |

## 3. Pruebas

| Archivo | Tipo | + | − | Para qué |
| :--- | :--- | ---: | ---: | :--- |
| `backend/tests/test_auth.py` | Modificado | 6 | 9 | Pruebas de lo anterior |
| `backend/tests/test_contrato.py` | Nuevo | 35 | 0 | Pruebas de lo anterior |
| `backend/tests/test_productos.py` | Modificado | 84 | 0 | Pruebas de lo anterior |
| `backend/tests/test_usuarios.py` | Nuevo | 160 | 0 | Pruebas de lo anterior |
| `desktop/test/…/CafeOrdenApiClientTest.java` | Modificado | 54 | 0 | Pruebas de lo anterior |
| `desktop/test/…/ProductoValidatorTest.java` | Modificado | 1 | 1 | Pruebas de lo anterior |
| `desktop/test/…/service/CredencialesValidatorTest.java` | Nuevo | 35 | 0 | Pruebas de lo anterior |
| `desktop/test/…/service/SessionServiceTest.java` | Modificado | 2 | 0 | Pruebas de lo anterior |
| `desktop/test/…/ui/PedidosPanelTest.java` | Modificado | 14 | 0 | Pruebas de lo anterior |
| `desktop/test/…/ui/ProductoDialogTest.java` | Nuevo | 21 | 0 | Pruebas de lo anterior |

## 4. Código reemplazado: antes y ahora

### 4.1 Eliminar un producto no estaba implementado

No era un error de la pantalla: no había botón, método en el cliente ni ruta en la API. Ahora existe en las tres capas. Esta es la regla central, en `backend/app/services.py`:

```python
# Ahora (nuevo)
if db.scalar(select(PedidoItem.id).where(PedidoItem.producto_id == producto_id).limit(1)):
    raise _error_producto_con_pedidos(nombre)
db.delete(producto)
```

### 4.2 SQLite no protegía las relaciones

SQLite ignora las claves foráneas si no se activan en cada conexión. Un borrado directo habría dejado pedidos apuntando a productos inexistentes. Se agregó en `backend/app/database.py`:

```python
# Ahora (nuevo)
@event.listens_for(Engine, "connect")
def _exigir_claves_foraneas(conexion, _registro):
    if isinstance(conexion, sqlite3.Connection):
        conexion.execute("PRAGMA foreign_keys = ON")
```

### 4.3 El nombre único fallaba con tildes en SQLite

`lower()` de SQLite no convierte `É` en `é`, así que aceptaba "Café" y "CAFÉ" como productos distintos.

```python
# Antes
existente = db.scalar(
    select(Producto.id).where(func.lower(Producto.nombre) == func.lower(payload.nombre))
)

# Ahora
for producto_id, existente in db.execute(select(Producto.id, Producto.nombre)):
    if producto_id != excepto_id and existente.casefold() == nombre.casefold():
        raise _error_producto_duplicado(nombre)
```

`excepto_id` permite que un producto conserve su propio nombre al editarlo.

### 4.4 Una cuenta inactiva no debe entrar

Se agregó en `backend/app/seguridad.py`, después de comprobar la clave. Va en ese orden para no revelar a un extraño que la cuenta existe.

```python
# Ahora (nuevo)
if not usuario.activo:
    raise CafeOrdenError(code="CUENTA_INACTIVA", ...)
```

La consulta de `usuario_actual` también exige `Usuario.activo`, de modo que un token ya entregado deja de servir.

### 4.5 El formulario perdía los datos si la API los rechazaba

Antes el diálogo se cerraba y después se enviaba. Con un nombre repetido, había que escribir todo de nuevo.

```java
// Antes (ProductosPanel)
new ProductoDialog(categorias).solicitar(this).ifPresent(this::enviarProducto);

// Ahora: el diálogo envía y solo se cierra si la API aceptó
Producto resultado = new ProductoDialog(categorias, original, guardado)
        .mostrar(SwingUtilities.getWindowAncestor(this));
```

### 4.6 `disponible` pasó de `boolean` a `Boolean`

En `ProductoNuevo.java`. Al editar vale `null` y Gson no lo envía. Así, editar nunca cambia por accidente si el producto está agotado.

### 4.7 Los datos se interpretaban como HTML

Swing dibuja como HTML cualquier texto que empiece por `<html>`. El nombre del cliente llega desde la web pública, así que alguien podía alterar la pantalla o hacer que cargara imágenes externas. Se agregó en `Estilo.java`:

```java
// Ahora (nuevo), aplicado a las celdas y listas
componente.putClientProperty("html.disable", Boolean.TRUE);
```

## 5. Código eliminado

| Qué se quitó | Dónde estaba | Por qué |
| :--- | :--- | :--- |
| `enviarProducto` y su `SwingWorker` | `ProductosPanel.java` | Lo reemplaza `FormularioDialog`, que envía sin perder lo escrito |
| `solicitar`, `crearContenido`, `aceptar` y `agregarCampo` | `ProductoDialog.java` | Pasaron a `FormularioDialog` y `Estilo` para que el registro de usuarios no los duplicara |
| Búsqueda repetida del producto por id | `services.py` | Quedó una sola vez en `_obtener_producto` |
| `ValueError` en las reglas de cuentas | `usuarios.py` | Ahora son `DomainError`, que la API convierte en una respuesta clara |
| Prueba `test_crear_usuario_rechaza_clave_corta_y_repetido` | `test_auth.py` | La reemplazan casos más completos en `test_usuarios.py` |

## 6. Cambios en la base de datos

- **Tabla modificada:** `usuarios` tiene una columna nueva, `activo BOOLEAN NOT NULL DEFAULT TRUE`.
- **Migración automática:** al iniciar, la API agrega la columna si falta. Las cuentas existentes quedan activas y no se borra nada. Se probó con una base PostgreSQL y una SQLite creadas sin la columna.
- **Consultas nuevas:** editar y eliminar en `productos`; contar, listar, actualizar y eliminar en `usuarios`; buscar en `pedido_items` antes de eliminar.
- **Sin cambios:** `productos`, `pedidos`, `pedido_items` y `sesiones`. No hay procedimientos almacenados.

## 7. Líneas modificadas por archivo

Los archivos nuevos no aparecen porque todas sus líneas son nuevas.

**`.github/workflows/ci.yml`**

- Reemplazadas (antes → ahora): 43 → 43

**`backend/app/config.py`**

- Reemplazadas (antes → ahora): 10 → 10

**`backend/app/database.py`**

- Reemplazadas (antes → ahora): 6 → 7, 42 → 50, 45 → 53-65
- Agregadas (ahora): 4, 16-22

**`backend/app/exceptions.py`**

- Agregadas (ahora): 73-82

**`backend/app/main.py`**

- Reemplazadas (antes → ahora): 12 → 12
- Agregadas (ahora): 45

**`backend/app/models.py`**

- Agregadas (ahora): 42

**`backend/app/routers/auth.py`**

- Reemplazadas (antes → ahora): 1 → 1, 6 → 6, 9 → 9
- Agregadas (ahora): 12-24

**`backend/app/routers/productos.py`**

- Reemplazadas (antes → ahora): 1 → 1, 8 → 8-13
- Agregadas (ahora): 45-70

**`backend/app/schemas.py`**

- Reemplazadas (antes → ahora): 64-65 → 90-91, 72 → 98-103
- Agregadas (ahora): 8-9, 42-65

**`backend/app/seguridad.py`**

- Reemplazadas (antes → ahora): 135 → 141-145
- Agregadas (ahora): 98-103

**`backend/app/services.py`**

- Reemplazadas (antes → ahora): 11 → 11, 83-89 → 83-87, 91-92 → 89-102, 96 → 106, 98 → 108, 109-116 → 164
- Agregadas (ahora): 111-155

**`backend/app/usuarios.py`**

- Reemplazadas (antes → ahora): 1 → 1, 3 → 3, 11 → 12-13, 22 → 29-47, 24 → 49-61, 31-36 → 68-73, 38-39 → 75-76, 49-50 → 144-147, 52 → 149, 76-77 → 173-174
- Agregadas (ahora): 9, 17, 19, 24-26, 78-127, 130-137

**`backend/pyproject.toml`**

- Reemplazadas (antes → ahora): 3 → 3

**`desktop/…/model/ProductoNuevo.java`**

- Reemplazadas (antes → ahora): 7 → 7-10, 14 → 17

**`desktop/…/service/CafeOrdenApiClient.java`**

- Agregadas (ahora): 8, 10, 33, 95-101, 147-209

**`desktop/…/service/PermissionPolicy.java`**

- Agregadas (ahora): 16-19

**`desktop/…/service/ProductoValidator.java`**

- Reemplazadas (antes → ahora): 27 → 28, 32 → 33
- Agregadas (ahora): 14, 68-70

**`desktop/…/service/SessionService.java`**

- Agregadas (ahora): 38-51

**`desktop/…/ui/Estilo.java`**

- Reemplazadas (antes → ahora): 71 → 72
- Agregadas (ahora): 46, 119-126, 131-138, 159-164, 166, 204
- Eliminadas (antes): 140

**`desktop/…/ui/LoginWindow.java`**

- Agregadas (ahora): 47-49, 73-81, 83

**`desktop/…/ui/MainWindow.java`**

- Reemplazadas (antes → ahora): 65 → 65, 100 → 100-101
- Agregadas (ahora): 113-122

**`desktop/…/ui/MensajesError.java`**

- Agregadas (ahora): 20-28

**`desktop/…/ui/ProductoDialog.java`**

- Reemplazadas (antes → ahora): 5-9 → 7, 11-12 → 9, 24 → 15, 26 → 17, 32-33 → 23-24, 35 → 26-42, 41-61 → 47-48, 63-100 → 50-56, 104-109 → 60-81
- Agregadas (ahora): 3, 5
- Eliminadas (antes): 15-18, 20-21, 39

**`desktop/…/ui/ProductosPanel.java`**

- Reemplazadas (antes → ahora): 23 → 23-24, 34 → 35, 39 → 41, 48 → 50, 52 → 54, 73 → 82, 115-117 → 125-127, 145 → 155, 156 → 166, 174 → 195-201, 177-191 → 204-215, 193-197 → 217-221, 225 → 249
- Agregadas (ahora): 18, 37, 58-61, 65-68, 87, 168-169, 181-189
- Eliminadas (antes): 4, 57

