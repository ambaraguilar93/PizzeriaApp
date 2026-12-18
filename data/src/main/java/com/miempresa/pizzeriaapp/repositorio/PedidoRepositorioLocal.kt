package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.modelo.Repartidor
import com.miempresa.pizzeriaapp.negocio.elegirRepartidor
import com.miempresa.pizzeriaapp.util.Resultado
import com.miempresa.pizzeriaapp.util.ejecutarSeguro
import com.miempresa.pizzeriaapp.negocio.expandirCantidades
import kotlinx.coroutines.delay
import com.miempresa.pizzeriaapp.modelo.TamanoPizza
import com.miempresa.pizzeriaapp.modelo.TipoEntrega

// Implementación que guarda los pedidos en una lista en memoria.
class PedidoRepositorioLocal(
    private val repartidores: List<Repartidor> = DatosDeEjemplo.repartidores
) : PedidoRepositorio {

    private val pedidos = DatosDeEjemplo.pedidos().toMutableList()

    override suspend fun obtenerPedidos(): Resultado<List<Pedido>> {
        delay(LATENCIA_LECTURA)
        return ejecutarSeguro { pedidos.toList() }
    }

    override suspend fun crearPedido(
        cliente: Cliente?,
        cantidades: Map<Producto, Int>,
        notas: String,
        tamano: TamanoPizza,
        tipoEntrega: TipoEntrega
    ): Resultado<Pedido> {
        delay(LATENCIA_ESCRITURA)
        return ejecutarSeguro {
            val elegido = requireNotNull(cliente) { "Selecciona un cliente para el pedido." }
            val conCantidad = cantidades.filterValues { it > 0 }
            require(conCantidad.isNotEmpty()) { "Agrega al menos un producto al pedido." }
            require(conCantidad.values.all { it in CANTIDAD_PERMITIDA }) {
                "Cada producto debe tener entre 1 y 100 unidades."
            }

            val pedido = Pedido(
                id = pedidos.size + 1,
                cliente = elegido,
                productos = expandirCantidades(conCantidad),
                notas = notas.trim().ifBlank { null },
                tamano = tamano,
                tipoEntrega = tipoEntrega
            )
            pedidos.add(pedido)
            pedido
        }
    }

    override suspend fun avanzarEstado(pedido: Pedido): Resultado<Pedido> {
        delay(LATENCIA_ESCRITURA)
        return ejecutarSeguro {
            val siguiente = checkNotNull(pedido.estado.siguiente) {
                "El pedido N° ${pedido.id} está '${pedido.estado.etiqueta}' y no puede avanzar."
            }
            // Al salir a reparto se asigna el repartidor con menos pedidos en camino.
            if (siguiente == EstadoPedido.EN_CAMINO) {
                pedido.asignarRepartidor(elegirRepartidor(repartidores, pedidos))
            }
            pedido.cambiarEstado(siguiente)
            pedido
        }
    }

    override suspend fun cancelarPedido(pedido: Pedido): Resultado<Pedido> {
        delay(LATENCIA_ESCRITURA)
        return ejecutarSeguro {
            pedido.cancelar()
            pedido
        }
    }

    private companion object {
        const val LATENCIA_LECTURA = 900L
        const val LATENCIA_ESCRITURA = 400L
        val CANTIDAD_PERMITIDA = 1..100
    }
}