package com.miempresa.pizzeriaapp

import com.miempresa.pizzeriaapp.repositorio.ClienteRepositorio
import com.miempresa.pizzeriaapp.repositorio.ClienteRepositorioLocal
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorio
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorioLocal
import com.miempresa.pizzeriaapp.repositorio.ProductoRepositorio
import com.miempresa.pizzeriaapp.repositorio.ProductoRepositorioLocal
import com.miempresa.pizzeriaapp.repositorio.RepartidorRepositorio
import com.miempresa.pizzeriaapp.repositorio.RepartidorRepositorioLocal

// Crea los repositorios una sola vez para toda la app.
object Dependencias {
    val clienteRepositorio: ClienteRepositorio = ClienteRepositorioLocal()
    val pedidoRepositorio: PedidoRepositorio = PedidoRepositorioLocal()
    val productoRepositorio: ProductoRepositorio = ProductoRepositorioLocal()

    val repartidorRepositorio: RepartidorRepositorio = RepartidorRepositorioLocal()
}