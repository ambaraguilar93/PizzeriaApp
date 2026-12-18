package com.miempresa.pizzeriaapp

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import com.miempresa.pizzeriaapp.componentes.Notificaciones
import com.miempresa.pizzeriaapp.modelo.Rol
import com.miempresa.pizzeriaapp.modelo.Sesion
import com.miempresa.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.miempresa.pizzeriaapp.view.PantallaLogin
import com.miempresa.pizzeriaapp.viewmodel.EstadoLogin
import com.miempresa.pizzeriaapp.viewmodel.LoginViewModel

// Primera pantalla de la app: nadie entra sin iniciar sesión.
class LoginActivity : ComponentActivity() {

    private val viewModel: LoginViewModel by viewModels { loginViewModelFactory }

    private val pedirPermisoNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Si ya había una sesión abierta, se entra directo.
        SesionActual.sesion?.let { sesion ->
            abrirInicio(sesion)
            return
        }

        setContent {
            PizzeriaAppTheme {
                val estado by viewModel.estado.observeAsState(EstadoLogin())
                Scaffold { innerPadding ->
                    PantallaLogin(
                        estado = estado,
                        alIniciarSesion = { correo, clave ->
                            viewModel.iniciarSesion(correo, clave, ::abrirInicio)
                        },
                        alSolicitarCodigo = { correo -> viewModel.solicitarCodigo(correo, ::enviarCodigo) },
                        alRestablecer = viewModel::restablecerClave,
                        alCambiarModo = viewModel::cambiarModo,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }

        // El código de recuperación llega como notificación, así que se pide el permiso aquí.
        if (savedInstanceState == null && !Notificaciones.permisoConcedido(this)) {
            pedirPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Cada rol entra a su propia parte de la app.
    private fun abrirInicio(sesion: Sesion) {
        SesionActual.iniciar(sesion)
        when (sesion.rol) {
            Rol.PERSONAL -> {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
            // La vista del cliente se agrega en el paso 6.
            Rol.CLIENTE -> Toast.makeText(
                this, "Hola ${sesion.nombre}. La vista de clientes se agrega en el paso 6.", Toast.LENGTH_LONG
            ).show()
        }
    }

    // Simula el envío del código por correo mostrando una notificación.
    private fun enviarCodigo(codigo: String) {
        val texto = "Tu código es $codigo. Vence en 10 minutos."
        if (Notificaciones.permisoConcedido(this)) {
            Notificaciones.mostrar(this, ID_NOTIFICACION_CODIGO, "Código de recuperación", texto)
        } else {
            // Si el usuario rechazó las notificaciones, igual puede recuperar su cuenta.
            Toast.makeText(this, texto, Toast.LENGTH_LONG).show()
        }
    }

    private companion object {
        const val ID_NOTIFICACION_CODIGO = 2000
    }
}