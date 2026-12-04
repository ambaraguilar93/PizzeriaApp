package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import kotlinx.coroutines.delay

// Implementación que entrega el catálogo definido en Catalogo.kt.
class ProductoRepositorioLocal : ProductoRepositorio {

    private val catalogo = crearCatalogo()

    override suspend fun obtenerCatalogo(): List<Producto> {
        delay(LATENCIA_LECTURA)
        return catalogo
    }

    private companion object {
        const val LATENCIA_LECTURA = 400L    // milisegundos
    }
}