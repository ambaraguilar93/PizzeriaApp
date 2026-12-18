package com.miempresa.pizzeriaapp.persistencia

import android.content.ContentValues
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import com.miempresa.pizzeriaapp.modelo.Rol
import com.miempresa.pizzeriaapp.modelo.Sesion
import com.miempresa.pizzeriaapp.repositorio.AutenticacionRepositorio
import com.miempresa.pizzeriaapp.util.Resultado
import com.miempresa.pizzeriaapp.util.claveCoincide
import com.miempresa.pizzeriaapp.util.esCorreoValido
import com.miempresa.pizzeriaapp.util.generarCodigo
import com.miempresa.pizzeriaapp.util.generarSal
import com.miempresa.pizzeriaapp.util.hashClave
import com.miempresa.pizzeriaapp.util.validarClaveNueva

/** Implementación de [AutenticacionRepositorio] con la tabla usuarios de SQLite. */
class AutenticacionRepositorioSqlite(private val bd: BaseDatosPizzeria) : AutenticacionRepositorio {

    override suspend fun iniciarSesion(correo: String, clave: String): Resultado<Sesion> =
        bd.ejecutar { db ->
            require(correo.isNotBlank() && clave.isNotBlank()) { "Ingresa tu correo y tu contraseña." }
            asegurarUsuariosIniciales(db)

            val ahora = System.currentTimeMillis()
            // Mismo mensaje si el correo no existe: así no se revela qué cuentas hay.
            val usuario = buscarUsuario(db, correo.trim().lowercase())
                ?: throw IllegalStateException(CREDENCIALES_INVALIDAS)

            check(usuario.bloqueadoHasta <= ahora) {
                val segundos = (usuario.bloqueadoHasta - ahora + 999) / 1000
                "Cuenta bloqueada por intentos fallidos. Intenta de nuevo en $segundos s."
            }
            if (!claveCoincide(clave, usuario.sal, usuario.hashClave)) {
                throw IllegalStateException(registrarIntentoFallido(db, usuario, ahora))
            }

            // Login correcto: se reinicia el contador de intentos.
            db.update("usuarios", ContentValues().apply {
                put("intentos_fallidos", 0)
                put("bloqueado_hasta", 0)
            }, "id = ?", arrayOf(usuario.id.toString()))

            Sesion(usuario.correo, usuario.rol, usuario.nombre)
        }

    override suspend fun solicitarCodigo(correo: String): Resultado<String?> =
        bd.ejecutar { db ->
            require(esCorreoValido(correo)) { "Ingresa un correo válido. Ejemplo: nombre@correo.cl" }
            val limpio = correo.trim().lowercase()
            asegurarUsuariosIniciales(db)

            // Primer acceso: un cliente registrado por el personal todavía no tiene cuenta.
            if (buscarUsuario(db, limpio) == null) {
                val clienteId = idClientePorCorreo(db, limpio) ?: return@ejecutar null
                // Clave aleatoria que nadie conoce: el cliente define la suya con el código.
                crearUsuario(db, limpio, generarSal(), Rol.CLIENTE, clienteId)
            }

            val codigo = generarCodigo()
            db.update("usuarios", ContentValues().apply {
                put("codigo_hash", hashClave(codigo, limpio))   // el código tampoco se guarda en texto plano
                put("codigo_expira", System.currentTimeMillis() + VIGENCIA_CODIGO_MS)
            }, "correo = ?", arrayOf(limpio))
            codigo
        }

    override suspend fun restablecerClave(
        correo: String,
        codigo: String,
        nuevaClave: String
    ): Resultado<Unit> = bd.ejecutar { db ->
        val limpio = correo.trim().lowercase()
        validarClaveNueva(nuevaClave)?.let { problema -> throw IllegalArgumentException(problema) }

        val usuario = buscarUsuario(db, limpio)
        val codigoHash = usuario?.codigoHash
        check(usuario != null && codigoHash != null && usuario.codigoExpira > System.currentTimeMillis()) {
            "El código venció o no fue solicitado. Pide uno nuevo."
        }
        check(claveCoincide(codigo.trim(), limpio, codigoHash)) { "El código no es correcto." }

        val sal = generarSal()
        db.update("usuarios", ContentValues().apply {
            put("hash_clave", hashClave(nuevaClave, sal))
            put("sal", sal)
            putNull("codigo_hash")          // el código se usa una sola vez
            put("codigo_expira", 0)
            put("intentos_fallidos", 0)
            put("bloqueado_hasta", 0)
        }, "id = ?", arrayOf(usuario.id.toString()))
        Unit
    }

    // ---------- Apoyo ----------

    /** Fila de la tabla usuarios con el nombre del cliente asociado (si lo tiene). */
    private class FilaUsuario(
        val id: Long,
        val correo: String,
        val hashClave: String,
        val sal: String,
        val rol: Rol,
        val nombre: String,
        val intentos: Int,
        val bloqueadoHasta: Long,
        val codigoHash: String?,
        val codigoExpira: Long
    )

    private fun buscarUsuario(db: SQLiteDatabase, correo: String): FilaUsuario? {
        val sql = """
            SELECT u.id AS id, u.correo AS correo, u.hash_clave AS hash_clave, u.sal AS sal,
                   u.rol AS rol, u.intentos_fallidos AS intentos_fallidos,
                   u.bloqueado_hasta AS bloqueado_hasta, u.codigo_hash AS codigo_hash,
                   u.codigo_expira AS codigo_expira, c.nombre AS nombre_cliente
            FROM usuarios u
            LEFT JOIN clientes c ON c.id = u.cliente_id
            WHERE u.correo = ?
        """
        return db.rawQuery(sql, arrayOf(correo)).use { c ->
            if (!c.moveToFirst()) return@use null
            FilaUsuario(
                id = c.largo("id"),
                correo = c.texto("correo"),
                hashClave = c.texto("hash_clave"),
                sal = c.texto("sal"),
                rol = Rol.valueOf(c.texto("rol")),
                nombre = c.textoONulo("nombre_cliente") ?: NOMBRE_PERSONAL,
                intentos = c.entero("intentos_fallidos"),
                bloqueadoHasta = c.largo("bloqueado_hasta"),
                codigoHash = c.textoONulo("codigo_hash"),
                codigoExpira = c.largo("codigo_expira")
            )
        }
    }

    /** Suma un intento fallido y bloquea la cuenta al llegar al máximo. Devuelve el mensaje a mostrar. */
    private fun registrarIntentoFallido(db: SQLiteDatabase, usuario: FilaUsuario, ahora: Long): String {
        val intentos = usuario.intentos + 1
        val bloquear = intentos >= MAX_INTENTOS
        db.update("usuarios", ContentValues().apply {
            put("intentos_fallidos", if (bloquear) 0 else intentos)
            put("bloqueado_hasta", if (bloquear) ahora + BLOQUEO_MS else 0)
        }, "id = ?", arrayOf(usuario.id.toString()))

        return if (bloquear) "Demasiados intentos fallidos. Cuenta bloqueada por ${BLOQUEO_MS / 1000} s."
        else "$CREDENCIALES_INVALIDAS Te quedan ${MAX_INTENTOS - intentos} intento(s)."
    }

    private fun crearUsuario(db: SQLiteDatabase, correo: String, clave: String, rol: Rol, clienteId: Long?) {
        val sal = generarSal()
        db.insertOrThrow("usuarios", null, ContentValues().apply {
            put("correo", correo)
            put("hash_clave", hashClave(clave, sal))
            put("sal", sal)
            put("rol", rol.name)
            if (clienteId != null) put("cliente_id", clienteId) else putNull("cliente_id")
        })
    }

    /** Crea las cuentas de demostración la primera vez que se usa el login. */
    private fun asegurarUsuariosIniciales(db: SQLiteDatabase) {
        if (DatabaseUtils.queryNumEntries(db, "usuarios") > 0) return
        crearUsuario(db, CORREO_ADMIN, CLAVE_ADMIN, Rol.PERSONAL, null)
        idClientePorCorreo(db, CORREO_CLIENTE_DEMO)?.let { id ->
            crearUsuario(db, CORREO_CLIENTE_DEMO, CLAVE_CLIENTE_DEMO, Rol.CLIENTE, id)
        }
    }

    private companion object {
        const val CREDENCIALES_INVALIDAS = "Correo o contraseña incorrectos."
        const val NOMBRE_PERSONAL = "Equipo PizzeriaApp"
        const val MAX_INTENTOS = 3
        const val BLOQUEO_MS = 30_000L
        const val VIGENCIA_CODIGO_MS = 10 * 60_000L

        // Cuentas de demostración (documentadas en el README).
        const val CORREO_ADMIN = "admin@pizzeria.cl"
        const val CLAVE_ADMIN = "Pizza2026"
        const val CORREO_CLIENTE_DEMO = "camila@correo.cl"
        const val CLAVE_CLIENTE_DEMO = "Camila2026"
    }
}