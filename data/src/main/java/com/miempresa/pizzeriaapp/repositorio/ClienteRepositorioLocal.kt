package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.util.Resultado
import com.miempresa.pizzeriaapp.util.ejecutarSeguro
import com.miempresa.pizzeriaapp.util.esCorreoValido
import com.miempresa.pizzeriaapp.util.esNombreValido
import com.miempresa.pizzeriaapp.util.formatearTelefono
import kotlinx.coroutines.delay

// Implementación que guarda los clientes en una lista en memoria.
class ClienteRepositorioLocal : ClienteRepositorio {

    private val clientes = DatosDeEjemplo.clientes.toMutableList()

    override suspend fun obtenerClientes(): Resultado<List<Cliente>> {
        delay(LATENCIA_LECTURA)
        return ejecutarSeguro { clientes.toList() }
    }

    override suspend fun registrarCliente(
        nombre: String,
        direccion: String,
        telefono: String,
        correo: String,
        preferencias: String
    ): Resultado<Cliente> {
        delay(LATENCIA_ESCRITURA)
        return ejecutarSeguro {
            require(esNombreValido(nombre)) { "El nombre '$nombre' no es válido." }
            require(direccion.isNotBlank()) { "La dirección no puede estar vacía." }
            require(esCorreoValido(correo)) { "El correo '$correo' no es válido. Ejemplo: nombre@correo.cl" }
            val telefonoFormateado = requireNotNull(formatearTelefono(telefono)) {
                "El teléfono debe tener 10 dígitos (ej: 9876543210), o 12 si incluye el 56."
            }

            val nuevo = Cliente(nombre.trim(), direccion.trim(), telefonoFormateado, correo.trim().lowercase(), preferencias.trim())

            // Un correo solo puede pertenecer a un cliente.
            val existente = clientes.find { it.correo == nuevo.correo }
            check(existente == null) {
                if (existente == nuevo) "${nuevo.nombre} ya estaba registrado con ese correo."
                else "El correo ${nuevo.correo} ya está registrado a nombre de ${existente?.nombre}."
            }

            clientes.add(nuevo)
            nuevo
        }
    }

    private companion object {
        const val LATENCIA_LECTURA = 600L
        const val LATENCIA_ESCRITURA = 400L
    }
}