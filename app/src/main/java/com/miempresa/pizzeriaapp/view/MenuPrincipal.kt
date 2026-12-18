package com.miempresa.pizzeriaapp.view

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.miempresa.pizzeriaapp.viewmodel.Pantalla
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.ui.platform.LocalContext
import com.miempresa.pizzeriaapp.SesionActual
import com.miempresa.pizzeriaapp.cerrarSesion

// Opciones del menú, las pantallas que lleva, cómo se llaman y su ícono.
data class OpcionMenu(val pantalla: Pantalla, val etiqueta: String, val icono: ImageVector)

private val OPCIONES_MENU = listOf(
    OpcionMenu(Pantalla.INICIO, "Inicio", Icons.Default.Home),
    OpcionMenu(Pantalla.CLIENTES, "Clientes", Icons.Default.Person),
    OpcionMenu(Pantalla.NUEVO_PEDIDO, "Nuevo pedido", Icons.Default.AddCircle),
    OpcionMenu(Pantalla.PEDIDOS, "Pedidos", Icons.AutoMirrored.Filled.List),
    OpcionMenu(Pantalla.PRODUCTOS, "Productos", Icons.Default.ShoppingCart),
    OpcionMenu(Pantalla.REPARTIDORES, "Repartidores", Icons.Default.LocationOn),
)

// Barra superior común a todas las pantallas con título, flecha para volver y menú.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(
    pantalla: Pantalla,
    alVolver: () -> Unit,
    alNavegar: (Pantalla) -> Unit
) {
    TopAppBar(
        title = { Text(pantalla.titulo) },
        navigationIcon = {
            if (pantalla != Pantalla.INICIO) {
                IconButton(onClick = alVolver) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            }
        },
        actions = { MenuPrincipal(pantallaActual = pantalla, alElegir = alNavegar) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    )
}

// Botón que abre el DropdownMenu con las funcionalidades principales y el cierre de sesión.
@Composable
fun MenuPrincipal(pantallaActual: Pantalla, alElegir: (Pantalla) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box {
        IconButton(onClick = { abierto = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Abrir menú")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            OPCIONES_MENU.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion.etiqueta) },
                    leadingIcon = { Icon(opcion.icono, contentDescription = null) },
                    onClick = {
                        abierto = false
                        alElegir(opcion.pantalla)
                    },
                    // La pantalla en la que estás aparece desactivada (en gris).
                    enabled = opcion.pantalla != pantallaActual
                )
            }
            HorizontalDivider()
            // Quién tiene la sesión abierta (solo informativo).
            SesionActual.sesion?.let { sesion ->
                DropdownMenuItem(
                    text = { Text(sesion.nombre) },
                    leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null) },
                    onClick = {},
                    enabled = false
                )
            }
            DropdownMenuItem(
                text = { Text("Cerrar sesión") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                onClick = {
                    abierto = false
                    cerrarSesion(context)
                }
            )
        }
    }
}