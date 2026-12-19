package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.EventoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.modelo.TamanoPizza
import com.miempresa.pizzeriaapp.modelo.TipoEntrega
import com.miempresa.pizzeriaapp.util.Resultado

// Contrato para el acceso a los pedidos.
// Las funciones con cuerpo tienen una respuesta por defecto para que las
// implementaciones en memoria (Local y pruebas) sigan compilando; la real está en SQLite.
interface PedidoRepositorio {

    // Devuelve todos los pedidos registrados.
    suspend fun obtenerPedidos(): Resultado<List<Pedido>>

    // Valida y crea un pedido.
    suspend fun crearPedido(
        cliente: Cliente?,
        cantidades: Map<Producto, Int>,
        notas: String,
        tamano: TamanoPizza = TamanoPizza.MEDIANA,
        tipoEntrega: TipoEntrega = TipoEntrega.DESPACHO
    ): Resultado<Pedido>

    // Avanza el pedido al siguiente estado.
    suspend fun avanzarEstado(pedido: Pedido): Resultado<Pedido>

    // Cancela un pedido que todavía no sale a reparto.
    suspend fun cancelarPedido(pedido: Pedido): Resultado<Pedido>

    // Edita notas, tamaño y tipo de entrega de un pedido que aún no sale a reparto.
    suspend fun actualizarPedido(
        pedido: Pedido,
        notas: String,
        tamano: TamanoPizza,
        tipoEntrega: TipoEntrega
    ): Resultado<Pedido> = Resultado.Error("Operación no disponible.")

    // Elimina un pedido que no va en camino.
    suspend fun eliminarPedido(pedido: Pedido): Resultado<Pedido> =
        Resultado.Error("Operación no disponible.")

    // Historial de eventos de un pedido, del más antiguo al más reciente.
    suspend fun obtenerHistorial(idPedido: Int): Resultado<List<EventoPedido>> =
        Resultado.Exito(emptyList())

    // Agrega un evento al historial del pedido (ej: avisos automáticos del reparto).
    suspend fun registrarEvento(idPedido: Int, descripcion: String): Resultado<Unit> =
        Resultado.Exito(Unit)
}