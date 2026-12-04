package com.miempresa.pizzeriaapp.viewmodel

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import com.miempresa.pizzeriaapp.negocio.expandirCantidades
import com.miempresa.pizzeriaapp.repositorio.ClienteRepositorio
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorio
import com.miempresa.pizzeriaapp.repositorio.ProductoRepositorio
import com.miempresa.pizzeriaapp.util.Resultado
import kotlinx.coroutines.delay

// Repositorios falsos para las pruebas.
// Implementan las mismas interfaces que los Local.
// Permiten controlar la latencia y forzar errores para probar cada caso.

val CLIENTE_PRUEBA = Cliente("Camila Rojas", "Av. Providencia 1234", "+56 (987) 654-3210", "camila@correo.cl")
val CATALOGO_PRUEBA = crearCatalogo()

class ClienteRepositorioFalso(
    private val latencia: Long = 0L,
    clientesIniciales: List<Cliente> = listOf(CLIENTE_PRUEBA)
) : ClienteRepositorio {

    private val clientes = clientesIniciales.toMutableList()
    var errorAlRegistrar: String? = null

    override suspend fun obtenerClientes(): List<Cliente> {
        delay(latencia)
        return clientes.toList()
    }

    override suspend fun registrarCliente(
        nombre: String,
        direccion: String,
        telefono: String,
        correo: String
    ): Resultado<Cliente> {
        delay(latencia)
        errorAlRegistrar?.let { return Resultado.Error(it) }
        val nuevo = Cliente(nombre, direccion, telefono, correo)
        clientes.add(nuevo)
        return Resultado.Exito(nuevo)
    }
}

class PedidoRepositorioFalso(
    private val latencia: Long = 0L,
    pedidosIniciales: List<Pedido> = listOf(Pedido(1, CLIENTE_PRUEBA, listOf(CATALOGO_PRUEBA[0])))
) : PedidoRepositorio {

    private val pedidos = pedidosIniciales.toMutableList()

    override suspend fun obtenerPedidos(): List<Pedido> {
        delay(latencia)
        return pedidos.toList()
    }

    override suspend fun crearPedido(
        cliente: Cliente?,
        cantidades: Map<Producto, Int>,
        notas: String
    ): Resultado<Pedido> {
        delay(latencia)
        if (cliente == null) return Resultado.Error("Selecciona un cliente para el pedido.")
        val pedido = Pedido(pedidos.size + 1, cliente, expandirCantidades(cantidades))
        pedidos.add(pedido)
        return Resultado.Exito(pedido)
    }

    override suspend fun avanzarEstado(pedido: Pedido): Resultado<Pedido> {
        delay(latencia)
        val siguiente = pedido.estado.siguiente ?: return Resultado.Error("El pedido N° ${pedido.id} ya fue entregado.")
        pedido.cambiarEstado(siguiente)
        return Resultado.Exito(pedido)
    }
}

class ProductoRepositorioFalso(private val latencia: Long = 0L) : ProductoRepositorio {
    override suspend fun obtenerCatalogo(): List<Producto> {
        delay(latencia)
        return CATALOGO_PRUEBA
    }
}