package com.miempresa.pizzeriaapp.view

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.miempresa.pizzeriaapp.R
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.util.validarClaveNueva
import com.miempresa.pizzeriaapp.util.validarCorreo
import com.miempresa.pizzeriaapp.viewmodel.EstadoLogin
import com.miempresa.pizzeriaapp.viewmodel.ModoLogin

private const val LARGO_CODIGO = 6

// Pantalla de acceso: iniciar sesión, pedir código y crear nueva contraseña.
@Composable
fun PantallaLogin(
    estado: EstadoLogin,
    alIniciarSesion: (correo: String, clave: String) -> Unit,
    alSolicitarCodigo: (correo: String) -> Unit,
    alRestablecer: (codigo: String, clave: String, confirmacion: String) -> Unit,
    alCambiarModo: (ModoLogin) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = ANCHO_MAXIMO_FORMULARIO)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.logo_pizzeria),
                contentDescription = "Logo PizzeriaApp",
                modifier = Modifier.size(96.dp)
            )
            Text("PizzeriaApp", style = MaterialTheme.typography.headlineMedium)

            // (AnimatedContent) al cambiar de formulario, el anterior se desvanece y el nuevo aparece.
            AnimatedContent(
                targetState = estado.modo,
                transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) },
                label = "formularioAcceso"
            ) { modo ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(modo.titulo, style = MaterialTheme.typography.titleLarge)
                    when (modo) {
                        ModoLogin.INICIAR_SESION -> FormularioIngreso(
                            procesando = estado.procesando,
                            alIngresar = alIniciarSesion,
                            alOlvidarClave = { alCambiarModo(ModoLogin.SOLICITAR_CODIGO) }
                        )
                        ModoLogin.SOLICITAR_CODIGO -> FormularioSolicitarCodigo(
                            procesando = estado.procesando,
                            alSolicitar = alSolicitarCodigo,
                            alVolver = { alCambiarModo(ModoLogin.INICIAR_SESION) }
                        )
                        ModoLogin.NUEVA_CLAVE -> FormularioNuevaClave(
                            procesando = estado.procesando,
                            correo = estado.correoRecuperacion,
                            alGuardar = alRestablecer,
                            alPedirOtroCodigo = { alCambiarModo(ModoLogin.SOLICITAR_CODIGO) },
                            alVolver = { alCambiarModo(ModoLogin.INICIAR_SESION) }
                        )
                    }
                }
            }

            // Avisos y errores también aparecen y desaparecen con fade.
            AnimatedContent(targetState = estado.aviso, label = "aviso") { aviso ->
                if (aviso != null) TarjetaMensaje(aviso, esError = false)
            }
            AnimatedContent(targetState = estado.error, label = "error") { error ->
                if (error != null) TarjetaMensaje(error, esError = true)
            }
        }
    }
}

@Composable
private fun FormularioIngreso(
    procesando: Boolean,
    alIngresar: (String, String) -> Unit,
    alOlvidarClave: () -> Unit
) {
    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }

    CampoCorreo(correo) { correo = it }
    CampoClave(clave, { clave = it }, "Contraseña")
    BotonAccion("Ingresar", procesando, habilitado = correo.isNotBlank() && clave.isNotBlank()) {
        alIngresar(correo, clave)
    }
    TextButton(onClick = alOlvidarClave, enabled = !procesando, modifier = Modifier.fillMaxWidth()) {
        Text("¿Olvidaste tu contraseña o es tu primer acceso?")
    }
}

@Composable
private fun FormularioSolicitarCodigo(
    procesando: Boolean,
    alSolicitar: (String) -> Unit,
    alVolver: () -> Unit
) {
    var correo by rememberSaveable { mutableStateOf("") }
    val error = validarCorreo(correo)

    Text(
        "Ingresa tu correo y te enviaremos un código de 6 dígitos para crear una nueva contraseña.",
        style = MaterialTheme.typography.bodyMedium
    )
    CampoCorreo(correo, error = if (correo.isNotEmpty()) error else null) { correo = it }
    BotonAccion("Enviar código", procesando, habilitado = error == null) { alSolicitar(correo) }
    TextButton(onClick = alVolver, enabled = !procesando, modifier = Modifier.fillMaxWidth()) {
        Text("Volver a iniciar sesión")
    }
}

@Composable
private fun FormularioNuevaClave(
    procesando: Boolean,
    correo: String,
    alGuardar: (codigo: String, clave: String, confirmacion: String) -> Unit,
    alPedirOtroCodigo: () -> Unit,
    alVolver: () -> Unit
) {
    var codigo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var confirmacion by rememberSaveable { mutableStateOf("") }

    // Validación en tiempo real de la nueva contraseña.
    val errorClave = if (clave.isNotEmpty()) validarClaveNueva(clave) else null
    val errorConfirmacion =
        if (confirmacion.isNotEmpty() && confirmacion != clave) "Las contraseñas no coinciden." else null
    val valido = codigo.length == LARGO_CODIGO && clave.isNotEmpty() &&
            errorClave == null && confirmacion == clave

    Text("Cuenta: $correo", style = MaterialTheme.typography.bodyMedium)
    OutlinedTextField(
        value = codigo,
        // Solo números, máximo 6.
        onValueChange = { nuevo -> codigo = nuevo.filter { it.isDigit() }.take(LARGO_CODIGO) },
        label = { Text("Código de 6 dígitos") },
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    CampoClave(clave, { clave = it }, "Nueva contraseña",
        error = errorClave, ayuda = "Mínimo 8 caracteres, con letras y números")
    CampoClave(confirmacion, { confirmacion = it }, "Repite la contraseña", error = errorConfirmacion)
    BotonAccion("Guardar contraseña", procesando, habilitado = valido) {
        alGuardar(codigo, clave, confirmacion)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = alPedirOtroCodigo, enabled = !procesando) { Text("Pedir otro código") }
        TextButton(onClick = alVolver, enabled = !procesando) { Text("Volver") }
    }
}

// ---------- Componentes reutilizables ----------

@Composable
private fun CampoCorreo(valor: String, error: String? = null, alCambiar: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text("Correo") },
        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
        supportingText = { error?.let { Text(it) } },
        isError = error != null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

// Campo de contraseña con botón para mostrar u ocultar lo escrito.
@Composable
private fun CampoClave(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    error: String? = null,
    ayuda: String? = null
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) { Text(if (visible) "Ocultar" else "Mostrar") }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        supportingText = { (error ?: ayuda)?.let { Text(it) } },
        isError = error != null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

// Botón que muestra un indicador mientras se procesa (y no se puede tocar dos veces).
@Composable
private fun BotonAccion(texto: String, procesando: Boolean, habilitado: Boolean, alPresionar: () -> Unit) {
    Button(
        onClick = alPresionar,
        enabled = habilitado && !procesando,
        modifier = Modifier.fillMaxWidth().height(48.dp)
    ) {
        if (procesando) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        else Text(texto)
    }
}

@Composable
private fun TarjetaMensaje(texto: String, esError: Boolean) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (esError) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.secondaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (esError) Icons.Default.Warning else Icons.Default.Info, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(texto, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PantallaLoginPreview() {
    PizzeriaAppTheme {
        PantallaLogin(
            estado = EstadoLogin(error = "Correo o contraseña incorrectos. Te quedan 2 intento(s)."),
            alIniciarSesion = { _, _ -> },
            alSolicitarCodigo = {},
            alRestablecer = { _, _, _ -> },
            alCambiarModo = {}
        )
    }
}