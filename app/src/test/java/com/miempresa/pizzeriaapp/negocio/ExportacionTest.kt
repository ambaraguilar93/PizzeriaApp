package com.miempresa.pizzeriaapp.negocio

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import com.miempresa.pizzeriaapp.util.formatearPrecio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Contenido del CSV (Content Provider) y del texto para compartir (ACTION_SEND).
class ExportacionTest {

    private val catalogo = crearCatalogo()
    private val cliente = Cliente("Camila Rojas", "Av. Providencia 1234", "+56 (987) 654-3210", "camila@correo.cl")
    private val pedido = Pedido(1, cliente, listOf(catalogo[0], catalogo[0], catalogo[3]), notas = "Sin cebolla")

    @Test
    fun pedidosACsv_tieneCabeceraYUnaFilaPorPedido() {
        val lineas = pedidosACsv(listOf(pedido)).lines().filter { it.isNotEmpty() }

        assertEquals(2, lineas.size)
        assertEquals("id;cliente;telefono;direccion;productos;total;estado;repartidor", lineas[0])
        assertEquals(
            "1;Camila Rojas;+56 (987) 654-3210;Av. Providencia 1234;2x Pepperoni, 1x Bebida 1,5 L;" +
                    "${pedido.calcularTotal()};En preparación;",
            lineas[1]
        )
    }

    @Test
    fun pedidosACsv_campoConPuntoYComaVaEntreComillas() {
        val conPuntoYComa = Cliente("Diego Muñoz", "Los Leones 456; depto 3", "+56 (912) 345-6789", "diego@correo.cl")
        val csv = pedidosACsv(listOf(Pedido(2, conPuntoYComa, listOf(catalogo[1]))))

        assertTrue(csv.contains(";\"Los Leones 456; depto 3\";"))
    }

    @Test
    fun pedidosACsv_sinPedidosSoloTieneCabecera() {
        assertEquals(1, pedidosACsv(emptyList()).lines().count { it.isNotEmpty() })
    }

    @Test
    fun textoParaCompartir_incluyeDatosTotalYEnlace() {
        val texto = textoParaCompartir(pedido)

        assertTrue(texto.contains("Cliente: Camila Rojas"))
        assertTrue(texto.contains("Notas: Sin cebolla"))
        assertTrue(texto.contains("Total: ${formatearPrecio(pedido.calcularTotal())}"))
        assertTrue(texto.endsWith("pizzeriaapp://pedido/1"))
        // Sin repartidor asignado, esa línea no aparece.
        assertFalse(texto.contains("Repartidor:"))
    }
}