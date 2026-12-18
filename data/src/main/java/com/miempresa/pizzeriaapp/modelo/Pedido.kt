package com.miempresa.pizzeriaapp.modelo

import com.miempresa.pizzeriaapp.negocio.Totales
import com.miempresa.pizzeriaapp.negocio.calcularTotales
import com.miempresa.pizzeriaapp.negocio.contarPizzas

enum class EstadoPedido(val etiqueta: String) {
    EN_PREPARACION("En preparación"),
    LISTO("Listo"),
    EN_CAMINO("En camino"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado");

    // Flujo explícito, CANCELADO no forma parte del avance normal.
    val siguiente: EstadoPedido?
        get() = when (this) {
            EN_PREPARACION -> LISTO
            LISTO -> EN_CAMINO
            EN_CAMINO -> ENTREGADO
            ENTREGADO, CANCELADO -> null
        }

    // Solo se puede cancelar antes de que el pedido salga a reparto.
    val sePuedeCancelar: Boolean
        get() = this == EN_PREPARACION || this == LISTO
}

// Tamaño de las pizzas del pedido.
enum class TamanoPizza(val etiqueta: String) {
    PERSONAL("Personal"),
    MEDIANA("Mediana"),
    FAMILIAR("Familiar")
}

// Cómo recibe el cliente su pedido.
enum class TipoEntrega(val etiqueta: String) {
    DESPACHO("Despacho a domicilio"),
    RETIRO("Retiro en local")
}

class Pedido(
    val id: Int,
    val cliente: Cliente,
    val productos: List<Producto>,
    val notas: String? = null,
    estadoInicial: EstadoPedido = EstadoPedido.EN_PREPARACION,
    val tamano: TamanoPizza = TamanoPizza.MEDIANA,
    val tipoEntrega: TipoEntrega = TipoEntrega.DESPACHO,
    val fechaCreacion: Long = System.currentTimeMillis(),
    repartidorInicial: Repartidor? = null
) {
    companion object {
        const val ID_COMBINADO = 0
    }

    init {
        require(productos.isNotEmpty()) { "El pedido N° $id no tiene productos." }
    }

    var estado: EstadoPedido = estadoInicial
        private set
    // Se asigna cuando el pedido sale a reparto.
    var repartidor: Repartidor? = repartidorInicial
        private set

    fun asignarRepartidor(nuevo: Repartidor) {
        check(estado == EstadoPedido.LISTO) { "Solo se asigna repartidor a un pedido listo." }
        repartidor = nuevo
    }

    fun cancelar() {
        check(estado.sePuedeCancelar) {
            "El pedido N° $id está '${estado.etiqueta}' y ya no se puede cancelar."
        }
        estado = EstadoPedido.CANCELADO
    }
    val totales: Totales = calcularTotales(productos)

    val cantidadPizzas: Int get() = contarPizzas(productos)

    fun calcularTotal(): Int = totales.total

    // Siguiente estado según la entrega: si se retira en el local, no pasa por "En camino".
    val siguienteEstado: EstadoPedido?
        get() = if (tipoEntrega == TipoEntrega.RETIRO && estado == EstadoPedido.LISTO) EstadoPedido.ENTREGADO
        else estado.siguiente

    // Los datos del pedido se pueden editar mientras no haya salido a reparto.
    val sePuedeEditar: Boolean get() = estado.sePuedeCancelar

    // No se elimina un pedido que va en camino (el repartidor lo lleva).
    val sePuedeEliminar: Boolean get() = estado != EstadoPedido.EN_CAMINO

    // El pedido avanza paso a paso: preparación → listo → en camino → entregado.
    fun cambiarEstado(nuevoEstado: EstadoPedido) {
        check(nuevoEstado == siguienteEstado) {
            val permitido = siguienteEstado?.let { "El único cambio permitido es a '${it.etiqueta}'." }
                ?: "El pedido ya está en su estado final."
            "No se puede pasar de '${estado.etiqueta}' a '${nuevoEstado.etiqueta}'. $permitido"
        }
        check(nuevoEstado != EstadoPedido.EN_CAMINO || repartidor != null) {
            "Asigna un repartidor antes de enviar el pedido."
        }
        estado = nuevoEstado
    }

    // Sobrecarga del operador.
    // Solo se pueden combinar pedidos del mismo cliente.
    operator fun plus(otro: Pedido): Pedido {
        require(cliente == otro.cliente) {
            "Solo se pueden combinar pedidos del mismo cliente (${cliente.nombre} y ${otro.cliente.nombre})."
        }
        val notasUnidas = listOfNotNull(notas, otro.notas).distinct().joinToString(" | ").ifEmpty { null }
        return Pedido(ID_COMBINADO, cliente, productos + otro.productos, notasUnidas)
    }

    // Desestructuración.
    // El total se calcula aparte, por eso las funciones component se declaran a mano.
    operator fun component1(): Cliente = cliente
    operator fun component2(): List<Producto> = productos
    operator fun component3(): Int = totales.total

    // Pizzas repetidas
    fun resumenProductos(): String =
        productos.groupingBy { it }.eachCount().entries
            .joinToString(", ") { (producto, cantidad) -> "${cantidad}x ${producto.nombre}" }
}