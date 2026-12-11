package com.miempresa.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.negocio.EstadisticasVentas
import com.miempresa.pizzeriaapp.negocio.calcularEstadisticas
import com.miempresa.pizzeriaapp.repositorio.ClienteRepositorio
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorio
import com.miempresa.pizzeriaapp.repositorio.ProductoRepositorio
import com.miempresa.pizzeriaapp.util.Resultado
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import kotlinx.coroutines.launch

// Estado de las pantallas de consulta: Clientes, Pedidos y Productos.
data class EstadoConsulta(
    val cargando: Boolean = false,
    val procesando: Boolean = false,
    val clientes: List<Cliente> = emptyList(),
    val pedidos: List<Pedido> = emptyList(),
    val estadisticas: EstadisticasVentas? = null,
    val catalogo: List<Producto> = emptyList(),
    val mensaje: String? = null
)

// Carga los datos que se muestran en las listas y gestiona el avance de estado de los pedidos.
class ConsultaViewModel(
    private val clienteRepositorio: ClienteRepositorio,
    private val pedidoRepositorio: PedidoRepositorio,
    private val productoRepositorio: ProductoRepositorio
) : ViewModel() {

    private val _estado = MutableLiveData(EstadoConsulta())
    val estado: LiveData<EstadoConsulta> = _estado

    private val estadoActual: EstadoConsulta
        get() = _estado.value ?: EstadoConsulta()

    // aviso para mostrar al terminar de cargar.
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

    // Avanza el pedido al siguiente estado. Si sale a reparto, avisa con alSalirAReparto.
    fun avanzarEstado(pedido: Pedido, alSalirAReparto: (Pedido) -> Unit = {}) =
        actualizarPedido(
            pedido,
            pedidoRepositorio::avanzarEstado,
            alTerminar = { actualizado ->
                if (actualizado.estado == EstadoPedido.EN_CAMINO) alSalirAReparto(actualizado)
            }
        ) { actualizado ->
            "Pedido N° ${actualizado.id} pasó a '${actualizado.estado.etiqueta}'."
        }

    // Cancela un pedido que todavía no sale a reparto.
    fun cancelarPedido(pedido: Pedido) =
        actualizarPedido(pedido, pedidoRepositorio::cancelarPedido) { cancelado ->
            "Pedido N° ${cancelado.id} cancelado."
        }

    // Lógica común: evita el doble toque, llama al repositorio y reemplaza solo el pedido que cambió.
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
                }
                is Resultado.Error -> _estado.value = estadoActual.copy(
                    procesando = false,
                    mensaje = "Error: ${resultado.mensaje}"
                )
            }
        }
    }
}