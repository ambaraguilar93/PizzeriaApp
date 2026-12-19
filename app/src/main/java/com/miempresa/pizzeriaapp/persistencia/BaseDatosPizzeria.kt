package com.miempresa.pizzeriaapp.persistencia

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.TamanoPizza
import com.miempresa.pizzeriaapp.modelo.TipoEntrega
import com.miempresa.pizzeriaapp.modelo.crearCatalogo

/**
 * Base de datos SQLite local de la pizzería (persistencia entre ejecuciones).
 *
 * Tablas:
 * - clientes: datos y preferencias de compra (el correo es único).
 * - pedidos: estado, tamaño, tipo de entrega, repartidor y fecha.
 * - pedido_productos: cantidad de cada producto del pedido.
 * - eventos_pedido: historial de cada pedido (creación, cambios, avisos automáticos).
 * - usuarios: cuentas del personal y de clientes (contraseña con hash PBKDF2 + sal).
 *
 * Optimización: índices en las columnas más consultadas y modo WAL,
 * para que las lecturas frecuentes (seguimiento en tiempo real) no esperen a las escrituras.
 */
class BaseDatosPizzeria(context: Context) :
    SQLiteOpenHelper(context.applicationContext, NOMBRE, null, VERSION) {

    init {
        // WAL (Write-Ahead Logging): lecturas y escrituras pueden ocurrir al mismo tiempo.
        setWriteAheadLoggingEnabled(true)
    }

    // SQLite trae las claves foráneas desactivadas: se activan en cada conexión.
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    // Se ejecuta una sola vez, la primera vez que se abre la base de datos.
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE clientes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                direccion TEXT NOT NULL,
                telefono TEXT NOT NULL,
                correo TEXT NOT NULL UNIQUE,
                preferencias TEXT NOT NULL DEFAULT ''
            )
            """
        )
        // Sin ON DELETE en cliente_id: no se puede borrar un cliente que tiene pedidos.
        db.execSQL(
            """
            CREATE TABLE pedidos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                cliente_id INTEGER NOT NULL REFERENCES clientes(id),
                notas TEXT,
                estado TEXT NOT NULL,
                tamano TEXT NOT NULL,
                tipo_entrega TEXT NOT NULL,
                repartidor TEXT,
                fecha_creacion INTEGER NOT NULL
            )
            """
        )
        db.execSQL(
            """
            CREATE TABLE pedido_productos (
                pedido_id INTEGER NOT NULL REFERENCES pedidos(id) ON DELETE CASCADE,
                producto TEXT NOT NULL,
                cantidad INTEGER NOT NULL CHECK (cantidad > 0),
                PRIMARY KEY (pedido_id, producto)
            )
            """
        )
        db.execSQL(
            """
            CREATE TABLE eventos_pedido (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                pedido_id INTEGER NOT NULL REFERENCES pedidos(id) ON DELETE CASCADE,
                estado TEXT NOT NULL,
                descripcion TEXT NOT NULL,
                fecha INTEGER NOT NULL
            )
            """
        )
        // Usuarios que pueden iniciar sesión (personal de la pizzería o clientes).
        db.execSQL(
            """
            CREATE TABLE usuarios (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                correo TEXT NOT NULL UNIQUE,
                hash_clave TEXT NOT NULL,
                sal TEXT NOT NULL,
                rol TEXT NOT NULL,
                cliente_id INTEGER REFERENCES clientes(id) ON DELETE CASCADE,
                intentos_fallidos INTEGER NOT NULL DEFAULT 0,
                bloqueado_hasta INTEGER NOT NULL DEFAULT 0,
                codigo_hash TEXT,
                codigo_expira INTEGER NOT NULL DEFAULT 0
            )
            """
        )
        // Índices para que las búsquedas frecuentes sean rápidas.
        db.execSQL("CREATE INDEX idx_pedidos_cliente ON pedidos(cliente_id)")
        db.execSQL("CREATE INDEX idx_pedidos_estado ON pedidos(estado)")
        db.execSQL("CREATE INDEX idx_eventos_pedido ON eventos_pedido(pedido_id)")

        cargarDatosIniciales(db)
    }

    // Mientras desarrollamos, si cambia el esquema se recrea todo desde cero.
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        listOf("usuarios", "eventos_pedido", "pedido_productos", "pedidos", "clientes")
            .forEach { db.execSQL("DROP TABLE IF EXISTS $it") }
        onCreate(db)
    }

    // Datos de ejemplo para que la app no parta vacía (los mismos de DatosDeEjemplo).
    private fun cargarDatosIniciales(db: SQLiteDatabase) {
        val (pepperoni, margarita, hawaiana, bebida) = crearCatalogo()
        val ahora = System.currentTimeMillis()

        val camila = insertarCliente(
            db, "Camila Rojas", "Av. Providencia 1234", "+56 (987) 654-3210",
            "camila@correo.cl", "Sin cebolla"
        )
        val diego = insertarCliente(
            db, "Diego Muñoz", "Los Leones 456", "+56 (912) 345-6789",
            "diego@correo.cl", ""
        )

        insertarPedido(
            db, camila,
            mapOf(pepperoni.nombre to 2, margarita.nombre to 1, hawaiana.nombre to 1, bebida.nombre to 1),
            notas = "Sin cebolla", fecha = ahora - 30 * 60_000   // hace 30 minutos
        )
        insertarPedido(
            db, diego,
            mapOf(hawaiana.nombre to 1, bebida.nombre to 1),
            notas = null, fecha = ahora - 10 * 60_000            // hace 10 minutos
        )
    }

    private fun insertarCliente(
        db: SQLiteDatabase, nombre: String, direccion: String,
        telefono: String, correo: String, preferencias: String
    ): Long = db.insertOrThrow("clientes", null, ContentValues().apply {
        put("nombre", nombre)
        put("direccion", direccion)
        put("telefono", telefono)
        put("correo", correo)
        put("preferencias", preferencias)
    })

    private fun insertarPedido(
        db: SQLiteDatabase, clienteId: Long, productos: Map<String, Int>,
        notas: String?, fecha: Long
    ) {
        val pedidoId = db.insertOrThrow("pedidos", null, ContentValues().apply {
            put("cliente_id", clienteId)
            put("notas", notas)
            put("estado", EstadoPedido.EN_PREPARACION.name)
            put("tamano", TamanoPizza.MEDIANA.name)
            put("tipo_entrega", TipoEntrega.DESPACHO.name)
            put("fecha_creacion", fecha)
        })
        productos.forEach { (producto, cantidad) ->
            db.insertOrThrow("pedido_productos", null, ContentValues().apply {
                put("pedido_id", pedidoId)
                put("producto", producto)
                put("cantidad", cantidad)
            })
        }
        db.insertOrThrow("eventos_pedido", null, ContentValues().apply {
            put("pedido_id", pedidoId)
            put("estado", EstadoPedido.EN_PREPARACION.name)
            put("descripcion", "Pedido creado")
            put("fecha", fecha)
        })
    }

    companion object {
        const val NOMBRE = "pizzeria.db"
        const val VERSION = 1
    }
}