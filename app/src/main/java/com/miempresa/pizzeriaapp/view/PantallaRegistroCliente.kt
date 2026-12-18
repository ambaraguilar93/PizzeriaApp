package com.miempresa.pizzeriaapp.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.util.validarCorreo
import com.miempresa.pizzeriaapp.util.validarDireccion
import com.miempresa.pizzeriaapp.util.validarNombre
import com.miempresa.pizzeriaapp.util.validarTelefono
internal val ANCHO_MAXIMO_FORMULARIO = 600.dp

// Formulario de registro con validación en tiempo real.
@Composable
fun PantallaRegistroCliente(
    mensaje: String?,
    alGuardar: (nombre: String, direccion: String, telefono: String, correo: String, preferencias: String) -> Unit,
    modifier: Modifier = Modifier
) {
    // (rememberSaveable) lo escrito no se pierde si se gira el teléfono.
    var nombre by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var preferencias by rememberSaveable { mutableStateOf("") }

    // Se recalculan cada vez que el usuario escribe (en cada recomposición).
    val errorNombre = validarNombre(nombre)
    val errorDireccion = validarDireccion(direccion)
    val errorTelefono = validarTelefono(telefono)
    val errorCorreo = validarCorreo(correo)
    val formularioValido = listOf(errorNombre, errorDireccion, errorTelefono, errorCorreo).all { it == null }

    // Box centra el formulario cuando la pantalla es más ancha que el máximo.
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = ANCHO_MAXIMO_FORMULARIO)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Completa los datos del nuevo cliente", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            CampoValidado(nombre, { nombre = it }, "Nombre", Icons.Default.Person, errorNombre)
            CampoValidado(direccion, { direccion = it }, "Dirección", Icons.Default.LocationOn, errorDireccion)
            CampoValidado(
                telefono, { telefono = it }, "Teléfono", Icons.Default.Phone, errorTelefono,
                ayuda = "10 dígitos, ej: 9876543210",
                tipoTeclado = KeyboardType.Phone
            )
            CampoValidado(
                correo, { correo = it }, "Correo", Icons.Default.Email, errorCorreo,
                ayuda = "Ej: nombre@correo.cl",
                tipoTeclado = KeyboardType.Email
            )
            OutlinedTextField(
                value = preferencias,
                onValueChange = { if (it.length <= MAX_NOTAS_PEDIDO) preferencias = it },
                label = { Text("Preferencias de compra (opcional)") },
                placeholder = { Text("Ej: masa delgada, sin cebolla") },
                leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                supportingText = { Text("${preferencias.length}/$MAX_NOTAS_PEDIDO") },
                modifier = Modifier.fillMaxWidth()
            )

            mensaje?.let { MensajeEstado(it) }

            // El botón solo se activa cuando todos los datos son válidos.
            Button(
                onClick = { alGuardar(nombre, direccion, telefono, correo, preferencias) },
                enabled = formularioValido,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Guardar cliente")
            }
            if (!formularioValido) {
                Text(
                    "Completa todos los campos correctamente para guardar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Campo de texto que muestra en vivo si el dato es válido o no.
@Composable
internal fun CampoValidado(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    error: String?,
    ayuda: String? = null,
    tipoTeclado: KeyboardType = KeyboardType.Text
) {
    // Un campo que todavía no se ha escrito no se marca en rojo.
    val mostrarError = valor.isNotEmpty() && error != null
    val correcto = valor.isNotEmpty() && error == null
    val textoApoyo = if (mostrarError) error else ayuda

    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(icono, contentDescription = null) },
        trailingIcon = {
            when {
                mostrarError -> Icon(Icons.Default.Warning, contentDescription = "Dato inválido")
                correcto -> Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Dato válido",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        // Siempre deja el espacio del texto de apoyo.
        supportingText = { if (textoApoyo != null) Text(textoApoyo) },
        isError = mostrarError,
        keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Preview(showBackground = true)
@Composable
fun PantallaRegistroClientePreview() {
    PizzeriaAppTheme {
        PantallaRegistroCliente(
            mensaje = "Error: El correo 'camila@correo.cl' ya está registrado.",
            alGuardar = { _, _, _, _, _ -> }
        )
    }
}