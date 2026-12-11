package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Repartidor
import com.miempresa.pizzeriaapp.util.Resultado

// Contrato para el acceso a los repartidores.
interface RepartidorRepositorio {

    // Devuelve los repartidores de la pizzería, o un error si no se pudieron leer.
    suspend fun obtenerRepartidores(): Resultado<List<Repartidor>>
}