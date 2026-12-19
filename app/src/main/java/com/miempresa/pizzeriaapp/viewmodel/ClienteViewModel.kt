package com.miempresa.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.negocio.PEDIDOS_PARA_PROMO
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorio
import com.miempresa.pizzeriaapp.util.Resultado
import kotlinx.coroutines.launch

// Pestañas de la vista del cliente.
enum class PestanaCliente(val titulo: String) {
    EN_CURSO("En curso"),
    HISTORIAL("Historial"),
    PROMOCIONES("Promociones")
}

// Estados en que un pedido ya terminó.
private val ESTADOS_FINALES = setOf(EstadoPedido.ENTREGADO, EstadoPedido.CANCELADO)

// Estado de la vista del cliente.
data class EstadoCliente(
    val cargando: Boolean = true,
    val pedidos: List<Pedido> = emptyList(),
    val pestana: PestanaCliente = PestanaCliente.EN_CURSO,
    val mensaje: String? = null,
    val historial: HistorialPedido? = null
) {
    val enCurso: List<Pedido> get() = pedidos.filter { it.estado !in ESTADOS_FINALES }
    val anteriores: List<Pedido> get() = pedidos.filter { it.estado in ESTADOS_FINALES }
    val entregados: Int get() = pedidos.count { it.estado == EstadoPedido.ENTREGADO }
    val totalGastado: Int
        get() = pedidos.filter { it.estado != EstadoPedido.CANCELADO }.sumOf { it.calcularTotal() }

    // Pedidos entregados que faltan para el próximo beneficio de cliente frecuente.
    val faltanParaPromo: Int get() = PEDIDOS_PARA_PROMO - (entregados % PEDIDOS_PARA_PROMO)
}

/**
 * ViewModel de la vista del cliente.
 * Recibe el correo del cliente que inició sesión: así solo puede ver SUS pedidos.
 */
class ClienteViewModel(
    private val correo: String,
    private val pedidoRepositorio: PedidoRepositorio
) : ViewModel() {

    private val _estado = MutableLiveData(EstadoCliente())
    val estado: LiveData<EstadoCliente> = _estado

    private val estadoActual: EstadoCliente
        get() = _estado.value ?: EstadoCliente()

    init {
        cargar()
    }

    // silencioso = true: actualización automática, sin mostrar el indicador de carga.
    fun cargar(silencioso: Boolean = false) {
        if (!silencioso) _estado.value = estadoActual.copy(cargando = true, mensaje = null)
        viewModelScope.launch {
            _estado.value = when (val resultado = pedidoRepositorio.obtenerPedidos()) {
                is Resultado.Exito -> estadoActual.copy(
                    cargando = false,
                    mensaje = null,
                    pedidos = resultado.valor
                        .filter { it.cliente.correo == correo }
                        .sortedByDescending { it.fechaCreacion }
                )
                is Resultado.Error -> estadoActual.copy(
                    cargando = false,
                    mensaje = "Error: ${resultado.mensaje}"
                )
            }
        }
    }

    fun cambiarPestana(pestana: PestanaCliente) {
        _estado.value = estadoActual.copy(pestana = pestana)
    }

    // ---------- Seguimiento (mismo diálogo que usa el personal) ----------

    fun abrirHistorial(pedido: Pedido) = cargarHistorial(pedido, silencioso = false)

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
}