package com.miempresa.pizzeriaapp.negocio


import com.miempresa.pizzeriaapp.modelo.CategoriaProducto
import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.Repartidor
import kotlin.math.roundToInt


// Reglas de negocio
const val TASA_IVA = 19
const val PIZZAS_PARA_DESCUENTO = 3
const val PORCENTAJE_DESCUENTO = 10

// Resultado del cálculo de un pedido
data class Totales(
    val subtotal: Int,
    val descuento: Int,
    val impuestos: Int,
    val total: Int
)

fun contarPizzas(productos: List<Producto>): Int =
    productos.count { it.categoria == CategoriaProducto.PIZZA }

fun calcularDescuento(subtotal: Int, cantidadPizzas: Int): Int =
    if (cantidadPizzas > PIZZAS_PARA_DESCUENTO) subtotal * PORCENTAJE_DESCUENTO / 100 else 0

// Convierte las cantidades elegidas en la lista de productos del pedido.
fun expandirCantidades(cantidades: Map<Producto, Int>): List<Producto> =
    cantidades.flatMap { (producto, cantidad) -> List(cantidad) { producto } }

// Total (subtotal, descuento e IVA).
fun calcularTotales(productos: List<Producto>): Totales {
    val subtotal = productos.sumOf { it.precio }
    val descuento = calcularDescuento(subtotal, contarPizzas(productos))
    val base = subtotal - descuento
    val impuestos = (base * TASA_IVA / 100.0).roundToInt()
    return Totales(subtotal, descuento, impuestos, base + impuestos)
}

// Resumen de ventas que se muestra en la pantalla de pedidos.
data class EstadisticasVentas(
    val totalRecaudado: Int,
    val cantidadPedidos: Int,
    val ticketPromedio: Int,
    val pendientes: Int,
    val entregados: Int,
    val unidadesPorProducto: List<Pair<String, Int>>,   // (producto, unidades), de mayor a menor
    val unidadesTotales: Int
) {
    // El primero de la lista es el más vendido (si hay empate, el que se vendió primero).
    val masVendido: String? get() = unidadesPorProducto.firstOrNull()?.first
}

// Calcula las estadísticas a partir de los pedidos registrados.
fun calcularEstadisticas(todos: List<Pedido>): EstadisticasVentas {
    val pedidos = todos.filter { it.estado != EstadoPedido.CANCELADO }   // los cancelados no son ventas
    val vendidos = pedidos.flatMap { it.productos }
    val totalRecaudado = pedidos.sumOf { it.calcularTotal() }   // con descuentos e IVA
    val entregados = pedidos.count { it.estado == EstadoPedido.ENTREGADO }

    return EstadisticasVentas(
        totalRecaudado = totalRecaudado,
        cantidadPedidos = pedidos.size,
        ticketPromedio = if (pedidos.isEmpty()) 0 else totalRecaudado / pedidos.size,
        pendientes = pedidos.size - entregados,
        entregados = entregados,
        // [Pepperoni, Pepperoni, Bebida] → [(Pepperoni, 2), (Bebida, 1)]
        unidadesPorProducto = vendidos
            .groupingBy { it.nombre }
            .eachCount()
            .toList()
            .sortedByDescending { it.second },
        unidadesTotales = vendidos.size
    )
}

// Asigna el repartidor con menos pedidos en camino (si hay empate, el primero de la lista).
fun elegirRepartidor(repartidores: List<Repartidor>, pedidos: List<Pedido>): Repartidor {
    require(repartidores.isNotEmpty()) { "No hay repartidores disponibles." }
    return repartidores.minBy { repartidor ->
        pedidos.count { it.repartidor == repartidor && it.estado == EstadoPedido.EN_CAMINO }
    }
}

// Seguimiento de un repartidor, pedidos que lleva ahora y cuántos ha entregado.
data class ResumenReparto(
    val repartidor: Repartidor,
    val enCamino: List<Pedido>,
    val entregados: Int
) {
    val disponible: Boolean get() = enCamino.isEmpty()
}

// Arma el seguimiento de cada repartidor a partir de los pedidos.
fun resumirRepartos(repartidores: List<Repartidor>, pedidos: List<Pedido>): List<ResumenReparto> =
    repartidores.map { repartidor ->
        val suyos = pedidos.filter { it.repartidor == repartidor }
        ResumenReparto(
            repartidor = repartidor,
            enCamino = suyos.filter { it.estado == EstadoPedido.EN_CAMINO },
            entregados = suyos.count { it.estado == EstadoPedido.ENTREGADO }
        )
    }