package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Sesion
import com.miempresa.pizzeriaapp.util.Resultado

// Contrato para el inicio de sesión y la recuperación de contraseña.
interface AutenticacionRepositorio {

    // Valida correo y contraseña. Tras varios intentos fallidos bloquea la cuenta por un momento.
    suspend fun iniciarSesion(correo: String, clave: String): Resultado<Sesion>

    // Genera un código de 6 dígitos que vence en 10 minutos.
    suspend fun solicitarCodigo(correo: String): Resultado<String?>

    // Cambia la contraseña si el código es correcto y no ha vencido.
    suspend fun restablecerClave(correo: String, codigo: String, nuevaClave: String): Resultado<Unit>
}