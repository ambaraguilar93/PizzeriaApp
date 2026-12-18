package com.miempresa.pizzeriaapp.negocio

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido

// Criterios para ordenar la lista de pedidos.
enum class OrdenPedidos(val etiqueta: String) {
    RECIENTES("Más recientes"),
    ANTIGUOS("Más antiguos"),
    MAYOR_TOTAL("Mayor total"),
    CLIENTE("Cliente (A-Z)")
}

// Criterios para ordenar la lista de clientes.
enum class OrdenClientes(val etiqueta: String) {
    NOMBRE("Nombre (A-Z)"),
    RECIENTES("Más recientes")
}

/**
 * Filtra los pedidos por categoría (estado) y texto, y los ordena.
 * El texto busca en el N° de pedido, el nombre del cliente y los productos.
 */
fun filtrarPedidos(
    pedidos: List<Pedido>,
    estado: EstadoPedido?,          // null = todas las categorías
    busqueda: String,
    orden: OrdenPedidos
): List<Pedido> {
    val texto = busqueda.trim().lowercase().removePrefix("#")
    val filtrados = pedidos.filter { pedido ->
        val coincideEstado = estado == null || pedido.estado == estado
        val coincideTexto = texto.isEmpty() ||
                pedido.id.toString() == texto ||
                pedido.cliente.nombre.lowercase().contains(texto) ||
                pedido.resumenProductos().lowercase().contains(texto)
        coincideEstado && coincideTexto
    }
    return when (orden) {
        OrdenPedidos.RECIENTES -> filtrados.sortedWith(
            compareByDescending<Pedido> { it.fechaCreacion }.thenByDescending { it.id }
        )
        OrdenPedidos.ANTIGUOS -> filtrados.sortedWith(compareBy<Pedido> { it.fechaCreacion }.thenBy { it.id })
        OrdenPedidos.MAYOR_TOTAL -> filtrados.sortedByDescending { it.calcularTotal() }
        OrdenPedidos.CLIENTE -> filtrados.sortedBy { it.cliente.nombre.lowercase() }
    }
}

// Cuántos pedidos hay en cada categoría (para mostrarlo en los chips).
fun contarPorEstado(pedidos: List<Pedido>): Map<EstadoPedido, Int> =
    pedidos.groupingBy { it.estado }.eachCount()

// Filtra los clientes por nombre, correo o teléfono, y los ordena.
fun filtrarClientes(clientes: List<Cliente>, busqueda: String, orden: OrdenClientes): List<Cliente> {
    val texto = busqueda.trim().lowercase()
    val digitos = texto.filter { it.isDigit() }
    val filtrados = clientes.filter { cliente ->
        texto.isEmpty() ||
                cliente.nombre.lowercase().contains(texto) ||
                cliente.correo.contains(texto) ||
                (digitos.length >= 3 && cliente.telefono.filter { it.isDigit() }.contains(digitos))
    }
    return when (orden) {
        OrdenClientes.NOMBRE -> filtrados.sortedBy { it.nombre.lowercase() }
        OrdenClientes.RECIENTES -> filtrados.reversed()   // la lista llega en orden de registro
    }
}