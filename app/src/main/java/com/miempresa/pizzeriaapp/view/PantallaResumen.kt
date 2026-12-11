package com.miempresa.pizzeriaapp.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.miempresa.pizzeriaapp.R
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.viewmodel.EstadoMain
import com.miempresa.pizzeriaapp.viewmodel.Pantalla

// Ancho desde el que se usan dos columnas (teléfono en horizontal o tablet).
private val ANCHO_DOS_COLUMNAS = 600.dp

// Pantalla inicial: logo, resumen de la app, accesos y últimos pedidos.
@Composable
fun PantallaResumen(
    estado: EstadoMain,
    alIrA: (Pantalla) -> Unit,
    modifier: Modifier = Modifier
) {
    // BoxWithConstraints entrega el ancho disponible para elegir el diseño (responsivo).
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth >= ANCHO_DOS_COLUMNAS) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Encabezado()
                    estado.mensaje?.let { MensajeEstado(it) }
                    TarjetaResumen(estado)
                    AccesosPrincipales(alIrA)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    UltimosPedidos(estado)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Encabezado()
                estado.mensaje?.let { MensajeEstado(it) }    // error al cargar el resumen
                TarjetaResumen(estado)
                AccesosPrincipales(alIrA)
                UltimosPedidos(estado)
            }
        }
    }
}

// Logo y descripción breve de la aplicación.
@Composable
private fun Encabezado() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.logo_pizzeria),
            contentDescription = "Logo de PizzeriaApp",     // lo lee TalkBack (accesibilidad)
            modifier = Modifier.size(120.dp)
        )
        Text(
            text = "Bienvenidos a la mejor pizzería de la ciudad",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Registra clientes, toma pedidos y sigue cada reparto hasta la puerta del cliente.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// Botones hacia las áreas principales (cada una abre su pantalla o Activity).
@Composable
private fun AccesosPrincipales(alIrA: (Pantalla) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BotonPrincipal("Pedidos", Icons.AutoMirrored.Filled.List) { alIrA(Pantalla.PEDIDOS) }
        BotonPrincipal("Clientes", Icons.Default.Person) { alIrA(Pantalla.CLIENTES) }
        BotonPrincipal("Repartidores", Icons.Default.LocationOn) { alIrA(Pantalla.REPARTIDORES) }

        // Accesos rápidos a los formularios.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { alIrA(Pantalla.NUEVO_PEDIDO) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Nuevo pedido")
            }
            OutlinedButton(onClick = { alIrA(Pantalla.REGISTRO_CLIENTE) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Registrar cliente")
            }
        }
    }
}

@Composable
private fun BotonPrincipal(texto: String, icono: ImageVector, alPresionar: () -> Unit) {
    Button(onClick = alPresionar, modifier = Modifier.fillMaxWidth()) {
        Icon(icono, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(texto)
    }
}

@Composable
private fun UltimosPedidos(estado: EstadoMain) {
    Text("Últimos pedidos", style = MaterialTheme.typography.titleMedium)
    if (estado.ultimosPedidos.isEmpty()) {
        Text("Aún no hay pedidos.", style = MaterialTheme.typography.bodyMedium)
    }
    estado.ultimosPedidos.forEach { pedido -> TarjetaPedido(pedido) }
}

// Mensaje de resumen (total de clientes, total de pedidos y último cliente).
@Composable
fun TarjetaResumen(estado: EstadoMain) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Resumen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Clientes registrados: ${estado.totalClientes}")
            Text("Pedidos realizados: ${estado.totalPedidos}")
            Text("Último cliente: ${estado.ultimoCliente ?: "Sin clientes"}")
        }
    }
}

// Mensaje de la última acción.
@Composable
fun MensajeEstado(mensaje: String) {
    val esError = mensaje.startsWith("Error")
    Text(
        text = mensaje,
        color = if (esError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Medium
    )
}

private val ESTADO_EJEMPLO = EstadoMain(
    cargando = false,
    totalClientes = 2,
    totalPedidos = 2,
    ultimoCliente = "Diego Muñoz"
)

@Preview(showBackground = true, name = "Teléfono")
@Composable
fun PantallaResumenPreview() {
    PizzeriaAppTheme {
        PantallaResumen(estado = ESTADO_EJEMPLO, alIrA = {})
    }
}

// Simula un teléfono en horizontal / tablet para revisar el diseño de dos columnas.
@Preview(showBackground = true, name = "Horizontal / tablet", widthDp = 840, heightDp = 480)
@Composable
fun PantallaResumenAnchaPreview() {
    PizzeriaAppTheme {
        PantallaResumen(estado = ESTADO_EJEMPLO, alIrA = {})
    }
}

@Preview(showBackground = true, name = "Resumen con error")
@Composable
fun PantallaResumenErrorPreview() {
    PizzeriaAppTheme {
        PantallaResumen(
            estado = EstadoMain(
                cargando = false,
                mensaje = "Error: No se pudo completar la operación. Intenta nuevamente."
            ),
            alIrA = {}
        )
    }
}