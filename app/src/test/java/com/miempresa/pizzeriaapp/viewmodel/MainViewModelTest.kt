package com.miempresa.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    // LiveData actualiza su valor al instante, sin el hilo principal de Android.
    @get:Rule
    val reglaLiveData = InstantTaskExecutorRule()

    @get:Rule
    val reglaCorrutinas = ReglaCorrutinas()

    private fun crearViewModel(latencia: Long = 0L) =
        MainViewModel(ClienteRepositorioFalso(latencia), PedidoRepositorioFalso(latencia))

    @Test
    fun alIniciar_cargaElResumenDesdeLosRepositorios() = runTest {
        val viewModel = crearViewModel()
        assertTrue(viewModel.estado.value!!.cargando)

        advanceUntilIdle()

        val estado = viewModel.estado.value!!
        assertFalse(estado.cargando)
        assertEquals(1, estado.totalClientes)
        assertEquals(1, estado.totalPedidos)
        assertEquals("Camila Rojas", estado.ultimoCliente)
    }

    // El título debe corresponder al destino durante la carga.
    @Test
    fun navegarA_cambiaElTituloAntesDeQueTermineLaCarga() = runTest {
        val viewModel = crearViewModel(latencia = 1_000)
        advanceUntilIdle()
        viewModel.navegarA(Pantalla.PEDIDOS)

        viewModel.navegarA(Pantalla.INICIO)
        advanceTimeBy(500)

        val estado = viewModel.estado.value!!
        assertTrue(estado.cargando)
        assertEquals("PizzeriaApp", estado.pantalla.titulo)
    }

    @Test
    fun destinoAlVolver_desdeRegistroVuelveAClientes() = runTest {
        val viewModel = crearViewModel()
        advanceUntilIdle()

        viewModel.navegarA(Pantalla.REGISTRO_CLIENTE)
        assertEquals(Pantalla.CLIENTES, viewModel.destinoAlVolver())

        viewModel.navegarA(Pantalla.PRODUCTOS)
        assertEquals(Pantalla.INICIO, viewModel.destinoAlVolver())
    }

    // Si una de las dos lecturas falla, el indicador se apaga y se muestra el error.
    @Test
    fun alIniciar_siFallaUnaLecturaMuestraElErrorYApagaLaCarga() = runTest {
        val pedidos = PedidoRepositorioFalso().apply { errorAlLeer = "Sin conexión." }
        val viewModel = MainViewModel(ClienteRepositorioFalso(), pedidos)

        advanceUntilIdle()

        val estado = viewModel.estado.value!!
        assertFalse(estado.cargando)
        assertEquals("Error: Sin conexión.", estado.mensaje)
        assertEquals(0, estado.totalClientes)
    }
}