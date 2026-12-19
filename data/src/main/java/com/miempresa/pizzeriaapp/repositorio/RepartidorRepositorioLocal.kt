package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Repartidor
import com.miempresa.pizzeriaapp.util.Resultado
import com.miempresa.pizzeriaapp.util.ejecutarSeguro

/**
 * Implementación con los repartidores fijos de DatosDeEjemplo.
 * Se consulta en cada avance de estado, por eso responde sin latencia simulada.
 */
class RepartidorRepositorioLocal : RepartidorRepositorio {

    override suspend fun obtenerRepartidores(): Resultado<List<Repartidor>> =
        ejecutarSeguro { DatosDeEjemplo.repartidores }
}