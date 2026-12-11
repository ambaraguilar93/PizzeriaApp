# PizzeriaApp — Semana 8: Aplicando Android UI y conceptos adicionales

Aplicación Android en Kotlin para gestionar clientes, productos, pedidos y repartos de una pizzería.
Esta semana la aplicación incorpora **varias Activities conectadas con intents explícitos**, los tres
**componentes de Android** (Service, Broadcast Receiver y Content Provider), **intents implícitos con intent filter**,
**validación en tiempo real** en los formularios y **pruebas de UI con Jetpack Compose**, manteniendo la arquitectura
MVVM de la semana 7.

## Resumen de la semana 8

| Requerimiento | Implementación | Dónde está |
|---|---|---|
| Activities e intents explícitos | `MainActivity` (Inicio, Clientes, Productos), `PedidosActivity` (listado y nuevo pedido) y `RepartidoresActivity` (seguimiento de repartos). Se abren con intents explícitos que llevan la pantalla destino como extra. | `MainActivity.kt`, `PedidosActivity.kt`, `RepartidoresActivity.kt`, `Navegacion.kt` |
| Service | `ServicioEntrega`: servicio en primer plano que simula el viaje del repartidor y notifica "va en camino" y "llegó a destino", aunque la app esté minimizada. | `componentes/ServicioEntrega.kt`, `componentes/Notificaciones.kt` |
| Broadcast Receiver | `ReceptorWifi`: escucha los cambios de conexión con un `IntentFilter`, avisa al conectarse o desconectarse del Wi-Fi y, al reconectar, actualiza el resumen de Inicio. | `componentes/ReceptorWifi.kt` |
| Content Provider | `FileProvider` que exporta la lista de pedidos a CSV y la comparte con permiso temporal de solo lectura. | `componentes/ExportadorPedidos.kt`, `res/xml/rutas_exportacion.xml` |
| Intent implícito | Botón **Compartir** en cada pedido (`ACTION_SEND` + `text/plain`) y botón **Exportar CSV** (`ACTION_SEND` + `text/csv`). | `Navegacion.kt`, `componentes/ExportadorPedidos.kt` |
| Intent filter | El enlace `pizzeriaapp://pedido/N` abre `PedidosActivity` directamente en el pedido N y lo destaca. | `AndroidManifest.xml`, `Navegacion.kt` |
| Interfaz | Pantalla principal con logo, resumen y accesos; validación en tiempo real; cancelación de pedidos; repartidores; diseño responsivo (dos columnas en horizontal y formularios con ancho máximo). | `view/` |
| Pruebas | 37 pruebas unitarias y 8 instrumentadas (UI con Compose e integración del Content Provider), además de pruebas manuales. | `app/src/test`, `app/src/androidTest` |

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
- **Los ViewModels no conocen Android**: no reciben un `Context`. Por ejemplo, `ConsultaViewModel.avanzarEstado()` solo *avisa* que un pedido salió a reparto, y es `PedidosActivity` la que inicia el Service.
- **La lógica pura está en `:data` y `:utils`** (CSV, texto para compartir, validaciones), por eso se prueba sin emulador.

## Activities e intents explícitos

| Activity | Pantallas | Cómo se abre |
|---|---|---|
| `MainActivity` | Inicio, Clientes, Registrar cliente, Productos | Ícono de la app (`MAIN` / `LAUNCHER`). Al volver desde otra Activity usa `FLAG_ACTIVITY_CLEAR_TOP` + `SINGLE_TOP`, recibe la pantalla en `onNewIntent` y no se crea una copia. |
| `PedidosActivity` | Pedidos, Nuevo pedido | Intent explícito con el extra `EXTRA_PANTALLA` (desde Inicio o el menú), o enlace externo `pizzeriaapp://pedido/N`. |
| `RepartidoresActivity` | Repartidores | Intent explícito desde Inicio o el menú. |

Todos los intents explícitos se construyen en un solo lugar, `intentPara(context, pantalla)` en `Navegacion.kt`. El menú
desplegable funciona igual desde cualquier Activity: si la pantalla elegida vive en otra Activity, la abre con su intent.

**Repartidores (versión mínima):** 2 repartidores fijos (Matías Soto, en moto, y Valentina Díaz, en bicicleta). Cuando un
pedido pasa de "Listo" a "En camino", se le asigna el repartidor con menos pedidos en camino (`elegirRepartidor` en
`Operaciones.kt`). Un pedido no puede salir a reparto sin repartidor, y solo se puede **cancelar** antes de salir
(En preparación o Listo).

## Componentes de Android

### Service: `ServicioEntrega`

1. Al pasar un pedido a "En camino", `ConsultaViewModel` avisa con `alSalirAReparto` y `PedidosActivity` llama a
   `ServicioEntrega.iniciar(...)` con el id, el cliente y el repartidor como extras.
2. El servicio pasa a **primer plano** (`ServiceCompat.startForeground`, tipo `dataSync`) con la notificación fija
   "Repartos en curso" y publica **"Pedido N° X va en camino"**.
3. Una corrutina espera 15 segundos (el viaje simulado) y reemplaza el aviso por **"Pedido N° X llegó a destino"**.
4. Cuando no quedan repartos en curso, se detiene solo (`stopForeground` + `stopSelf`). Si hay varios pedidos en camino, los atiende al mismo tiempo.

El servicio **no cambia el pedido a "Entregado"**: lo confirma el usuario en la app. Así la lista en pantalla siempre
coincide con los datos. Al tocar la notificación se abre el listado de pedidos (`PendingIntent` inmutable).

Como el `minSdk` es 23, las notificaciones usan `NotificationCompat` y el canal se crea solo en Android 8 o superior.
El permiso `POST_NOTIFICATIONS` (Android 13 o superior) se pide **dentro de la app** al abrirla por primera vez. Si se rechaza, la app funciona igual, pero sin avisos.

### Broadcast Receiver: `ReceptorWifi`

- Se registra **en el código** con `ContextCompat.registerReceiver(..., RECEIVER_NOT_EXPORTED)`, porque desde Android 7
  los cambios de conexión ya no llegan a receptores declarados en el Manifest.
- Respeta el ciclo de vida: un `DefaultLifecycleObserver` lo registra en `onStart` y lo quita en `onStop`, sin fugas de memoria.
  La función de extensión `escucharWifi { }` lo reutiliza en `MainActivity` y `PedidosActivity` (DRY).
- El `IntentFilter` escucha `CONNECTIVITY_ACTION` y `WIFI_STATE_CHANGED_ACTION`. El receptor toma el estado inicial
  al registrarse y avisa **solo cuando hay un cambio real**: *"Sin Wi-Fi: la app sigue funcionando con los datos locales"*
  o *"Conectado a Wi-Fi: datos actualizados"*. En Inicio, la reconexión también recarga el resumen.

### Content Provider: `FileProvider` (exportar pedidos a CSV)

1. `pedidosACsv()` (módulo `:data`) arma el CSV: una fila por pedido, separador `;` (Excel en español usa la coma
   para los decimales), y los campos con `;` o comillas van entre comillas.
2. `ExportadorPedidos.generarArchivo()` lo escribe en `cache/exportaciones/pedidos.csv`, con BOM para que Excel
   muestre bien las tildes, y obtiene una URI `content://com.miempresa.pizzeriaapp.archivos/...` en vez de la ruta real.
3. `ExportadorPedidos.compartir()` lo envía con `ACTION_SEND` y el selector de apps.

**Permisos del provider:**

| Configuración | Efecto |
|---|---|
| `android:exported="false"` | Ninguna app puede leer el provider por su cuenta. |
| `android:grantUriPermissions="true"` + `FLAG_GRANT_READ_URI_PERMISSION` | Solo la app elegida en el selector recibe permiso **temporal**, de **solo lectura** y **solo para ese archivo**. |
| `rutas_exportacion.xml` → `cache-path` `exportaciones/` | Solo se pueden compartir archivos de esa carpeta. |

Comprobación: leer la URI desde fuera de la app (`adb shell content read --uri ...`) devuelve
`SecurityException: Permission Denial`.

## Intents implícitos e intent filter

| Intent | Dirección | Detalle |
|---|---|---|
| **Compartir pedido** | Sale de la app | `ACTION_SEND` + `text/plain` con `EXTRA_SUBJECT` y `EXTRA_TEXT`. No se indica la app de destino: Android muestra las que pueden recibir texto (Mensajes, Gmail, Drive, Quick Share…). El texto incluye el enlace `pizzeriaapp://pedido/N`. |
| **Exportar CSV** | Sale de la app | `ACTION_SEND` + `text/csv` con `EXTRA_STREAM` (URI del Content Provider). |
| **Enlace `pizzeriaapp://pedido/N`** | Entra a la app | Intent filter de `PedidosActivity` con `VIEW`, `DEFAULT`, `BROWSABLE` y `<data scheme="pizzeriaapp" host="pedido">`. La Activity pasa a `exported="true"` para recibirlo. |

Al abrir el enlace, `idPedidoDelEnlace()` valida el esquema, el host y el número (`toIntOrNull()`). El listado baja
hasta ese pedido y lo marca con un borde de color. Si el pedido no existe (por ejemplo, `pizzeriaapp://pedido/99`),
muestra *"Error: no existe el pedido N° 99."* en vez de fallar. Un enlace mal formado se ignora.

## Interfaz de usuario

- **Pantalla principal:** logo vectorial (`logo_pizzeria.xml`), resumen (clientes, pedidos, último cliente), accesos que
  abren las otras Activities y últimos pedidos. En horizontal se reorganiza en **dos columnas**.
- **Validación en tiempo real:**
    - *Registrar cliente:* cada campo se valida mientras se escribe. Muestra ⚠ y el mensaje en rojo si el dato no es válido, o ✓ si es correcto. Un campo vacío no se marca en rojo al abrir. El botón **Guardar** se activa solo cuando los 4 datos son válidos.
    - *Nuevo pedido:* el botón **Crear pedido** se activa cuando hay un cliente y al menos un producto. El texto de ayuda indica qué falta. Las notas tienen un contador y un máximo de 100 caracteres.
    - Las reglas son funciones puras en `:utils` (`validarNombre`, `validarTelefono`, …). El repositorio **sigue validando** como respaldo, y además revisa lo que la pantalla no puede saber, como un correo ya registrado.
- **Gestión de pedidos:** avanzar estado, **cancelar** (solo antes de salir a reparto), compartir y exportar. Cada botón aparece solo si la acción es posible en el estado actual.
- **Responsividad:** los formularios se centran con un ancho máximo de 600 dp en horizontal o en tablet. El estado se conserva al girar (`rememberSaveable` y ViewModels).

## Configuración y permisos (`AndroidManifest.xml`)

| Elemento | Para qué |
|---|---|
| `POST_NOTIFICATIONS` | Mostrar las notificaciones del Service (Android 13+, se pide en tiempo de ejecución). |
| `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_DATA_SYNC` | Ejecutar `ServicioEntrega` en primer plano. Desde Android 14 es obligatorio declarar el tipo. |
| `ACCESS_NETWORK_STATE` | Consultar el estado de la red desde `ReceptorWifi` (permiso normal, sin diálogo). |
| `<service android:foregroundServiceType="dataSync" exported="false">` | Solo esta app puede iniciar el servicio. |
| `<provider FileProvider exported="false" grantUriPermissions="true">` | Content Provider protegido con permisos temporales por URI. |
| `PedidosActivity exported="true"` + `<intent-filter>` | Recibir el enlace `pizzeriaapp://pedido/N`. Las demás Activities secundarias quedan `exported="false"`. |

## Mejoras según la retroalimentación de la semana 7

> Retroalimentación: revisar cómo responde la aplicación ante **errores inesperados de acceso a datos** y ampliar las pruebas a la **interfaz de usuario**.

**1. Errores en las lecturas de datos.** Las escrituras ya devolvían `Resultado`, pero las lecturas devolvían la lista
directamente. Con una API o una base de datos, un fallo habría cerrado la app o dejado el indicador de carga girando.

| Capa | Cambio |
|---|---|
| `:utils` — `Resultado.kt` | `ejecutarSeguro` convierte cualquier excepción inesperada en `Resultado.Error` con un mensaje amigable. Relanza `CancellationException` para no interferir con la cancelación de corrutinas. |
| `:data` — interfaces e implementaciones | Las lecturas devuelven `Resultado<List<…>>` y se envuelven en `ejecutarSeguro`. |
| `:app` — ViewModels y vistas | Ante un error se apaga la carga, la lista queda vacía y se muestra el mensaje con `MensajeEstado`. |

**2. Pruebas de interfaz.** Se agregaron pruebas instrumentadas con **Compose UI Test** (`createComposeRule`) para el
formulario de registro y la lista de pedidos, y una prueba de integración del Content Provider en el dispositivo.

## Estructura del proyecto

```
:app   com.miempresa.pizzeriaapp
        ├─ MainActivity.kt            Inicio, Clientes, Productos (+ permiso de notificaciones y Wi-Fi)
        ├─ PedidosActivity.kt         Pedidos y Nuevo pedido (+ intent filter, Service, exportar, compartir)
        ├─ RepartidoresActivity.kt    Seguimiento de repartos
        ├─ Navegacion.kt              Intents explícitos e implícitos, lectura del enlace
        ├─ componentes/               ServicioEntrega, ReceptorWifi, ExportadorPedidos, Notificaciones
        ├─ view/                      Pantallas (Composables) y menú           → View
        ├─ viewmodel/                 Main, Registro, Consulta y Repartidores  → ViewModel
        ├─ Dependencias.kt            Repositorios compartidos
        └─ res/                       drawable (logo, ícono de notificación), xml (rutas_exportacion)
        test/…                        Pruebas unitarias (modelo, negocio, util, viewmodel)
        androidTest/…                 Pruebas de UI con Compose e integración
:data  com.miempresa.pizzeriaapp
        ├─ modelo/                    Cliente, Pedido, Producto, Repartidor, Catalogo
        ├─ negocio/                   Operaciones, ExportacionCsv, TextoPedido
        └─ repositorio/               Interfaces + implementaciones Local + DatosDeEjemplo
:utils com.miempresa.pizzeriaapp.util
                                      Validaciones, Formato, Resultado
```

Dependencias entre módulos: `:app → :data, :utils` y `:data → :utils`. Los módulos `:data` y `:utils` no dependen de Android.
Los datos se mantienen **en memoria**: se reinician al cerrar la app.

## Pruebas automatizadas

### Unitarias (sin emulador)

```powershell
.\gradlew :app:testDebugUnitTest
```
Reporte: `app/build/reports/tests/testDebugUnitTest/index.html`. **Resultado: 37 pruebas, 0 fallas (100 %).**

| Clase | Qué verifica | Pruebas |
|---|---|---|
| `ValidacionesTest` *(nueva)* | Mensajes de la validación en tiempo real: vacío, formato inválido y datos válidos (tildes, teléfono con o sin formato). | 7 |
| `PedidoTest` *(nueva)* | Cancelar en preparación; no cancelar en camino; Cancelado y Entregado son estados finales; no salir a reparto sin repartidor. | 5 |
| `ExportacionTest` *(nueva)* | Cabecera y filas del CSV; campos con `;` entre comillas; texto para compartir con total y enlace. | 4 |
| `ConsultaViewModelTest` | Lo anterior + salir a reparto avisa para iniciar el Service (y pasar a Listo no); cancelar pedido y error al cancelar uno en camino. | 8 |
| `MainViewModelTest` | Carga del resumen, título durante la carga, botón atrás y error de lectura. | 4 |
| `RegistroViewModelTest` | Registro exitoso o con error, totales en vivo y error al cargar el formulario. | 4 |
| `IntegracionTest` | Los ViewModels con los repositorios reales compartidos. | 3 |
| `ResultadoTest` | Errores inesperados y cancelación de corrutinas. | 2 |

### Instrumentadas (emulador)

```powershell
.\gradlew :app:connectedDebugAndroidTest
```
Reporte: `app/build/reports/androidTests/connected/debug/index.html`. **Resultado: 8 pruebas, 0 fallas (100 %).**

| Clase | Tipo | Qué verifica | Pruebas |
|---|---|---|---|
| `PantallaRegistroClienteTest` | UI (Compose) | El botón Guardar empieza desactivado; un teléfono incompleto muestra el error mientras se escribe; con datos válidos el botón se activa y envía los datos. | 3 |
| `PantallaPedidosTest` | UI (Compose) | Un pedido en preparación muestra Cancelar y Avanzar; uno entregado no; el botón Compartir entrega el pedido correcto. | 3 |
| `ExportadorPedidosTest` | Integración | El CSV generado se lee a través de la URI `content://` del FileProvider con el `ContentResolver`. | 1 |
| `ExampleInstrumentedTest` | Instrumentada | Contexto y paquete de la app. | 1 |

## Pruebas manuales

Dispositivo: emulador **Medium Phone API 37.0** (Android 17). Para los comandos `adb`, si PowerShell no lo reconoce:
`Set-Alias adb "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"`.

| # | Prueba | Resultado esperado | Resultado |
|---|---|---|---|
| 1 | Abrir la app (primera vez) | Diálogo de permiso de notificaciones; luego Inicio con logo, resumen y accesos | ✅ |
| 2 | Girar el teléfono en Inicio | El contenido pasa a dos columnas y vuelve a una en vertical | ✅ |
| 3 | Inicio → Pedidos / Repartidores | Se abren `PedidosActivity` y `RepartidoresActivity`; la flecha atrás vuelve a Inicio | ✅ |
| 4 | Menú de Pedidos → Clientes | Vuelve a `MainActivity` directo en Clientes, sin duplicarla | ✅ |
| 5 | Cancelar un pedido en preparación | Pasa a "Cancelado" y sus botones desaparecen | ✅ |
| 6 | Avanzar un pedido a "En camino" | Se asigna un repartidor y aparece la notificación "Pedido N° X va en camino" | ✅ |
| 7 | Minimizar la app y esperar 15 s | La notificación cambia a "llegó a destino" y el servicio se detiene | ✅ |
| 8 | Apagar y encender el Wi-Fi | Mensajes "Sin Wi-Fi…" y "Conectado a Wi-Fi…"; en Inicio se recarga el resumen | ✅ |
| 9 | Pedidos → Exportar CSV | Selector con `pedidos.csv`; `adb shell run-as … cat` muestra el contenido | ✅ |
| 10 | Leer la URI del provider con `adb shell content read` | `SecurityException: Permission Denial` | ✅ |
| 11 | Compartir un pedido | Selector con el texto del pedido y el enlace `pizzeriaapp://pedido/N` | ✅ |
| 12 | `adb shell am start -W -a android.intent.action.VIEW -d "pizzeriaapp://pedido/2" com.miempresa.pizzeriaapp` | Se abre `PedidosActivity` con el pedido N° 2 destacado | ✅ |
| 13 | El mismo comando con `pedido/99` | Mensaje "Error: no existe el pedido N° 99." | ✅ |
| 14 | Escribir datos inválidos y válidos en Registrar cliente | ⚠ y mensaje en rojo mientras se escribe, ✓ al corregir; Guardar se activa con los 4 datos válidos | ✅ |
| 15 | Nuevo pedido sin cliente o sin productos | Botón desactivado y texto que indica qué falta | ✅ |
| 16 | Girar el teléfono en los formularios | Formulario centrado con ancho máximo; lo escrito se mantiene | ✅ |

### Ajustes realizados a partir de las pruebas

| Prueba | Problema detectado | Ajuste |
|---|---|---|
| 8 | Al apagar y encender el Wi-Fi no aparecía ningún mensaje. | El receptor revisaba solo la red activa (que sigue siendo la móvil unos segundos mientras el Wi-Fi se valida) y dependía de un aviso inicial que no siempre llega. Ahora revisa si hay **alguna** red Wi-Fi conectada, toma el estado inicial al registrarse y escucha también `WIFI_STATE_CHANGED_ACTION`. |
| 9 | El botón Exportar CSV no hacía nada. | La Activity no le entregaba la acción a `AppPedidos`, que usaba su valor por defecto vacío. Se conectó `alExportar` en `onCreate`. |

## Evidencias

Las capturas de pantalla son del emulador **Medium Phone API 37.0**. Las de consola son de la terminal de Android Studio.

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

**Enlace externo `pizzeriaapp://pedido/N`**: con `pedido/2` y con `pedido/99`, Android resuelve el intent filter y abre `PedidosActivity` (`Activity: com.miempresa.pizzeriaapp/.PedidosActivity`). Dentro de la app, el pedido 2 aparece destacado y para el 99 se muestra "Error: no existe el pedido N° 99."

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
- Semana 6: tag `semana-6` (animaciones, menú desplegable e indicadores de progreso; evidencias en `Evidencias/Semana 6`)
- Semana 7: tag `semana-7` (reestructuración MVVM con SOLID y KISS; evidencias en `Evidencias/Semana 7`)
- Semana 8: tag `semana-8` (Activities, componentes de Android, intents y pruebas de UI; evidencias en `Evidencias/Semana 8`)