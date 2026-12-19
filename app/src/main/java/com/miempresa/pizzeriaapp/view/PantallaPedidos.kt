package com.miempresa.pizzeriaapp.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.miempresa.pizzeriaapp.modelo.TamanoPizza
import com.miempresa.pizzeriaapp.modelo.TipoEntrega
import com.miempresa.pizzeriaapp.modelo.crearCatalogo
import com.miempresa.pizzeriaapp.negocio.EstadisticasVentas
import com.miempresa.pizzeriaapp.negocio.OrdenPedidos
import com.miempresa.pizzeriaapp.negocio.calcularEstadisticas
import com.miempresa.pizzeriaapp.negocio.contarPorEstado
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.util.formatearFechaHora
import com.miempresa.pizzeriaapp.util.formatearPrecio
import com.miempresa.pizzeriaapp.util.tiempoTranscurrido

// Controles de filtro de la lista (los valores vienen del ConsultaViewModel).
data class FiltrosPedidos(
    val estado: EstadoPedido?,
    val busqueda: String,
    val orden: OrdenPedidos,
    val conteo: Map<EstadoPedido, Int>,
    val total: Int,
    val alFiltrar: (EstadoPedido?) -> Unit,
    val alBuscar: (String) -> Unit,
    val alOrdenar: (OrdenPedidos) -> Unit,
    val entrega: TipoEntrega? = null,
    val soloHoy: Boolean = false,
    val alFiltrarEntrega: (TipoEntrega?) -> Unit = {},
    val alAlternarHoy: () -> Unit = {},
    val alLimpiar: () -> Unit = {}
) {
    val hayFiltrosActivos: Boolean
        get() = estado != null || busqueda.isNotBlank() || entrega != null || soloHoy
}

// Lista de pedidos con estadísticas, filtros y acciones sobre cada pedido.
@Composable
fun PantallaPedidos(
    pedidos: List<Pedido>,
    estadisticas: EstadisticasVentas?,
    mensaje: String?,
    alAvanzarEstado: (Pedido) -> Unit,
    alCancelar: (Pedido) -> Unit,
    alCompartir: (Pedido) -> Unit = {},
    idDestacado: Int? = null,
    modifier: Modifier = Modifier,
    filtros: FiltrosPedidos? = null,
    alEditar: ((pedido: Pedido, notas: String, tamano: TamanoPizza, tipoEntrega: TipoEntrega) -> Unit)? = null,
    alEliminar: ((Pedido) -> Unit)? = null,
    alVerSeguimiento: ((Pedido) -> Unit)? = null
) {
    val estadoLista = rememberLazyListState()
    var yaSeDesplazo by rememberSaveable { mutableStateOf(false) }
    var pedidoEditando by remember { mutableStateOf<Pedido?>(null) }
    var pedidoEliminando by remember { mutableStateOf<Pedido?>(null) }

    // Un solo "reloj" para todas las tarjetas (textos "hace X min").
    val ahora = rememberAhora()

    // Hay pedidos registrados (aunque el filtro no muestre ninguno).
    val hayPedidos = (filtros?.total ?: pedidos.size) > 0
    val mostrarEstadisticas = hayPedidos && estadisticas != null

    LaunchedEffect(pedidos) {
        val posicion = pedidos.indexOfFirst { it.id == idDestacado }
        if (!yaSeDesplazo && posicion >= 0) {
            val antes = listOf(mostrarEstadisticas, filtros != null, mensaje != null).count { it }
            estadoLista.animateScrollToItem(antes + posicion)
            yaSeDesplazo = true
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = estadoLista,
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Las estadísticas siempre consideran todos los pedidos, no solo los filtrados.
        if (mostrarEstadisticas && estadisticas != null) {
            item(key = "estadisticas") { TarjetaEstadisticas(estadisticas) }
        }
        filtros?.let { f -> item(key = "filtros") { BarraFiltrosPedidos(f, mostrados = pedidos.size) } }
        mensaje?.let { item(key = "mensaje") { MensajeEstado(it) } }

        if (pedidos.isEmpty()) {
            item(key = "vacio") {
                Text(if (hayPedidos) "No hay pedidos que coincidan con los filtros." else "Aún no hay pedidos registrados.")
            }
        }
        items(pedidos, key = { it.id }) { pedido ->
            TarjetaPedido(
                pedido = pedido,
                estado = pedido.estado,
                destacado = pedido.id == idDestacado,
                alAvanzarEstado = { alAvanzarEstado(pedido) },
                alCancelar = { alCancelar(pedido) },
                alCompartir = { alCompartir(pedido) },
                alEditar = alEditar?.let { { pedidoEditando = pedido } },
                alEliminar = alEliminar?.let { { pedidoEliminando = pedido } },
                alVerSeguimiento = alVerSeguimiento?.let { { it(pedido) } },
                ahora = ahora,
                // (animateItem) las tarjetas se reacomodan con animación al filtrar o eliminar.
                modifier = Modifier.animateItem()
            )
        }
    }

    pedidoEditando?.let { pedido ->
        DialogoEditarPedido(
            pedido = pedido,
            alGuardar = { notas, tamano, entrega ->
                alEditar?.invoke(pedido, notas, tamano, entrega)
                pedidoEditando = null
            },
            alCancelar = { pedidoEditando = null }
        )
    }
    pedidoEliminando?.let { pedido ->
        DialogoConfirmacion(
            titulo = "Eliminar pedido",
            texto = "¿Eliminar el pedido N° ${pedido.id} de ${pedido.cliente.nombre}? " +
                    "También se borrará su historial. Esta acción no se puede deshacer.",
            textoConfirmar = "Eliminar",
            alConfirmar = {
                alEliminar?.invoke(pedido)
                pedidoEliminando = null
            },
            alCancelar = { pedidoEliminando = null }
        )
    }
}

// Búsqueda + categorías por estado (con cantidad) + filtros avanzados + orden.
@Composable
private fun BarraFiltrosPedidos(filtros: FiltrosPedidos, mostrados: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CampoBusqueda(filtros.busqueda, filtros.alBuscar, "Buscar por N°, cliente o producto")

        // Categorías: un chip por estado con la cantidad de pedidos.
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filtros.estado == null,
                onClick = { filtros.alFiltrar(null) },
                label = { Text("Todos (${filtros.total})") }
            )
            EstadoPedido.entries.forEach { estado ->
                FilterChip(
                    selected = filtros.estado == estado,
                    onClick = { filtros.alFiltrar(estado) },
                    label = { Text("${estado.etiqueta} (${filtros.conteo[estado] ?: 0})") }
                )
            }
        }

        // Filtros avanzados: tipo de entrega (se desmarca tocándolo de nuevo) y solo hoy.
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TipoEntrega.entries.forEach { tipo ->
                FilterChip(
                    selected = filtros.entrega == tipo,
                    onClick = { filtros.alFiltrarEntrega(if (filtros.entrega == tipo) null else tipo) },
                    label = { Text(tipo.etiqueta) }
                )
            }
            FilterChip(
                selected = filtros.soloHoy,
                onClick = filtros.alAlternarHoy,
                label = { Text("Solo hoy") }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Mostrando $mostrados de ${filtros.total}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            if (filtros.hayFiltrosActivos) {
                TextButton(onClick = filtros.alLimpiar) { Text("Limpiar") }
            }
            SelectorOrden(OrdenPedidos.entries, filtros.orden, { it.etiqueta }, filtros.alOrdenar)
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
    alCompartir: (() -> Unit)? = null,
    alEditar: (() -> Unit)? = null,
    alEliminar: (() -> Unit)? = null,
    alVerSeguimiento: (() -> Unit)? = null,
    ahora: Long = System.currentTimeMillis(),
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Pedido N° ${pedido.id} — ${pedido.cliente.nombre}",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                alVerSeguimiento?.let {
                    IconButton(onClick = it) {
                        Icon(Icons.Default.Info, contentDescription = "Ver seguimiento del pedido N° ${pedido.id}")
                    }
                }
                // Editar y eliminar solo aparecen cuando la acción está permitida.
                if (alEditar != null && pedido.sePuedeEditar) {
                    IconButton(onClick = alEditar) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar pedido N° ${pedido.id}")
                    }
                }
                if (alEliminar != null && pedido.sePuedeEliminar) {
                    IconButton(onClick = alEliminar) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Eliminar pedido N° ${pedido.id}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Text(pedido.resumenProductos(), style = MaterialTheme.typography.bodySmall)
            Text(
                "${pedido.tamano.etiqueta} · ${pedido.tipoEntrega.etiqueta} · " +
                        "${formatearFechaHora(pedido.fechaCreacion)} (${tiempoTranscurrido(pedido.fechaCreacion, ahora)})",
                style = MaterialTheme.typography.bodySmall
            )
            pedido.notas?.let { Text("Notas: $it", style = MaterialTheme.typography.bodySmall) }
            Text("Estado: ${estado.etiqueta}")
            pedido.repartidor?.let { Text("Repartidor: ${it.nombre} (${it.vehiculo})") }
            Text("Total: ${formatearPrecio(pedido.calcularTotal())}")

            // El siguiente estado depende del tipo de entrega (retiro no pasa por "En camino").
            val siguiente = pedido.siguienteEstado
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
                    Spacer(Modifier.weight(1f))
                    if (mostrarCancelar && alCancelar != null) {
                        OutlinedButton(onClick = alCancelar) { Text("Cancelar") }
                    }
                    if (mostrarAvanzar && alAvanzarEstado != null && siguiente != null) {
                        FilledTonalButton(onClick = alAvanzarEstado) { Text("Pasar a ${siguiente.etiqueta}") }
                    }
                }
            }
        }
    }
}

// Diálogo para editar tamaño, entrega y notas.
@Composable
private fun DialogoEditarPedido(
    pedido: Pedido,
    alGuardar: (notas: String, tamano: TamanoPizza, tipoEntrega: TipoEntrega) -> Unit,
    alCancelar: () -> Unit
) {
    var notas by rememberSaveable { mutableStateOf(pedido.notas.orEmpty()) }
    var tamano by rememberSaveable { mutableStateOf(pedido.tamano) }
    var entrega by rememberSaveable { mutableStateOf(pedido.tipoEntrega) }
    val huboCambios = notas.trim() != pedido.notas.orEmpty() ||
            tamano != pedido.tamano || entrega != pedido.tipoEntrega

    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Editar pedido N° ${pedido.id}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tamaño", style = MaterialTheme.typography.labelLarge)
                SelectorChips(TamanoPizza.entries, tamano, { it.etiqueta }, { tamano = it })
                Text("Entrega", style = MaterialTheme.typography.labelLarge)
                SelectorChips(TipoEntrega.entries, entrega, { it.etiqueta }, { entrega = it })
                OutlinedTextField(
                    value = notas,
                    onValueChange = { if (it.length <= MAX_NOTAS_PEDIDO) notas = it },
                    label = { Text("Notas") },
                    supportingText = { Text("${notas.length}/$MAX_NOTAS_PEDIDO") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { alGuardar(notas, tamano, entrega) }, enabled = huboCambios) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } }
    )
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
            alCancelar = {},
            filtros = FiltrosPedidos(
                null, "", OrdenPedidos.RECIENTES, contarPorEstado(pedidos), pedidos.size, {}, {}, {}
            ),
            alEditar = { _, _, _, _ -> },
            alEliminar = {},
            alVerSeguimiento = {}
        )
    }
}