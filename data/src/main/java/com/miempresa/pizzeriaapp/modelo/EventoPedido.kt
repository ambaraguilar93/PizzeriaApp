package com.miempresa.pizzeriaapp.modelo
/**
 * Registro de algo que le ocurrió a un pedido (creación, cambio de estado, edición).
 * Con la lista de eventos se arma el historial y el seguimiento del pedido.
 */
data class EventoPedido(
    val id: Long,
    val idPedido: Int,
    val estado: EstadoPedido,
    val descripcion: String,
    val fecha: Long
)