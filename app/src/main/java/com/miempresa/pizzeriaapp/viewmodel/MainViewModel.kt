package com.miempresa.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.repositorio.ClienteRepositorio
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorio
import com.miempresa.pizzeriaapp.util.Resultado
import kotlinx.coroutines.launch

// Estado de la pantalla principal.
data class EstadoMain(
    val pantalla: Pantalla = Pantalla.INICIO,
    val cargando: Boolean = true,
    val totalClientes: Int = 0,
    val totalPedidos: Int = 0,
    val ultimoCliente: String? = null,
    val ultimosPedidos: List<Pedido> = emptyList(),
    val mensaje: String? = null
)

// Coordina la navegación y carga el resumen de la pantalla de Inicio.
// Recibe los repositorios por constructor (interfaces).
class MainViewModel(
    private val clienteRepositorio: ClienteRepositorio,
    private val pedidoRepositorio: PedidoRepositorio
) : ViewModel() {

    private val _estado = MutableLiveData(EstadoMain())
    val estado: LiveData<EstadoMain> = _estado
    private val estadoActual: EstadoMain
        get() = _estado.value ?: EstadoMain()

    init {
        cargarResumen()
    }

    // Cambia de pantalla.
    fun navegarA(destino: Pantalla) {
        _estado.value = estadoActual.copy(pantalla = destino)
        if (destino == Pantalla.INICIO) cargarResumen()
    }

    // Botón atrás.
    fun destinoAlVolver(): Pantalla =
        if (estadoActual.pantalla == Pantalla.REGISTRO_CLIENTE) Pantalla.CLIENTES else Pantalla.INICIO

    // Al volver de otra Activity, Inicio se actualiza (por ejemplo, con un pedido nuevo).
    fun actualizarResumenSiEstaEnInicio() {
        if (estadoActual.pantalla == Pantalla.INICIO) cargarResumen()
    }

    // El indicador se ve exactamente mientras los repositorios responden.
    private fun cargarResumen() {
        _estado.value = estadoActual.copy(cargando = true, mensaje = null)
        viewModelScope.launch {
            val clientes = clienteRepositorio.obtenerClientes()
            val pedidos = pedidoRepositorio.obtenerPedidos()

            // El resumen necesita ambas listas, solo es éxito si las dos lecturas funcionaron.
            _estado.value = if (clientes is Resultado.Exito && pedidos is Resultado.Exito) {
                estadoActual.copy(
                    cargando = false,
                    totalClientes = clientes.valor.size,
                    totalPedidos = pedidos.valor.size,
                    ultimoCliente = clientes.valor.lastOrNull()?.nombre,
                    ultimosPedidos = pedidos.valor.takeLast(3).reversed()   // los 3 más recientes primero
                )
            } else {
                // Se toma el mensaje de la lectura que falló.
                val error = (clientes as? Resultado.Error) ?: (pedidos as? Resultado.Error)
                estadoActual.copy(
                    cargando = false,
                    totalClientes = 0,
                    totalPedidos = 0,
                    ultimoCliente = null,
                    ultimosPedidos = emptyList(),
                    mensaje = "Error: ${error?.mensaje}"
                )
            }
        }
    }
}