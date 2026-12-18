package com.miempresa.pizzeriaapp.persistencia

import android.content.ContentValues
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
        correo: String
    ): Resultado<Cliente> = bd.ejecutar { db ->
        val nuevo = crearClienteValidado(nombre, direccion, telefono, correo)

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
}