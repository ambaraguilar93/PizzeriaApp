# PizzeriaApp — Semana 7: Utilizando patrones en aplicaciones móviles

Aplicación Android en Kotlin para gestionar clientes, productos y pedidos de una pizzería.
Esta semana la aplicación se reestructuró con el patrón arquitectónico **MVVM (Model-View-ViewModel)**,
aplicando los principios **SOLID** y **KISS**: repositorios con interfaces, un ViewModel por área de la app,
vistas sin lógica de negocio y pruebas automatizadas de integración entre las capas.

## Arquitectura MVVM

```mermaid
%%{init: {"flowchart": {"wrappingWidth": 520}}}%%
flowchart TB
    V["<b>VIEW</b> · :app/view<br/>MainActivity · PantallaResumen · PantallaClientes<br/>PantallaRegistroCliente · PantallaNuevoPedido<br/>PantallaPedidos · PantallaProductos · MenuPrincipal<br/><i>solo presentación: muestran el estado y avisan acciones</i>"]
    VM["<b>VIEWMODEL</b> · :app/viewmodel<br/>MainViewModel · RegistroViewModel · ConsultaViewModel<br/><i>estado con LiveData, sin lógica de negocio</i>"]
    I["<b>MODEL</b> · :data/repositorio — interfaces<br/>ClienteRepositorio · PedidoRepositorio · ProductoRepositorio"]
    L["<b>MODEL</b> · :data/repositorio — implementaciones<br/>ClienteRepositorioLocal · PedidoRepositorioLocal<br/>ProductoRepositorioLocal<br/><i>validaciones y datos en memoria</i>"]
    M["<b>MODEL</b> · :data/modelo · :data/negocio · :utils<br/>Cliente · Pedido · Producto · Operaciones<br/>Validaciones · Formato · Resultado"]
    D[["<b>Dependencias</b><br/>crea los repositorios<br/>una sola vez"]]

    V <-->|"acciones del usuario ↓ · estado LiveData ↑"| VM
    VM -->|"suspend fun → Resultado"| I
    I -.->|"implementadas por"| L
    L -->|"usa"| M
    D -.->|"inyecta por constructor"| VM

    classDef vista fill:#E8F1FB,stroke:#6E9FD8,color:#1b1b1b
    classDef vmodel fill:#EAF6EC,stroke:#6DB37A,color:#1b1b1b
    classDef modelo fill:#FDF3E3,stroke:#D9A441,color:#1b1b1b
    classDef deps fill:#F3E8FB,stroke:#9C6FC2,color:#1b1b1b
    class V vista
    class VM vmodel
    class I,L,M modelo
    class D deps
```

| Capa | Dónde está | Qué contiene | Responsabilidad |
|---|---|---|---|
| **View** | `:app` → `view/` | `PantallaResumen`, `PantallaClientes`, `PantallaRegistroCliente`, `PantallaNuevoPedido`, `PantallaPedidos`, `PantallaProductos`, `MenuPrincipal` | Mostrar el estado y avisar las acciones del usuario. No calculan ni validan. |
| **ViewModel** | `:app` → `viewmodel/` | `MainViewModel`, `RegistroViewModel`, `ConsultaViewModel`, `Pantalla` | Lógica de presentación: estado de cada pantalla (`LiveData`), indicador de carga y mensajes. |
| **Model** | `:data` → `modelo/`, `negocio/`, `repositorio/` y `:utils` | Entidades, reglas de negocio, repositorios (interfaces e implementaciones) y validaciones | Lógica de negocio y acceso a los datos, sin depender de Android ni de la interfaz. |

`MainActivity` conecta las capas: crea los ViewModels con sus fábricas, observa su estado con `observeAsState`
y entrega a cada pantalla sus datos y acciones. `Dependencias` crea los repositorios una sola vez para que los
tres ViewModels compartan la misma información.

### ViewModels y pantallas

| ViewModel | Estado | Pantallas | Repositorios que usa |
|---|---|---|---|
| `MainViewModel` | `EstadoMain`: pantalla actual, carga, totales, último cliente y últimos pedidos | Inicio, barra superior y menú | `ClienteRepositorio`, `PedidoRepositorio` |
| `RegistroViewModel` | `EstadoRegistro`: carga, guardado, clientes, catálogo y mensaje de error | Registrar cliente, Nuevo pedido | `ClienteRepositorio`, `PedidoRepositorio`, `ProductoRepositorio` |
| `ConsultaViewModel` | `EstadoConsulta`: carga, clientes, pedidos, estadísticas, catálogo y mensaje | Clientes, Pedidos, Productos | `ClienteRepositorio`, `PedidoRepositorio`, `ProductoRepositorio` |

### Flujo: registrar un cliente

1. `PantallaRegistroCliente` envía los datos del formulario con `alGuardar(...)`.
2. `RegistroViewModel.registrarCliente()` marca `guardando = true` y llama al repositorio.
3. `ClienteRepositorioLocal` valida nombre, dirección, teléfono, correo y correo único, y devuelve `Resultado.Exito` o `Resultado.Error`.
4. Si hay error, `RegistroViewModel` lo deja en `estado.mensaje` y el formulario lo muestra en rojo.
5. Si sale bien, avisa a `MainActivity`, que navega a Clientes: `MainViewModel` cambia el título y `ConsultaViewModel` carga la lista actualizada con el mensaje "Cliente … registrado.".
6. Como el repositorio es compartido, el cliente nuevo también aparece en el resumen de Inicio y en el selector de Nuevo pedido.

## Principios de diseño aplicados

| Principio | Cómo se aplica |
|---|---|
| **S** — Responsabilidad única | Cada clase tiene una tarea: `ClienteRepositorioLocal` guarda y valida clientes, `PedidoRepositorioLocal` pedidos y `ProductoRepositorioLocal` el catálogo. `DatosDeEjemplo` solo prepara los datos iniciales. Cada ViewModel atiende un área de la app y las pantallas solo dibujan. |
| **O** — Abierto/cerrado | Para usar una base de datos o una API se crea otra implementación de la interfaz (por ejemplo, `ClienteRepositorioRoom`) y se cambia una línea en `Dependencias`, sin modificar ViewModels ni pantallas. |
| **L** — Sustitución de Liskov | Los ViewModels funcionan igual con los repositorios `Local` y con los repositorios falsos de las pruebas, porque ambos cumplen el mismo contrato. |
| **I** — Segregación de interfaces | Tres interfaces pequeñas en vez de un repositorio general: `MainViewModel` solo depende de clientes y pedidos. |
| **D** — Inversión de dependencias | Los ViewModels reciben las interfaces por constructor (`viewModelFactory` + `initializer`), no crean sus repositorios. |
| **KISS** | Las vistas reciben datos listos (estadísticas, totales) y solo los muestran. La navegación usa un `enum` y `AnimatedVisibility`, sin librerías adicionales. Las validaciones devuelven `Resultado` en vez de trucos como contar clientes antes y después de registrar. |
| **DRY** | `expandirCantidades()` está una sola vez en `Operaciones.kt` y la usan el repositorio de pedidos y el cálculo de totales en vivo. |

## Mejoras según la retroalimentación de la semana 6

| Observación | Causa | Solución |
|---|---|---|
| Durante la carga, la barra superior mostraba el título de la pantalla anterior aunque el mensaje ya anunciaba el destino. | `navegarA()` cambiaba la pantalla recién después del `delay` de la carga. | `MainViewModel.navegarA()` cambia la pantalla de inmediato; el título, la flecha de volver, el menú y el mensaje del indicador muestran el mismo destino desde el primer momento. Prueba automatizada: `MainViewModelTest.navegarA_cambiaElTituloAntesDeQueTermineLaCarga`. |
| El indicador de progreso tenía una duración fija. | El tiempo de carga estaba en el ViewModel (`delay(TIEMPO_CARGA)`), separado de los datos. | Los repositorios son `suspend` y su latencia simulada está en las implementaciones `Local` (Productos 400 ms, Clientes 600 ms, Pedidos 900 ms). El indicador se ve exactamente mientras el repositorio responde. Al conectar una base de datos o API solo cambia la implementación. Prueba automatizada: `ConsultaViewModelTest.cargarPedidos_elIndicadorDuraLoQueTardaElRepositorio`. |

## Mejoras según la retroalimentación de la semana 7

> Retroalimentación: *"revisar cómo responde la aplicación ante errores inesperados de acceso a datos cuando se conecte a fuentes externas"*.

**Problema detectado:** las escrituras (registrar cliente, crear pedido, avanzar estado) ya devolvían `Resultado`, pero las
**lecturas** (`obtenerClientes`, `obtenerPedidos`, `obtenerCatalogo`) devolvían la lista directamente y los ViewModels no
manejaban fallos. Con datos en memoria nunca fallan, pero con una API o base de datos un error (por ejemplo, sin conexión)
habría cerrado la aplicación o dejado el indicador de carga girando indefinidamente.

| Paso | Capa | Cambio |
|---|---|---|
| 1 | `:utils` — `Resultado.kt` | `ejecutarSeguro` ahora también convierte errores inesperados (`Exception`) en `Resultado.Error` con un mensaje amigable, sin mostrar detalles técnicos al usuario. Relanza `CancellationException` (va primero porque es subclase de `IllegalStateException`) para no interferir con la cancelación de corrutinas al salir de una pantalla. |
| 2 | `:data` — interfaces | Las lecturas de `ClienteRepositorio`, `PedidoRepositorio` y `ProductoRepositorio` devuelven `Resultado<List<…>>`. El contrato declara que la lectura puede fallar y el compilador obliga a manejar ambos casos. |
| 3 | `:data` — implementaciones `Local` | Las lecturas se envuelven en `ejecutarSeguro`, igual que las escrituras. Al reemplazarlas por una fuente externa, el manejo de errores ya está en su lugar. |
| 4 | `:app` — ViewModels | Ante un `Resultado.Error`, cada carga apaga `cargando`, vacía la lista (para no mostrar datos desactualizados) y guarda el mensaje. Cuando una pantalla necesita dos lecturas (Inicio y Nuevo pedido), solo se considera éxito si ambas funcionan. `EstadoMain` incorpora el campo `mensaje`. |
| 5 | `:app` — Vistas | `PantallaResumen` y `PantallaProductos` muestran el error con el composable `MensajeEstado`, igual que el resto de las pantallas. Se agregaron previews con el estado de error. |

Pruebas automatizadas: `ResultadoTest` (2), `MainViewModelTest.alIniciar_siFallaUnaLecturaMuestraElErrorYApagaLaCarga`,
`ConsultaViewModelTest.cargarCatalogo_siFallaQuedaVacioYMuestraElError` y
`RegistroViewModelTest.cargarFormularioPedido_siFallaElCatalogoMuestraElError`. Los repositorios falsos incorporan
`errorAlLeer` para simular un fallo de lectura sin depender de una conexión real.

## Estructura del proyecto

```
:app   com.miempresa.pizzeriaapp
        ├─ view/            Pantallas (Composables) y menú            → View
        ├─ viewmodel/       MainViewModel, RegistroViewModel,
        │                   ConsultaViewModel, Pantalla               → ViewModel
        ├─ ui/theme/        Colores y tipografía
        ├─ Dependencias.kt  Repositorios compartidos
        └─ MainActivity.kt  Fábricas de ViewModels y contenedor de la app
        test/…/viewmodel/   Pruebas de ViewModels e integración
        test/…/util/        Pruebas de ejecutarSeguro (ResultadoTest)
:data  com.miempresa.pizzeriaapp
        ├─ modelo/          Cliente, Pedido, Producto, Catalogo       → Model
        ├─ negocio/         Operaciones (totales, IVA, descuento, estadísticas)
        └─ repositorio/     Interfaces + implementaciones Local + DatosDeEjemplo
:utils com.miempresa.pizzeriaapp.util
                            Validaciones, Formato, Resultado
```

Dependencias entre módulos: `:app → :data, :utils` y `:data → :utils`. El módulo `:data` no depende de Android.

## Dependencias principales

- Jetpack Compose + Material 3 + Material Icons
- ViewModel, LiveData y `viewModelFactory` (`lifecycle 2.11.0`)
- Kotlin Coroutines (`1.10.2`), también en `:data` para los repositorios `suspend`
- Pruebas: JUnit 4, `kotlinx-coroutines-test` y `androidx.arch.core:core-testing`

Todas las versiones se gestionan en `gradle/libs.versions.toml`.

## Pruebas automatizadas

Se ejecutan sin emulador con `.\gradlew :app:testDebugUnitTest`. Usan tiempo virtual de corrutinas, así que la latencia
de los repositorios no hace esperar. El reporte queda en `app/build/reports/tests/testDebugUnitTest/index.html`.

**Resultado: 17 pruebas, 0 fallas (100 %).**

| Clase | Qué verifica | Pruebas |
|---|---|---|
| `MainViewModelTest` | El resumen se carga desde los repositorios al iniciar; el título cambia antes de que termine la carga; el botón atrás vuelve a la pantalla correcta; si falla una lectura se apaga la carga y se muestra el error sin datos a medias. | 4 |
| `ConsultaViewModelTest` | El indicador dura lo que tarda el repositorio; el mensaje de registro llega a la lista; avanzar un pedido actualiza su estado y las estadísticas; si falla la carga del catálogo, la lista queda vacía y se muestra el error. | 4 |
| `RegistroViewModelTest` | Un registro exitoso avisa para navegar; un error del repositorio se muestra y no navega; los totales en vivo aplican descuento e IVA del Modelo; si falla la carga del formulario de pedido se muestra el error. | 4 |
| `IntegracionTest` | Con los tres ViewModels y los repositorios reales compartidos: un cliente registrado aparece en Clientes y en Inicio; un pedido creado actualiza la lista y las estadísticas; un registro inválido no modifica los datos. | 3 |
| `ResultadoTest` | Un error inesperado (`IOException`) se convierte en `Resultado.Error` con un mensaje amigable; la cancelación de corrutinas (`CancellationException`) no se atrapa. | 2 |

Las pruebas de ViewModel usan repositorios falsos (`RepositoriosFalsos.kt`) que implementan las mismas interfaces,
lo que demuestra el desacoplamiento entre ViewModel y Modelo.

## Pruebas manuales

Dispositivo: emulador **Medium Phone API 37.0** (Android 17), vertical. Los datos de la app están en memoria,
por lo que todas las pruebas se hicieron en una misma sesión, en el orden de la tabla.

| # | Prueba | Resultado esperado | Capas involucradas | Resultado | Evidencia |
|---|---|---|---|---|---|
| 1 | Abrir la app | Indicador "Cargando resumen…" y luego Inicio con 2 clientes y 2 pedidos | View → MainViewModel → repositorios | ✅ | `Inicio - Celular.png` |
| 2 | Navegar con el menú a Pedidos | El título cambia a "Pedidos" al mismo tiempo que aparece "Generando resumen de pedidos…" | MainViewModel | ✅ | `Titulo durante la carga - Celular.gif` |
| 3 | Navegar a Clientes y Productos | Cada pantalla muestra su título y su propio mensaje de carga mientras el repositorio responde | MainViewModel + ConsultaViewModel → repositorios | ✅ | `Navegacion - Celular.gif` |
| 4 | Botón atrás desde Registrar cliente | Vuelve a Clientes, no a Inicio | MainViewModel | ✅ | `Volver atras - Celular.gif` |
| 5 | Registrar un cliente con correo inválido (`ambar@`) | Mensaje de error en rojo y se mantiene el formulario | RegistroViewModel → ClienteRepositorioLocal | ✅ | `Error registro_CorreoInvalido - Celular.gif` |
| 6 | Registrar un cliente con un correo ya usado (`camila@correo.cl`) | Mensaje "ya está registrado a nombre de Camila Rojas" | RegistroViewModel → ClienteRepositorioLocal | ✅ | `Error registro_CorreoDuplicado - Celular.gif` |
| 7 | Registrar un cliente válido | Vuelve a Clientes con el mensaje y el cliente en la lista (3 clientes) | RegistroViewModel → ConsultaViewModel | ✅ | `Cliente registrado - Celular.gif` |
| 8 | Crear un pedido sin cliente | Mensaje "Selecciona un cliente para el pedido." | RegistroViewModel → PedidoRepositorioLocal | ✅ | `Error crear pedido_SinUsuario - Celular.gif` |
| 9 | Abrir Nuevo pedido después del registro | El cliente nuevo aparece en el selector | RegistroViewModel (repositorio compartido) | ✅ | `Nuevo pedido con descuento - Celular.gif` |
| 10 | Elegir 4 pizzas | El total en vivo muestra el descuento del 10 % y el IVA | RegistroViewModel → Operaciones | ✅ | `Nuevo pedido con descuento - Celular.gif` |
| 11 | Crear el pedido | Navega a Pedidos con "Pedido N° 3 creado…" y las estadísticas incluyen el nuevo pedido | RegistroViewModel → ConsultaViewModel | ✅ | `Nuevo pedido con descuento - Celular.gif` |
| 12 | Avanzar un pedido hasta Entregado | Avanza paso a paso (En preparación → Listo → En camino → Entregado) con su mensaje, las estadísticas se actualizan y, al quedar entregado, el botón desaparece | ConsultaViewModel → PedidoRepositorioLocal | ✅ | `Avanzar estado - Celular.gif` |
| 13 | Girar el celular en Pedidos y seguir navegando en horizontal | La lista y las estadísticas se mantienen sin volver a cargar; la navegación funciona en horizontal | ConsultaViewModel (sobrevive a la rotación) | ✅ | `Rotacion Formulario - Celular.gif` |
| 14 | Girar el celular en Nuevo pedido a medio llenar | Se mantienen el cliente, las cantidades y el total | View (`rememberSaveable`) + RegistroViewModel | ✅ | `Rotacion Formulario 2 - Celular.gif` |
| 15 | Volver a Inicio al final | El resumen muestra 3 clientes, 3 pedidos y Ambar Aguilar como último cliente | MainViewModel (repositorio compartido) | ✅ | `Inicio actualizado - Celular.png` |

### Ajuste realizado a partir de las pruebas

| Prueba | Problema detectado | Ajuste |
|---|---|---|
| 12 | Un pedido entregado seguía mostrando un botón "Avanzar estado"; al tocarlo aparecía el error "ya fue entregado", aunque el pedido no tiene un estado siguiente. | `TarjetaPedido` muestra el botón solo si el estado tiene un siguiente (`estado.siguiente != null`). Un pedido entregado queda en "Entregado" de forma permanente. La validación del repositorio se mantiene como respaldo. |

## Evidencias

### 1. Estructura MVVM del proyecto

| Módulo `:app` (View y ViewModel) | Módulos `:data` y `:utils` (Model) |
|---|---|
| <img src="Evidencias/Semana%207/01.%20Estructura%20MVVM/01.%20Estructura%20MVVM.png" width="300"> | <img src="Evidencias/Semana%207/01.%20Estructura%20MVVM/02.%20Estructura%20data%20y%20utils.png" width="300"> |

### 2. Pruebas automatizadas (12 de 12)

<img src="Evidencias/Semana%207/02.%20Pruebas%20automatizadas/Reporte%20pruebas%20unitarias%20-%2012%20de%2012.png" width="700">

### 3. Retroalimentación: título e indicador durante la carga

| Título del destino mientras carga Pedidos | Navegación entre Pedidos, Clientes y Productos |
|---|---|
| <img src="Evidencias/Semana%207/03.%20Retroalimentacion/Titulo%20durante%20la%20carga%20-%20Celular.gif" width="240"> | <img src="Evidencias/Semana%207/03.%20Retroalimentacion/Navegacion%20-%20Celular.gif" width="240"> |

### 4. Vistas conectadas a los ViewModels

**Inicio (MainViewModel)**

| Carga inicial e Inicio | Inicio actualizado al final de las pruebas |
|---|---|
| <img src="Evidencias/Semana%207/04.%20Pruebas%20manuales/Inicio%20-%20Celular.png" width="480"> | <img src="Evidencias/Semana%207/04.%20Pruebas%20manuales/Inicio%20actualizado%20-%20Celular.png" width="260"> |

**Registro de clientes (RegistroViewModel → ConsultaViewModel)**

| Correo inválido | Correo duplicado | Cliente registrado | Volver atrás |
|---|---|---|---|
| <img src="Evidencias/Semana%207/04.%20Pruebas%20manuales/Error%20registro_CorreoInvalido%20-%20Celular.gif" width="180"> | <img src="Evidencias/Semana%207/04.%20Pruebas%20manuales/Error%20registro_CorreoDuplicado%20-%20Celular.gif" width="180"> | <img src="Evidencias/Semana%207/04.%20Pruebas%20manuales/Cliente%20registrado%20-%20Celular.gif" width="180"> | <img src="Evidencias/Semana%207/04.%20Pruebas%20manuales/Volver%20atras%20-%20Celular.gif" width="180"> |

**Pedidos (RegistroViewModel → ConsultaViewModel)**

| Pedido sin cliente | Nuevo pedido con descuento y pedido creado | Avanzar estado hasta Entregado |
|---|---|---|
| <img src="Evidencias/Semana%207/04.%20Pruebas%20manuales/Error%20crear%20pedido_SinUsuario%20-%20Celular.gif" width="200"> | <img src="Evidencias/Semana%207/04.%20Pruebas%20manuales/Nuevo%20pedido%20con%20descuento%20-%20Celular.gif" width="200"> | <img src="Evidencias/Semana%207/04.%20Pruebas%20manuales/Avanzar%20estado%20-%20Celular.gif" width="200"> |

**Rotación de pantalla (los ViewModels conservan el estado)**

| Pedidos y navegación en horizontal | Nuevo pedido a medio llenar |
|---|---|
| <img src="Evidencias/Semana%207/04.%20Pruebas%20manuales/Rotacion%20Formulario%20-%20Celular.gif" width="240"> | <img src="Evidencias/Semana%207/04.%20Pruebas%20manuales/Rotacion%20Formulario%202%20-%20Celular.gif" width="240"> |

## Versiones anteriores

- Semana 4: tag `semana-4`
- Semana 5: tag `semana-5`
- Semana 6: tag `semana-6` (animaciones, menú desplegable e indicadores de progreso; sus evidencias están en `Evidencias/Semana 6`)
- Semana 7: tag `semana-7` (reestructuración MVVM con SOLID y KISS, sus evidencias están en `Evidencias/Semana 7`)