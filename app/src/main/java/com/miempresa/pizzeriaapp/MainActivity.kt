package com.miempresa.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.view.BarraSuperior
import com.miempresa.pizzeriaapp.view.PantallaClientes
import com.miempresa.pizzeriaapp.view.PantallaNuevoPedido
import com.miempresa.pizzeriaapp.view.PantallaPedidos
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

// Duración de las animaciones.
private const val DURACION_FADE_IN = 500
private const val DURACION_FADE_OUT = 300

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                AppPizzeria()
            }
        }
    }
}

// Fábricas que le indican a Android cómo crear cada ViewModel con sus repositorios.
private val mainViewModelFactory = viewModelFactory {
    initializer {
        MainViewModel(Dependencias.clienteRepositorio, Dependencias.pedidoRepositorio)
    }
}

private val registroViewModelFactory = viewModelFactory {
    initializer {
        RegistroViewModel(
            Dependencias.clienteRepositorio,
            Dependencias.pedidoRepositorio,
            Dependencias.productoRepositorio
        )
    }
}

private val consultaViewModelFactory = viewModelFactory {
    initializer {
        ConsultaViewModel(
            Dependencias.clienteRepositorio,
            Dependencias.pedidoRepositorio,
            Dependencias.productoRepositorio
        )
    }
}

// Contenedor común que corresponde a una barra con menú.
@Composable
fun AppPizzeria(
    mainViewModel: MainViewModel = viewModel(factory = mainViewModelFactory),
    registroViewModel: RegistroViewModel = viewModel(factory = registroViewModelFactory),
    consultaViewModel: ConsultaViewModel = viewModel(factory = consultaViewModelFactory)
) {
    // (observeAsState) cada vez que cambia un LiveData, la pantalla se redibuja sola.
    val estadoMain by mainViewModel.estado.observeAsState(EstadoMain())
    val estadoRegistro by registroViewModel.estado.observeAsState(EstadoRegistro())
    val estadoConsulta by consultaViewModel.estado.observeAsState(EstadoConsulta())

    // El indicador se muestra mientras cualquiera de los ViewModels espera la respuesta de su repositorio.
    val cargando = estadoMain.cargando || estadoRegistro.cargando || estadoConsulta.cargando

    // Cambia de pantalla y le pide al ViewModel correspondiente los datos que esa pantalla necesita.
    fun navegar(destino: Pantalla, mensaje: String? = null) {
        if (cargando || destino == estadoMain.pantalla) return

        mainViewModel.navegarA(destino)
        when (destino) {
            Pantalla.INICIO -> Unit
            Pantalla.CLIENTES -> consultaViewModel.cargarClientes(mensaje)
            Pantalla.PEDIDOS -> consultaViewModel.cargarPedidos(mensaje)
            Pantalla.PRODUCTOS -> consultaViewModel.cargarCatalogo()
            Pantalla.REGISTRO_CLIENTE -> registroViewModel.prepararRegistroCliente()
            Pantalla.NUEVO_PEDIDO -> registroViewModel.cargarFormularioPedido()
        }
    }

    // Botón atrás del teléfono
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
            Pantalla.entries.forEach { pantalla ->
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
                            clientes = estadoConsulta.clientes,
                            mensaje = estadoConsulta.mensaje,
                            alRegistrarCliente = { navegar(Pantalla.REGISTRO_CLIENTE) }
                        )
                        Pantalla.REGISTRO_CLIENTE -> PantallaRegistroCliente(
                            mensaje = estadoRegistro.mensaje,
                            alGuardar = { nombre, direccion, telefono, correo ->
                                registroViewModel.registrarCliente(
                                    nombre,
                                    direccion,
                                    telefono,
                                    correo
                                ) { mensaje ->
                                    navegar(Pantalla.CLIENTES, mensaje)
                                }
                            }
                        )
                        Pantalla.NUEVO_PEDIDO -> PantallaNuevoPedido(
                            clientes = estadoRegistro.clientes,
                            catalogo = estadoRegistro.catalogo,
                            mensaje = estadoRegistro.mensaje,
                            calcularTotalesPedido = registroViewModel::calcularTotalesPedido,
                            alCrearPedido = { cliente, cantidades, notas ->
                                registroViewModel.crearPedido(
                                    cliente,
                                    cantidades,
                                    notas
                                ) { mensaje ->
                                    navegar(Pantalla.PEDIDOS, mensaje)
                                }
                            }
                        )
                        Pantalla.PEDIDOS -> PantallaPedidos(
                            pedidos = estadoConsulta.pedidos,
                            estadisticas = estadoConsulta.estadisticas,
                            mensaje = estadoConsulta.mensaje,
                            alAvanzarEstado = consultaViewModel::avanzarEstado
                        )
                        Pantalla.PRODUCTOS -> PantallaProductos(
                            catalogo = estadoConsulta.catalogo,
                            mensaje = estadoConsulta.mensaje
                        )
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