package com.miempresa.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.miempresa.pizzeriaapp.componentes.AvisosPedido
import com.miempresa.pizzeriaapp.modelo.Rol
import com.miempresa.pizzeriaapp.modelo.Sesion
import com.miempresa.pizzeriaapp.negocio.promocionDelDia
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.view.DialogoSeguimiento
import com.miempresa.pizzeriaapp.view.PantallaCliente
import com.miempresa.pizzeriaapp.viewmodel.ClienteViewModel
import com.miempresa.pizzeriaapp.viewmodel.EstadoCliente
import kotlinx.coroutines.delay

// Cada cuánto se actualizan solos los pedidos del cliente.
private const val REFRESCO_CLIENTE_MS = 10_000L

// Activity del cliente: consulta sus pedidos, su historial y sus promociones.
class ClienteActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!exigirSesion(Rol.CLIENTE)) return   // solo clientes con sesión
        val sesion = SesionActual.sesion ?: return
        enableEdgeToEdge()

        // Al entrar, el cliente recibe la promoción del día.
        if (savedInstanceState == null) {
            AvisosPedido.notificarPromocion(this, promocionDelDia())
        }

        setContent {
            PizzeriaAppTheme {
                AppCliente(sesion)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppCliente(
    sesion: Sesion,
    viewModel: ClienteViewModel = viewModel(factory = clienteViewModelFactory(sesion.correo))
) {
    val estado by viewModel.estado.observeAsState(EstadoCliente())
    val context = LocalContext.current

    // Seguimiento en tiempo real: la lista se vuelve a consultar cada 10 s.
    LaunchedEffect(Unit) {
        while (true) {
            delay(REFRESCO_CLIENTE_MS)
            viewModel.cargar(silencioso = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hola, ${sesion.nombre.substringBefore(' ')}") },
                actions = {
                    IconButton(onClick = { cerrarSesion(context) }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(visible = !estado.cargando, enter = fadeIn(), exit = fadeOut()) {
                PantallaCliente(
                    estado = estado,
                    alCambiarPestana = viewModel::cambiarPestana,
                    alVerSeguimiento = viewModel::abrirHistorial
                )
            }

            AnimatedVisibility(
                visible = estado.cargando,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                IndicadorCarga("Cargando tus pedidos…")
            }

            estado.historial?.let { historial ->
                DialogoSeguimiento(
                    historial = historial,
                    alRefrescar = viewModel::refrescarHistorial,
                    alCerrar = viewModel::cerrarHistorial
                )
            }
        }
    }
}