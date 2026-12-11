package com.miempresa.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.modelo.EstadoPedido
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import com.miempresa.pizzeriaapp.negocio.EstadisticasVentas
import com.miempresa.pizzeriaapp.negocio.calcularEstadisticas
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.util.formatearPrecio
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

// Lista de pedidos con estadísticas y botones para avanzar, cancelar y compartir.
@Composable
fun PantallaPedidos(
    pedidos: List<Pedido>,
    estadisticas: EstadisticasVentas?,
    mensaje: String?,
    alAvanzarEstado: (Pedido) -> Unit,
    alCancelar: (Pedido) -> Unit,
    alCompartir: (Pedido) -> Unit = {},
    idDestacado: Int? = null,          // pedido que llegó por enlace externo
    modifier: Modifier = Modifier
) {
    val estadoLista = rememberLazyListState()
    var yaSeDesplazo by rememberSaveable { mutableStateOf(false) }

    // Si se llegó por un enlace, baja una sola vez hasta el pedido destacado.
    LaunchedEffect(pedidos) {
        val posicion = pedidos.indexOfFirst { it.id == idDestacado }
        if (!yaSeDesplazo && posicion >= 0) {
            // Antes de los pedidos van la tarjeta de estadísticas y el mensaje (si existen).
            val antes = (if (estadisticas != null) 1 else 0) + (if (mensaje != null) 1 else 0)
            estadoLista.animateScrollToItem(antes + posicion)
            yaSeDesplazo = true
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = estadoLista,
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Las estadísticas llegan calculadas desde ConsultaViewModel.
        if (pedidos.isNotEmpty() && estadisticas != null) {
            item { TarjetaEstadisticas(estadisticas) }
        }
        mensaje?.let { item { MensajeEstado(it) } }

        if (pedidos.isEmpty()) {
            item { Text("Aún no hay pedidos registrados.") }
        }
        items(pedidos, key = { it.id }) { pedido ->
            TarjetaPedido(
                pedido = pedido,
                estado = pedido.estado,
                destacado = pedido.id == idDestacado,
                alAvanzarEstado = { alAvanzarEstado(pedido) },
                alCancelar = { alCancelar(pedido) },
                alCompartir = { alCompartir(pedido) }
            )
        }
    }
}

// Tarjeta de un pedido.
@Composable
fun TarjetaPedido(
    pedido: Pedido,
    estado: EstadoPedido = pedido.estado,
    destacado: Boolean = false,
    alAvanzarEstado: (() -> Unit)? = null,
    alCancelar: (() -> Unit)? = null,
    alCompartir: (() -> Unit)? = null
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        // El pedido abierto desde un enlace se marca con un borde más grueso y de color.
        border = if (destacado) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text("Pedido N° ${pedido.id} — ${pedido.cliente.nombre}", fontWeight = FontWeight.Bold)
            Text(pedido.resumenProductos(), style = MaterialTheme.typography.bodySmall)
            pedido.notas?.let { Text("Notas: $it", style = MaterialTheme.typography.bodySmall) }
            Text("Estado: ${estado.etiqueta}")
            pedido.repartidor?.let { Text("Repartidor: ${it.nombre} (${it.vehiculo})") }
            Text("Total: ${formatearPrecio(pedido.calcularTotal())}")

            // Cada botón aparece solo si la acción es posible en el estado actual.
            val siguiente = estado.siguiente
            val mostrarCancelar = alCancelar != null && estado.sePuedeCancelar
            val mostrarAvanzar = alAvanzarEstado != null && siguiente != null

            if (alCompartir != null || mostrarCancelar || mostrarAvanzar) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Compartir siempre está disponible, en cualquier estado.
                    if (alCompartir != null) {
                        IconButton(onClick = alCompartir) {
                            Icon(Icons.Default.Share, contentDescription = "Compartir pedido")
                        }
                    }
                    Spacer(Modifier.weight(1f))   // empuja los demás botones a la derecha
                    if (alCancelar != null && estado.sePuedeCancelar) {
                        OutlinedButton(onClick = alCancelar) { Text("Cancelar") }
                    }
                    if (alAvanzarEstado != null && siguiente != null) {
                        FilledTonalButton(onClick = alAvanzarEstado) { Text("Pasar a ${siguiente.etiqueta}") }
                    }
                }
            }
        }
    }
}

// Tarjeta con el resumen de ventas.
@Composable
fun TarjetaEstadisticas(estadisticas: EstadisticasVentas) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Estadísticas de ventas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            // Tres indicadores principales, repartidos en partes iguales.
            Row(Modifier.fillMaxWidth()) {
                DatoEstadistica(formatearPrecio(estadisticas.totalRecaudado), "Recaudado", Modifier.weight(1f))
                DatoEstadistica("${estadisticas.cantidadPedidos}", "Pedidos", Modifier.weight(1f))
                DatoEstadistica(formatearPrecio(estadisticas.ticketPromedio), "Ticket promedio", Modifier.weight(1f))
            }

            Row(Modifier.fillMaxWidth()) {
                Text("Pendientes: ${estadisticas.pendientes}", modifier = Modifier.weight(1f))
                Text("Entregados: ${estadisticas.entregados}")
            }

            HorizontalDivider()

            Text(
                "Unidades vendidas por producto (${estadisticas.unidadesTotales})",
                style = MaterialTheme.typography.titleSmall
            )
            // La barra más larga es la del más vendido.
            val maximo = estadisticas.unidadesPorProducto.firstOrNull()?.second ?: 1
            estadisticas.unidadesPorProducto.forEach { (producto, unidades) ->
                BarraProducto(producto, unidades, maximo)
            }

            estadisticas.masVendido?.let {
                Text("⭐ Más vendido: $it", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun DatoEstadistica(valor: String, etiqueta: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            valor,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
    }
}

// Nombre del producto + barra + cantidad.
@Composable
fun BarraProducto(producto: String, unidades: Int, maximo: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            producto,
            modifier = Modifier.width(110.dp),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        LinearProgressIndicator(
            progress = { unidades.toFloat() / maximo },
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
        )
        Text(
            "$unidades",
            modifier = Modifier.width(32.dp),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.End
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaPedidosPreview() {
    val (pepperoni, margarita, _, bebida) = crearCatalogo()
    val cliente = Cliente("Camila Rojas", "Av. Providencia 1234", "+56 (987) 654-3210", "camila@correo.cl")
    val pedidos = listOf(
        Pedido(1, cliente, listOf(pepperoni, pepperoni, bebida), notas = "Sin cebolla"),
        Pedido(2, cliente, listOf(margarita), estadoInicial = EstadoPedido.ENTREGADO)
    )
    PizzeriaAppTheme {
        PantallaPedidos(
            pedidos = pedidos,
            estadisticas = calcularEstadisticas(pedidos),
            mensaje = null,
            alAvanzarEstado = {},
            alCancelar = {}
        )
    }
}