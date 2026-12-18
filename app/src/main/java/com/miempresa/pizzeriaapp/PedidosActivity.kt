package com.miempresa.pizzeriaapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miempresa.pizzeriaapp.componentes.AvisosPedido
import com.miempresa.pizzeriaapp.componentes.ExportadorPedidos
import com.miempresa.pizzeriaapp.componentes.ServicioEntrega
import com.miempresa.pizzeriaapp.componentes.escucharWifi
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.negocio.Promocion
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.view.BarraSuperior
import com.miempresa.pizzeriaapp.view.DialogoSeguimiento
import com.miempresa.pizzeriaapp.view.FiltrosPedidos
import com.miempresa.pizzeriaapp.view.PantallaNuevoPedido
import com.miempresa.pizzeriaapp.view.PantallaPedidos
import com.miempresa.pizzeriaapp.viewmodel.ConsultaViewModel
import com.miempresa.pizzeriaapp.viewmodel.EstadoConsulta
import com.miempresa.pizzeriaapp.viewmodel.EstadoRegistro
import com.miempresa.pizzeriaapp.viewmodel.Pantalla
import com.miempresa.pizzeriaapp.viewmodel.RegistroViewModel
import kotlinx.coroutines.delay

// Cada cuánto se revisan los pedidos atrasados (condición 4).
private const val REVISION_ATRASOS_MS = 30_000L

// Activity de gestión de pedidos.
class PedidosActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesionPersonal()) return   // sin sesión del personal → login
        enableEdgeToEdge()

        val pantallaInicial = intent.pantallaSolicitada() ?: Pantalla.PEDIDOS
        val idDestacado = intent.idPedidoDelEnlace()

        setContent {
            PizzeriaAppTheme {
                AppPedidos(
                    pantallaInicial = pantallaInicial,
                    alSalir = { finish() },
                    alIrA = { destino ->
                        startActivity(intentPara(this, destino))
                        finish()
                    },
                    alSalirAReparto = { pedido -> ServicioEntrega.iniciar(this, pedido) },
                    alCambiarEstado = { pedido -> AvisosPedido.notificarCambioEstado(this, pedido) },
                    alPromocion = { promocion -> AvisosPedido.notificarPromocion(this, promocion) },
                    alAtraso = { pedido, minutos -> AvisosPedido.notificarAtraso(this, pedido, minutos) },
                    alExportar = { pedidos -> ExportadorPedidos.compartir(this, pedidos) },
                    alCompartir = { pedido -> startActivity(intentCompartir(pedido)) },
                    idDestacado = idDestacado
                )
            }
        }

        // (Broadcast Receiver) avisa los cambios de Wi-Fi.
        escucharWifi { conectado ->
            val mensaje = if (conectado) "Conectado a Wi-Fi"
            else "Sin Wi-Fi: la app sigue funcionando con los datos locales"
            Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun AppPedidos(
    pantallaInicial: Pantalla,
    alSalir: () -> Unit,
    alIrA: (Pantalla) -> Unit,
    alSalirAReparto: (Pedido) -> Unit = {},
    alCambiarEstado: (Pedido) -> Unit = {},
    alPromocion: (Promocion) -> Unit = {},
    alAtraso: (Pedido, Long) -> Unit = { _, _ -> },
    alExportar: (List<Pedido>) -> Unit = {},
    alCompartir: (Pedido) -> Unit = {},
    idDestacado: Int? = null,
    registroViewModel: RegistroViewModel = viewModel(factory = registroViewModelFactory),
    consultaViewModel: ConsultaViewModel = viewModel(factory = consultaViewModelFactory)
) {
    val estadoRegistro by registroViewModel.estado.observeAsState(EstadoRegistro())
    val estadoConsulta by consultaViewModel.estado.observeAsState(EstadoConsulta())
    val cargando = estadoRegistro.cargando || estadoConsulta.cargando

    var pantalla by rememberSaveable { mutableStateOf(pantallaInicial) }
    var cargaInicialHecha by rememberSaveable { mutableStateOf(false) }

    fun cargar(destino: Pantalla, mensaje: String? = null) {
        if (destino == Pantalla.NUEVO_PEDIDO) registroViewModel.cargarFormularioPedido()
        else consultaViewModel.cargarPedidos(mensaje)
    }

    fun navegar(destino: Pantalla, mensaje: String? = null) {
        if (cargando) return
        if (destino !in PANTALLAS_DE_PEDIDOS) {
            alIrA(destino)
            return
        }
        if (destino == pantalla && mensaje == null) return
        pantalla = destino
        cargar(destino, mensaje)
    }

    // Desde Nuevo pedido se vuelve al listado, desde el listado se cierra la Activity.
    fun volver() {
        if (pantalla == Pantalla.NUEVO_PEDIDO) navegar(Pantalla.PEDIDOS) else alSalir()
    }

    LaunchedEffect(Unit) {
        if (!cargaInicialHecha) {
            cargar(pantalla)
            cargaInicialHecha = true
        }
    }

    // Condición 4: revisión automática de pedidos atrasados mientras la pantalla está abierta.
    LaunchedEffect(Unit) {
        while (true) {
            delay(REVISION_ATRASOS_MS)
            consultaViewModel.revisarAtrasos(alAtraso)
        }
    }

    BackHandler { volver() }

    val avisoEnlace = if (
        idDestacado != null && cargaInicialHecha && !estadoConsulta.cargando &&
        estadoConsulta.pedidos.none { it.id == idDestacado }
    ) "Error: no existe el pedido N° $idDestacado." else null

    Scaffold(
        topBar = {
            BarraSuperior(
                pantalla = pantalla,
                alVolver = { volver() },
                alNavegar = { destino -> navegar(destino) }
            )
        },
        floatingActionButton = {
            if (pantalla == Pantalla.PEDIDOS && !cargando) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Solo se puede exportar si hay pedidos.
                    if (estadoConsulta.pedidos.isNotEmpty()) {
                        ExtendedFloatingActionButton(
                            onClick = { alExportar(estadoConsulta.pedidos) },
                            icon = { Icon(Icons.Default.Share, contentDescription = null) },
                            text = { Text("Exportar CSV") },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    }
                    ExtendedFloatingActionButton(
                        onClick = { navegar(Pantalla.NUEVO_PEDIDO) },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text("Nuevo pedido") }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PANTALLAS_DE_PEDIDOS.forEach { opcion ->
                AnimatedVisibility(
                    visible = !cargando && pantalla == opcion,
                    enter = fadeIn(animationSpec = tween(500)),
                    exit = fadeOut(animationSpec = tween(300))
                ) {
                    if (opcion == Pantalla.PEDIDOS) {
                        PantallaPedidos(
                            pedidos = estadoConsulta.pedidosVisibles,
                            estadisticas = estadoConsulta.estadisticas,
                            mensaje = estadoConsulta.mensaje ?: avisoEnlace,
                            alAvanzarEstado = { pedido ->
                                consultaViewModel.avanzarEstado(pedido, alSalirAReparto, alCambiarEstado, alPromocion)
                            },
                            alCancelar = { pedido -> consultaViewModel.cancelarPedido(pedido, alCambiarEstado) },
                            alCompartir = alCompartir,
                            idDestacado = idDestacado,
                            filtros = FiltrosPedidos(
                                estado = estadoConsulta.filtroEstado,
                                busqueda = estadoConsulta.busquedaPedidos,
                                orden = estadoConsulta.ordenPedidos,
                                conteo = estadoConsulta.conteoPorEstado,
                                total = estadoConsulta.pedidos.size,
                                alFiltrar = consultaViewModel::filtrarPorEstado,
                                alBuscar = consultaViewModel::buscarPedidos,
                                alOrdenar = consultaViewModel::ordenarPedidos,
                                entrega = estadoConsulta.filtroEntrega,
                                soloHoy = estadoConsulta.soloHoy,
                                alFiltrarEntrega = consultaViewModel::filtrarPorEntrega,
                                alAlternarHoy = consultaViewModel::alternarSoloHoy,
                                alLimpiar = consultaViewModel::limpiarFiltrosPedidos
                            ),
                            alEditar = consultaViewModel::editarPedido,
                            alEliminar = consultaViewModel::eliminarPedido,
                            alVerSeguimiento = consultaViewModel::abrirHistorial
                        )
                    } else {
                        PantallaNuevoPedido(
                            clientes = estadoRegistro.clientes,
                            catalogo = estadoRegistro.catalogo,
                            mensaje = estadoRegistro.mensaje,
                            calcularTotalesPedido = registroViewModel::calcularTotalesPedido,
                            alCrearPedido = { cliente, cantidades, notas, tamano, tipoEntrega ->
                                registroViewModel.crearPedido(cliente, cantidades, notas, tamano, tipoEntrega) { mensaje ->
                                    navegar(Pantalla.PEDIDOS, mensaje)
                                }
                            }
                        )
                    }
                }
            }

            // Indicador de progreso mientras se cargan los datos.
            AnimatedVisibility(
                visible = cargando,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                IndicadorCarga(pantalla.mensajeCarga)
            }

            // Seguimiento en tiempo real del pedido elegido (se abre con el botón ⓘ).
            estadoConsulta.historial?.let { historial ->
                DialogoSeguimiento(
                    historial = historial,
                    alRefrescar = consultaViewModel::refrescarHistorial,
                    alCerrar = consultaViewModel::cerrarHistorial
                )
            }
        }
    }
}