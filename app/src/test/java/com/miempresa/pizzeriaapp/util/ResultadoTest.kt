package com.miempresa.pizzeriaapp.util

import org.junit.Assert
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class ResultadoTest {

    // Un error inesperado se convierte en un Error con mensaje amigable.
    @Test
    fun ejecutarSeguro_errorInesperadoDevuelveErrorAmigable() {
        val resultado = ejecutarSeguro<Int> { throw IOException("java.net.UnknownHostException") }

        Assert.assertEquals(
            Resultado.Error("No se pudo completar la operación. Intenta nuevamente."),
            resultado
        )
    }

    // La cancelación de una corrutina no es un error, debe dejarse pasar.
    @Test
    fun ejecutarSeguro_noAtrapaLaCancelacion() {
        Assert.assertThrows(CancellationException::class.java) {
            ejecutarSeguro<Int> { throw CancellationException("Pantalla cerrada") }
        }
    }
}