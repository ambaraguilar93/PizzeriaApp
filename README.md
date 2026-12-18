# PizzeriaApp — EFT Desarrollo de Aplicaciones Móviles I (PMY2201)

App nativa en **Kotlin + Jetpack Compose** para gestionar los pedidos, clientes, repartos y notificaciones de una pizzería, con una vista para que los clientes consulten sus pedidos.
**Autora:** Ámbar Aguilar · Duoc UC

## Cuentas de demostración

| Rol | Correo | Contraseña |
|---|---|---|
| Personal | `admin@pizzeria.cl` | `Pizza2026` |
| Cliente | `camila@correo.cl` | `Camila2026` |
| Cliente sin cuenta | `diego@correo.cl` | Se crea en "¿Olvidaste tu contraseña o es tu primer acceso?" |

## Requerimientos

| Requerimiento | Implementación (archivos principales) |
|---|---|
| **Autenticación** | Roles personal/cliente. Contraseñas con hash **PBKDF2 + sal**. Bloqueo de 30 s tras 3 fallos. Recuperación con **código de 6 dígitos** (hash, vence en 10 min, un solo uso) por notificación. Todas las pantallas exigen sesión. *(LoginActivity, AutenticacionRepositorioSqlite, Seguridad, SesionActual)* |
| **CRUD** | **Clientes:** crear con preferencias, editar, eliminar (solo sin pedidos). **Pedidos:** crear (pizza, ingredientes, tamaño, entrega, notas), editar, eliminar. Confirmación antes de eliminar. *(PantallaClientes, PantallaPedidos, ConsultaViewModel)* |
| **Organización y filtros** | Categorías por estado con contador, tipo de entrega, "solo hoy", búsqueda por N°, cliente o producto, orden y "Limpiar". Todo combinable. *(Filtros)* |
| **Registro y seguimiento** | Cada creación, cambio de estado, edición (con detalle), asignación de repartidor y aviso queda en `eventos_pedido`. El diálogo de seguimiento muestra etapas con hora + historial y se **actualiza cada 5 s**. *(DialogoSeguimiento, Seguimiento)* |
| **Notificaciones** | 5 condiciones predefinidas (tabla abajo). *(AvisosPedido, ServicioEntrega, Alertas)* |
| **Acceso de clientes** | Pestañas **En curso**, **Historial** (con resumen de compras) y **Promociones**. Solo ve sus pedidos y se actualiza cada 10 s. *(ClienteActivity, ClienteViewModel)* |
| **Interfaz y animaciones** | Material 3: formularios, chips, pestañas, diálogos, tarjetas, logo. Layouts Column/Row/Box/LazyColumn/Scaffold, responsiva. Fade entre pantallas, formularios y pestañas, `animateItem` al filtrar o eliminar, y eventos nuevos con fade. |
| **MVVM y colecciones** | Compose → ViewModel (LiveData) → repositorios (interfaces) → SQLite. `filter`, `map`, `groupBy`, `sortedWith`, `Map`, `Set`, `when`, rangos. |

## Arquitectura

`Activities → View (Compose) ⇄ ViewModel → Repositorio (interfaz) → SQLite`

```
:app   Activities · persistencia/ (SQLite) · componentes/ (Service, avisos, Wi-Fi, CSV) · view/ · viewmodel/
:data  modelo/ · negocio/ (Filtros, Seguimiento, Alertas, Operaciones) · repositorio/ (interfaces)
:utils Validaciones · Formato · Seguridad · Resultado
```

Los ViewModels reciben interfaces, por eso pasar de memoria a SQLite no cambió ninguno. `:data` y `:utils` no dependen de Android.

**Tablas:** `clientes` (correo único) · `pedidos` · `pedido_productos` y `eventos_pedido` (en cascada) · `usuarios` (hash, sal, rol, bloqueo, código). Se pueden ver en *App Inspection → Database Inspector*.

## Notificaciones automáticas

| Condición | Para | Aviso |
|---|---|---|
| Cambio de estado | Cliente | "Listo para retirar", "Entregado"… |
| 70 % del trayecto de reparto | Cliente | "Tu pedido está **por llegar**" + evento en el historial |
| Fin del trayecto | Cliente | "Llegó a destino" + evento en el historial |
| Más de 2 min en cocina (revisión cada 30 s) | Personal | "⚠ Pedido atrasado" + evento en el historial |
| 3, 6, 9… pedidos entregados | Cliente | Promoción de cliente frecuente |
| Inicio de sesión del cliente | Cliente | Promoción del día |

El reparto (30 s) y el límite de cocina (2 min) usan valores de demostración definidos en constantes.

## Reglas de negocio

- En preparación → Listo → En camino → Entregado. Con retiro en local se omite "En camino". Al salir a reparto se asigna el repartidor menos ocupado.
- Editar o cancelar solo antes del reparto. No se elimina un pedido en camino ni un cliente con pedidos.
- Más de 3 pizzas: 10 % de descuento. IVA 19 %.

## Manejo de errores

- `Resultado<T>` + `ejecutarSeguro` en todos los repositorios: la app no se cierra ante un error.
- `require`/`check` con mensajes claros, como "El pedido N° 3 va en camino…" o "Camila Rojas tiene 2 pedido(s) y no se puede eliminar".
- Transacciones (se guarda todo o nada), validación en tiempo real y protección contra doble toque.
- Login: mensaje genérico, intentos restantes y bloqueo. Si no hay permiso de notificaciones, el código llega por Toast.

## Optimización

2 consultas por lectura de pedidos (no una por pedido) · índices · SQLite en modo WAL · acceso en `Dispatchers.IO` · filtros en memoria · sin latencias simuladas · `LazyColumn` con `key` · refresco silencioso · R8 en release.

## Retroalimentación de la semana 8

- **Persistencia local:** ahora con SQLite.
- **Reparto:** los avisos del servicio quedan en el historial, como punto de integración con un sistema de seguimiento real.
- **Versiones:** probado en API 23 y API 34+, incluido el permiso de notificaciones de Android 13.

## Ejecutar

Abrir en Android Studio → ejecutar (API 23+) → aceptar notificaciones → iniciar sesión.
APK: `app/build/outputs/apk/debug/app-debug.apk`. Versiones anteriores: tags `semana-4` … `semana-8`. EFT: rama `eft`.