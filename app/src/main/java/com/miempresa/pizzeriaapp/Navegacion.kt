package com.miempresa.pizzeriaapp

import android.content.Context
import android.content.Intent
import com.miempresa.pizzeriaapp.viewmodel.Pantalla

// Clave del extra con el que una Activity le indica a otra qué pantalla mostrar.
const val EXTRA_PANTALLA = "com.miempresa.pizzeriaapp.extra.PANTALLA"

// Pantallas que viven en PedidosActivity. El resto vive en MainActivity.
val PANTALLAS_DE_PEDIDOS = setOf(Pantalla.PEDIDOS, Pantalla.NUEVO_PEDIDO)

// Lee del intent la pantalla solicitada.
fun Intent.pantallaSolicitada(): Pantalla? =
    Pantalla.entries.find { it.name == getStringExtra(EXTRA_PANTALLA) }

// Intent explícito, abre PedidosActivity en la pantalla indicada.
fun intentPedidos(context: Context, pantalla: Pantalla): Intent =
    Intent(context, PedidosActivity::class.java)
        .putExtra(EXTRA_PANTALLA, pantalla.name)

// Intent explícito, vuelve a la MainActivity que ya existe (sin crear otra) y le indica la pantalla.
fun intentPrincipal(context: Context, pantalla: Pantalla): Intent =
    Intent(context, MainActivity::class.java)
        .putExtra(EXTRA_PANTALLA, pantalla.name)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)