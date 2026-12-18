package com.miempresa.pizzeriaapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.view.BarraSuperior
import com.miempresa.pizzeriaapp.view.PantallaClientes
import com.miempresa.pizzeriaapp.view.PantallaProductos
import com.miempresa.pizzeriaapp.view.PantallaRegistroCliente
import com.miempresa.pizzeriaapp.view.PantallaResumen
import com.miempresa.pizzeriaapp.viewmodel.ConsultaViewModel
import com.miempresa.pizzeriaapp.viewmodel.EstadoConsulta
import com.miempresa.pizzeriaapp.viewmodel.EstadoMain
import com.miempresa.pizzeriaapp.viewmodel.EstadoRegistro
import com.miempresa.pizzeriaapp.viewmodel.MainViewModel
import com.miempresa.pizzeriaapp.viewmodel.Pantalla
import com.miempresa.pizzeriaapp.viewmodel.RegistroViewModel
import android.Manifest
import androidx.activity.result.contract.ActivityResultContracts
import com.miempresa.pizzeriaapp.componentes.Notificaciones
import android.widget.Toast
import com.miempresa.pizzeriaapp.componentes.escucharWifi

// Duración de las animaciones.
private const val DURACION_FADE_IN = 500
private const val DURACION_FADE_OUT = 300

// Activity principal ( Inicio, Clientes y Productos).
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels { mainViewModelFactory }
    private var destinoExterno by mutableStateOf<Pantalla?>(null)

    private val pedirPermisoNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesionPersonal()) return
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                AppPizzeria(
                    mainViewModel = mainViewModel,
                    destinoExterno = destinoExterno,
                    alAtenderDestino = { destinoExterno = null }
                )
            }
        }
        if (savedInstanceState == null && !Notificaciones.permisoConcedido(this)) {
            pedirPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        // (Broadcast Receiver) avisa los cambios de Wi-Fi y, al reconectar, actualiza el resumen.
        escucharWifi { conectado ->
            if (conectado) {
                Toast.makeText(this, "Conectado a Wi-Fi: datos actualizados", Toast.LENGTH_SHORT).show()
                mainViewModel.actualizarResumenSiEstaEnInicio()
            } else {
                Toast.makeText(this, "Sin Wi-Fi: la app sigue funcionando con los datos locales", Toast.LENGTH_LONG).show()
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        destinoExterno = intent.pantallaSolicitada()
    }

    override fun onRestart() {
        super.onRestart()
        mainViewModel.actualizarResumenSiEstaEnInicio()
    }
}

// Contenedor común que corresponde a una barra con menú.
@Composable
fun AppPizzeria(
    mainViewModel: MainViewModel = viewModel(factory = mainViewModelFactory),
    registroViewModel: RegistroViewModel = viewModel(factory = registroViewModelFactory),
    consultaViewModel: ConsultaViewModel = viewModel(factory = consultaViewModelFactory),
    destinoExterno: Pantalla? = null,
    alAtenderDestino: () -> Unit = {}
) {
    // (observeAsState) cada vez que cambia un LiveData, la pantalla se redibuja sola.
    val estadoMain by mainViewModel.estado.observeAsState(EstadoMain())
    val estadoRegistro by registroViewModel.estado.observeAsState(EstadoRegistro())
    val estadoConsulta by consultaViewModel.estado.observeAsState(EstadoConsulta())
    val context = LocalContext.current

    // El indicador se muestra mientras cualquiera de los ViewModels espera la respuesta de su repositorio.
    val cargando = estadoMain.cargando || estadoRegistro.cargando || estadoConsulta.cargando

    // Cambia de pantalla y le pide al ViewModel correspondiente los datos que esa pantalla necesita.
    fun navegar(destino: Pantalla, mensaje: String? = null) {
        if (cargando) return

        // Las pantallas de otras Activities se abren con un intent explícito.
        if (destino !in PANTALLAS_PRINCIPALES) {
            context.startActivity(intentPara(context, destino))
            return
        }
        if (destino == estadoMain.pantalla) return

        mainViewModel.navegarA(destino)
        when (destino) {
            Pantalla.CLIENTES -> consultaViewModel.cargarClientes(mensaje)
            Pantalla.PRODUCTOS -> consultaViewModel.cargarCatalogo()
            Pantalla.REGISTRO_CLIENTE -> registroViewModel.prepararRegistroCliente()
            else -> Unit
        }
    }

    // Si otra Activity pidió una pantalla, se abre en cuanto termine la carga en curso.
    LaunchedEffect(destinoExterno, cargando) {
        val destino = destinoExterno
        if (destino != null && !cargando) {
            navegar(destino)
            alAtenderDestino()
        }
    }

    // Botón atrás del teléfono.
    BackHandler(enabled = estadoMain.pantalla != Pantalla.INICIO) {
        navegar(mainViewModel.destinoAlVolver())
    }

    Scaffold(
        topBar = {
            BarraSuperior(
                pantalla = estadoMain.pantalla,
                alVolver = { navegar(mainViewModel.destinoAlVolver()) },
                alNavegar = { destino -> navegar(destino) }
            )
        }
    ) { innerPadding ->
        // (Box) las pantallas se superponen, así la que sale se desvanece mientras aparece el indicador.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // (AnimatedVisibility) solo es visible la actual, y solo cuando no está cargando.
            Pantalla.entries.filter { it in PANTALLAS_PRINCIPALES }.forEach { pantalla ->
                AnimatedVisibility(
                    visible = !cargando && estadoMain.pantalla == pantalla,
                    enter = fadeIn(animationSpec = tween(DURACION_FADE_IN)),
                    exit = fadeOut(animationSpec = tween(DURACION_FADE_OUT))
                ) {
                    // Cada pantalla recibe los datos de su ViewModel y las acciones que puede ejecutar.
                    when (pantalla) {
                        Pantalla.INICIO -> PantallaResumen(
                            estado = estadoMain,
                            alIrA = { destino -> navegar(destino) }
                        )
                        Pantalla.CLIENTES -> PantallaClientes(
                            clientes = estadoConsulta.clientesVisibles,
                            mensaje = estadoConsulta.mensaje,
                            alRegistrarCliente = { navegar(Pantalla.REGISTRO_CLIENTE) },
                            totalClientes = estadoConsulta.clientes.size,
                            busqueda = estadoConsulta.busquedaClientes,
                            orden = estadoConsulta.ordenClientes,
                            alBuscar = consultaViewModel::buscarClientes,
                            alOrdenar = consultaViewModel::ordenarClientes,
                            alEditar = consultaViewModel::editarCliente,
                            alEliminar = consultaViewModel::eliminarCliente
                        )
                        Pantalla.REGISTRO_CLIENTE -> PantallaRegistroCliente(
                            mensaje = estadoRegistro.mensaje,
                            alGuardar = { nombre, direccion, telefono, correo, preferencias ->
                                registroViewModel.registrarCliente(
                                    nombre, direccion, telefono, correo, preferencias
                                ) { mensaje ->
                                    navegar(Pantalla.CLIENTES, mensaje)
                                }
                            }
                        )
                        Pantalla.PRODUCTOS -> PantallaProductos(
                            catalogo = estadoConsulta.catalogo,
                            mensaje = estadoConsulta.mensaje
                        )
                        else -> Unit
                    }
                }
            }

            // Indicador de progreso con el mensaje de la pantalla que se está cargando.
            AnimatedVisibility(
                visible = cargando,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                IndicadorCarga(estadoMain.pantalla.mensajeCarga)
            }
        }
    }
}

@Composable
fun IndicadorCarga(mensaje: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Spacer(Modifier.height(12.dp))
        Text(mensaje, style = MaterialTheme.typography.bodyLarge)
    }
}