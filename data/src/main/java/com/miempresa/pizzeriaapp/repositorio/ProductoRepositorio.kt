package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.util.Resultado

// Contrato para el acceso al catálogo de productos.
interface ProductoRepositorio {

    // Devuelve el menú completo de la pizzería.
    suspend fun obtenerCatalogo(): Resultado<List<Producto>>
}