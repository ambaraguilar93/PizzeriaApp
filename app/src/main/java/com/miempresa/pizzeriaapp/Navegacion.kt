package com.miempresa.pizzeriaapp

import android.content.Context
import android.content.Intent
import com.miempresa.pizzeriaapp.viewmodel.Pantalla

// Clave del extra con el que una Activity le indica a otra qué pantalla mostrar.
const val EXTRA_PANTALLA = "com.miempresa.pizzeriaapp.extra.PANTALLA"

// Qué pantallas muestra cada Activity (Repartidores tiene la suya propia).
val PANTALLAS_PRINCIPALES = setOf(Pantalla.INICIO, Pantalla.CLIENTES, Pantalla.REGISTRO_CLIENTE, Pantalla.PRODUCTOS)
val PANTALLAS_DE_PEDIDOS = setOf(Pantalla.PEDIDOS, Pantalla.NUEVO_PEDIDO)

// Lee del intent la pantalla solicitada (null si no viene ninguna).
fun Intent.pantallaSolicitada(): Pantalla? =
    Pantalla.entries.find { it.name == getStringExtra(EXTRA_PANTALLA) }

// Intent explícito hacia la Activity donde vive la pantalla.
fun intentPara(context: Context, pantalla: Pantalla): Intent = when (pantalla) {
    in PANTALLAS_DE_PEDIDOS ->
        Intent(context, PedidosActivity::class.java).putExtra(EXTRA_PANTALLA, pantalla.name)

    Pantalla.REPARTIDORES ->
        Intent(context, RepartidoresActivity::class.java)

    // Vuelve a la MainActivity que ya existe (sin crear otra) y le indica la pantalla.
    else -> Intent(context, MainActivity::class.java)
        .putExtra(EXTRA_PANTALLA, pantalla.name)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
}