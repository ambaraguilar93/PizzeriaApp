package com.miempresa.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.modelo.TamanoPizza
import com.miempresa.pizzeriaapp.modelo.TipoEntrega
import com.miempresa.pizzeriaapp.negocio.Totales
import com.miempresa.pizzeriaapp.negocio.calcularTotales
import com.miempresa.pizzeriaapp.negocio.expandirCantidades
import com.miempresa.pizzeriaapp.repositorio.ClienteRepositorio
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorio
import com.miempresa.pizzeriaapp.repositorio.ProductoRepositorio
import com.miempresa.pizzeriaapp.util.Resultado
import kotlinx.coroutines.launch

// Estado de los formularios (Registrar cliente y Nuevo pedido).
data class EstadoRegistro(
    val cargando: Boolean = false,
    val guardando: Boolean = false,
    val clientes: List<Cliente> = emptyList(),
    val catalogo: List<Producto> = emptyList(),
    val mensaje: String? = null
)

// Recibe los datos de los formularios y los envía al repositorio.
class RegistroViewModel(
    private val clienteRepositorio: ClienteRepositorio,
    private val pedidoRepositorio: PedidoRepositorio,
    private val productoRepositorio: ProductoRepositorio
) : ViewModel() {

    private val _estado = MutableLiveData(EstadoRegistro())
    val estado: LiveData<EstadoRegistro> = _estado

    private val estadoActual: EstadoRegistro
        get() = _estado.value ?: EstadoRegistro()

    // El formulario de cliente no necesita datos, solo se limpia el mensaje anterior.
    fun prepararRegistroCliente() {
        _estado.value = estadoActual.copy(mensaje = null)
    }

    // El formulario de pedido necesita la lista de clientes y el catálogo.
    fun cargarFormularioPedido() {
        _estado.value = estadoActual.copy(cargando = true, mensaje = null)
        viewModelScope.launch {
            val clientes = clienteRepositorio.obtenerClientes()
            val catalogo = productoRepositorio.obtenerCatalogo()

            _estado.value = if (clientes is Resultado.Exito && catalogo is Resultado.Exito) {
                estadoActual.copy(cargando = false, clientes = clientes.valor, catalogo = catalogo.valor)
            } else {
                val error = (clientes as? Resultado.Error) ?: (catalogo as? Resultado.Error)
                estadoActual.copy(
                    cargando = false,
                    clientes = emptyList(),
                    catalogo = emptyList(),
                    mensaje = "Error: ${error?.mensaje}"
                )
            }
        }
    }

    // Totales en vivo del formulario.
    fun calcularTotalesPedido(cantidades: Map<Producto, Int>): Totales =
        calcularTotales(expandirCantidades(cantidades))

    fun registrarCliente(
        nombre: String,
        direccion: String,
        telefono: String,
        correo: String,
        preferencias: String,
        alRegistrar: (mensaje: String) -> Unit
    ) {
        if (estadoActual.guardando) return
        _estado.value = estadoActual.copy(guardando = true, mensaje = null)

        viewModelScope.launch {
            when (val resultado = clienteRepositorio.registrarCliente(nombre, direccion, telefono, correo, preferencias)) {
                is Resultado.Exito -> {
                    _estado.value = estadoActual.copy(guardando = false)
                    alRegistrar("Cliente ${resultado.valor.nombre} registrado.")
                }
                is Resultado.Error -> _estado.value = estadoActual.copy(
                    guardando = false,
                    mensaje = "Error: ${resultado.mensaje}"
                )
            }
        }
    }

    fun crearPedido(
        cliente: Cliente?,
        cantidades: Map<Producto, Int>,
        notas: String,
        tamano: TamanoPizza,
        tipoEntrega: TipoEntrega,
        alCrear: (mensaje: String) -> Unit
    ) {
        if (estadoActual.guardando) return
        _estado.value = estadoActual.copy(guardando = true, mensaje = null)

        viewModelScope.launch {
            when (val resultado = pedidoRepositorio.crearPedido(cliente, cantidades, notas, tamano, tipoEntrega)) {
                is Resultado.Exito -> {
                    _estado.value = estadoActual.copy(guardando = false)
                    val pedido = resultado.valor
                    alCrear("Pedido N° ${pedido.id} creado para ${pedido.cliente.nombre}.")
                }
                is Resultado.Error -> _estado.value = estadoActual.copy(
                    guardando = false,
                    mensaje = "Error: ${resultado.mensaje}"
                )
            }
        }
    }
}