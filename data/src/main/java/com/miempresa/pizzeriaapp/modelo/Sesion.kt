package com.miempresa.pizzeriaapp.modelo

/** Tipo de usuario que puede iniciar sesión. */
enum class Rol(val etiqueta: String) {
    PERSONAL("Personal de la pizzería"),
    CLIENTE("Cliente")
}

/** Usuario que inició sesión. Si es cliente, su correo es el de su ficha de cliente. */
data class Sesion(
    val correo: String,
    val rol: Rol,
    val nombre: String
)