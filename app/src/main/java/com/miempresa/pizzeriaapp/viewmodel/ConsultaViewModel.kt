package com.miempresa.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.EventoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.modelo.TamanoPizza
import com.miempresa.pizzeriaapp.modelo.TipoEntrega
import com.miempresa.pizzeriaapp.negocio.EstadisticasVentas
import com.miempresa.pizzeriaapp.negocio.EtapaSeguimiento
import com.miempresa.pizzeriaapp.negocio.OrdenClientes
import com.miempresa.pizzeriaapp.negocio.OrdenPedidos
import com.miempresa.pizzeriaapp.negocio.Promocion
import com.miempresa.pizzeriaapp.negocio.armarSeguimiento
import com.miempresa.pizzeriaapp.negocio.calcularEstadisticas
import com.miempresa.pizzeriaapp.negocio.contarPorEstado
import com.miempresa.pizzeriaapp.negocio.filtrarClientes
import com.miempresa.pizzeriaapp.negocio.filtrarPedidos
import com.miempresa.pizzeriaapp.negocio.pedidosAtrasados
import com.miempresa.pizzeriaapp.negocio.promocionPorFidelidad
import com.miempresa.pizzeriaapp.repositorio.ClienteRepositorio
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorio
import com.miempresa.pizzeriaapp.repositorio.ProductoRepositorio
import com.miempresa.pizzeriaapp.util.Resultado
import kotlinx.coroutines.launch

// Historial abierto en el diálogo de seguimiento.
data class HistorialPedido(
    val pedido: Pedido,
    val eventos: List<EventoPedido> = emptyList(),
    val cargando: Boolean = true,
    val error: String? = null
) {
    val seguimiento: List<EtapaSeguimiento> get() = armarSeguimiento(pedido, eventos)
}

// Estado de las pantallas de consulta (Clientes, Pedidos y Productos).
data class EstadoConsulta(
    val cargando: Boolean = false,
    val procesando: Boolean = false,
    val clientes: List<Cliente> = emptyList(),
    val pedidos: List<Pedido> = emptyList(),
    val estadisticas: EstadisticasVentas? = null,
    val catalogo: List<Producto> = emptyList(),
    val mensaje: String? = null,
    // Filtros de pedidos.
    val filtroEstado: EstadoPedido? = null,
    val busquedaPedidos: String = "",
    val ordenPedidos: OrdenPedidos = OrdenPedidos.RECIENTES,
    val filtroEntrega: TipoEntrega? = null,
    val soloHoy: Boolean = false,
    // Seguimiento abierto (null = diálogo cerrado).
    val historial: HistorialPedido? = null,
    // Filtros de clientes.
    val busquedaClientes: String = "",
    val ordenClientes: OrdenClientes = OrdenClientes.NOMBRE
) {
    // Lo que se muestra en pantalla: la lista completa ya filtrada y ordenada.
    val pedidosVisibles: List<Pedido>
        get() = filtrarPedidos(pedidos, filtroEstado, busquedaPedidos, ordenPedidos, filtroEntrega, soloHoy)
    val conteoPorEstado: Map<EstadoPedido, Int>
        get() = contarPorEstado(pedidos)
    val clientesVisibles: List<Cliente>
        get() = filtrarClientes(clientes, busquedaClientes, ordenClientes)
}

// Carga los datos de las listas y gestiona edición, eliminación, filtros, seguimiento y alertas.
class ConsultaViewModel(
    private val clienteRepositorio: ClienteRepositorio,
    private val pedidoRepositorio: PedidoRepositorio,
    private val productoRepositorio: ProductoRepositorio
) : ViewModel() {

    private val _estado = MutableLiveData(EstadoConsulta())
    val estado: LiveData<EstadoConsulta> = _estado

    private val estadoActual: EstadoConsulta
        get() = _estado.value ?: EstadoConsulta()

    // ---------- Carga ----------

    fun cargarClientes(mensaje: String? = null) {
        _estado.value = estadoActual.copy(cargando = true, mensaje = null)
        viewModelScope.launch {
            _estado.value = when (val resultado = clienteRepositorio.obtenerClientes()) {
                is Resultado.Exito -> estadoActual.copy(
                    cargando = false,
                    clientes = resultado.valor,
                    mensaje = mensaje
                )
                is Resultado.Error -> estadoActual.copy(
                    cargando = false,
                    clientes = emptyList(),
                    mensaje = "Error: ${resultado.mensaje}"
                )
            }
        }
    }

    fun cargarPedidos(mensaje: String? = null) {
        _estado.value = estadoActual.copy(cargando = true, mensaje = null)
        viewModelScope.launch {
            _estado.value = when (val resultado = pedidoRepositorio.obtenerPedidos()) {
                is Resultado.Exito -> estadoActual.copy(
                    cargando = false,
                    pedidos = resultado.valor,
                    estadisticas = calcularEstadisticas(resultado.valor),
                    mensaje = mensaje
                )
                is Resultado.Error -> estadoActual.copy(
                    cargando = false,
                    pedidos = emptyList(),
                    estadisticas = null,
                    mensaje = "Error: ${resultado.mensaje}"
                )
            }
        }
    }

    fun cargarCatalogo() {
        _estado.value = estadoActual.copy(cargando = true, mensaje = null)
        viewModelScope.launch {
            _estado.value = when (val resultado = productoRepositorio.obtenerCatalogo()) {
                is Resultado.Exito -> estadoActual.copy(cargando = false, catalogo = resultado.valor)
                is Resultado.Error -> estadoActual.copy(
                    cargando = false,
                    catalogo = emptyList(),
                    mensaje = "Error: ${resultado.mensaje}"
                )
            }
        }
    }

    // ---------- Filtros (solo cambian lo que se ve, no vuelven a leer la base de datos) ----------

    fun filtrarPorEstado(estado: EstadoPedido?) {
        _estado.value = estadoActual.copy(filtroEstado = estado)
    }

    fun buscarPedidos(texto: String) {
        _estado.value = estadoActual.copy(busquedaPedidos = texto)
    }

    fun ordenarPedidos(orden: OrdenPedidos) {
        _estado.value = estadoActual.copy(ordenPedidos = orden)
    }

    fun filtrarPorEntrega(tipo: TipoEntrega?) {
        _estado.value = estadoActual.copy(filtroEntrega = tipo)
    }

    fun alternarSoloHoy() {
        _estado.value = estadoActual.copy(soloHoy = !estadoActual.soloHoy)
    }

    fun limpiarFiltrosPedidos() {
        _estado.value = estadoActual.copy(
            filtroEstado = null,
            busquedaPedidos = "",
            filtroEntrega = null,
            soloHoy = false
        )
    }

    fun buscarClientes(texto: String) {
        _estado.value = estadoActual.copy(busquedaClientes = texto)
    }

    fun ordenarClientes(orden: OrdenClientes) {
        _estado.value = estadoActual.copy(ordenClientes = orden)
    }

    // ---------- Pedidos ----------

    // Avanza el pedido al siguiente estado y dispara los avisos que correspondan.
    fun avanzarEstado(
        pedido: Pedido,
        alSalirAReparto: (Pedido) -> Unit = {},
        alCambiarEstado: (Pedido) -> Unit = {},
        alPromocion: (Promocion) -> Unit = {}
    ) = actualizarPedido(
        pedido,
        pedidoRepositorio::avanzarEstado,
        alTerminar = { actualizado ->
            alCambiarEstado(actualizado)                                          // condición 1
            if (actualizado.estado == EstadoPedido.EN_CAMINO) alSalirAReparto(actualizado)
            if (actualizado.estado == EstadoPedido.ENTREGADO) {                   // condición 5
                promocionPorFidelidad(actualizado.cliente, estadoActual.pedidos)?.let(alPromocion)
            }
        }
    ) { actualizado ->
        "Pedido N° ${actualizado.id} pasó a '${actualizado.estado.etiqueta}'."
    }

    // Cancela un pedido que todavía no sale a reparto.
    fun cancelarPedido(pedido: Pedido, alCambiarEstado: (Pedido) -> Unit = {}) =
        actualizarPedido(pedido, pedidoRepositorio::cancelarPedido, alTerminar = alCambiarEstado) { cancelado ->
            "Pedido N° ${cancelado.id} cancelado."
        }

    // Edita notas, tamaño y tipo de entrega.
    fun editarPedido(pedido: Pedido, notas: String, tamano: TamanoPizza, tipoEntrega: TipoEntrega) =
        actualizarPedido(
            pedido,
            { p -> pedidoRepositorio.actualizarPedido(p, notas, tamano, tipoEntrega) }
        ) { actualizado -> "Pedido N° ${actualizado.id} actualizado." }

    fun eliminarPedido(pedido: Pedido) =
        procesar({ pedidoRepositorio.eliminarPedido(pedido) }) { eliminado ->
            val pedidos = estadoActual.pedidos.filterNot { it.id == eliminado.id }
            estadoActual.copy(
                procesando = false,
                pedidos = pedidos,
                estadisticas = calcularEstadisticas(pedidos),
                mensaje = "Pedido N° ${eliminado.id} eliminado."
            )
        }

    // ---------- Clientes ----------

    fun editarCliente(cliente: Cliente, nombre: String, direccion: String, telefono: String, preferencias: String) =
        procesar({
            clienteRepositorio.actualizarCliente(cliente.correo, nombre, direccion, telefono, preferencias)
        }) { actualizado ->
            estadoActual.copy(
                procesando = false,
                clientes = estadoActual.clientes.map { if (it.correo == actualizado.correo) actualizado else it },
                mensaje = "Cliente ${actualizado.nombre} actualizado."
            )
        }

    fun eliminarCliente(cliente: Cliente) =
        procesar({ clienteRepositorio.eliminarCliente(cliente) }) { eliminado ->
            estadoActual.copy(
                procesando = false,
                clientes = estadoActual.clientes.filterNot { it.correo == eliminado.correo },
                mensaje = "Cliente ${eliminado.nombre} eliminado."
            )
        }

    // ---------- Seguimiento e historial ----------

    fun abrirHistorial(pedido: Pedido) = cargarHistorial(pedido, silencioso = false)

    // Lo llama el diálogo cada pocos segundos (seguimiento en tiempo real), sin mostrar indicador.
    fun refrescarHistorial() {
        val abierto = estadoActual.historial ?: return
        val pedido = estadoActual.pedidos.find { it.id == abierto.pedido.id } ?: abierto.pedido
        cargarHistorial(pedido, silencioso = true)
    }

    fun cerrarHistorial() {
        _estado.value = estadoActual.copy(historial = null)
    }

    private fun cargarHistorial(pedido: Pedido, silencioso: Boolean) {
        if (!silencioso) _estado.value = estadoActual.copy(historial = HistorialPedido(pedido))
        viewModelScope.launch {
            val resultado = pedidoRepositorio.obtenerHistorial(pedido.id)
            // Si el diálogo se cerró mientras se cargaba, no se hace nada.
            val abierto = estadoActual.historial
            if (abierto == null || abierto.pedido.id != pedido.id) return@launch
            _estado.value = estadoActual.copy(
                historial = when (resultado) {
                    is Resultado.Exito -> abierto.copy(
                        pedido = pedido,
                        eventos = resultado.valor,
                        cargando = false,
                        error = null
                    )
                    is Resultado.Error -> abierto.copy(cargando = false, error = resultado.mensaje)
                }
            )
        }
    }

    // ---------- Alertas automáticas ----------

    /**
     * Condición 4: busca pedidos atrasados en cocina. Cada pedido se alerta una sola vez
     * y la alerta también queda registrada en su historial.
     */
    fun revisarAtrasos(alDetectar: (Pedido, Long) -> Unit) {
        pedidosAtrasados(estadoActual.pedidos, System.currentTimeMillis())
            .filter { (pedido, _) -> atrasosAvisados.add(pedido.id) }   // add() es false si ya se avisó
            .forEach { (pedido, minutos) ->
                alDetectar(pedido, minutos)
                viewModelScope.launch {
                    pedidoRepositorio.registrarEvento(pedido.id, "Alerta automática: $minutos min en cocina")
                }
            }
    }

    // ---------- Apoyo ----------

    // Reemplaza el pedido modificado dentro de la lista y recalcula las estadísticas.
    private fun actualizarPedido(
        pedido: Pedido,
        operacion: suspend (Pedido) -> Resultado<Pedido>,
        alTerminar: (Pedido) -> Unit = {},
        mensajeExito: (Pedido) -> String
    ) {
        if (estadoActual.procesando) return
        _estado.value = estadoActual.copy(procesando = true)

        viewModelScope.launch {
            when (val resultado = operacion(pedido)) {
                is Resultado.Exito -> {
                    val actualizado = resultado.valor
                    val pedidos = estadoActual.pedidos.map { if (it.id == actualizado.id) actualizado else it }
                    _estado.value = estadoActual.copy(
                        procesando = false,
                        pedidos = pedidos,
                        estadisticas = calcularEstadisticas(pedidos),
                        mensaje = mensajeExito(actualizado)
                    )
                    alTerminar(actualizado)
                    // Si el seguimiento de este pedido está abierto, se actualiza al instante.
                    if (estadoActual.historial?.pedido?.id == actualizado.id) {
                        cargarHistorial(actualizado, silencioso = true)
                    }
                }
                is Resultado.Error -> _estado.value = estadoActual.copy(
                    procesando = false,
                    mensaje = "Error: ${resultado.mensaje}"
                )
            }
        }
    }

    // Ejecuta una operación evitando dobles toques; si falla, muestra el error.
    private fun <T> procesar(operacion: suspend () -> Resultado<T>, alExito: (T) -> EstadoConsulta) {
        if (estadoActual.procesando) return
        _estado.value = estadoActual.copy(procesando = true)

        viewModelScope.launch {
            _estado.value = when (val resultado = operacion()) {
                is Resultado.Exito -> alExito(resultado.valor)
                is Resultado.Error -> estadoActual.copy(procesando = false, mensaje = "Error: ${resultado.mensaje}")
            }
        }
    }

    private companion object {
        // Compartido por toda la app, para no repetir la alerta de atraso al cambiar de pantalla.
        val atrasosAvisados = mutableSetOf<Int>()
    }
}