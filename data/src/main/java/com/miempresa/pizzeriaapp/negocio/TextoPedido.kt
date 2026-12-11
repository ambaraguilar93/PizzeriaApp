package com.miempresa.pizzeriaapp.negocio

import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.util.formatearPrecio

// Texto legible del pedido para compartir.
fun textoParaCompartir(pedido: Pedido): String = buildString {
    appendLine("🍕 Pedido N° ${pedido.id} - PizzeriaApp")
    appendLine("Cliente: ${pedido.cliente.nombre}")
    appendLine("Productos: ${pedido.resumenProductos()}")
    pedido.notas?.let { appendLine("Notas: $it") }
    appendLine("Estado: ${pedido.estado.etiqueta}")
    pedido.repartidor?.let { appendLine("Repartidor: ${it.nombre}") }
    appendLine("Total: ${formatearPrecio(pedido.calcularTotal())}")
    append("Ver en la app: pizzeriaapp://pedido/${pedido.id}")
}