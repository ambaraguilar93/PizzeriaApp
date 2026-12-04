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
            val clientes = clienteRepositorio.obtenerClientes()
            _estado.value = estadoActual.copy(cargando = false, clientes = clientes, mensaje = mensaje)
        }
    }

    fun cargarPedidos(mensaje: String? = null) {
        _estado.value = estadoActual.copy(cargando = true, mensaje = null)
        viewModelScope.launch {
            val pedidos = pedidoRepositorio.obtenerPedidos()
            _estado.value = estadoActual.copy(
                cargando = false,
                pedidos = pedidos,
                estadisticas = calcularEstadisticas(pedidos),   // la regla está en el Modelo (Operaciones.kt)
                mensaje = mensaje
            )
        }
    }

    fun cargarCatalogo() {
        _estado.value = estadoActual.copy(cargando = true, mensaje = null)
        viewModelScope.launch {
            val catalogo = productoRepositorio.obtenerCatalogo()
            _estado.value = estadoActual.copy(cargando = false, catalogo = catalogo)
        }
    }

    // Avanza el pedido al siguiente estado.
    fun avanzarEstado(pedido: Pedido) {
        if (estadoActual.procesando) return       // evita avanzar dos veces con un doble toque
        _estado.value = estadoActual.copy(procesando = true)

        viewModelScope.launch {
            when (val resultado = pedidoRepositorio.avanzarEstado(pedido)) {
                is Resultado.Exito -> {
                    val actualizado = resultado.valor
                    // Se reemplaza solo el pedido que cambió y se recalculan las estadísticas.
                    val pedidos = estadoActual.pedidos.map { if (it.id == actualizado.id) actualizado else it }
                    _estado.value = estadoActual.copy(
                        procesando = false,
                        pedidos = pedidos,
                        estadisticas = calcularEstadisticas(pedidos),
                        mensaje = "Pedido N° ${actualizado.id} pasó a '${actualizado.estado.etiqueta}'."
                    )
                }
                is Resultado.Error -> _estado.value = estadoActual.copy(
                    procesando = false,
                    mensaje = "Error: ${resultado.mensaje}"
                )
            }
        }
    }
}