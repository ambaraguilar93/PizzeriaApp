package com.miempresa.pizzeriaapp.modelo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

// Reglas del modelo, flujo de estados, cancelación y repartidor.
class PedidoTest {

    private val cliente = Cliente("Camila Rojas", "Av. Providencia 1234", "+56 (987) 654-3210", "camila@correo.cl")
    private val repartidor = Repartidor("Matías Soto", "+56 (955) 111-2222", "Moto")

    private fun pedido(estado: EstadoPedido = EstadoPedido.EN_PREPARACION) =
        Pedido(1, cliente, listOf(crearCatalogo()[0]), estadoInicial = estado)

    @Test
    fun cancelar_enPreparacionPasaACancelado() {
        val pedido = pedido()

        pedido.cancelar()

        assertEquals(EstadoPedido.CANCELADO, pedido.estado)
    }

    @Test
    fun cancelar_enCaminoNoSePermite() {
        val pedido = pedido(EstadoPedido.EN_CAMINO)

        assertThrows(IllegalStateException::class.java) { pedido.cancelar() }
        assertEquals(EstadoPedido.EN_CAMINO, pedido.estado)
    }

    @Test
    fun cancelado_esUnEstadoFinal() {
        assertNull(EstadoPedido.CANCELADO.siguiente)
        assertNull(EstadoPedido.ENTREGADO.siguiente)
    }

    @Test
    fun salirAReparto_sinRepartidorNoSePermite() {
        val pedido = pedido(EstadoPedido.LISTO)

        assertThrows(IllegalStateException::class.java) { pedido.cambiarEstado(EstadoPedido.EN_CAMINO) }
    }

    @Test
    fun salirAReparto_conRepartidorAsignado() {
        val pedido = pedido(EstadoPedido.LISTO)

        pedido.asignarRepartidor(repartidor)
        pedido.cambiarEstado(EstadoPedido.EN_CAMINO)

        assertEquals(EstadoPedido.EN_CAMINO, pedido.estado)
        assertTrue(pedido.repartidor == repartidor)
    }
}