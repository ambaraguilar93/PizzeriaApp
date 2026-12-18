package com.miempresa.pizzeriaapp.negocio

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.util.esCorreoValido
import com.miempresa.pizzeriaapp.util.esNombreValido
import com.miempresa.pizzeriaapp.util.formatearTelefono

/**
 * Valida los datos de un cliente y devuelve el [Cliente] listo para guardar.
 *
 * Si un dato no es válido lanza IllegalArgumentException con un mensaje claro.
 */
fun crearClienteValidado(
    nombre: String,
    direccion: String,
    telefono: String,
    correo: String,
    preferencias: String = ""
): Cliente {
    require(esNombreValido(nombre)) { "El nombre '$nombre' no es válido." }
    require(direccion.isNotBlank()) { "La dirección no puede estar vacía." }
    require(esCorreoValido(correo)) { "El correo '$correo' no es válido. Ejemplo: nombre@correo.cl" }
    val telefonoFormateado = requireNotNull(formatearTelefono(telefono)) {
        "El teléfono debe tener 10 dígitos (ej: 9876543210), o 12 si incluye el 56."
    }
    return Cliente(
        nombre.trim(), direccion.trim(), telefonoFormateado,
        correo.trim().lowercase(), preferencias.trim()
    )
}