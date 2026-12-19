package com.miempresa.pizzeriaapp.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Operaciones de formato reutilizables en cualquier módulo.
fun formatearPrecio(valor: Int): String = "$" + "%,d".format(valor).replace(',', '.')

// Fecha y hora legible, ej: 18/12 16:40.
fun formatearFechaHora(milisegundos: Long): String =
    SimpleDateFormat("dd/MM HH:mm", Locale.forLanguageTag("es-CL")).format(Date(milisegundos))

// Tiempo transcurrido en palabras, ej: "hace 5 min".
fun tiempoTranscurrido(desde: Long, ahora: Long): String {
    val minutos = ((ahora - desde) / 60_000).coerceAtLeast(0)
    return when {
        minutos < 1 -> "recién"
        minutos < 60 -> "hace $minutos min"
        minutos < 24 * 60 -> "hace ${minutos / 60} h ${minutos % 60} min"
        else -> "hace ${minutos / (24 * 60)} día(s)"
    }
}