package com.miempresa.pizzeriaapp

import android.content.Context
import com.miempresa.pizzeriaapp.persistencia.BaseDatosPizzeria
import com.miempresa.pizzeriaapp.persistencia.ClienteRepositorioSqlite
import com.miempresa.pizzeriaapp.persistencia.PedidoRepositorioSqlite
import com.miempresa.pizzeriaapp.repositorio.ClienteRepositorio
import com.miempresa.pizzeriaapp.repositorio.PedidoRepositorio
import com.miempresa.pizzeriaapp.repositorio.ProductoRepositorio
import com.miempresa.pizzeriaapp.repositorio.ProductoRepositorioLocal
import com.miempresa.pizzeriaapp.repositorio.RepartidorRepositorio
import com.miempresa.pizzeriaapp.repositorio.RepartidorRepositorioLocal
import com.miempresa.pizzeriaapp.persistencia.AutenticacionRepositorioSqlite
import com.miempresa.pizzeriaapp.repositorio.AutenticacionRepositorio

/**
 * Crea los repositorios una sola vez para toda la app.
 * Clientes y pedidos se guardan en SQLite, el catálogo y los repartidores son fijos.
 */
object Dependencias {

    val productoRepositorio: ProductoRepositorio = ProductoRepositorioLocal()
    val repartidorRepositorio: RepartidorRepositorio = RepartidorRepositorioLocal()

    lateinit var clienteRepositorio: ClienteRepositorio
        private set
    lateinit var pedidoRepositorio: PedidoRepositorio
        private set
    lateinit var autenticacionRepositorio: AutenticacionRepositorio
        private set

    // Se llama una vez desde PizzeriaApplication, antes de abrir cualquier pantalla.
    fun inicializar(context: Context) {
        if (::clienteRepositorio.isInitialized) return
        val baseDatos = BaseDatosPizzeria(context)
        clienteRepositorio = ClienteRepositorioSqlite(baseDatos)
        pedidoRepositorio = PedidoRepositorioSqlite(baseDatos, repartidorRepositorio)
        autenticacionRepositorio = AutenticacionRepositorioSqlite(baseDatos)
    }
}