package com.miempresa.pizzeriaapp.persistencia

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.util.Resultado
import com.miempresa.pizzeriaapp.util.ejecutarSeguro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Ejecuta una operación sobre la base de datos en un hilo de entrada/salida
 * (para no congelar la pantalla) y convierte cualquier error en Resultado.Error.
 */
suspend fun <T> BaseDatosPizzeria.ejecutar(operacion: (SQLiteDatabase) -> T): Resultado<T> =
    withContext(Dispatchers.IO) {
        ejecutarSeguro { operacion(writableDatabase) }
    }

/** Agrupa varias escrituras: o se guardan todas, o no se guarda ninguna. */
inline fun <T> SQLiteDatabase.enTransaccion(bloque: SQLiteDatabase.() -> T): T {
    beginTransaction()
    try {
        val resultado = bloque()
        setTransactionSuccessful()
        return resultado
    } finally {
        endTransaction()
    }
}

// Lectura de columnas por nombre.
fun Cursor.texto(columna: String): String = getString(getColumnIndexOrThrow(columna))
fun Cursor.textoONulo(columna: String): String? =
    getColumnIndexOrThrow(columna).let { if (isNull(it)) null else getString(it) }
fun Cursor.entero(columna: String): Int = getInt(getColumnIndexOrThrow(columna))
fun Cursor.largo(columna: String): Long = getLong(getColumnIndexOrThrow(columna))

/** Columnas necesarias para armar un Cliente (la tabla clientes se usa con el alias "c"). */
const val COLUMNAS_CLIENTE =
    "c.nombre AS nombre, c.direccion AS direccion, c.telefono AS telefono, " +
            "c.correo AS correo, c.preferencias AS preferencias"

fun Cursor.aCliente(): Cliente = Cliente(
    texto("nombre"), texto("direccion"), texto("telefono"), texto("correo"), texto("preferencias")
)

/** Busca el id interno de un cliente a partir de su correo, que es único. */
fun idClientePorCorreo(db: SQLiteDatabase, correo: String): Long? =
    db.rawQuery("SELECT id FROM clientes WHERE correo = ?", arrayOf(correo)).use { c ->
        if (c.moveToFirst()) c.getLong(0) else null
    }