package com.miempresa.pizzeriaapp

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.miempresa.pizzeriaapp.modelo.Rol
import com.miempresa.pizzeriaapp.modelo.Sesion

/** Guarda quién inició sesión mientras la app está abierta. */
object SesionActual {
    var sesion: Sesion? = null
        private set

    fun iniciar(nueva: Sesion) {
        sesion = nueva
    }

    fun cerrar() {
        sesion = null
    }
}

/** Intent al login que borra las pantallas anteriores (con "atrás" no se puede volver). */
fun intentLogin(context: Context): Intent =
    Intent(context, LoginActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

/**
 * Protege una pantalla: si no hay sesión con el rol pedido, manda al login
 * y cierra esta Activity. Devuelve true si la pantalla puede continuar.
 */
fun Activity.exigirSesion(rol: Rol): Boolean {
    if (SesionActual.sesion?.rol == rol) return true
    startActivity(intentLogin(this))
    finish()
    return false
}

/** Atajo para las pantallas del personal (Main, Pedidos y Repartidores). */
fun Activity.exigirSesionPersonal(): Boolean = exigirSesion(Rol.PERSONAL)

/** Cierra la sesión y vuelve al login. */
fun cerrarSesion(context: Context) {
    SesionActual.cerrar()
    context.startActivity(intentLogin(context))
}