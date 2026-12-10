package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import com.miempresa.pizzeriaapp.util.Resultado
import com.miempresa.pizzeriaapp.util.ejecutarSeguro
import kotlinx.coroutines.delay

// Implementación que entrega el catálogo definido en Catalogo.kt.
class ProductoRepositorioLocal : ProductoRepositorio {

    private val catalogo = crearCatalogo()

    override suspend fun obtenerCatalogo(): Resultado<List<Producto>> {
        delay(LATENCIA_LECTURA)
        return ejecutarSeguro { catalogo }
    }

    private companion object {
        const val LATENCIA_LECTURA = 400L    // milisegundos
    }
}