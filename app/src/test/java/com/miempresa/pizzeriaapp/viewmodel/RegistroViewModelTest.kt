package com.miempresa.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest {

    @get:Rule
    val reglaLiveData = InstantTaskExecutorRule()

    @get:Rule
    val reglaCorrutinas = ReglaCorrutinas()

    private val clientes = ClienteRepositorioFalso()
    private val productos = ProductoRepositorioFalso()
    private val viewModel = RegistroViewModel(clientes, PedidoRepositorioFalso(), productos)

    @Test
    fun registrarCliente_siSaleBienAvisaConElMensaje() = runTest {
        var mensajeRecibido: String? = null

        viewModel.registrarCliente("Ana", "Calle 1", "9876543210", "ana@correo.cl") { mensajeRecibido = it }
        advanceUntilIdle()

        assertEquals("Cliente Ana registrado.", mensajeRecibido)
        assertNull(viewModel.estado.value!!.mensaje)
        assertFalse(viewModel.estado.value!!.guardando)
    }

    @Test
    fun registrarCliente_siElRepositorioRechazaMuestraElError() = runTest {
        clientes.errorAlRegistrar = "El correo 'ana@' no es válido."
        var seLlamoAlRegistrar = false

        viewModel.registrarCliente("Ana", "Calle 1", "9876543210", "ana@") { seLlamoAlRegistrar = true }
        advanceUntilIdle()

        assertFalse(seLlamoAlRegistrar)
        assertEquals("Error: El correo 'ana@' no es válido.", viewModel.estado.value!!.mensaje)
    }

    @Test
    fun calcularTotalesPedido_aplicaDescuentoEIvaDelModelo() {
        val pepperoni = CATALOGO_PRUEBA[0]

        // 4 pizzas = $38.000, más de 3 pizzas → 10 % de descuento, luego 19 % de IVA.
        val totales = viewModel.calcularTotalesPedido(mapOf(pepperoni to 4))

        assertEquals(38_000, totales.subtotal)
        assertEquals(3_800, totales.descuento)
        assertEquals(40_698, totales.total)
    }

    @Test
    fun cargarFormularioPedido_siFallaElCatalogoMuestraElError() = runTest {
        productos.errorAlLeer = "Sin conexión."

        viewModel.cargarFormularioPedido()
        advanceUntilIdle()

        val estado = viewModel.estado.value!!
        assertFalse(estado.cargando)
        assertEquals("Error: Sin conexión.", estado.mensaje)
    }
}