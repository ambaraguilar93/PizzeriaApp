package com.miempresa.pizzeriaapp.persistencia

import android.content.ContentValues
import android.database.DatabaseUtils
import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.negocio.crearClienteValidado
import com.miempresa.pizzeriaapp.repositorio.ClienteRepositorio
import com.miempresa.pizzeriaapp.util.Resultado

/** Implementación de [ClienteRepositorio] que guarda los clientes en SQLite. */
class ClienteRepositorioSqlite(private val bd: BaseDatosPizzeria) : ClienteRepositorio {

    override suspend fun obtenerClientes(): Resultado<List<Cliente>> = bd.ejecutar { db ->
        db.rawQuery("SELECT $COLUMNAS_CLIENTE FROM clientes c ORDER BY c.id", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.aCliente()) }
        }
    }

    override suspend fun registrarCliente(
        nombre: String,
        direccion: String,
        telefono: String,
        correo: String,
        preferencias: String
    ): Resultado<Cliente> = bd.ejecutar { db ->
        val nuevo = crearClienteValidado(nombre, direccion, telefono, correo, preferencias)

        // Un correo solo puede pertenecer a un cliente.
        val existente = db.rawQuery(
            "SELECT $COLUMNAS_CLIENTE FROM clientes c WHERE c.correo = ?", arrayOf(nuevo.correo)
        ).use { if (it.moveToFirst()) it.aCliente() else null }
        check(existente == null) {
            if (existente == nuevo) "${nuevo.nombre} ya estaba registrado con ese correo."
            else "El correo ${nuevo.correo} ya está registrado a nombre de ${existente?.nombre}."
        }

        db.insertOrThrow("clientes", null, ContentValues().apply {
            put("nombre", nuevo.nombre)
            put("direccion", nuevo.direccion)
            put("telefono", nuevo.telefono)
            put("correo", nuevo.correo)
            put("preferencias", nuevo.preferencias)
        })
        nuevo
    }

    override suspend fun actualizarCliente(
        correo: String,
        nombre: String,
        direccion: String,
        telefono: String,
        preferencias: String
    ): Resultado<Cliente> = bd.ejecutar { db ->
        // Mismas reglas que al registrar.
        val actualizado = crearClienteValidado(nombre, direccion, telefono, correo, preferencias)
        val filas = db.update("clientes", ContentValues().apply {
            put("nombre", actualizado.nombre)
            put("direccion", actualizado.direccion)
            put("telefono", actualizado.telefono)
            put("preferencias", actualizado.preferencias)
        }, "correo = ?", arrayOf(actualizado.correo))
        check(filas == 1) { "El cliente con correo ${actualizado.correo} ya no existe." }
        actualizado
    }

    override suspend fun eliminarCliente(cliente: Cliente): Resultado<Cliente> = bd.ejecutar { db ->
        db.enTransaccion {
            val id = checkNotNull(idClientePorCorreo(this, cliente.correo)) {
                "El cliente ${cliente.nombre} ya no existe."
            }
            // Regla de integridad: no se borra un cliente con pedidos (se perdería su historial).
            val pedidos = DatabaseUtils.queryNumEntries(this, "pedidos", "cliente_id = ?", arrayOf(id.toString()))
            check(pedidos == 0L) {
                "${cliente.nombre} tiene $pedidos pedido(s) y no se puede eliminar. Elimina primero sus pedidos."
            }
            delete("clientes", "id = ?", arrayOf(id.toString()))   // su cuenta de usuario se borra en cascada
            cliente
        }
    }
}