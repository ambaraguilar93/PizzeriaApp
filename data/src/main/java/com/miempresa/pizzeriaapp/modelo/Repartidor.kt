package com.miempresa.pizzeriaapp.modelo

// Repartidor de la pizzería. Hereda de Usuario igual que Cliente.
class Repartidor(
    nombre: String,
    val telefono: String,
    val vehiculo: String
) : Usuario(nombre, telefono) {

    override fun descripcion(): String = "Repartidor: $nombre - $vehiculo"
}