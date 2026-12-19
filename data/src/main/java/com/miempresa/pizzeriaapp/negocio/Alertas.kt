package com.miempresa.pizzeriaapp.negocio

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import java.util.Calendar

// Minutos que un pedido puede estar en cocina antes de alertar.
// Se usa un valor bajo para la demostración; en la operación real serían unos 30.
const val MINUTOS_LIMITE_COCINA = 2

// Cada cuántos pedidos entregados el cliente gana el beneficio de cliente frecuente.
const val PEDIDOS_PARA_PROMO = 3

// Promoción que se envía como notificación.
data class Promocion(val titulo: String, val detalle: String)

/**
 * Condición 4: pedidos que siguen en cocina (en preparación o listos sin salir)
 * después del límite. Devuelve cada pedido con los minutos que lleva.
 */
fun pedidosAtrasados(
    pedidos: List<Pedido>,
    ahora: Long,
    limiteMinutos: Int = MINUTOS_LIMITE_COCINA
): List<Pair<Pedido, Long>> =
    pedidos
        .filter { it.estado == EstadoPedido.EN_PREPARACION || it.estado == EstadoPedido.LISTO }
        .map { pedido -> pedido to (ahora - pedido.fechaCreacion) / 60_000 }
        .filter { (_, minutos) -> minutos >= limiteMinutos }

/**
 * Condición 5: si con esta entrega el cliente completa 3, 6, 9... pedidos entregados,
 * gana un beneficio. Si no, devuelve null.
 */
fun promocionPorFidelidad(cliente: Cliente, pedidos: List<Pedido>): Promocion? {
    val entregados = pedidos.count { it.cliente == cliente && it.estado == EstadoPedido.ENTREGADO }
    return if (entregados > 0 && entregados % PEDIDOS_PARA_PROMO == 0) {
        Promocion(
            "🎉 ¡Cliente frecuente!",
            "${cliente.nombre}, completaste $entregados pedidos: tu próxima pizza mediana tiene 15% de descuento."
        )
    } else null
}

// Promoción especial según el día de la semana (constantes de Calendar).
fun promocionDelDia(
    dia: Int = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
): Promocion = when (dia) {
    Calendar.MONDAY -> Promocion("🍕 Lunes de Margarita", "Margarita familiar a precio de mediana todo el día.")
    Calendar.TUESDAY -> Promocion("🍕 Martes 2x1", "Lleva 2 Pepperoni medianas y paga 1.")
    Calendar.WEDNESDAY -> Promocion("🥤 Miércoles refrescante", "Bebida 1,5 L gratis por compras sobre $15.000.")
    Calendar.THURSDAY -> Promocion("🧀 Jueves de queso", "Extra queso gratis en cualquier pizza.")
    Calendar.FRIDAY -> Promocion("🎉 Viernes de combo", "Combo Familiar con 20% de descuento.")
    else -> Promocion("🌴 Fin de semana", "Despacho gratis en pedidos sobre $20.000.")
}