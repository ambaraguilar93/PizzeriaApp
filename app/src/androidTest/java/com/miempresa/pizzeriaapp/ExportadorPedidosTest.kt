package com.miempresa.pizzeriaapp

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.miempresa.pizzeriaapp.componentes.ExportadorPedidos
import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Test de integración.
// CSV + FileProvider + ContentResolver funcionando juntos en el dispositivo.
@RunWith(AndroidJUnit4::class)
class ExportadorPedidosTest {

    @Test
    fun generarArchivo_seLeePorLaUriContentDelProvider() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val cliente = Cliente("Camila Rojas", "Av. Providencia 1234", "+56 (987) 654-3210", "camila@correo.cl")
        val pedidos = listOf(Pedido(1, cliente, listOf(crearCatalogo()[0])))

        val uri = ExportadorPedidos.generarArchivo(context, pedidos)
        val contenido = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }

        assertEquals("content", uri.scheme)
        assertEquals("${context.packageName}.archivos", uri.authority)
        assertTrue(contenido.contains("id;cliente;telefono;direccion;productos;total;estado;repartidor"))
        assertTrue(contenido.contains("1;Camila Rojas;"))
    }
}