package com.miempresa.pizzeriaapp.negocio

import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.EventoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.TipoEntrega

// Una etapa del recorrido del pedido, con la hora en que se alcanzó.
data class EtapaSeguimiento(
    val estado: EstadoPedido,
    val hora: Long?,          // null si todavía no llega a esta etapa
    val alcanzada: Boolean,
    val actual: Boolean
)

// Etapas que recorre un pedido: si se retira en el local, no pasa por "En camino".
fun etapasDe(pedido: Pedido): List<EstadoPedido> =
    if (pedido.tipoEntrega == TipoEntrega.RETIRO) {
        listOf(EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO, EstadoPedido.ENTREGADO)
    } else {
        listOf(EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO, EstadoPedido.EN_CAMINO, EstadoPedido.ENTREGADO)
    }

// Arma el seguimiento a partir del historial de eventos guardado.
fun armarSeguimiento(pedido: Pedido, eventos: List<EventoPedido>): List<EtapaSeguimiento> {
    // Hora en que el pedido llegó a cada estado (el primer evento con ese estado).
    val horaPorEstado: Map<EstadoPedido, Long> = eventos
        .groupBy { it.estado }
        .mapValues { (_, lista) -> lista.minOf { it.fecha } }

    val etapas = etapasDe(pedido)
    val indiceActual = etapas.indexOf(pedido.estado)   // -1 si el pedido está cancelado

    return etapas.mapIndexed { indice, estado ->
        EtapaSeguimiento(
            estado = estado,
            hora = horaPorEstado[estado],
            alcanzada = indiceActual >= 0 && indice <= indiceActual,
            actual = indice == indiceActual
        )
    }
}