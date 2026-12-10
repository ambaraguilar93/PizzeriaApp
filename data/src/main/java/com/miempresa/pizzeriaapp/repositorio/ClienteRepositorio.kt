package com.miempresa.pizzeriaapp.repositorio

import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.util.Resultado

// Contrato para el acceso a los clientes.
interface ClienteRepositorio {

    // Devuelve todos los clientes registrados.
    suspend fun obtenerClientes(): Resultado<List<Cliente>>

    // Valida los datos y registra el cliente.
    suspend fun registrarCliente(
        nombre: String,
        direccion: String,
        telefono: String,
        correo: String
    ): Resultado<Cliente>
}