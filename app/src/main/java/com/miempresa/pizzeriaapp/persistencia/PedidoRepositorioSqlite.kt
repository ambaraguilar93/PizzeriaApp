package com.miempresa.pizzeriaapp.persistencia

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.Producto
import com.miempresa.pizzeriaapp.modelo.Repartidor
import com.miempresa.pizzeriaapp.modelo.TamanoPizza
import com.miempresa.pizzeriaapp.modelo.TipoEntrega
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import com.miempresa.pizzeriaapp.negocio.elegirRepartidor
import com.miempresa.pizzeriaapp.negocio.expandirCantidades
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorio
import com.miempresa.pizzeriaapp.repositorio.RepartidorRepositorio
import com.miempresa.pizzeriaapp.util.Resultado

/**
 * Implementación de [PedidoRepositorio] que guarda los pedidos en SQLite.
 *
 * Cada creación o cambio de estado queda registrado en la tabla eventos_pedido,
 * que es el historial que se usa para el seguimiento del pedido.
 */
class PedidoRepositorioSqlite(
    private val bd: BaseDatosPizzeria,
    private val repartidorRepositorio: RepartidorRepositorio
) : PedidoRepositorio {

    // El menú es fijo: cada producto guardado se recupera por su nombre.
    private val catalogo: Map<String, Producto> = crearCatalogo().associateBy { it.nombre }

    override suspend fun obtenerPedidos(): Resultado<List<Pedido>> {
        val repartidores = cargarRepartidores()
        return bd.ejecutar { db -> leerPedidos(db, repartidores) }
    }

    override suspend fun crearPedido(
        cliente: Cliente?,
        cantidades: Map<Producto, Int>,
        notas: String
    ): Resultado<Pedido> = bd.ejecutar { db ->
        val elegido = requireNotNull(cliente) { "Selecciona un cliente para el pedido." }
        val conCantidad = cantidades.filterValues { it > 0 }
        require(conCantidad.isNotEmpty()) { "Agrega al menos un producto al pedido." }
        require(conCantidad.values.all { it in CANTIDAD_PERMITIDA }) {
            "Cada producto debe tener entre 1 y 100 unidades."
        }
        val notasLimpias = notas.trim().ifBlank { null }
        val ahora = System.currentTimeMillis()

        db.enTransaccion {
            val clienteId = checkNotNull(idClientePorCorreo(this, elegido.correo)) {
                "El cliente ${elegido.nombre} ya no existe. Actualiza la lista."
            }
            val id = insertOrThrow("pedidos", null, ContentValues().apply {
                put("cliente_id", clienteId)
                put("notas", notasLimpias)
                put("estado", EstadoPedido.EN_PREPARACION.name)
                put("tamano", TamanoPizza.MEDIANA.name)
                put("tipo_entrega", TipoEntrega.DESPACHO.name)
                put("fecha_creacion", ahora)
            }).toInt()

            conCantidad.forEach { (producto, cantidad) ->
                insertOrThrow("pedido_productos", null, ContentValues().apply {
                    put("pedido_id", id)
                    put("producto", producto.nombre)
                    put("cantidad", cantidad)
                })
            }
            registrarEvento(this, id, EstadoPedido.EN_PREPARACION, "Pedido creado", ahora)

            Pedido(id, elegido, expandirCantidades(conCantidad), notasLimpias, fechaCreacion = ahora)
        }
    }

    override suspend fun avanzarEstado(pedido: Pedido): Resultado<Pedido> {
        val repartidores = cargarRepartidores()
        return bd.ejecutar { db ->
            db.enTransaccion {
                // Se trabaja con lo que está guardado, no con la copia que tenía la pantalla.
                val todos = leerPedidos(this, repartidores)
                val actual = buscar(todos, pedido.id)
                val siguiente = checkNotNull(actual.estado.siguiente) {
                    "El pedido N° ${actual.id} está '${actual.estado.etiqueta}' y no puede avanzar."
                }
                // Al salir a reparto se asigna el repartidor con menos pedidos en camino.
                if (siguiente == EstadoPedido.EN_CAMINO) {
                    actual.asignarRepartidor(elegirRepartidor(repartidores, todos))
                }
                actual.cambiarEstado(siguiente)

                val detalle =
                    if (siguiente == EstadoPedido.EN_CAMINO) "Salió a reparto con ${actual.repartidor?.nombre}"
                    else "Pasó a '${siguiente.etiqueta}'"
                guardarEstado(this, actual, detalle)
                actual
            }
        }
    }

    override suspend fun cancelarPedido(pedido: Pedido): Resultado<Pedido> {
        val repartidores = cargarRepartidores()
        return bd.ejecutar { db ->
            db.enTransaccion {
                val actual = buscar(leerPedidos(this, repartidores), pedido.id)
                actual.cancelar()
                guardarEstado(this, actual, "Pedido cancelado")
                actual
            }
        }
    }

    // ---------- Lectura ----------

    /** Lee todos los pedidos con su cliente y sus productos usando solo 2 consultas. */
    private fun leerPedidos(db: SQLiteDatabase, repartidores: List<Repartidor>): List<Pedido> {
        // 1) Todos los productos de una vez (evita hacer una consulta por cada pedido).
        val productosPorPedido = mutableMapOf<Int, MutableList<Producto>>()
        db.rawQuery("SELECT pedido_id, producto, cantidad FROM pedido_productos", null).use { c ->
            while (c.moveToNext()) {
                val nombre = c.texto("producto")
                val producto = checkNotNull(catalogo[nombre]) { "Producto desconocido: $nombre" }
                val lista = productosPorPedido.getOrPut(c.entero("pedido_id")) { mutableListOf() }
                repeat(c.entero("cantidad")) { lista.add(producto) }
            }
        }

        // 2) Los pedidos junto con los datos de su cliente.
        val sql = """
            SELECT p.id AS id, p.notas AS notas, p.estado AS estado, p.tamano AS tamano,
                   p.tipo_entrega AS tipo_entrega, p.repartidor AS repartidor,
                   p.fecha_creacion AS fecha_creacion, $COLUMNAS_CLIENTE
            FROM pedidos p
            JOIN clientes c ON c.id = p.cliente_id
            ORDER BY p.id
        """
        return db.rawQuery(sql, null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val id = c.entero("id")
                    val nombreRepartidor = c.textoONulo("repartidor")
                    add(
                        Pedido(
                            id = id,
                            cliente = c.aCliente(),
                            productos = productosPorPedido[id].orEmpty(),
                            notas = c.textoONulo("notas"),
                            estadoInicial = EstadoPedido.valueOf(c.texto("estado")),
                            tamano = TamanoPizza.valueOf(c.texto("tamano")),
                            tipoEntrega = TipoEntrega.valueOf(c.texto("tipo_entrega")),
                            fechaCreacion = c.largo("fecha_creacion"),
                            repartidorInicial = repartidores.find { it.nombre == nombreRepartidor }
                        )
                    )
                }
            }
        }
    }

    private fun buscar(pedidos: List<Pedido>, id: Int): Pedido =
        checkNotNull(pedidos.find { it.id == id }) { "El pedido N° $id ya no existe." }

    private suspend fun cargarRepartidores(): List<Repartidor> =
        when (val resultado = repartidorRepositorio.obtenerRepartidores()) {
            is Resultado.Exito -> resultado.valor
            is Resultado.Error -> emptyList()   // elegirRepartidor avisará "No hay repartidores disponibles."
        }

    // ---------- Escritura ----------

    private fun guardarEstado(db: SQLiteDatabase, pedido: Pedido, descripcion: String) {
        db.update("pedidos", ContentValues().apply {
            put("estado", pedido.estado.name)
            put("repartidor", pedido.repartidor?.nombre)
        }, "id = ?", arrayOf(pedido.id.toString()))
        registrarEvento(db, pedido.id, pedido.estado, descripcion, System.currentTimeMillis())
    }

    private fun registrarEvento(
        db: SQLiteDatabase, idPedido: Int, estado: EstadoPedido, descripcion: String, fecha: Long
    ) {
        db.insertOrThrow("eventos_pedido", null, ContentValues().apply {
            put("pedido_id", idPedido)
            put("estado", estado.name)
            put("descripcion", descripcion)
            put("fecha", fecha)
        })
    }

    private companion object {
        val CANTIDAD_PERMITIDA = 1..100
    }
}