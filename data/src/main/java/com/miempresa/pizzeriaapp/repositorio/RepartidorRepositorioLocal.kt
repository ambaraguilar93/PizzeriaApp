package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Repartidor
import com.miempresa.pizzeriaapp.util.Resultado
import com.miempresa.pizzeriaapp.util.ejecutarSeguro
import kotlinx.coroutines.delay

// Implementación con los repartidores fijos de DatosDeEjemplo.
class RepartidorRepositorioLocal : RepartidorRepositorio {

    override suspend fun obtenerRepartidores(): Resultado<List<Repartidor>> {
        delay(LATENCIA_LECTURA)
        return ejecutarSeguro { DatosDeEjemplo.repartidores }
    }

    private companion object {
        const val LATENCIA_LECTURA = 300L
    }
}