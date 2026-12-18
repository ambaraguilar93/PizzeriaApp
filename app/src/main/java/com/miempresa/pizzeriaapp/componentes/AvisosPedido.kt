package com.miempresa.pizzeriaapp.componentes

import android.content.Context
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.TipoEntrega
import com.miempresa.pizzeriaapp.negocio.Promocion

/**
 * Notificaciones automáticas de la pizzería. Cada función corresponde a una condición predefinida.
 * (Los avisos de "por llegar" y "llegó" los envía ServicioEntrega.)
 */
object AvisosPedido {

    // Rangos de id distintos por tipo, para que un aviso no reemplace a otro de otro tipo.
    private const val BASE_ESTADO = 10_000
    private const val BASE_ATRASO = 20_000
    private const val ID_PROMOCION = 30_000

    // Condición 1: el pedido cambió de estado → aviso al cliente.
    fun notificarCambioEstado(context: Context, pedido: Pedido) {
        val texto = when (pedido.estado) {
            EstadoPedido.EN_PREPARACION -> "Estamos preparando tu pedido."
            EstadoPedido.LISTO ->
                if (pedido.tipoEntrega == TipoEntrega.RETIRO) "Tu pedido está listo para retirar en el local."
                else "Tu pedido está listo y pronto saldrá a reparto."
            EstadoPedido.EN_CAMINO -> return   // este aviso lo envía ServicioEntrega
            EstadoPedido.ENTREGADO -> "Pedido entregado. ¡Que lo disfrutes!"
            EstadoPedido.CANCELADO -> "Tu pedido fue cancelado."
        }
        Notificaciones.mostrar(
            context, BASE_ESTADO + pedido.id,
            "Pedido N° ${pedido.id} · ${pedido.estado.etiqueta}",
            "${pedido.cliente.nombre}: $texto"
        )
    }

    // Condición 4: pedido atrasado en cocina → alerta al personal.
    fun notificarAtraso(context: Context, pedido: Pedido, minutos: Long) {
        Notificaciones.mostrar(
            context, BASE_ATRASO + pedido.id,
            "⚠ Pedido N° ${pedido.id} atrasado",
            "Lleva $minutos min y sigue '${pedido.estado.etiqueta}'. Revisa la cocina."
        )
    }

    // Condición 5 y promoción del día.
    fun notificarPromocion(context: Context, promocion: Promocion) {
        Notificaciones.mostrar(context, ID_PROMOCION, promocion.titulo, promocion.detalle)
    }
}