package com.miempresa.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miempresa.pizzeriaapp.negocio.ResumenReparto
import com.miempresa.pizzeriaapp.negocio.resumirRepartos
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorio
import com.miempresa.pizzeriaapp.repositorio.RepartidorRepositorio
import com.miempresa.pizzeriaapp.util.Resultado
import kotlinx.coroutines.launch

// Estado de la pantalla de seguimiento de repartidores.
data class EstadoRepartidores(
    val cargando: Boolean = true,
    val repartos: List<ResumenReparto> = emptyList(),
    val mensaje: String? = null
)

// Carga los repartidores y los pedidos, y arma el seguimiento de cada uno.
class RepartidoresViewModel(
    private val repartidorRepositorio: RepartidorRepositorio,
    private val pedidoRepositorio: PedidoRepositorio
) : ViewModel() {

    private val _estado = MutableLiveData(EstadoRepartidores())
    val estado: LiveData<EstadoRepartidores> = _estado

    private val estadoActual: EstadoRepartidores
        get() = _estado.value ?: EstadoRepartidores()

    // Se carga al crearse; al girar la pantalla el ViewModel sobrevive y no recarga.
    init {
        cargar()
    }

    fun cargar() {
        _estado.value = estadoActual.copy(cargando = true, mensaje = null)
        viewModelScope.launch {
            val repartidores = repartidorRepositorio.obtenerRepartidores()
            val pedidos = pedidoRepositorio.obtenerPedidos()

            _estado.value = if (repartidores is Resultado.Exito && pedidos is Resultado.Exito) {
                estadoActual.copy(
                    cargando = false,
                    repartos = resumirRepartos(repartidores.valor, pedidos.valor)   // regla en el Modelo
                )
            } else {
                val error = (repartidores as? Resultado.Error) ?: (pedidos as? Resultado.Error)
                estadoActual.copy(cargando = false, repartos = emptyList(), mensaje = "Error: ${error?.mensaje}")
            }
        }
    }
}