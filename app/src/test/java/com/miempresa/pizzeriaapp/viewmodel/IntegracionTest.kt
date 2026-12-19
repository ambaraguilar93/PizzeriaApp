package com.miempresa.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.miempresa.pizzeriaapp.modelo.TamanoPizza
import com.miempresa.pizzeriaapp.modelo.TipoEntrega
import com.miempresa.pizzeriaapp.repositorio.ClienteRepositorioLocal
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorioLocal
import com.miempresa.pizzeriaapp.repositorio.ProductoRepositorioLocal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Prueba de integración. Los tres ViewModels con los repositorios Local compartidos.
// Verifica que lo que se registra en una pantalla se refleja en las demás.
@OptIn(ExperimentalCoroutinesApi::class)
class IntegracionTest {

    @get:Rule
    val reglaLiveData = InstantTaskExecutorRule()

    @get:Rule
    val reglaCorrutinas = ReglaCorrutinas()

    private val clientes = ClienteRepositorioLocal()
    private val pedidos = PedidoRepositorioLocal()
    private val productos = ProductoRepositorioLocal()

    @Test
    fun clienteRegistrado_apareceEnConsultaYEnElResumen() = runTest {
        val main = MainViewModel(clientes, pedidos)
        val registro = RegistroViewModel(clientes, pedidos, productos)
        val consulta = ConsultaViewModel(clientes, pedidos, productos)

        // Se registra en el formulario y, al terminar, se carga la lista.
        registro.registrarCliente("Ana Pérez", "Calle 1", "9876543210", "ana@correo.cl", "Sin cebolla") { mensaje ->
            consulta.cargarClientes(mensaje)
        }
        advanceUntilIdle()

        assertTrue(consulta.estado.value!!.clientes.any { it.nombre == "Ana Pérez" })
        assertEquals("Cliente Ana Pérez registrado.", consulta.estado.value!!.mensaje)

        main.navegarA(Pantalla.PEDIDOS)
        main.navegarA(Pantalla.INICIO)
        advanceUntilIdle()
        assertEquals(3, main.estado.value!!.totalClientes)
        assertEquals("Ana Pérez", main.estado.value!!.ultimoCliente)
    }

    @Test
    fun pedidoCreado_actualizaLaListaYLasEstadisticas() = runTest {
        val registro = RegistroViewModel(clientes, pedidos, productos)
        val consulta = ConsultaViewModel(clientes, pedidos, productos)

        registro.cargarFormularioPedido()
        advanceUntilIdle()
        val cliente = registro.estado.value!!.clientes.first()
        val pepperoni = registro.estado.value!!.catalogo.first()

        registro.crearPedido(
            cliente, mapOf(pepperoni to 2), "Sin cebolla", TamanoPizza.FAMILIAR, TipoEntrega.RETIRO
        ) { mensaje ->
            consulta.cargarPedidos(mensaje)
        }
        advanceUntilIdle()

        val estado = consulta.estado.value!!
        assertEquals(3, estado.pedidos.size)
        assertEquals(3, estado.estadisticas!!.cantidadPedidos)
        assertEquals("Pedido N° 3 creado para ${cliente.nombre}.", estado.mensaje)
        assertEquals(TamanoPizza.FAMILIAR, estado.pedidos.last().tamano)
    }

    @Test
    fun registroInvalido_noModificaLosDatos() = runTest {
        val registro = RegistroViewModel(clientes, pedidos, productos)
        val consulta = ConsultaViewModel(clientes, pedidos, productos)

        // Correo de un cliente que ya existe: lo rechaza la validación del repositorio (Modelo).
        registro.registrarCliente("Otra Persona", "Calle 2", "9876543210", "camila@correo.cl", "") { }
        consulta.cargarClientes()
        advanceUntilIdle()

        assertTrue(registro.estado.value!!.mensaje!!.startsWith("Error:"))
        assertEquals(2, consulta.estado.value!!.clientes.size)
    }
}