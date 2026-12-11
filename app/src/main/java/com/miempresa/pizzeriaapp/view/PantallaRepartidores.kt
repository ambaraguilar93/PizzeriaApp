package com.miempresa.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.miempresa.pizzeriaapp.modelo.Repartidor
import com.miempresa.pizzeriaapp.negocio.ResumenReparto
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme

// Seguimiento: una tarjeta por repartidor con sus pedidos en camino.
@Composable
fun PantallaRepartidores(
    repartos: List<ResumenReparto>,
    mensaje: String?,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        mensaje?.let { item { MensajeEstado(it) } }
        items(repartos, key = { it.repartidor.nombre }) { reparto -> TarjetaRepartidor(reparto) }
    }
}

@Composable
fun TarjetaRepartidor(reparto: ResumenReparto) {
    // Desestructuración de la data class.
    val (repartidor, enCamino, entregados) = reparto

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(repartidor.nombre, fontWeight = FontWeight.Bold)
                    Text("${repartidor.vehiculo} · ${repartidor.telefono}", style = MaterialTheme.typography.bodySmall)
                }
                EtiquetaDisponibilidad(reparto.disponible)
            }

            if (enCamino.isEmpty()) {
                Text("Sin pedidos en camino.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text("En camino:", style = MaterialTheme.typography.titleSmall)
                enCamino.forEach { pedido ->
                    Text(
                        "• Pedido N° ${pedido.id} → ${pedido.cliente.nombre}, ${pedido.cliente.direccion}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Text("Entregados: $entregados", style = MaterialTheme.typography.bodySmall)
        }
    }
}

// Etiqueta de color: Disponible o En reparto.
@Composable
private fun EtiquetaDisponibilidad(disponible: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (disponible) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.tertiaryContainer
    ) {
        Text(
            text = if (disponible) "Disponible" else "En reparto",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaRepartidoresPreview() {
    PizzeriaAppTheme {
        PantallaRepartidores(
            repartos = listOf(
                ResumenReparto(Repartidor("Matías Soto", "+56 (955) 111-2222", "Moto"), emptyList(), 2),
                ResumenReparto(Repartidor("Valentina Díaz", "+56 (944) 333-4444", "Bicicleta"), emptyList(), 0)
            ),
            mensaje = null
        )
    }
}