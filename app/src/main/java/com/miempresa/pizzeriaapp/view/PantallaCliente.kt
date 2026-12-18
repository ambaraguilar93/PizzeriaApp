package com.miempresa.pizzeriaapp.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.miempresa.pizzeriaapp.modelo.Pedido
import com.miempresa.pizzeriaapp.negocio.PEDIDOS_PARA_PROMO
import com.miempresa.pizzeriaapp.negocio.PIZZAS_PARA_DESCUENTO
import com.miempresa.pizzeriaapp.negocio.PORCENTAJE_DESCUENTO
import com.miempresa.pizzeriaapp.negocio.promocionDelDia
import com.miempresa.pizzeriaapp.util.formatearPrecio
import com.miempresa.pizzeriaapp.viewmodel.EstadoCliente
import com.miempresa.pizzeriaapp.viewmodel.PestanaCliente

// Vista del cliente: sus pedidos en curso, su historial y sus promociones.
@Composable
fun PantallaCliente(
    estado: EstadoCliente,
    alCambiarPestana: (PestanaCliente) -> Unit,
    alVerSeguimiento: (Pedido) -> Unit,
    modifier: Modifier = Modifier
) {
    // Un solo "reloj" para los textos "hace X min".
    val ahora = rememberAhora()

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = estado.pestana.ordinal) {
            PestanaCliente.entries.forEach { pestana ->
                Tab(
                    selected = pestana == estado.pestana,
                    onClick = { alCambiarPestana(pestana) },
                    text = { Text(pestana.titulo) }
                )
            }
        }
        estado.mensaje?.let {
            Box(Modifier.padding(16.dp)) { MensajeEstado(it) }
        }

        // (AnimatedContent) cambio de pestaña con fade.
        AnimatedContent(
            targetState = estado.pestana,
            transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(200)) },
            label = "pestanaCliente"
        ) { pestana ->
            when (pestana) {
                PestanaCliente.EN_CURSO -> ListaPedidosCliente(
                    pedidos = estado.enCurso,
                    textoVacio = "No tienes pedidos en curso. ¡Pide tu pizza favorita!",
                    ahora = ahora,
                    alVerSeguimiento = alVerSeguimiento
                )
                PestanaCliente.HISTORIAL -> ListaPedidosCliente(
                    pedidos = estado.anteriores,
                    textoVacio = "Aún no tienes pedidos anteriores.",
                    ahora = ahora,
                    alVerSeguimiento = alVerSeguimiento,
                    encabezado = { ResumenCompras(estado) }
                )
                PestanaCliente.PROMOCIONES -> PantallaPromociones(estado)
            }
        }
    }
}

// Lista de pedidos del cliente. Reutiliza la tarjeta del personal, pero sin acciones de gestión.
@Composable
private fun ListaPedidosCliente(
    pedidos: List<Pedido>,
    textoVacio: String,
    ahora: Long,
    alVerSeguimiento: (Pedido) -> Unit,
    encabezado: (@Composable () -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        encabezado?.let { item(key = "encabezado") { it() } }
        if (pedidos.isEmpty()) {
            item(key = "vacio") { Text(textoVacio) }
        }
        items(pedidos, key = { it.id }) { pedido ->
            TarjetaPedido(
                pedido = pedido,
                alVerSeguimiento = { alVerSeguimiento(pedido) },
                ahora = ahora,
                modifier = Modifier.animateItem()
            )
        }
    }
}

// Resumen de las compras del cliente.
@Composable
private fun ResumenCompras(estado: EstadoCliente) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp)) {
            DatoEstadistica("${estado.pedidos.size}", "Pedidos", Modifier.weight(1f))
            DatoEstadistica("${estado.entregados}", "Entregados", Modifier.weight(1f))
            DatoEstadistica(formatearPrecio(estado.totalGastado), "Total gastado", Modifier.weight(1f))
        }
    }
}

// Promoción del día, avance como cliente frecuente y descuentos permanentes.
@Composable
private fun PantallaPromociones(estado: EstadoCliente) {
    val promocion = promocionDelDia()
    val avance = PEDIDOS_PARA_PROMO - estado.faltanParaPromo

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Promoción de hoy", style = MaterialTheme.typography.labelLarge)
                Text(promocion.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(promocion.detalle)
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cliente frecuente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Llevas ${estado.entregados} pedido(s) entregado(s).")
                LinearProgressIndicator(
                    progress = { avance.toFloat() / PEDIDOS_PARA_PROMO },
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
                Text(
                    "Te faltan ${estado.faltanParaPromo} pedido(s) para ganar 15% de descuento en tu próxima pizza mediana.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Siempre disponible", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Llevando más de $PIZZAS_PARA_DESCUENTO pizzas tienes $PORCENTAJE_DESCUENTO% de descuento automático.")
            }
        }
    }
}