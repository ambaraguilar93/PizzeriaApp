package com.miempresa.pizzeriaapp.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Operaciones de formato reutilizables en cualquier módulo.
fun formatearPrecio(valor: Int): String = "$" + "%,d".format(valor).replace(',', '.')

// Fecha y hora legible, ej: 18/12 16:40.
fun formatearFechaHora(milisegundos: Long): String =
    SimpleDateFormat("dd/MM HH:mm", Locale.forLanguageTag("es-CL")).format(Date(milisegundos))