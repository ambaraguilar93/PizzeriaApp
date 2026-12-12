# PizzeriaApp — Semana 8: Aplicando Android UI y conceptos adicionales

Aplicación Android en Kotlin para gestionar clientes, productos, pedidos y repartos de una pizzería. Esta semana incorpora
**varias Activities con intents explícitos**, los componentes **Service, Broadcast Receiver y Content Provider**,
**intents implícitos con intent filter**, **validación en tiempo real** y **pruebas de UI con Compose**, manteniendo la arquitectura MVVM de la semana 7.

## Resumen de la semana 8

| Requerimiento | Implementación | Dónde está |
|---|---|---|
| Activities e intents explícitos | `MainActivity` (Inicio, Clientes, Productos), `PedidosActivity` (listado y nuevo pedido) y `RepartidoresActivity` (repartos), conectadas con intents explícitos que llevan la pantalla destino como extra. | `MainActivity.kt`, `PedidosActivity.kt`, `RepartidoresActivity.kt`, `Navegacion.kt` |
| Service | `ServicioEntrega`: servicio en primer plano que simula el reparto y notifica "va en camino" y "llegó a destino", aunque la app esté minimizada. | `componentes/ServicioEntrega.kt`, `componentes/Notificaciones.kt` |
| Broadcast Receiver | `ReceptorWifi`: escucha los cambios de red con un `IntentFilter`, avisa al conectarse o desconectarse del Wi-Fi y, al reconectar, actualiza el resumen. | `componentes/ReceptorWifi.kt` |
| Content Provider | `FileProvider` que exporta los pedidos a CSV con permiso temporal de solo lectura. | `componentes/ExportadorPedidos.kt`, `res/xml/rutas_exportacion.xml` |
| Intent implícito | **Compartir** pedido (`ACTION_SEND` + `text/plain`) y **Exportar CSV** (`ACTION_SEND` + `text/csv`). | `Navegacion.kt`, `componentes/ExportadorPedidos.kt` |
| Intent filter | El enlace `pizzeriaapp://pedido/N` abre `PedidosActivity` en el pedido N y lo destaca. | `AndroidManifest.xml`, `Navegacion.kt` |
| Interfaz | Pantalla principal con logo, resumen y accesos, validación en tiempo real, cancelación de pedidos, repartidores, diseño responsivo. | `view/` |
| Pruebas | 37 unitarias, 8 instrumentadas (UI con Compose e integración del Content Provider) y 16 manuales. | `app/src/test`, `app/src/androidTest` |

## Arquitectura

```mermaid
%%{init: {"flowchart": {"wrappingWidth": 520}}}%%
flowchart TB
    A["<b>ACTIVITIES</b> · :app<br/>MainActivity · PedidosActivity · RepartidoresActivity<br/><i>intents explícitos entre ellas · intent filter pizzeriaapp://pedido/N</i>"]
    V["<b>VIEW</b> · :app/view<br/>PantallaResumen · PantallaClientes · PantallaRegistroCliente<br/>PantallaNuevoPedido · PantallaPedidos · PantallaProductos<br/>PantallaRepartidores · MenuPrincipal"]
    VM["<b>VIEWMODEL</b> · :app/viewmodel<br/>MainViewModel · RegistroViewModel · ConsultaViewModel<br/>RepartidoresViewModel"]
    C["<b>COMPONENTES</b> · :app/componentes<br/>ServicioEntrega (Service) · ReceptorWifi (Broadcast Receiver)<br/>ExportadorPedidos + FileProvider (Content Provider) · Notificaciones"]
    R["<b>MODEL</b> · :data/repositorio<br/>Interfaces + implementaciones Local<br/>Cliente · Pedido · Producto · Repartidor"]
    M["<b>MODEL</b> · :data/modelo · :data/negocio · :utils<br/>Entidades · Operaciones · ExportacionCsv · TextoPedido<br/>Validaciones · Formato · Resultado"]

    A -->|"setContent"| V
    V <-->|"acciones ↓ · estado LiveData ↑"| VM
    A -->|"inicia / registra"| C
    VM -->|"suspend fun → Resultado"| R
    R -->|"usa"| M
    C -->|"usa"| M

    classDef act fill:#FCE8E6,stroke:#D9776B,color:#1b1b1b
    classDef vista fill:#E8F1FB,stroke:#6E9FD8,color:#1b1b1b
    classDef vmodel fill:#EAF6EC,stroke:#6DB37A,color:#1b1b1b
    classDef comp fill:#F3E8FB,stroke:#9C6FC2,color:#1b1b1b
    classDef modelo fill:#FDF3E3,stroke:#D9A441,color:#1b1b1b
    class A act
    class V vista
    class VM vmodel
    class C comp
    class R,M modelo
```

- **Las Activities** solo conectan: crean la interfaz, inician los componentes y abren otras Activities.
- **Los ViewModels no conocen Android** (no reciben `Context`): `ConsultaViewModel.avanzarEstado()` solo *avisa* que un pedido salió a reparto, y `PedidosActivity` inicia el Service.
- **La lógica pura está en `:data` y `:utils`** (CSV, texto para compartir, validaciones), por eso se prueba sin emulador.

## Activities e intents

- Todos los intents explícitos se crean en `intentPara(context, pantalla)` (`Navegacion.kt`), con el extra `EXTRA_PANTALLA`. El menú desplegable funciona igual desde cualquier Activity.
- Al volver a `MainActivity` se usan `FLAG_ACTIVITY_CLEAR_TOP` + `SINGLE_TOP`: se reutiliza la existente, que recibe la pantalla en `onNewIntent`.
- **Compartir pedido:** `ACTION_SEND` + `text/plain` con `EXTRA_SUBJECT` y `EXTRA_TEXT`, Android muestra las apps que reciben texto. El texto incluye el enlace del pedido.
- **Intent filter:** `PedidosActivity` (`exported="true"`) declara `VIEW`, `DEFAULT`, `BROWSABLE` y `<data scheme="pizzeriaapp" host="pedido">`. `idPedidoDelEnlace()` valida el enlace, si el pedido no existe muestra *"Error: no existe el pedido N° 99."* y un enlace mal formado se ignora.
- **Repartidores (versión mínima):** 2 repartidores fijos. Al pasar de "Listo" a "En camino" se asigna el que tenga menos pedidos en camino (`elegirRepartidor`). Un pedido solo se puede **cancelar** antes de salir a reparto.

## Componentes de Android

### Service: `ServicioEntrega`

1. Al pasar un pedido a "En camino", `PedidosActivity` llama a `ServicioEntrega.iniciar(...)` con id, cliente y repartidor como extras.
2. El servicio pasa a **primer plano** (`startForeground`, tipo `dataSync`) con la notificación fija "Repartos en curso" y publica **"Pedido N° X va en camino"**.
3. Una corrutina espera 15 s y reemplaza el aviso por **"Pedido N° X llegó a destino"**. Atiende varios pedidos a la vez.
4. Sin repartos en curso, se detiene solo (`stopForeground` + `stopSelf`).

El servicio **no marca el pedido como "Entregado"** (lo confirma el usuario), así la lista siempre coincide con los datos.
Las notificaciones usan `NotificationCompat` (minSdk 23), el canal se crea en Android 8+ y el permiso `POST_NOTIFICATIONS` se pide al abrir la app, si se rechaza, la app funciona sin avisos.

### Broadcast Receiver: `ReceptorWifi`

- Se registra **en código** (`RECEIVER_NOT_EXPORTED`), porque desde Android 7 los cambios de conexión no llegan a receptores del Manifest.
- Un `DefaultLifecycleObserver` lo registra en `onStart` y lo quita en `onStop`, sin fugas de memoria. La extensión `escucharWifi { }` lo reutiliza en dos Activities.
- Escucha `CONNECTIVITY_ACTION` y `WIFI_STATE_CHANGED_ACTION`, toma el estado inicial al registrarse y avisa **solo ante un cambio real**.

### Content Provider: `FileProvider`

1. `pedidosACsv()` arma el CSV con separador `;` (Excel en español usa la coma para decimales).
2. `generarArchivo()` lo escribe en `cache/exportaciones/pedidos.csv` (con BOM para las tildes) y obtiene una URI `content://` en vez de la ruta real.
3. `compartir()` lo envía con `ACTION_SEND` y el selector de apps.

## Configuración y permisos (`AndroidManifest.xml`)

| Elemento | Para qué |
|---|---|
| `POST_NOTIFICATIONS` | Notificaciones del Service (Android 13+, se pide en tiempo de ejecución). |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_DATA_SYNC` | Servicio en primer plano (el tipo es obligatorio desde Android 14). |
| `ACCESS_NETWORK_STATE` | Consultar la red desde `ReceptorWifi` (permiso normal). |
| `<service exported="false">` | Solo esta app puede iniciar el servicio. |
| `<provider exported="false">` | Ninguna app puede leer el provider por su cuenta. |
| `grantUriPermissions="true"` + `FLAG_GRANT_READ_URI_PERMISSION` | Solo la app elegida recibe permiso **temporal**, de **solo lectura** y **solo para ese archivo**. |
| `rutas_exportacion.xml` (`cache-path exportaciones/`) | Solo se comparten archivos de esa carpeta. |
| `PedidosActivity exported="true"` + `<intent-filter>` | Recibir el enlace `pizzeriaapp://pedido/N`. `RepartidoresActivity` queda `exported="false"`. |

## Interfaz de usuario

- **Pantalla principal:** logo vectorial, resumen (clientes, pedidos, último cliente), accesos a las Activities y últimos pedidos, en horizontal, **dos columnas**.
- **Registrar cliente:** cada campo se valida mientras se escribe. **Guardar** se activa solo con los 4 datos válidos.
- **Nuevo pedido:** **Crear pedido** se activa con un cliente y al menos un producto, el texto de ayuda indica qué falta. Notas con máximo de 100 caracteres.
- Las reglas son funciones puras en `:utils`. El repositorio **sigue validando** como respaldo y revisa lo que la pantalla no sabe (correo ya registrado).
- **Pedidos:** avanzar, cancelar, compartir y exportar, cada botón aparece solo si la acción es posible.
- **Responsividad:** formularios centrados con ancho máximo de 600 dp, el estado se conserva al girar (`rememberSaveable` y ViewModels).

## Mejoras según la retroalimentación de la semana 7

> Revisar cómo responde la app ante **errores inesperados de acceso a datos** y ampliar las pruebas a la **interfaz de usuario**.

1. **Errores en las lecturas:** ahora devuelven `Resultado<List<…>>` envuelto en `ejecutarSeguro`, que convierte cualquier excepción en `Resultado.Error` (y relanza `CancellationException`). Ante un error, la carga se apaga y se muestra el mensaje con `MensajeEstado`.
2. **Pruebas de interfaz:** pruebas instrumentadas con Compose UI Test para el registro y la lista de pedidos, y una prueba de integración del Content Provider.

## Estructura del proyecto

```
:app   com.miempresa.pizzeriaapp
        ├─ MainActivity.kt / PedidosActivity.kt / RepartidoresActivity.kt
        ├─ Navegacion.kt              Intents explícitos e implícitos, lectura del enlace
        ├─ componentes/               ServicioEntrega, ReceptorWifi, ExportadorPedidos, Notificaciones
        ├─ view/                      Pantallas (Composables)            → View
        ├─ viewmodel/                 Main, Registro, Consulta, Repartidores → ViewModel
        ├─ Dependencias.kt            Repositorios compartidos
        test/ · androidTest/          Pruebas unitarias · UI e integración
:data  modelo/ · negocio/ · repositorio/   (interfaces + implementaciones Local)
:utils Validaciones, Formato, Resultado
```

`:app → :data, :utils` y `:data → :utils`. `:data` y `:utils` no dependen de Android. Los datos están **en memoria** y se reinician al cerrar la app.

## Pruebas automatizadas

**Unitarias** (`.\gradlew :app:testDebugUnitTest`): **37 de 37 (100 %)**.

| Clase | Qué verifica | N° |
|---|---|---|
| `ValidacionesTest` *(nueva)* | Validación en tiempo real: vacío, formato inválido y datos válidos. | 7 |
| `PedidoTest` *(nueva)* | Cancelación según estado, estados finales y reparto sin repartidor. | 5 |
| `ExportacionTest` *(nueva)* | Filas del CSV, campos con `;` y texto para compartir. | 4 |
| `ConsultaViewModelTest` | Avanzar y cancelar pedidos, salir a reparto avisa para iniciar el Service. | 8 |
| `MainViewModelTest` | Resumen, título durante la carga, botón atrás y error de lectura. | 4 |
| `RegistroViewModelTest` | Registro, totales en vivo y error al cargar. | 4 |
| `IntegracionTest` | ViewModels con los repositorios reales compartidos. | 3 |
| `ResultadoTest` | Errores inesperados y cancelación de corrutinas. | 2 |

**Instrumentadas** (`.\gradlew :app:connectedDebugAndroidTest`): **8 de 8 (100 %)**.

| Clase | Qué verifica | N° |
|---|---|---|
| `PantallaRegistroClienteTest` (UI) | Guardar desactivado al inicio, error en vivo y envío con datos válidos. | 3 |
| `PantallaPedidosTest` (UI) | Botones según el estado y Compartir con el pedido correcto. | 3 |
| `ExportadorPedidosTest` (integración) | El CSV se lee por la URI `content://` con el `ContentResolver`. | 1 |
| `ExampleInstrumentedTest` | Contexto y paquete de la app. | 1 |

## Pruebas manuales

Emulador **Medium Phone API 37.0**. Todas resultaron ✅. (Si PowerShell no reconoce `adb`: `Set-Alias adb "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"`.)

| # | Prueba | Resultado esperado |
|---|---|---|
| 1 | Abrir la app por primera vez | Permiso de notificaciones, Inicio con logo, resumen y accesos |
| 2 | Girar en Inicio | Dos columnas en horizontal, una en vertical |
| 3 | Inicio → Pedidos / Repartidores | Se abren sus Activities, la flecha vuelve a Inicio |
| 4 | Menú de Pedidos → Clientes | Vuelve a `MainActivity` en Clientes, sin duplicarla |
| 5 | Cancelar un pedido en preparación | Pasa a "Cancelado" y sus botones desaparecen |
| 6 | Avanzar a "En camino" | Se asigna repartidor y aparece "va en camino" |
| 7 | Minimizar y esperar 15 s | Cambia a "llegó a destino" y el servicio se detiene |
| 8 | Apagar y encender el Wi-Fi | Mensajes de desconexión y conexión, se recarga el resumen |
| 9 | Exportar CSV | Selector con `pedidos.csv`, `adb shell run-as … cat` muestra el contenido |
| 10 | `adb shell content read` sobre la URI | `SecurityException: Permission Denial` |
| 11 | Compartir un pedido | Selector con el texto y el enlace del pedido |
| 12 | `adb shell am start -W -a android.intent.action.VIEW -d "pizzeriaapp://pedido/2" com.miempresa.pizzeriaapp` | `PedidosActivity` con el pedido N° 2 destacado |
| 13 | El mismo comando con `pedido/99` | "Error: no existe el pedido N° 99." |
| 14 | Datos inválidos y válidos en Registrar cliente | Mensajes en vivo para corregir, Guardar se activa con todo válido |
| 15 | Nuevo pedido sin cliente o sin productos | Botón desactivado y texto de qué falta |
| 16 | Girar en los formularios | Centrado con ancho máximo, lo escrito se mantiene |

**Ajustes a partir de las pruebas:**
- **Prueba 8:** no aparecían mensajes porque el receptor revisaba solo la red activa (sigue siendo la móvil mientras el Wi-Fi se valida). Ahora revisa si hay **alguna** red Wi-Fi, toma el estado inicial y escucha también `WIFI_STATE_CHANGED_ACTION`.
- **Prueba 9:** Exportar CSV no hacía nada porque `alExportar` no estaba conectado en `onCreate`. Se corrigió.

## Evidencias

Capturas del emulador **Medium Phone API 37.0** y de la terminal de Android Studio.

### 1. Activities e intents explícitos

| Inicio (`MainActivity`) | `PedidosActivity` | `RepartidoresActivity` |
|:---:|:---:|:---:|
| <img src="Evidencias/Semana%208/01.%20Activities/Inicio%20-%20Vertical.png" width="220"> | <img src="Evidencias/Semana%208/01.%20Activities/Pedidos.png" width="220"> | <img src="Evidencias/Semana%208/01.%20Activities/Repartidores.png" width="220"> |

**Inicio en horizontal (dos columnas)**

<img src="Evidencias/Semana%208/01.%20Activities/Inicio%20-%20Horizontal.png" width="620">

### 2. Service: notificaciones de reparto

| Va en camino | Llegó a destino |
|:---:|:---:|
| <img src="Evidencias/Semana%208/02.%20Service/Notificacion%20en%20camino.png" width="220"> | <img src="Evidencias/Semana%208/02.%20Service/Notificacion%20llego%20a%20destino.png" width="220"> |

### 3. Broadcast Receiver: Wi-Fi

| Wi-Fi desconectado | Wi-Fi conectado (recarga el resumen) |
|:---:|:---:|
| <img src="Evidencias/Semana%208/03.%20Broadcast%20Receiver/Wifi%20desconectado.png" width="220"> | <img src="Evidencias/Semana%208/03.%20Broadcast%20Receiver/Wifi%20conectado.png" width="220"> |

### 4. Content Provider: exportar pedidos a CSV

| Selector con `pedidos.csv` |
|:---:|
| <img src="Evidencias/Semana%208/04.%20Content%20Provider/Exportar%20CSV.png" width="220"> |

**Contenido del CSV** (`adb shell run-as com.miempresa.pizzeriaapp cat cache/exportaciones/pedidos.csv`)

<img src="Evidencias/Semana%208/04.%20Content%20Provider/Contenido%20CSV.png" width="900">

**Acceso sin permiso bloqueado** (`adb shell content read --uri content://com.miempresa.pizzeriaapp.archivos/...`)

<img src="Evidencias/Semana%208/04.%20Content%20Provider/Permiso%20denegado.png" width="900">

### 5. Intents implícitos e intent filter

| Compartir pedido (`ACTION_SEND`) |
|:---:|
| <img src="Evidencias/Semana%208/05.%20Intents%20implicitos/Compartir%20pedido.png" width="220"> |

**Enlace externo:** con `pedido/2` y `pedido/99`, Android resuelve el intent filter y abre `PedidosActivity`, el pedido 2 aparece destacado y para el 99 se muestra el error.

<img src="Evidencias/Semana%208/05.%20Intents%20implicitos/Enlace%20Pedidos.png" width="900">

### 6. Validación en tiempo real y responsividad

| Registrar cliente: ⚠ y ✓ en vivo | Nuevo pedido: botón desactivado y contador |
|:---:|:---:|
| <img src="Evidencias/Semana%208/06.%20Validacion%20y%20responsividad/Validacion%20registro.png" width="220"> | <img src="Evidencias/Semana%208/06.%20Validacion%20y%20responsividad/Validacion%20pedido.png" width="220"> |

**Formulario en horizontal: centrado con ancho máximo y datos conservados al girar**

<img src="Evidencias/Semana%208/06.%20Validacion%20y%20responsividad/Formulario%20horizontal.png" width="620">

### 7. Pruebas automatizadas

**Unitarias: 37 de 37**

<img src="Evidencias/Semana%208/07.%20Pruebas/Tests%20unitarios.png" width="800">

**Instrumentadas (UI con Compose e integración): 8 de 8**

<img src="Evidencias/Semana%208/07.%20Pruebas/Tests%20instrumentados.png" width="600">

## Versiones anteriores

- Semana 4: tag `semana-4`
- Semana 5: tag `semana-5`
- Semana 6: tag `semana-6` (animaciones, menú desplegable e indicadores de progreso, evidencias en `Evidencias/Semana 6`)
- Semana 7: tag `semana-7` (reestructuración MVVM con SOLID y KISS, evidencias en `Evidencias/Semana 7`)
- Semana 8: tag `semana-8` (Activities, componentes de Android, intents y pruebas de UI, evidencias en `Evidencias/Semana 8`)