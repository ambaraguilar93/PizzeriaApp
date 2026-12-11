package com.miempresa.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.view.PantallaPedidos
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Test de UI: los botones de cada pedido dependen de su estado.
@RunWith(AndroidJUnit4::class)
class PantallaPedidosTest {

    @get:Rule
    val regla = createComposeRule()

    private val cliente = Cliente("Camila Rojas", "Av. Providencia 1234", "+56 (987) 654-3210", "camila@correo.cl")

    private fun mostrar(pedido: Pedido, alCompartir: (Pedido) -> Unit = {}) {
        regla.setContent {
            PizzeriaAppTheme {
                PantallaPedidos(
                    pedidos = listOf(pedido),
                    estadisticas = null,          // sin la tarjeta de estadísticas, el pedido queda arriba
                    mensaje = null,
                    alAvanzarEstado = {},
                    alCancelar = {},
                    alCompartir = alCompartir
                )
            }
        }
    }

    @Test
    fun pedidoEnPreparacion_muestraCancelarYAvanzar() {
        mostrar(Pedido(1, cliente, listOf(crearCatalogo()[0])))

        regla.onNodeWithText("Cancelar").assertIsDisplayed()
        regla.onNodeWithText("Pasar a Listo").assertIsDisplayed()
    }

    @Test
    fun pedidoEntregado_noMuestraCancelarNiAvanzar() {
        mostrar(Pedido(1, cliente, listOf(crearCatalogo()[0]), estadoInicial = EstadoPedido.ENTREGADO))

        regla.onNodeWithText("Cancelar").assertDoesNotExist()
        regla.onNodeWithText("Pasar a", substring = true).assertDoesNotExist()
    }

    @Test
    fun tocarCompartir_entregaEsePedido() {
        var compartido: Pedido? = null
        mostrar(Pedido(7, cliente, listOf(crearCatalogo()[0]))) { compartido = it }

        regla.onNodeWithContentDescription("Compartir pedido").performClick()

        assertEquals(7, compartido?.id)
    }
}