package com.miempresa.pizzeriaapp.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.EventoPedido
import com.miempresa.pizzeriaapp.negocio.EtapaSeguimiento
import com.miempresa.pizzeriaapp.util.formatearFechaHora
import com.miempresa.pizzeriaapp.util.tiempoTranscurrido
import com.miempresa.pizzeriaapp.viewmodel.HistorialPedido
import kotlinx.coroutines.delay

private const val REFRESCO_SEGUIMIENTO_MS = 5_000L

// Seguimiento en tiempo real: etapas del pedido + historial completo de eventos.
@Composable
fun DialogoSeguimiento(
    historial: HistorialPedido,
    alRefrescar: () -> Unit,
    alCerrar: () -> Unit
) {
    val pedido = historial.pedido
    val ahora = rememberAhora(intervaloMs = 1_000L)

    // Mientras el diálogo está abierto, el historial se vuelve a consultar cada 5 segundos.
    LaunchedEffect(pedido.id) {
        while (true) {
            delay(REFRESCO_SEGUIMIENTO_MS)
            alRefrescar()
        }
    }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Seguimiento pedido N° ${pedido.id}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "${pedido.cliente.nombre} · ${pedido.tamano.etiqueta} · ${pedido.tipoEntrega.etiqueta}",
                    style = MaterialTheme.typography.bodyMedium
                )
                when {
                    historial.cargando -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    historial.error != null -> MensajeEstado("Error: ${historial.error}")
                    else -> {
                        if (pedido.estado == EstadoPedido.CANCELADO) {
                            Text(
                                "Pedido cancelado",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        historial.seguimiento.forEach { etapa -> FilaEtapa(etapa, ahora) }

                        if (pedido.estado == EstadoPedido.EN_CAMINO) {
                            pedido.repartidor?.let {
                                Text("🛵 ${it.nombre} (${it.vehiculo}) lleva el pedido.", fontWeight = FontWeight.Medium)
                            }
                        }

                        HorizontalDivider()
                        Text(
                            "Historial (${historial.eventos.size} eventos)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        // Del más reciente al más antiguo. Cada evento nuevo aparece con animación.
                        historial.eventos.asReversed().forEach { evento ->
                            key(evento.id) {
                                val visible = remember { MutableTransitionState(false).apply { targetState = true } }
                                AnimatedVisibility(
                                    visibleState = visible,
                                    enter = fadeIn(tween(500)) + expandVertically()
                                ) {
                                    FilaEvento(evento, ahora)
                                }
                            }
                        }
                        Text(
                            "Se actualiza automáticamente cada 5 segundos.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = alCerrar) { Text("Cerrar") } }
    )
}

// Una etapa: ✓ alcanzada, ● actual, ○ pendiente.
@Composable
private fun FilaEtapa(etapa: EtapaSeguimiento, ahora: Long) {
    val color = if (etapa.alcanzada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (etapa.alcanzada) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        } else {
            Box(Modifier.size(24.dp).padding(2.dp).border(2.dp, color, CircleShape))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                etapa.estado.etiqueta,
                fontWeight = if (etapa.actual) FontWeight.Bold else FontWeight.Normal,
                color = if (etapa.alcanzada) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            etapa.hora?.let {
                Text(
                    "${formatearFechaHora(it)} · ${tiempoTranscurrido(it, ahora)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        if (etapa.actual) {
            Text("Actual", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun FilaEvento(evento: EventoPedido, ahora: Long) {
    Column {
        Text(evento.descripcion, style = MaterialTheme.typography.bodyMedium)
        Text(
            "${formatearFechaHora(evento.fecha)} · ${tiempoTranscurrido(evento.fecha, ahora)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}