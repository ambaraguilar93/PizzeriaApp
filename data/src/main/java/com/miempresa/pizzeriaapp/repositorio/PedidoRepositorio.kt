package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.util.Resultado

// Contrato para el acceso a los pedidos.
interface PedidoRepositorio {

    // Devuelve todos los pedidos registrados.
    suspend fun obtenerPedidos(): Resultado<List<Pedido>>

    // Valida y crea un pedido.
    suspend fun crearPedido(
        cliente: Cliente?,
        cantidades: Map<Producto, Int>,
        notas: String
    ): Resultado<Pedido>

    // Avanza el pedido al siguiente estado.
    suspend fun avanzarEstado(pedido: Pedido): Resultado<Pedido>

    // Cancela un pedido que todavía no sale a reparto.
    suspend fun cancelarPedido(pedido: Pedido): Resultado<Pedido>
}