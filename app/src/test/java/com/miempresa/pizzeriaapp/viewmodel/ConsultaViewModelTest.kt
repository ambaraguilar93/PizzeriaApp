package com.miempresa.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConsultaViewModelTest {

    @get:Rule
    val reglaLiveData = InstantTaskExecutorRule()

    @get:Rule
    val reglaCorrutinas = ReglaCorrutinas()

    private fun crearViewModel(latencia: Long = 0L) = ConsultaViewModel(
        ClienteRepositorioFalso(latencia),
        PedidoRepositorioFalso(latencia),
        ProductoRepositorioFalso(latencia)
    )

    // El indicador debe durar lo que tarda la carga real.
    @Test
    fun cargarPedidos_elIndicadorDuraLoQueTardaElRepositorio() = runTest {
        val viewModel = crearViewModel(latencia = 2_000)

        viewModel.cargarPedidos()
        advanceTimeBy(1_999)
        assertTrue(viewModel.estado.value!!.cargando)

        advanceTimeBy(2)
        val estado = viewModel.estado.value!!
        assertFalse(estado.cargando)
        assertEquals(1, estado.pedidos.size)
        assertNotNull(estado.estadisticas)
    }

    @Test
    fun cargarClientes_muestraElMensajeRecibido() = runTest {
        val viewModel = crearViewModel()

        viewModel.cargarClientes("Cliente Ana registrado.")
        advanceUntilIdle()

        assertEquals(1, viewModel.estado.value!!.clientes.size)
        assertEquals("Cliente Ana registrado.", viewModel.estado.value!!.mensaje)
    }

    @Test
    fun avanzarEstado_actualizaElPedidoYLasEstadisticas() = runTest {
        val viewModel = crearViewModel()
        viewModel.cargarPedidos()
        advanceUntilIdle()
        val pedido = viewModel.estado.value!!.pedidos.first()

        viewModel.avanzarEstado(pedido)
        advanceUntilIdle()

        val estado = viewModel.estado.value!!
        assertEquals(EstadoPedido.LISTO, estado.pedidos.first().estado)
        assertEquals("Pedido N° 1 pasó a 'Listo'.", estado.mensaje)
        assertFalse(estado.procesando)
    }

    @Test
    fun cargarCatalogo_siFallaQuedaVacioYMuestraElError() = runTest {
        val productos = ProductoRepositorioFalso().apply { errorAlLeer = "Sin conexión." }
        val viewModel =
            ConsultaViewModel(ClienteRepositorioFalso(), PedidoRepositorioFalso(), productos)

        viewModel.cargarCatalogo()
        advanceUntilIdle()

        val estado = viewModel.estado.value!!
        assertFalse(estado.cargando)
        assertTrue(estado.catalogo.isEmpty())
        assertEquals("Error: Sin conexión.", estado.mensaje)
    }
}

