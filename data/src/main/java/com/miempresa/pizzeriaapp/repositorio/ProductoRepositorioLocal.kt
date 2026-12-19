package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import com.miempresa.pizzeriaapp.util.Resultado
import com.miempresa.pizzeriaapp.util.ejecutarSeguro

/**
 * Implementación del catálogo de productos.
 * El menú es fijo, así que se crea una sola vez y se entrega sin demora
 * (en la EFT se quitó la latencia simulada de las semanas anteriores).
 */
class ProductoRepositorioLocal : ProductoRepositorio {

    private val catalogo = crearCatalogo()

    override suspend fun obtenerCatalogo(): Resultado<List<Producto>> =
        ejecutarSeguro { catalogo }
}