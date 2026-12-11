package com.miempresa.pizzeriaapp.negocio

import com.miempresa.pizzeriaapp.modelo.Pedido

// Separador ";" porque Excel en español usa la coma para los decimales.
private const val SEPARADOR = ";"

// Convierte la lista de pedidos en texto CSV (una fila por pedido).
fun pedidosACsv(pedidos: List<Pedido>): String = buildString {
    appendLine(
        listOf("id", "cliente", "telefono", "direccion", "productos", "total", "estado", "repartidor")
            .joinToString(SEPARADOR)
    )
    pedidos.forEach { pedido ->
        val campos = listOf(
            pedido.id.toString(),
            pedido.cliente.nombre,
            pedido.cliente.telefono,
            pedido.cliente.direccion,
            pedido.resumenProductos(),
            pedido.calcularTotal().toString(),
            pedido.estado.etiqueta,
            pedido.repartidor?.nombre.orEmpty()
        )
        appendLine(campos.joinToString(SEPARADOR) { campoCsv(it) })
    }
}

// Si el valor trae el separador, comillas o saltos de línea, va entre comillas (regla del formato CSV).
private fun campoCsv(valor: String): String =
    if (valor.any { it == ';' || it == '"' || it == '\n' }) "\"${valor.replace("\"", "\"\"")}\""
    else valor