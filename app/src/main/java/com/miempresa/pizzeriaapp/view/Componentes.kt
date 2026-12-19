package com.miempresa.pizzeriaapp.view

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// Largo máximo de las notas de un pedido (formulario y edición).
internal const val MAX_NOTAS_PEDIDO = 100

// Fila de chips para elegir una opción (tamaño, tipo de entrega...).
@Composable
fun <T> SelectorChips(
    opciones: List<T>,
    seleccionada: T,
    etiqueta: (T) -> String,
    alElegir: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        opciones.forEach { opcion ->
            FilterChip(
                selected = opcion == seleccionada,
                onClick = { alElegir(opcion) },
                label = { Text(etiqueta(opcion)) }
            )
        }
    }
}

// Botón con menú desplegable para elegir el criterio de orden.
@Composable
fun <T> SelectorOrden(
    opciones: List<T>,
    seleccionada: T,
    etiqueta: (T) -> String,
    alElegir: (T) -> Unit
) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { abierto = true }) {
            Text(etiqueta(seleccionada))
            Icon(Icons.Default.ArrowDropDown, contentDescription = "Cambiar orden")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { opcion ->
                val marca: (@Composable () -> Unit)? =
                    if (opcion == seleccionada) {
                        { Icon(Icons.Default.Check, contentDescription = null) }
                    } else null
                DropdownMenuItem(
                    text = { Text(etiqueta(opcion)) },
                    leadingIcon = marca,
                    onClick = {
                        abierto = false
                        alElegir(opcion)
                    }
                )
            }
        }
    }
}

// Campo de búsqueda con botón para borrar el texto.
@Composable
fun CampoBusqueda(
    texto: String,
    alCambiar: (String) -> Unit,
    sugerencia: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = texto,
        onValueChange = alCambiar,
        placeholder = { Text(sugerencia) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (texto.isNotEmpty()) {
                IconButton(onClick = { alCambiar("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Borrar búsqueda")
                }
            }
        },
        singleLine = true,
        modifier = modifier.fillMaxWidth()
    )
}

// Pide confirmación antes de una acción que no se puede deshacer.
@Composable
fun DialogoConfirmacion(
    titulo: String,
    texto: String,
    textoConfirmar: String,
    alConfirmar: () -> Unit,
    alCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = alCancelar,
        icon = { Icon(Icons.Default.Warning, contentDescription = null) },
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = {
            TextButton(
                onClick = alConfirmar,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(textoConfirmar) }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } }
    )
}

// Hora actual que se actualiza sola cada cierto tiempo (para los textos "hace X min").
@Composable
fun rememberAhora(intervaloMs: Long = 30_000L): Long {
    val ahora by produceState(System.currentTimeMillis(), intervaloMs) {
        while (true) {
            delay(intervaloMs)
            value = System.currentTimeMillis()
        }
    }
    return ahora
}