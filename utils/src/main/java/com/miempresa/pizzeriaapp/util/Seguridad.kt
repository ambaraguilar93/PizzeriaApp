package com.miempresa.pizzeriaapp.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private const val ITERACIONES = 10_000
private const val LARGO_HASH_BITS = 256
private val aleatorio = SecureRandom()

/** Genera una sal aleatoria, distinta para cada usuario. */
fun generarSal(): String = ByteArray(16).also { aleatorio.nextBytes(it) }.aHex()

/**
 * Calcula el hash PBKDF2 de una clave con su sal.
 * Es lento a propósito (10.000 iteraciones) para dificultar los ataques de fuerza bruta.
 */
fun hashClave(clave: String, sal: String): String {
    val spec = PBEKeySpec(clave.toCharArray(), sal.toByteArray(), ITERACIONES, LARGO_HASH_BITS)
    return try {
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded.aHex()
    } finally {
        spec.clearPassword()   // borra la clave de la memoria
    }
}

/** Compara en tiempo constante, para no revelar en qué carácter difieren. */
fun claveCoincide(clave: String, sal: String, hashGuardado: String): Boolean =
    MessageDigest.isEqual(hashClave(clave, sal).toByteArray(), hashGuardado.toByteArray())

/** Código numérico de 6 dígitos para recuperar la contraseña. */
fun generarCodigo(): String = (aleatorio.nextInt(900_000) + 100_000).toString()

/** Reglas de contraseña segura. Devuelve el problema, o null si la clave es válida. */
fun validarClaveNueva(clave: String): String? = when {
    clave.length < 8 -> "La contraseña debe tener al menos 8 caracteres."
    clave.none { it.isLetter() } -> "La contraseña debe incluir al menos una letra."
    clave.none { it.isDigit() } -> "La contraseña debe incluir al menos un número."
    else -> null
}

private fun ByteArray.aHex(): String = joinToString("") { "%02x".format(it) }