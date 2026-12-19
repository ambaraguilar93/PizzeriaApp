package com.miempresa.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.miempresa.pizzeriaapp.modelo.Cliente
import com.miempresa.pizzeriaapp.negocio.OrdenClientes
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.util.validarDireccion
import com.miempresa.pizzeriaapp.util.validarNombre
import com.miempresa.pizzeriaapp.util.validarTelefono

// Lista de clientes con búsqueda, orden, edición y eliminación.
@Composable
fun PantallaClientes(
    clientes: List<Cliente>,
    mensaje: String?,
    alRegistrarCliente: () -> Unit,
    modifier: Modifier = Modifier,
    totalClientes: Int = clientes.size,
    busqueda: String = "",
    orden: OrdenClientes = OrdenClientes.NOMBRE,
    alBuscar: (String) -> Unit = {},
    alOrdenar: (OrdenClientes) -> Unit = {},
    alEditar: ((cliente: Cliente, nombre: String, direccion: String, telefono: String, preferencias: String) -> Unit)? = null,
    alEliminar: ((Cliente) -> Unit)? = null
) {
    // Cliente que se está editando o eliminando (abre el diálogo correspondiente).
    var clienteEditando by remember { mutableStateOf<Cliente?>(null) }
    var clienteEliminando by remember { mutableStateOf<Cliente?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "registrar") {
            Button(onClick = alRegistrarCliente, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Registrar cliente")
            }
        }
        item(key = "busqueda") {
            CampoBusqueda(busqueda, alBuscar, "Buscar por nombre, correo o teléfono")
        }
        item(key = "resumen") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (busqueda.isBlank()) "$totalClientes clientes registrados"
                    else "${clientes.size} de $totalClientes clientes",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                SelectorOrden(OrdenClientes.entries, orden, { it.etiqueta }, alOrdenar)
            }
        }
        mensaje?.let { item(key = "mensaje") { MensajeEstado(it) } }
        if (clientes.isEmpty()) {
            item(key = "vacio") {
                Text(if (busqueda.isBlank()) "Aún no hay clientes." else "Ningún cliente coincide con \"$busqueda\".")
            }
        }
        items(clientes, key = { it.correo }) { cliente ->
            TarjetaCliente(
                cliente = cliente,
                // (animateItem) las tarjetas se reacomodan con animación al filtrar o eliminar.
                modifier = Modifier.animateItem(),
                alEditar = alEditar?.let { { clienteEditando = cliente } },
                alEliminar = alEliminar?.let { { clienteEliminando = cliente } }
            )
        }
    }

    clienteEditando?.let { cliente ->
        DialogoEditarCliente(
            cliente = cliente,
            alGuardar = { nombre, direccion, telefono, preferencias ->
                alEditar?.invoke(cliente, nombre, direccion, telefono, preferencias)
                clienteEditando = null
            },
            alCancelar = { clienteEditando = null }
        )
    }
    clienteEliminando?.let { cliente ->
        DialogoConfirmacion(
            titulo = "Eliminar cliente",
            texto = "¿Eliminar a ${cliente.nombre}? Esta acción no se puede deshacer.",
            textoConfirmar = "Eliminar",
            alConfirmar = {
                alEliminar?.invoke(cliente)
                clienteEliminando = null
            },
            alCancelar = { clienteEliminando = null }
        )
    }
}

@Composable
fun TarjetaCliente(
    cliente: Cliente,
    modifier: Modifier = Modifier,
    alEditar: (() -> Unit)? = null,
    alEliminar: (() -> Unit)? = null
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    cliente.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                alEditar?.let {
                    IconButton(onClick = it) { Icon(Icons.Default.Edit, contentDescription = "Editar ${cliente.nombre}") }
                }
                alEliminar?.let {
                    IconButton(onClick = it) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Eliminar ${cliente.nombre}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            DatoConIcono(Icons.Default.Email, cliente.correo)
            DatoConIcono(Icons.Default.Phone, cliente.telefono)
            DatoConIcono(Icons.Default.LocationOn, cliente.direccion)
            if (cliente.preferencias.isNotBlank()) {
                DatoConIcono(Icons.Default.Favorite, cliente.preferencias)
            }
        }
    }
}

// Diálogo de edición con las mismas validaciones en vivo del registro.
@Composable
private fun DialogoEditarCliente(
    cliente: Cliente,
    alGuardar: (nombre: String, direccion: String, telefono: String, preferencias: String) -> Unit,
    alCancelar: () -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf(cliente.nombre) }
    var direccion by rememberSaveable { mutableStateOf(cliente.direccion) }
    var telefono by rememberSaveable { mutableStateOf(cliente.telefono) }
    var preferencias by rememberSaveable { mutableStateOf(cliente.preferencias) }

    val errorNombre = validarNombre(nombre)
    val errorDireccion = validarDireccion(direccion)
    val errorTelefono = validarTelefono(telefono)
    val valido = listOf(errorNombre, errorDireccion, errorTelefono).all { it == null }

    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Editar cliente") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Correo: ${cliente.correo} (no se modifica)",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                CampoValidado(nombre, { nombre = it }, "Nombre", Icons.Default.Person, errorNombre)
                CampoValidado(direccion, { direccion = it }, "Dirección", Icons.Default.LocationOn, errorDireccion)
                CampoValidado(
                    telefono, { telefono = it }, "Teléfono", Icons.Default.Phone, errorTelefono,
                    tipoTeclado = KeyboardType.Phone
                )
                OutlinedTextField(
                    value = preferencias,
                    onValueChange = { if (it.length <= MAX_NOTAS_PEDIDO) preferencias = it },
                    label = { Text("Preferencias de compra") },
                    leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { alGuardar(nombre, direccion, telefono, preferencias) },
                enabled = valido
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } }
    )
}

// ícono pequeño + texto.
@Composable
fun DatoConIcono(icono: ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icono,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaClientesPreview() {
    PizzeriaAppTheme {
        PantallaClientes(
            clientes = listOf(
                Cliente("Camila Rojas", "Av. Providencia 1234", "+56 (987) 654-3210", "camila@correo.cl", "Sin cebolla"),
                Cliente("Diego Muñoz", "Los Leones 456", "+56 (912) 345-6789", "diego@correo.cl")
            ),
            mensaje = "Cliente Diego Muñoz registrado.",
            alRegistrarCliente = {},
            alEditar = { _, _, _, _, _ -> },
            alEliminar = {}
        )
    }
}