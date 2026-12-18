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
        correo: String,
        preferencias: String = ""
    ): Resultado<Cliente>

    // Actualiza los datos de un cliente. El correo lo identifica, por eso no se modifica.
    // Las implementaciones en memoria (Local y pruebas) no la necesitan: por defecto responde con error.
    suspend fun actualizarCliente(
        correo: String,
        nombre: String,
        direccion: String,
        telefono: String,
        preferencias: String
    ): Resultado<Cliente> = Resultado.Error("Operación no disponible.")

    // Elimina un cliente que no tiene pedidos.
    suspend fun eliminarCliente(cliente: Cliente): Resultado<Cliente> =
        Resultado.Error("Operación no disponible.")
}