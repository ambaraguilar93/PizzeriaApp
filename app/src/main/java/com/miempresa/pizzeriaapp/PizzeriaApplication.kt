package com.miempresa.pizzeriaapp

import android.app.Application
import com.miempresa.pizzeriaapp.componentes.Notificaciones

/**
 * Punto de partida de la app, se crea antes que cualquier Activity o Service.
 * Aquí se abre la base de datos una sola vez para todas las pantallas.
 */
class PizzeriaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Dependencias.inicializar(this)
        Notificaciones.crearCanal(this)
    }
}