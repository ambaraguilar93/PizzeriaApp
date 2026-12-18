package com.miempresa.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miempresa.pizzeriaapp.modelo.Sesion
import com.miempresa.pizzeriaapp.repositorio.AutenticacionRepositorio
import com.miempresa.pizzeriaapp.util.Resultado
import kotlinx.coroutines.launch

// Los tres formularios de la pantalla de acceso.
enum class ModoLogin(val titulo: String) {
    INICIAR_SESION("Iniciar sesión"),
    SOLICITAR_CODIGO("Recuperar contraseña"),
    NUEVA_CLAVE("Crear nueva contraseña")
}

// Estado de la pantalla de acceso.
data class EstadoLogin(
    val modo: ModoLogin = ModoLogin.INICIAR_SESION,
    val procesando: Boolean = false,
    val correoRecuperacion: String = "",
    val error: String? = null,
    val aviso: String? = null
)

// Inicio de sesión y recuperación de contraseña.
class LoginViewModel(
    private val autenticacionRepositorio: AutenticacionRepositorio
) : ViewModel() {

    private val _estado = MutableLiveData(EstadoLogin())
    val estado: LiveData<EstadoLogin> = _estado

    private val estadoActual: EstadoLogin
        get() = _estado.value ?: EstadoLogin()

    fun cambiarModo(modo: ModoLogin) {
        if (estadoActual.procesando) return
        _estado.value = estadoActual.copy(modo = modo, error = null, aviso = null)
    }

    fun iniciarSesion(correo: String, clave: String, alIngresar: (Sesion) -> Unit) {
        if (estadoActual.procesando) return   // evita doble toque
        _estado.value = estadoActual.copy(procesando = true, error = null, aviso = null)

        viewModelScope.launch {
            when (val resultado = autenticacionRepositorio.iniciarSesion(correo, clave)) {
                is Resultado.Exito -> {
                    _estado.value = estadoActual.copy(procesando = false)
                    alIngresar(resultado.valor)
                }
                is Resultado.Error -> _estado.value =
                    estadoActual.copy(procesando = false, error = resultado.mensaje)
            }
        }
    }

    fun solicitarCodigo(correo: String, alGenerar: (codigo: String) -> Unit) {
        if (estadoActual.procesando) return
        _estado.value = estadoActual.copy(procesando = true, error = null, aviso = null)

        viewModelScope.launch {
            when (val resultado = autenticacionRepositorio.solicitarCodigo(correo)) {
                is Resultado.Exito -> {
                    resultado.valor?.let(alGenerar)   // solo hay código si el correo tiene cuenta
                    // Mismo mensaje exista o no la cuenta, para no revelar qué correos están registrados.
                    _estado.value = estadoActual.copy(
                        procesando = false,
                        modo = ModoLogin.NUEVA_CLAVE,
                        correoRecuperacion = correo.trim().lowercase(),
                        aviso = "Si ${correo.trim()} tiene una cuenta, te enviamos un código de 6 dígitos. " +
                                "Revisa tus notificaciones."
                    )
                }
                is Resultado.Error -> _estado.value =
                    estadoActual.copy(procesando = false, error = resultado.mensaje)
            }
        }
    }

    fun restablecerClave(codigo: String, nuevaClave: String, confirmacion: String) {
        if (estadoActual.procesando) return
        if (nuevaClave != confirmacion) {
            _estado.value = estadoActual.copy(error = "Las contraseñas no coinciden.", aviso = null)
            return
        }
        _estado.value = estadoActual.copy(procesando = true, error = null)

        viewModelScope.launch {
            val correo = estadoActual.correoRecuperacion
            _estado.value = when (val resultado = autenticacionRepositorio.restablecerClave(correo, codigo, nuevaClave)) {
                is Resultado.Exito -> estadoActual.copy(
                    procesando = false,
                    modo = ModoLogin.INICIAR_SESION,
                    aviso = "Contraseña actualizada. Ya puedes iniciar sesión."
                )
                is Resultado.Error -> estadoActual.copy(procesando = false, error = resultado.mensaje)
            }
        }
    }

}
