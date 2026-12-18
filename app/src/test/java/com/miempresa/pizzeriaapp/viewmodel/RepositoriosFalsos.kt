package com.miempresa.pizzeriaapp.viewmodel

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.modelo.Repartidor
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import com.miempresa.pizzeriaapp.negocio.expandirCantidades
import com.miempresa.pizzeriaapp.repositorio.ClienteRepositorio
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorio
import com.miempresa.pizzeriaapp.repositorio.ProductoRepositorio
import com.miempresa.pizzeriaapp.util.Resultado
import kotlinx.coroutines.delay
import com.miempresa.pizzeriaapp.modelo.TamanoPizza
import com.miempresa.pizzeriaapp.modelo.TipoEntrega

// Repositorios falsos para las pruebas.
// Implementan las mismas interfaces que los Local.
// Permiten controlar la latencia y forzar errores para probar cada caso.

val CLIENTE_PRUEBA = Cliente("Camila Rojas", "Av. Providencia 1234", "+56 (987) 654-3210", "camila@correo.cl")
val CATALOGO_PRUEBA = crearCatalogo()

val REPARTIDOR_PRUEBA = Repartidor("Matías Soto", "+56 (955) 111-2222", "Moto")

class ClienteRepositorioFalso(
    private val latencia: Long = 0L,
    clientesIniciales: List<Cliente> = listOf(CLIENTE_PRUEBA)
) : ClienteRepositorio {

    private val clientes = clientesIniciales.toMutableList()
    var errorAlRegistrar: String? = null
    var errorAlLeer: String? = null

    override suspend fun obtenerClientes(): Resultado<List<Cliente>> {
        delay(latencia)
        errorAlLeer?.let { return Resultado.Error(it) }
        return Resultado.Exito(clientes.toList())
    }

    override suspend fun registrarCliente(
        nombre: String,
        direccion: String,
        telefono: String,
        correo: String,
        preferencias: String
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
    var errorAlLeer: String? = null

    override suspend fun obtenerPedidos(): Resultado<List<Pedido>> {
        delay(latencia)
        errorAlLeer?.let { return Resultado.Error(it) }
        return Resultado.Exito(pedidos.toList())
    }

    override suspend fun crearPedido(
        cliente: Cliente?,
        cantidades: Map<Producto, Int>,
        notas: String,
        tamano: TamanoPizza,
        tipoEntrega: TipoEntrega
    ): Resultado<Pedido> {
        delay(latencia)
        if (cliente == null) return Resultado.Error("Selecciona un cliente para el pedido.")
        val pedido = Pedido(pedidos.size + 1, cliente, expandirCantidades(cantidades))
        pedidos.add(pedido)
        return Resultado.Exito(pedido)
    }

    override suspend fun avanzarEstado(pedido: Pedido): Resultado<Pedido> {
        delay(latencia)
        val siguiente = pedido.estado.siguiente
            ?: return Resultado.Error("El pedido N° ${pedido.id} está '${pedido.estado.etiqueta}' y no puede avanzar.")
        if (siguiente == EstadoPedido.EN_CAMINO) pedido.asignarRepartidor(REPARTIDOR_PRUEBA)
        pedido.cambiarEstado(siguiente)
        return Resultado.Exito(pedido)
    }

    override suspend fun cancelarPedido(pedido: Pedido): Resultado<Pedido> {
        delay(latencia)
        if (!pedido.estado.sePuedeCancelar) {
            return Resultado.Error("El pedido N° ${pedido.id} está '${pedido.estado.etiqueta}' y ya no se puede cancelar.")
        }
        pedido.cancelar()
        return Resultado.Exito(pedido)
    }
}

class ProductoRepositorioFalso(private val latencia: Long = 0L) : ProductoRepositorio {

    var errorAlLeer: String? = null

    override suspend fun obtenerCatalogo(): Resultado<List<Producto>> {
        delay(latencia)
        errorAlLeer?.let { return Resultado.Error(it) }
        return Resultado.Exito(CATALOGO_PRUEBA)
    }
}