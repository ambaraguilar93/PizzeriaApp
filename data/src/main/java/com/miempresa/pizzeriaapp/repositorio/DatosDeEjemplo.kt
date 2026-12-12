package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import com.miempresa.pizzeriaapp.modelo.Repartidor

// Datos iniciales para que la app no parta vacía.
internal object DatosDeEjemplo {

    private val camila = Cliente("Camila Rojas", "Av. Providencia 1234", "+56 (987) 654-3210", "camila@correo.cl")
    private val diego = Cliente("Diego Muñoz", "Los Leones 456", "+56 (912) 345-6789", "diego@correo.cl")

    val clientes = listOf(camila, diego)

    val repartidores = listOf(
        Repartidor("Matías Soto", "+56 (955) 111-2222", "Moto"),
        Repartidor("Valentina Díaz", "+56 (944) 333-4444", "Bicicleta")
    )

    fun pedidos(): List<Pedido> {
        val (pepperoni, margarita, hawaiana, bebida) = crearCatalogo()
        return listOf(
            Pedido(1, camila, listOf(pepperoni, pepperoni, margarita, hawaiana, bebida), notas = "Sin cebolla"),
            Pedido(2, diego, listOf(hawaiana, bebida))
        )
    }
}